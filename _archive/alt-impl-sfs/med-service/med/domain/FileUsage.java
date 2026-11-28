package com.aresa.med.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** PrimaryCV và ApplicationCV là hai usage độc lập dù cùng byte. */
@Entity
@Table(name = "file_usages", uniqueConstraints = @UniqueConstraint(name = "uq_usage_op",
        columnNames = {"owner_service", "operation_id", "usage_purpose"}),
        indexes = @Index(name = "ix_usage_file_state", columnList = "file_id,state"))
@Getter @Setter @NoArgsConstructor
public class FileUsage {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "file_id", nullable = false)
    private UUID fileId;

    @Column(name = "file_version", nullable = false)
    private int fileVersion;

    @Column(name = "owner_service", nullable = false, length = 40)
    private String ownerService;

    @Column(name = "resource_id", nullable = false, length = 100)
    private String resourceId;

    @Column(name = "usage_purpose", nullable = false, length = 40)
    private String usagePurpose;

    @Column(name = "operation_id", nullable = false, length = 64)
    private String operationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UsageState state;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void prePersist() { createdAt = Instant.now(); updatedAt = createdAt; }

    @PreUpdate
    void preUpdate() { updatedAt = Instant.now(); }
}
