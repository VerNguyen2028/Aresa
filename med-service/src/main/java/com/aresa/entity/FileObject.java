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
 * Aggregate root. State: UPLOADING -> QUARANTINED -> READY/REJECTED;
 * DELETING/DELETED dành cho vòng đời xóa (chưa có endpoint trong MVP,
 * chỉ khai enum để state machine đủ theo contract).
 * currentVersionId trỏ ObjectVersion mới nhất, giữ UUID thô để tránh
 * vòng tham chiếu 2 chiều.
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

    /** ownerService khai báo lúc CreateUpload — dùng để đối chiếu khi ReserveFileUsage. */
    @Column(name = "owner_service", length = 32)
    private String ownerService;

    /**
     * MVP placeholder: claimedSize client khai báo lúc CreateUpload.
     * Production phải đọc actualSize thật từ Azure Blob metadata ở
     * CompleteUpload, KHÔNG tin số này — xem GAP trong MediaUploadService.
     */
    @Column(name = "claimed_size_bytes")
    private Long claimedSizeBytes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private FileObjectStatus status = FileObjectStatus.UPLOADING;

    @Column(name = "current_version_id")
    private UUID currentVersionId;

    /** MIME xác minh thật qua chữ ký file (khác claimedMime lúc CreateUpload) — MVP: copy từ contentType client gửi. */
    @Column(name = "detected_mime", length = 128)
    private String detectedMime;

    @Column(name = "file_name", length = 255)
    private String fileName;

    @Column(name = "reason_code", columnDefinition = "TEXT")
    private String reasonCode;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
