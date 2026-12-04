package com.aresa.gov.adapter.out.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.aresa.gov.application.port.out.AbuseReports;
import com.aresa.gov.domain.model.AbuseReport;
import com.aresa.gov.domain.model.ReportStatus;
import com.aresa.gov.domain.model.ReportTargetType;

/** Adapter ra: hiện thực cổng AbuseReports bằng Spring Data JPA + PostgreSQL. */
@Component
class JpaAbuseReports implements AbuseReports {

    private final AbuseReportJpa reports;
    private final ModerationCaseJpa cases;

    JpaAbuseReports(AbuseReportJpa reports, ModerationCaseJpa cases) {
        this.reports = reports;
        this.cases = cases;
    }

    @Override
    public Optional<AbuseReport> findPending(UUID reporterId, ReportTargetType targetType, UUID targetId) {
        return reports.findByReporterIdAndTargetTypeAndTargetIdAndStatus(
                reporterId, targetType, targetId, ReportStatus.PENDING).map(JpaAbuseReports::toDomain);
    }

    @Override
    public List<AbuseReport> findAll() {
        return reports.findAll().stream().map(JpaAbuseReports::toDomain).toList();
    }

    @Override
    public List<AbuseReport> findByStatus(ReportStatus status) {
        return reports.findByStatus(status).stream().map(JpaAbuseReports::toDomain).toList();
    }

    @Override
    public AbuseReport save(AbuseReport report) {
        if (report.getId() != null) {
            throw new UnsupportedOperationException("Chỉ hỗ trợ tạo báo cáo mới");
        }
        AbuseReportEntity entity = new AbuseReportEntity();
        entity.setReporterId(report.getReporterId());
        entity.setTargetType(report.getTargetType());
        entity.setTargetId(report.getTargetId());
        entity.setReasonCode(report.getReasonCode());
        entity.setDescription(report.getDescription());
        entity.setStatus(report.getStatus());
        if (report.getCaseId() != null) {
            entity.setModerationCase(cases.getReferenceById(report.getCaseId()));
        }
        AbuseReportEntity saved = reports.save(entity);
        // cột case_id chỉ đọc chưa được nạp lại sau khi lưu, nên lấy caseId từ chính đối tượng vừa ghi
        return AbuseReport.restore(saved.getId(), saved.getReporterId(), saved.getTargetType(),
                saved.getTargetId(), saved.getReasonCode(), saved.getDescription(), saved.getStatus(),
                report.getCaseId(), saved.getCreatedAt());
    }

    private static AbuseReport toDomain(AbuseReportEntity e) {
        return AbuseReport.restore(e.getId(), e.getReporterId(), e.getTargetType(), e.getTargetId(),
                e.getReasonCode(), e.getDescription(), e.getStatus(), e.getCaseId(), e.getCreatedAt());
    }
}
