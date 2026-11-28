package com.aresa.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Sổ idempotency dùng chung cho DecideModerationCase và
 * RequestAccountEnforcement — khớp CommandContext/OperationResult
 * và CT-*.GetOperationStatus ở mục 2.
 *
 * MVP: unique riêng theo idempotencyKey. Contract yêu cầu unique theo
 * (principal/workload, action, target, key) đầy đủ hơn — cần bổ sung khi
 * có bối cảnh actor/action/target rõ ràng ở tầng gateway.
 */
@Entity
@Table(name = "operation_log", uniqueConstraints = @UniqueConstraint(columnNames = "idempotency_key"))
@Getter
@Setter
@NoArgsConstructor
public class OperationLog {

    @Id
    private UUID id; // = operationId, do caller cấp trong CommandContext

    @Column(name = "idempotency_key", nullable = false, length = 128)
    private String idempotencyKey;

    @Column(name = "payload_hash", nullable = false, length = 64)
    private String payloadHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private OperationState state = OperationState.PREPARING;

    @Column(name = "resource_id", length = 64)
    private String resourceId;

    @Column(name = "error_code", length = 64)
    private String errorCode;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
