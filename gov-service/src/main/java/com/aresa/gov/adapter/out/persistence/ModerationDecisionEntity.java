package com.aresa.gov.adapter.out.persistence;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import com.aresa.gov.domain.model.EnforcementState;
import com.aresa.gov.domain.model.ModerationAction;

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
 * Bảng lưu quyết định kiểm duyệt. Hiện CHƯA có use case nào dùng (bản gốc cũng chưa có service xử lý case),
 * giữ entity để schema không đổi; khi thêm use case "xử lý case" sẽ thêm cổng ra tương ứng.
 */
@Entity
@Table(name = "moderation_decision")
@Getter
@Setter
@NoArgsConstructor
public class ModerationDecisionEntity {

    @Id
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_id", nullable = false)
    private ModerationCaseEntity moderationCase;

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

    @Column(name = "operation_id", length = 64)
    private String operationId;

    @CreationTimestamp
    @Column(name = "decided_at", nullable = false, updatable = false)
    private OffsetDateTime decidedAt;

    @Column(name = "applied_at")
    private OffsetDateTime appliedAt;
}
