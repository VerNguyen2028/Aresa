package com.aresa.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Kết quả RequestAccountEnforcement (CT-GOV mục 13). GOV lưu bản ghi này
 * TRƯỚC khi gọi CT-IAM.EnforceAccountAccess, để có thể đối soát khi mất
 * phản hồi — đúng nguyên tắc "lưu operation trước rồi mới gọi" của IAM
 * ở mục 3, áp dụng tương tự phía caller.
 */
@Entity
@Table(name = "account_enforcement")
@Getter
@Setter
@NoArgsConstructor
public class AccountEnforcement {

    @Id
    @UuidGenerator
    private UUID id; // = decisionId

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private AccountAction action;

    /** LOCK bắt buộc reason 1-500 ký tự (enforce ở service). */
    @Column(length = 500)
    private String reason;

    /** Version IAM securityVersion mà caller tin là hiện tại — GOV chỉ forward, không tự kiểm. */
    @Column(name = "expected_version", nullable = false)
    private Long expectedVersion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private EnforcementState state = EnforcementState.PENDING;

    /** = operationId gửi trong CommandContext khi gọi CT-IAM.EnforceAccountAccess. */
    @Column(name = "enforcement_operation_id", length = 64)
    private String enforcementOperationId;

    @Column(name = "decided_by", nullable = false)
    private UUID decidedBy;

    @CreationTimestamp
    @Column(name = "decided_at", nullable = false, updatable = false)
    private OffsetDateTime decidedAt;

    @Column(name = "applied_at")
    private OffsetDateTime appliedAt;
}
