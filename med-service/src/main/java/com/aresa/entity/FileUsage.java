package com.aresa.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * CT-MED mục 7 — ReserveFileUsage/FinalizeFileUsage/AbortFileUsage/
 * ReleaseFileUsage. Vòng đời: RESERVED -> COMMITTED -> RELEASED, hoặc
 * RESERVED -> ABORTED (tombstone, chặn Reserve trễ cho cùng
 * ownerService+operationId+purpose).
 *
 * unique(ownerService, operationId, purpose): đúng key idempotency của
 * contract cho Reserve — KHÔNG dùng resourceId vì resourceId chỉ có ở
 * bước Finalize.
 *
 * KHÔNG xóa theo TTL reservation — cleanup phải đối soát với owner
 * trước khi chuyển ABORTED (worker đối soát chưa làm trong MVP).
 */
@Entity
@Table(name = "file_usage",
        uniqueConstraints = @UniqueConstraint(columnNames = {"owner_service", "operation_id", "purpose"}))
@Getter
@Setter
@NoArgsConstructor
public class FileUsage {

    @Id
    @UuidGenerator
    private UUID id; // = reservationId / usageId dùng xuyên suốt vòng đời

    @Column(name = "owner_service", nullable = false, length = 16)
    private String ownerService; // IAM|PRO|ORG|REC|MED|NET|FE|MSG|SRCH|AI|NOT|GOV

    @Column(name = "operation_id", nullable = false, length = 128)
    private String operationId; // idempotency key phía owner

    @Column(nullable = false, length = 64)
    private String purpose;

    @Column(name = "payload_hash", nullable = false, length = 64)
    private String payloadHash;

    // nullable: AbortFileUsage co the tao tombstone khi chua tung co Reserve.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "file_id")
    private FileObject fileObject;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "file_version_id")
    private ObjectVersion fileVersion; // co dinh tai thoi diem Reserve, null neu la tombstone Abort truc tiep

    @Column(name = "proposed_resource_id", length = 128)
    private String proposedResourceId;

    @Column(name = "resource_id", length = 128)
    private String resourceId; // set khi Finalize

    @Column(name = "grant_id", length = 128)
    private String grantId;

    @Enumerated(EnumType.STRING)
    @Column(name = "usage_state", nullable = false, length = 16)
    private UsageState usageState = UsageState.RESERVED;

    @Version
    @Column(name = "usage_version")
    private Long usageVersion;

    @Column(name = "commit_proof_ref", length = 256)
    private String commitProofRef;

    @Column(name = "abort_proof_ref", length = 256)
    private String abortProofRef;

    @Column(name = "removal_proof_ref", length = 256)
    private String removalProofRef;

    @CreationTimestamp
    @Column(name = "reserved_at", nullable = false, updatable = false)
    private OffsetDateTime reservedAt;

    @Column(name = "finalized_at")
    private OffsetDateTime finalizedAt;

    @Column(name = "aborted_at")
    private OffsetDateTime abortedAt;

    @Column(name = "released_at")
    private OffsetDateTime releasedAt;
}
