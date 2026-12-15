package com.aresa.adapter.inbound.amqp;

import java.util.Map;
import java.util.UUID;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.aresa.config.RabbitConfig;
import com.aresa.core.port.in.NotificationUseCase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Consumer event nghiệp vụ cho NOT (NOT-X01/X02).
 * Hỗ trợ cả envelope phẳng (chat-service, fe-service, rec-service)
 * lẫn envelope có payload lồng nhau (OutboxWriter từ net-service).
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
        if (payload == null || payload.isEmpty()) {
            return;
        }
        try {
            Map<String, Object> nested = payload.get("payload") instanceof Map<?, ?> raw
                    ? castMap(raw)
                    : Map.of();

            UUID eventId = parseUuid(firstNonBlank(payload, nested, "eventId"));
            if (eventId == null) {
                eventId = UUID.randomUUID();
            }
            String eventType = nonBlankOr(firstNonBlank(payload, nested, "eventType", "type"), "Generic");
            UUID recipientId = parseUuid(firstNonBlank(payload, nested, "recipientId"));
            if (recipientId == null) {
                log.debug("NOT skipped eventId={} type={} without valid recipientId", eventId, eventType);
                return;
            }
            UUID resourceId = firstUuid(payload, nested,
                    "resourceId", "invitationId", "connectionId", "conversationId", "postId", "applicationId");
            String channel = nonBlankOr(firstNonBlank(payload, nested, "channel"), "INAPP");
            String title = nonBlankOr(firstNonBlank(payload, nested, "title"), defaultTitle(eventType));

            service.ingest(eventId, eventType, recipientId, channel, "v1", eventType, resourceId, title);
            log.info("NOT ingested eventId={} type={} recipientId={}", eventId, eventType, recipientId);
        } catch (Exception ex) {
            log.warn("NOT ingest failed: {}", ex.getMessage());
            throw ex;
        }
    }

    /** Queue ưu tiên cho cảnh báo bảo mật, không bị mute marketing chặn. */
    @RabbitListener(queues = RabbitConfig.NOT_SECURITY_QUEUE)
    public void onSecurityEvent(Map<String, Object> payload) {
        onDomainEvent(payload);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> castMap(Map<?, ?> raw) {
        return (Map<String, Object>) raw;
    }

    private static String firstNonBlank(Map<String, Object> top, Map<String, Object> nested, String... keys) {
        for (String key : keys) {
            Object val = top.get(key);
            if (val != null) {
                String str = String.valueOf(val).trim();
                if (!str.isEmpty() && !"null".equalsIgnoreCase(str)) {
                    return str;
                }
            }
            Object nestedVal = nested.get(key);
            if (nestedVal != null) {
                String str = String.valueOf(nestedVal).trim();
                if (!str.isEmpty() && !"null".equalsIgnoreCase(str)) {
                    return str;
                }
            }
        }
        return null;
    }

    private static UUID firstUuid(Map<String, Object> top, Map<String, Object> nested, String... keys) {
        for (String key : keys) {
            UUID parsed = parseUuid(firstNonBlank(top, nested, key));
            if (parsed != null) {
                return parsed;
            }
        }
        return null;
    }

    private static UUID parseUuid(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(value.trim());
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static String nonBlankOr(String value, String fallback) {
        return (value != null && !value.isBlank()) ? value.trim() : fallback;
    }

    private static String defaultTitle(String eventType) {
        return switch (eventType) {
            case "ConnectionInvited" -> "Bạn nhận được lời mời kết nối mới trên Aresa";
            case "ConnectionAccepted" -> "Lời mời kết nối của bạn đã được chấp nhận";
            case "UserFollowed" -> "Có thành viên mới vừa theo dõi bạn";
            case "ChatMessageSent" -> "Bạn có tin nhắn mới";
            case "PostLiked" -> "Bài viết của bạn vừa nhận được lượt thích mới";
            case "PostCommented" -> "Có bình luận mới trên bài viết của bạn";
            case "ApplicationStatusChanged" -> "Trạng thái hồ sơ ứng tuyển của bạn đã được cập nhật";
            case "CandidateApprovalResponded" -> "Ứng viên đã phản hồi phê duyệt hồ sơ";
            default -> "Bạn có thông báo mới trên Aresa";
        };
    }
}
