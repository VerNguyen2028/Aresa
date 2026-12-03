package com.aresa.org.adapter.out.persistence.entity;

import com.aresa.org.domain.model.VerificationStatus;
import com.aresa.org.domain.model.PageVerificationRequest;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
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

    public PageVerificationRequest toDomain() {
        return new PageVerificationRequest(new PageVerificationRequest.State(
            companyId, requestedByUserId, idempotencyKey,
            businessInfo, evidence, status,
            reviewedByUserId, reviewedAt, decisionReason,
            version, submittedAt));
    }

    public static PageVerificationRequestEntity from(PageVerificationRequest value) {
        var state = value.state();
        var entity = new PageVerificationRequestEntity();
        entity.companyId = state.companyId();
        entity.requestedByUserId = state.requestedByUserId();
        entity.idempotencyKey = state.idempotencyKey();
        entity.businessInfo = state.businessInfo();
        entity.evidence = state.evidence();
        entity.status = state.status();
        entity.reviewedByUserId = state.reviewedByUserId();
        entity.reviewedAt = state.reviewedAt();
        entity.decisionReason = state.decisionReason();
        entity.version = state.version();
        entity.submittedAt = state.submittedAt();
        return entity;
    }
}
