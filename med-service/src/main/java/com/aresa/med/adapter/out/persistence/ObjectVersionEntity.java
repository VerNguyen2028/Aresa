package com.aresa.med.adapter.out.persistence;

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

@Entity
@Table(name = "object_version")
@Getter
@Setter
@NoArgsConstructor
public class ObjectVersionEntity {

    @Id
    @UuidGenerator
    private UUID id;

    /** Quan hệ dùng để ghi (tạo khóa ngoại). */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "file_id", nullable = false)
    private FileObjectEntity fileObject;

    /** Cột file_id chỉ đọc, để đọc ra mà không phải khởi tạo proxy lazy. */
    @Column(name = "file_id", insertable = false, updatable = false)
    private UUID fileId;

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
