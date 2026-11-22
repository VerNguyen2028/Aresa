package com.aresa.org.dto;

import com.aresa.org.entity.PageVerificationRequestEntity;
import com.aresa.org.model.VerificationStatus;
import java.time.Instant;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

public record VerificationResponse(UUID companyId, UUID requestedByUserId, String idempotencyKey,
        JsonNode businessInfo, JsonNode evidence, VerificationStatus status,
        UUID reviewedByUserId, Instant reviewedAt, String decisionReason, Long version,
        Instant submittedAt) {
    public static VerificationResponse from(PageVerificationRequestEntity request) {
        return new VerificationResponse(request.getCompanyId(), request.getRequestedByUserId(),
                request.getIdempotencyKey(), request.getBusinessInfo(), request.getEvidence(),
                request.getStatus(), request.getReviewedByUserId(), request.getReviewedAt(),
                request.getDecisionReason(), request.getVersion(), request.getSubmittedAt());
    }
}
