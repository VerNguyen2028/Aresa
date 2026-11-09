package com.aresa.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Thông báo trong inbox NOT (NOT-X01).
 * Dedupe bằng unique(eventId, recipientId, channel, templateVersion). Không copy CV/ghi chú nội bộ.
 */
@Entity
@Table(name = "notifications",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"event_id", "recipient_id", "channel", "template_version"}))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Notification {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "event_id", nullable = false)
    private UUID eventId;

    @Column(name = "recipient_id", nullable = false)
    private UUID recipientId;

    /** EMAIL | INAPP */
    @Column(length = 16, nullable = false)
    private String channel;

    @Column(name = "template_version", length = 32)
    @Builder.Default
    private String templateVersion = "v1";

    @Column(length = 64)
    private String type;

    @Column(name = "resource_id")
    private UUID resourceId;

    @Column(length = 500)
    private String title;

    /** QUEUED | PROVIDER_ACCEPTED | FAILED | READ */
    @Column(length = 24)
    @Builder.Default
    private String status = "QUEUED";

    private Instant createdAt;
    private Instant readAt;
}
