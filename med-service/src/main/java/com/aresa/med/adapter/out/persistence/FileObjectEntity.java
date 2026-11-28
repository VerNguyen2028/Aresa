package com.aresa.med.adapter.out.persistence;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

import com.aresa.med.domain.model.FileObjectStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Mô hình lưu trữ (JPA) của tệp; domain dùng {@code FileObject}. Tên bảng/cột giữ nguyên bản gốc. */
@Entity
@Table(name = "file_object")
@Getter
@Setter
@NoArgsConstructor
public class FileObjectEntity {

    @Id
    @UuidGenerator
    private UUID id;

    @Column(name = "uploader_id", nullable = false)
    private UUID uploaderId;

    @Column(nullable = false, length = 32)
    private String purpose;

    @Column(name = "owner_service", length = 32)
    private String ownerService;

    @Column(name = "claimed_size_bytes")
    private Long claimedSizeBytes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private FileObjectStatus status = FileObjectStatus.UPLOADING;

    @Column(name = "current_version_id")
    private UUID currentVersionId;

    @Column(name = "detected_mime", length = 128)
    private String detectedMime;

    @Column(name = "reason_code", columnDefinition = "TEXT")
    private String reasonCode;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
