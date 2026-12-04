package com.aresa.gov.adapter.out.persistence;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import com.aresa.gov.domain.model.CaseStatus;
import com.aresa.gov.domain.model.ReportSource;
import com.aresa.gov.domain.model.ReportTargetType;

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

/** Mô hình lưu trữ của case; {@code version} là khóa lạc quan, sau này dùng làm expectedVersion khi xử lý case. */
@Entity
@Table(name = "moderation_case")
@Getter
@Setter
@NoArgsConstructor
public class ModerationCaseEntity {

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

    @Column(name = "reason_code", length = 64)
    private String reasonCode;

    /** Tham chiếu an toàn, không lộ reporterId; MVP để trống. */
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
