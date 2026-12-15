package com.aresa.service;

import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import com.aresa.exception.ResourceNotFoundException;
import com.aresa.repository.ModerationDecisionRepository;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.dto.CreateReportRequest;
import com.aresa.dto.ReportResponse;
import com.aresa.entity.AbuseReport;
import com.aresa.entity.CaseStatus;
import com.aresa.entity.ModerationCase;
import com.aresa.entity.ReportSource;
import com.aresa.entity.ReportStatus;
import com.aresa.entity.ReportTargetType;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ConflictException;
import com.aresa.repository.AbuseReportRepository;
import com.aresa.repository.ModerationCaseRepository;

import lombok.RequiredArgsConstructor;

/**
 * Submit report (public API, KHÔNG nằm trong Cross-Service Contract —
 * contract chỉ định nghĩa phần admin/enforcement). Mỗi report mới gắn
 * vào 1 ModerationCase OPEN của cùng target (tạo mới nếu chưa có) để
 * CT-GOV.ListModerationQueue có dữ liệu hiển thị.
 */
@Service
@RequiredArgsConstructor
public class ReportService {

    private final AbuseReportRepository abuseReportRepository;
    private final ModerationCaseRepository moderationCaseRepository;
    private final ModerationDecisionRepository decisions;

    @Transactional
    public ReportResponse createReport(CreateReportRequest request) {
        ReportTargetType targetType = parseTargetType(request.getTargetType());

        abuseReportRepository.lock("report:" + request.getReporterId() + ":" + targetType + ":" + request.getTargetId());

        abuseReportRepository
                .findByReporterIdAndTargetTypeAndTargetIdAndStatus(
                        request.getReporterId(), targetType, request.getTargetId(), ReportStatus.PENDING)
                .ifPresent(existing -> {
                    throw new ConflictException("Đã có báo cáo đang chờ xử lý cho đối tượng này");
                });

        abuseReportRepository.lock("case:" + targetType + ":" + request.getTargetId());

        ModerationCase moderationCase = moderationCaseRepository
                .findByTargetTypeAndTargetIdAndStatus(targetType, request.getTargetId(), CaseStatus.OPEN)
                .orElseGet(() -> {
                    ModerationCase newCase = new ModerationCase();
                    newCase.setTargetType(targetType);
                    newCase.setTargetId(request.getTargetId());
                    newCase.setStatus(CaseStatus.OPEN);
                    newCase.setSource(ReportSource.USER_REPORT);
                    newCase.setReasonCode(request.getReasonCode());
                    return moderationCaseRepository.save(newCase);
                });

        AbuseReport report = new AbuseReport();
        report.setReporterId(request.getReporterId());
        report.setTargetType(targetType);
        report.setTargetId(request.getTargetId());
        report.setReasonCode(request.getReasonCode());
        report.setDescription(request.getDescription());
        report.setStatus(ReportStatus.PENDING);
        report.setModerationCase(moderationCase);

        AbuseReport saved = abuseReportRepository.save(report);
        return ReportResponse.builder().id(saved.getId()).targetType(saved.getTargetType().name())
                .targetId(saved.getTargetId()).reasonCode(saved.getReasonCode()).status(saved.getStatus().name())
                .createdAt(saved.getCreatedAt()).build();
    }

    @Transactional(readOnly = true)
    public List<ReportResponse> listReports(String statusParam) {
        List<AbuseReport> reports;
        if (statusParam == null || statusParam.isBlank()) {
            reports = abuseReportRepository.findAll();
        } else {
            reports = abuseReportRepository.findByStatus(parseStatus(statusParam));
        }
        return reports.stream().map(this::toResponse).toList();
    }

    public record ReportPage(List<ReportResponse> items, int totalPages) {}

    @Transactional(readOnly = true)
    public ReportPage page(String status, int page) {
        if (page < 0 || page > 100_000) throw new BadRequestException("Trang không hợp lệ");
        var request = PageRequest.of(page, 20, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        var result = status == null || status.isBlank() ? abuseReportRepository.findAll(request)
                : abuseReportRepository.findByStatus(parseStatus(status), request);
        return new ReportPage(result.stream().map(this::toResponse).toList(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public ReportResponse detail(UUID id) {
        var report = abuseReportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy báo cáo"));
        var result = toResponse(report);
        if (result.getCaseId() != null) {
            decisions.findFirstByModerationCase_IdOrderByDecidedAtDesc(result.getCaseId())
                    .ifPresent(decision -> {
                        result.setEnforcementState(decision.getEnforcementState().name());
                        result.setDecisionAction(decision.getActionCode());
                    });
        }
        return result;
    }

    @Transactional(readOnly = true)
    public Map<ReportStatus, Long> summary() {
        return java.util.Arrays.stream(ReportStatus.values())
                .collect(java.util.stream.Collectors.toMap(status -> status, abuseReportRepository::countByStatus));
    }

    private ReportTargetType parseTargetType(String raw) {
        try {
            return ReportTargetType.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("targetType không hợp lệ, chỉ nhận POST hoặc COMPANY");
        }
    }

    private ReportStatus parseStatus(String raw) {
        try {
            return ReportStatus.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("status không hợp lệ");
        }
    }

    private ReportResponse toResponse(AbuseReport report) {
        return ReportResponse.builder()
                .id(report.getId())
                .caseId(report.getModerationCase() == null ? null : report.getModerationCase().getId())
                .caseVersion(report.getModerationCase() == null ? null : report.getModerationCase().getVersion())
                .description(report.getDescription())
                .targetType(report.getTargetType().name())
                .targetId(report.getTargetId())
                .reasonCode(report.getReasonCode())
                .status(report.getStatus().name())
                .createdAt(report.getCreatedAt())
                .build();
    }
}
