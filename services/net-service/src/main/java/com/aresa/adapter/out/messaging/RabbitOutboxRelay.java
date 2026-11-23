package com.aresa.adapter.out.messaging;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import com.aresa.adapter.out.persistence.config.RabbitConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/** Requires a preprovisioned exchange/queue binding and broker publisher confirms. */
@Component
@EnableScheduling
@ConditionalOnProperty(name = "app.outbox.publisher-enabled", havingValue = "true")
@RequiredArgsConstructor
public class RabbitOutboxRelay {
    private final JdbcTemplate jdbc;
    private final RabbitTemplate rabbit;
    private final TransactionTemplate transaction;

    private record BatchItem(String id, String route, String envelope) {}

    @Scheduled(fixedDelayString = "${app.outbox.poll-ms:5000}")
    public void relay() {
        List<BatchItem> batch = transaction.execute(status -> jdbc.query("""
          WITH chosen AS (
            SELECT id FROM outbox_events
            WHERE sent_at IS NULL AND (lease_until IS NULL OR lease_until < now())
            ORDER BY occurred_at FOR UPDATE SKIP LOCKED LIMIT 25
          )
          UPDATE outbox_events e
          SET lease_until = now() + interval '30 seconds', attempts = attempts + 1
          FROM chosen WHERE e.id = chosen.id
          RETURNING e.id, e.routing_key, e.envelope
          """, (rs, index) -> new BatchItem(rs.getString(1), rs.getString(2), rs.getString(3))));
        if (batch == null) return;
        for (BatchItem item : batch) {
            try {
                CorrelationData correlation = new CorrelationData(Objects.requireNonNull(item.id(), "outbox.id không được null"));
                rabbit.convertAndSend(RabbitConfig.DOMAIN_EXCHANGE,
                        Objects.requireNonNull(item.route(), "outbox.routing_key không được null"),
                        Objects.requireNonNull(item.envelope(), "outbox.envelope không được null"), msg -> {
                    msg.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                    msg.getMessageProperties().setContentType(MessageProperties.CONTENT_TYPE_JSON);
                    return msg;
                }, correlation);
                var confirmation = correlation.getFuture().get(3, TimeUnit.SECONDS);
                if (!confirmation.isAck() || correlation.getReturned() != null) {
                    throw new IllegalStateException("Rabbit publish nack / unroutable");
                }
                jdbc.update("UPDATE outbox_events SET sent_at=now(), lease_until=NULL WHERE id=? AND sent_at IS NULL", item.id());
            } catch (Exception failure) {
                // Leave pending for retry; duplicate delivery is possible and consumers need an inbox.
                jdbc.update("UPDATE outbox_events SET lease_until=NULL WHERE id=? AND sent_at IS NULL", item.id());
            }
        }
    }
}
