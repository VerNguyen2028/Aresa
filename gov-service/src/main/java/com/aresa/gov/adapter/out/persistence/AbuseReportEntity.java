package com.aresa.gov.adapter.out.persistence;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import com.aresa.gov.domain.model.ReportStatus;
import com.aresa.gov.domain.model.ReportTargetType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Mô hình lưu trữ (JPA) của báo cáo. Chỉ adapter này được biết tới; domain dùng {@code AbuseReport}.
 * Ràng buộc "mỗi người chỉ có 1 báo cáo đang chờ cho 1 đối tượng" được ép ở ReportService (khóa tuần tự),
 * vì Hibernate ddl-auto không tạo được partial unique index; nên bổ sung migration Flyway.
 */
@Entity
@Table(name = "abuse_report")
@Getter
@Setter
@NoArgsConstructor
public class AbuseReportEntity {

    @Id
    @UuidGenerator
    private UUID id;

    @Column(name = "reporter_id", nullable = false)
    private UUID reporterId;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false, length = 32)
    private ReportTargetType targetType;

    @Column(name = "target_id", nullable = false)
    private UUID targetId;

    @Column(name = "reason_code", nullable = false, length = 64)
    private String reasonCode;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ReportStatus status = ReportStatus.PENDING;

    /** Quan hệ dùng để ghi (tạo khóa ngoại). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id")
    private ModerationCaseEntity moderationCase;

    /** Cột case_id chỉ đọc, để đọc ra mà không phải khởi tạo proxy lazy. */
    @Column(name = "case_id", insertable = false, updatable = false)
    private UUID caseId;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}
