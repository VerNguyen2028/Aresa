package com.aresa.core.model;

import java.time.Instant;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Thông báo trong inbox NOT (NOT-X01).
 * Dedupe bằng unique(eventId, recipientId, channel, templateVersion). Không copy CV/ghi chú nội bộ.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Notification {
    private UUID id;

    private UUID eventId;

    private UUID recipientId;

    /** EMAIL | INAPP */
    private String channel;

    @Builder.Default
    private String templateVersion = "v1";

    private String type;

    private UUID resourceId;

    private String title;
    private String reason;

    /** QUEUED | PROVIDER_ACCEPTED | FAILED | READ */
    @Builder.Default
    private String status = "QUEUED";

    private Instant createdAt;
    private Instant readAt;
    private Instant dismissedAt;
}
