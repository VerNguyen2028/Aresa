package com.aresa.core.model;

import java.time.Instant;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Lần thử gửi qua provider + callback đối soát (NOT-X02). Timeout provider không chứng minh chưa gửi. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryAttempt {
    private UUID id;

    private UUID notificationId;

    private String providerMessageId;

    /** QUEUED | PROVIDER_ACCEPTED | FAILED | UNKNOWN */
    @Builder.Default
    private String status = "QUEUED";

    @Builder.Default
    private int attemptNo = 1;

    private Instant nextAttemptAt;

    private String lastError;

    private Instant createdAt;
}
