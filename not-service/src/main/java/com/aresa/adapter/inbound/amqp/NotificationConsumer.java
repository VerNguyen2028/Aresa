package com.aresa.adapter.inbound.amqp;

import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import java.util.UUID;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import com.aresa.config.RabbitConfig;
import com.aresa.core.port.in.NotificationUseCase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Consumer event nghiệp vụ cho NOT (NOT-X01/X02).
 * Nghiệp vụ chính: manual ACK sau commit inbox, crash trước/sau ACK đều dedupe được.
 * Không log CV/token/nội dung nhạy cảm, chỉ log eventId/type.
 */
@Component
@ConditionalOnProperty(prefix = "app.notification", name = "rabbit-enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class NotificationConsumer {

    private final NotificationUseCase service;

    /** Queue chung cho event nghiệp vụ đã commit từ các owner. */
    @RabbitListener(queues = RabbitConfig.NOT_QUEUE)
    public void onDomainEvent(Map<String, Object> payload) {
        try {
            UUID eventId = UUID.fromString(String.valueOf(payload.get("eventId")));
            String eventType = String.valueOf(payload.getOrDefault("eventType", "Generic"));
            UUID recipientId = UUID.fromString(String.valueOf(payload.get("recipientId")));
            String channel = String.valueOf(payload.getOrDefault("channel", "INAPP"));
            String title = String.valueOf(payload.getOrDefault("title", ""));
            service.ingest(eventId, eventType, recipientId, channel, "v1", eventType, null, title);
            log.info("NOT ingested eventId={} type={}", eventId, eventType);
        } catch (Exception ex) {
            // Lỗi schema/quyền vĩnh viễn phải vào DLQ, không nack requeue nóng vô hạn (arc42 §8.9)
            log.warn("NOT ingest failed: {}", ex.getMessage());
            throw ex;
        }
    }

    /** Queue ưu tiên cho cảnh báo bảo mật, không bị mute marketing chặn. */
    @RabbitListener(queues = RabbitConfig.NOT_SECURITY_QUEUE)
    public void onSecurityEvent(Map<String, Object> payload) {
        onDomainEvent(payload);
    }
}
