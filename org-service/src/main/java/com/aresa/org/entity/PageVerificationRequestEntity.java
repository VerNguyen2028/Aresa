package com.aresa.org.entity;

import com.aresa.org.model.VerificationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.JsonNode;

@Entity
@Table(name = "page_verification_request")
public class PageVerificationRequestEntity {
    @Id
    @Column(name = "company_id", nullable = false)
    private UUID companyId;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", referencedColumnName = "company_id", insertable = false, updatable = false)
    private CompanyPageEntity company;
    @Column(name = "requested_by_user_id", nullable = false)
    private UUID requestedByUserId;
    @Column(name = "idempotency_key", nullable = false, columnDefinition = "text")
    private String idempotencyKey;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "business_info", nullable = false, columnDefinition = "jsonb")
    private JsonNode businessInfo;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private JsonNode evidence;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "text")
    private VerificationStatus status;
    @Column(name = "reviewed_by_user_id")
    private UUID reviewedByUserId;
    @Column(name = "reviewed_at")
    private Instant reviewedAt;
    @Column(name = "decision_reason", columnDefinition = "text")
    private String decisionReason;
    @Version
    @Column(nullable = false)
    private Long version;
    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt;

    protected PageVerificationRequestEntity() {}

    public PageVerificationRequestEntity(UUID companyId) {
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
}
