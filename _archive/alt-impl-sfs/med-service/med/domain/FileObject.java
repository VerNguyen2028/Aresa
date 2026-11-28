package com.aresa.med.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Bản ghi file đã READY. Nội dung của mỗi version bất biến (chỉ có v1 ở bản này). */
@Entity
@Table(name = "file_objects", indexes = @Index(name = "ix_file_status_created", columnList = "status,created_at"))
@Getter @Setter @NoArgsConstructor
public class FileObject {
    @Id
    private UUID id;

    @Column(name = "uploader_id", nullable = false, length = 64)
    private String uploaderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Purpose purpose;

    @Enumerated(EnumType.STRING)
    @Column(name = "file_type", nullable = false, length = 10)
    private FileType fileType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(nullable = false, length = 64)
    private String sha256;

    @Column(name = "storage_key", nullable = false, length = 200)
    private String storageKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FileStatus status;

    @Column(nullable = false)
    private int version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
