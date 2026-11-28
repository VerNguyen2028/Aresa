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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Báo cáo vi phạm từ thành viên (POST /reports).
 * reporterId không được lộ cho tác giả nội dung bị báo cáo — việc ẩn danh
 * này xử lý ở tầng service/controller (không trả reporterId ra ngoài),
 * không phải constraint của entity.
 *
 * Ràng buộc "mỗi người chỉ có 1 báo cáo đang chờ cho cùng 1 đối tượng"
 * (tương đương unique index có điều kiện WHERE status='PENDING' trong
 * thiết kế SQL trước đó) được enforce ở ReportService vì Hibernate
 * ddl-auto không tạo được partial unique index — cần bổ sung Flyway
 * migration ở bước sau nếu muốn ép ở tầng DB.
 */
@Entity
@Table(name = "abuse_report")
@Getter
@Setter
@NoArgsConstructor
public class AbuseReport {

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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id")
    private ModerationCase moderationCase;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}
