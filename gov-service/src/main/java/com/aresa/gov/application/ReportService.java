package com.aresa.gov.application;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.gov.application.port.in.ReportUseCases;
import com.aresa.gov.application.port.in.ReportView;
import com.aresa.gov.application.port.in.SubmitReportCommand;
import com.aresa.gov.application.port.out.AbuseReports;
import com.aresa.gov.application.port.out.ModerationCases;
import com.aresa.gov.application.port.out.OperationLocks;
import com.aresa.gov.domain.exception.ConflictException;
import com.aresa.gov.domain.model.AbuseReport;
import com.aresa.gov.domain.model.ModerationCase;
import com.aresa.gov.domain.model.ReportStatus;

/**
 * Điều phối nghiệm vụ báo cáo. Mỗi báo cáo mới gắn vào 1 ModerationCase OPEN của cùng đối tượng
 * (tạo mới nếu chưa có) để hàng đợi kiểm duyệt có dữ liệu hiển thị.
 */
@Service
@Transactional
public class ReportService implements ReportUseCases {

    private final AbuseReports reports;
    private final ModerationCases cases;
    private final OperationLocks locks;

    public ReportService(AbuseReports reports, ModerationCases cases, OperationLocks locks) {
        this.reports = reports;
        this.cases = cases;
        this.locks = locks;
    }

    @Override
    public ReportView submit(SubmitReportCommand command) {
        locks.acquire("report:" + command.reporterId() + ":" + command.targetType() + ":" + command.targetId());

        reports.findPending(command.reporterId(), command.targetType(), command.targetId())
                .ifPresent(existing -> {
                    throw new ConflictException("Đã có báo cáo đang chờ xử lý cho đối tượng này");
                });

        locks.acquire("case:" + command.targetType() + ":" + command.targetId());

        ModerationCase moderationCase = cases.findOpen(command.targetType(), command.targetId())
                .orElseGet(() -> cases.save(ModerationCase.openFor(
                        command.targetType(), command.targetId(), command.reasonCode())));

        AbuseReport saved = reports.save(AbuseReport.submit(command.reporterId(), command.targetType(),
                command.targetId(), command.reasonCode(), command.description(), moderationCase.getId()));
        return toView(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReportView> listAll() {
        return reports.findAll().stream().map(ReportService::toView).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReportView> listByStatus(ReportStatus status) {
        return reports.findByStatus(status).stream().map(ReportService::toView).toList();
    }

    private static ReportView toView(AbuseReport report) {
        return new ReportView(report.getId(), report.getTargetType(), report.getTargetId(),
                report.getReasonCode(), report.getStatus(), report.getCreatedAt());
    }
}
