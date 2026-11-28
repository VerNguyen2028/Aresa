package com.aresa.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Mỗi lần upload thành công tạo 1 version mới. FileUsageReference (thêm
 * ở bước sau) sẽ pin vào version_id cụ thể — đổi CV chính không đổi
 * file đã nộp trong đơn ứng tuyển cũ (AS-02).
 */
@Entity
@Table(name = "object_version")
@Getter
@Setter
@NoArgsConstructor
public class ObjectVersion {

    @Id
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "file_id", nullable = false)
    private FileObject fileObject;

    @Column(name = "version_no", nullable = false)
    private Integer versionNo;

    @Column(name = "blob_key", nullable = false, unique = true, length = 512)
    private String blobKey;

    @Column(name = "checksum_sha256", nullable = false, length = 64)
    private String checksumSha256;

    @Column(name = "size_bytes", nullable = false)
    private Long sizeBytes;

    @Column(name = "content_type", nullable = false, length = 128)
    private String contentType;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}
