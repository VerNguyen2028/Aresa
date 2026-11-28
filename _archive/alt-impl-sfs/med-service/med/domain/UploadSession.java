package com.aresa.med.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "upload_sessions", indexes = @Index(name = "ix_upload_status_exp", columnList = "status,expires_at"))
@Getter @Setter @NoArgsConstructor
public class UploadSession {
    @Id
    private UUID id;

    @Column(name = "uploader_id", nullable = false, length = 64)
    private String uploaderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Purpose purpose;

    @Column(name = "owner_service", nullable = false, length = 40)
    private String ownerService;

    @Column(name = "resource_context", length = 100)
    private String resourceContext;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "claimed_mime", length = 100)
    private String claimedMime;

    @Column(name = "declared_size", nullable = false)
    private long declaredSize;

    @Column(name = "received_size")
    private Long receivedSize;

    @Column(length = 64)
    private String sha256;

    @Column(name = "object_key", nullable = false, length = 200)
    private String objectKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UploadStatus status;

    @Column(name = "reject_reason", length = 60)
    private String rejectReason;

    @Column(name = "file_id")
    private UUID fileId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Version
    private Long version;
}
