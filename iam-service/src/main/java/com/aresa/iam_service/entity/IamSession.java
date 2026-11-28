package com.aresa.iam_service.entity;

import java.time.Instant;

public record IamSession(String id, String accountId, String providerSessionId, Instant createdAt,
                         Instant lastSeenAt, Instant expiresAt, Instant revokedAt,
                         long securityVersion, String ipAddress, String browser) {}

