package com.aresa.med.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Abort đến trước Reserve: chặn Reserve đến muộn hồi sinh reservation (ADR-23). */
@Entity
@Table(name = "usage_tombstones", uniqueConstraints = @UniqueConstraint(name = "uq_tomb_op",
        columnNames = {"owner_service", "operation_id", "usage_purpose"}))
@Getter @Setter @NoArgsConstructor
public class UsageTombstone {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "owner_service", nullable = false, length = 40)
    private String ownerService;

    @Column(name = "operation_id", nullable = false, length = 64)
    private String operationId;

    @Column(name = "usage_purpose", nullable = false, length = 40)
    private String usagePurpose;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() { createdAt = Instant.now(); }
}
