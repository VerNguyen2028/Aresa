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
 * Gom AbuseReport thành 1 case xử lý — đồng thời là item của
 * CT-GOV.ListModerationQueue. {@code version} (JPA optimistic locking)
 * = expectedVersion trong DecideModerationCase.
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

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ReportSource source = ReportSource.USER_REPORT;

    /** Reason đại diện để hiển thị trong queue — lấy từ report đầu tiên mở case. */
    @Column(name = "reason_code", length = 64)
    private String reasonCode;

    /**
     * Tham chiếu an toàn, KHÔNG lộ reporterId thật ra ngoài — MVP để trống
     * cho USER_REPORT (chỉ có ý nghĩa nếu sau này cần truy vết nội bộ).
     */
    @Column(name = "reporter_safe_ref", length = 64)
    private String reporterSafeRef;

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
