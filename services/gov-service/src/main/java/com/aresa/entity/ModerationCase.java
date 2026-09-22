package com.aresa.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Gom một hoặc nhiều AbuseReport thành một case xử lý.
 * {@code version} (JPA optimistic locking) đóng vai trò expected_version
 * trong thiết kế DB — tránh 2 admin cùng ghi đè quyết định trên 1 case.
 */
@Entity
@Table(name = "moderation_case")
@Getter
@Setter
@NoArgsConstructor
public class ModerationCase {

    @Id
    @UuidGenerator
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false, length = 32)
    private ReportTargetType targetType;

    @Column(name = "target_id", nullable = false)
    private UUID targetId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private CaseStatus status = CaseStatus.OPEN;

    /** Tham chiếu FileObject tại MED — MVP chưa gắn upload bằng chứng thật. */
    @Column(name = "evidence_ref")
    private UUID evidenceRef;

    @Version
    private Long version;

    @CreationTimestamp
    @Column(name = "opened_at", nullable = false, updatable = false)
    private OffsetDateTime openedAt;

    @Column(name = "closed_at")
    private OffsetDateTime closedAt;
}
