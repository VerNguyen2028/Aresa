package com.aresa.gov.domain.model;

import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

import com.aresa.gov.domain.exception.ValidationException;

/**
 * Báo cáo vi phạm của một thành viên. Danh tính người báo cáo ({@code reporterId})
 * chỉ dùng nội bộ, không bao giờ đi ra view/response.
 */
public final class AbuseReport {
    private final UUID id;
    private final UUID reporterId;
    private final ReportTargetType targetType;
    private final UUID targetId;
    private final String reasonCode;
    private final String description;
    private final ReportStatus status;
    private final UUID caseId;
    private final OffsetDateTime createdAt;

    private AbuseReport(UUID id, UUID reporterId, ReportTargetType targetType, UUID targetId, String reasonCode,
            String description, ReportStatus status, UUID caseId, OffsetDateTime createdAt) {
        this.id = id;
        this.reporterId = Objects.requireNonNull(reporterId, "reporterId");
        this.targetType = Objects.requireNonNull(targetType, "targetType");
        this.targetId = Objects.requireNonNull(targetId, "targetId");
        this.reasonCode = Objects.requireNonNull(reasonCode, "reasonCode");
        this.description = description;
        this.status = Objects.requireNonNull(status, "status");
        this.caseId = caseId;
        this.createdAt = createdAt;
    }

    /** Tạo báo cáo mới ở trạng thái PENDING, gắn với case đang mở. */
    public static AbuseReport submit(UUID reporterId, ReportTargetType targetType, UUID targetId, String reasonCode,
            String description, UUID caseId) {
        if (reasonCode == null || reasonCode.isBlank()) {
            throw new ValidationException("reasonCode không được để trống");
        }
        return new AbuseReport(null, reporterId, targetType, targetId, reasonCode, description,
                ReportStatus.PENDING, caseId, null);
    }

    /** Dựng lại từ kho lưu trữ (không kiểm tra quy tắc tạo mới). */
    public static AbuseReport restore(UUID id, UUID reporterId, ReportTargetType targetType, UUID targetId,
            String reasonCode, String description, ReportStatus status, UUID caseId, OffsetDateTime createdAt) {
        return new AbuseReport(id, reporterId, targetType, targetId, reasonCode, description, status, caseId, createdAt);
    }

    public UUID getId() { return id; }
    public UUID getReporterId() { return reporterId; }
    public ReportTargetType getTargetType() { return targetType; }
    public UUID getTargetId() { return targetId; }
    public String getReasonCode() { return reasonCode; }
    public String getDescription() { return description; }
    public ReportStatus getStatus() { return status; }
    public UUID getCaseId() { return caseId; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
