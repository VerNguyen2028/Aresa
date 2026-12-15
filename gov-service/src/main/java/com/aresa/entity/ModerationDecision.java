package com.aresa.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Kết quả DecideModerationCase (CT-GOV mục 13). action=REMOVE bắt buộc
 * reason 1-500 ký tự (enforce ở ModerationDecisionService, không ở entity).
 * enforcementState theo dõi việc FE thực thi gỡ bài (owner của POST/COMPANY).
 */
@Entity
@Table(name = "moderation_decision")
@Getter
@Setter
@NoArgsConstructor
public class ModerationDecision {

    @Id
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_id", nullable = false)
    private ModerationCase moderationCase;

    @Column(name = "decided_by", nullable = false)
    private UUID decidedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ModerationAction action;

    @Column(length = 500)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "enforcement_state", nullable = false, length = 16)
    private EnforcementState enforcementState = EnforcementState.PENDING;

    /** = CommandContext.operationId của lệnh gửi cho FE (nếu action=REMOVE). */
    @Column(name = "operation_id", length = 64)
    private String operationId;

    @CreationTimestamp
    @Column(name = "decided_at", nullable = false, updatable = false)
    private OffsetDateTime decidedAt;

    @Column(name = "direct_removal", nullable = false, columnDefinition = "boolean default false")
    private boolean directRemoval;

    @Column(name = "retry_at")
    private OffsetDateTime retryAt;

    public String getActionCode() {
        return directRemoval ? "REMOVE_NOW" : action.name();
    }

    @Column(name = "applied_at")
    private OffsetDateTime appliedAt;
}
