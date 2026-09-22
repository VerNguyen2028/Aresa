package com.aresa.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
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
 * Aggregate root. State: UPLOADING -> QUARANTINED -> READY/REJECTED.
 * currentVersionId trỏ tới ObjectVersion mới nhất — giữ dạng UUID thô
 * (không @OneToOne) để tránh vòng tham chiếu 2 chiều với ObjectVersion.
 */
@Entity
@Table(name = "file_object")
@Getter
@Setter
@NoArgsConstructor
public class FileObject {

    @Id
    @UuidGenerator
    private UUID id;

    @Column(name = "uploader_id", nullable = false)
    private UUID uploaderId;

    @Column(nullable = false, length = 32)
    private String purpose;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private FileObjectStatus status = FileObjectStatus.UPLOADING;

    @Column(name = "current_version_id")
    private UUID currentVersionId;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
