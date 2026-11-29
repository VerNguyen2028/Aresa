package com.aresa.adapter.in.messaging;

import java.time.Instant;
import java.util.Set;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.config.RabbitConfig;
import com.aresa.domain.ProcessedEvent;
import com.aresa.application.port.out.ProcessedEventStore;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Consumer event cho FE: ConnectionAccepted (E09) và PostRemoved (E10).
 * FE hydrate quyền trực tiếp từ NET/DB mỗi request nên chưa giữ projection cần cập nhật;
 * consumer chỉ dedupe qua inbox `processed_events` và ghi nhận event, sẵn chỗ cho invalidation.
 * Mặc định tắt (app.consumer.enabled=false) vì cần broker + binding đã provision.
 * Chỉ log eventId/eventType, không log payload.
 */
@Component
@ConditionalOnProperty(name = "app.consumer.enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class NetworkEventConsumer {

    private static final Set<String> SUPPORTED = Set.of("ConnectionAccepted", "PostRemoved");

    private final ProcessedEventStore processed;
    private final ObjectMapper mapper;

    @RabbitListener(queues = RabbitConfig.FE_QUEUE)
    @Transactional
    public void onEvent(String body) {
        String eventId;
        String eventType;
        try {
            JsonNode envelope = mapper.readTree(body);
            eventId = envelope.path("eventId").asText("");
            eventType = envelope.path("eventType").asText("");
        } catch (Exception ex) {
            // Schema hỏng là lỗi vĩnh viễn: vào DLQ, không requeue nóng.
            throw new AmqpRejectAndDontRequeueException("Envelope không hợp lệ", ex);
        }
        if (eventId.isBlank() || !SUPPORTED.contains(eventType)) {
            throw new AmqpRejectAndDontRequeueException("Event không được FE hỗ trợ");
        }
        if (processed.existsById(eventId)) {
            return; // trùng do at-least-once
        }
        ProcessedEvent record = new ProcessedEvent();
        record.setEventId(eventId);
        record.setEventType(eventType);
        record.setProcessedAt(Instant.now());
        processed.save(record);
        log.info("FE ingested eventId={} type={}", eventId, eventType);
    }
}
