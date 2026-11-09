package com.aresa.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Lần thử gửi qua provider + callback đối soát (NOT-X02). Timeout provider không chứng minh chưa gửi. */
@Entity
@Table(name = "delivery_attempts")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryAttempt {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "notification_id", nullable = false)
    private UUID notificationId;

    @Column(name = "provider_message_id", length = 255)
    private String providerMessageId;

    /** QUEUED | PROVIDER_ACCEPTED | FAILED | UNKNOWN */
    @Column(length = 24)
    @Builder.Default
    private String status = "QUEUED";

    @Column(name = "attempt_no")
    @Builder.Default
    private int attemptNo = 1;

    @Column(name = "next_attempt_at")
    private Instant nextAttemptAt;

    @Column(length = 1024)
    private String lastError;

    private Instant createdAt;
}
