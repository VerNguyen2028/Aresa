package com.aresa.org.domain.model;

import java.time.Instant;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

public class PageVerificationRequest {
    private UUID companyId;
    private UUID requestedByUserId;
    private String idempotencyKey;
    private JsonNode businessInfo;
    private JsonNode evidence;
    private VerificationStatus status;
    private UUID reviewedByUserId;
    private Instant reviewedAt;
    private String decisionReason;
    private Long version;
    private Instant submittedAt;

    protected PageVerificationRequest() {}

    public PageVerificationRequest(UUID companyId) {
        this.companyId = companyId;
    }

    public void submit(UUID userId, String key, JsonNode businessInfo, JsonNode evidence, Instant now) {
        requestedByUserId = userId;
        idempotencyKey = key;
        this.businessInfo = businessInfo.deepCopy();
        this.evidence = evidence.deepCopy();
        status = VerificationStatus.PENDING;
        reviewedByUserId = null;
        reviewedAt = null;
        decisionReason = null;
        submittedAt = now;
    }

    public void decide(UUID reviewer, boolean approved, String reason, Instant now) {
        status = approved ? VerificationStatus.APPROVED : VerificationStatus.REJECTED;
        reviewedByUserId = reviewer;
        reviewedAt = now;
        decisionReason = reason;
    }

    public UUID getCompanyId() { return companyId; }
    public UUID getRequestedByUserId() { return requestedByUserId; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public JsonNode getBusinessInfo() { return businessInfo; }
    public JsonNode getEvidence() { return evidence; }
    public VerificationStatus getStatus() { return status; }
    public UUID getReviewedByUserId() { return reviewedByUserId; }
    public Instant getReviewedAt() { return reviewedAt; }
    public String getDecisionReason() { return decisionReason; }
    public Long getVersion() { return version; }
    public Instant getSubmittedAt() { return submittedAt; }

    public PageVerificationRequest(State state) {
        this.companyId = state.companyId();
        this.requestedByUserId = state.requestedByUserId();
        this.idempotencyKey = state.idempotencyKey();
        this.businessInfo = state.businessInfo();
        this.evidence = state.evidence();
        this.status = state.status();
        this.reviewedByUserId = state.reviewedByUserId();
        this.reviewedAt = state.reviewedAt();
        this.decisionReason = state.decisionReason();
        this.version = state.version();
        this.submittedAt = state.submittedAt();
    }

    public State state() {
        return new State(
            companyId, requestedByUserId, idempotencyKey,
            businessInfo, evidence, status,
            reviewedByUserId, reviewedAt, decisionReason,
            version, submittedAt);
    }

    public record State(
            UUID companyId, UUID requestedByUserId, String idempotencyKey,
            JsonNode businessInfo, JsonNode evidence, VerificationStatus status,
            UUID reviewedByUserId, Instant reviewedAt, String decisionReason,
            Long version, Instant submittedAt) {}
}
