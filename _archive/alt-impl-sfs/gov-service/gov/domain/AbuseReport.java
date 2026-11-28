package com.aresa.gov.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "abuse_reports", uniqueConstraints = {
        @UniqueConstraint(name = "uq_report_operation", columnNames = {"reporter_id", "operation_id"}),
        @UniqueConstraint(name = "uq_report_pending", columnNames = {"pending_key"})})
@Getter @Setter @NoArgsConstructor
public class AbuseReport {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "reporter_id", nullable = false, length = 64)
    private String reporterId;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false, length = 20)
    private TargetType targetType;

    @Column(name = "target_id", nullable = false, length = 64)
    private String targetId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReportReason reason;

    @Column(length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReportStatus status;

    /** reporter|type|target khi còn PENDING, NULL khi đã xử lý => unique chống báo cáo trùng đang chờ. */
    @Column(name = "pending_key", length = 200)
    private String pendingKey;

    @Column(name = "operation_id", nullable = false, length = 64)
    private String operationId;

    @Column(name = "case_id")
    private UUID caseId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() { if (createdAt == null) createdAt = Instant.now(); }
}
