package com.aresa.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.dto.CreateReportRequest;
import com.aresa.dto.ReportResponse;
import com.aresa.entity.AbuseReport;
import com.aresa.entity.ReportStatus;
import com.aresa.entity.ReportTargetType;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ConflictException;
import com.aresa.repository.AbuseReportRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final AbuseReportRepository abuseReportRepository;

    @Transactional
    public ReportResponse createReport(CreateReportRequest request) {
        ReportTargetType targetType = parseTargetType(request.getTargetType());

        // Invariant: mỗi người chỉ có 1 báo cáo đang chờ cho cùng 1 đối tượng.
        abuseReportRepository
                .findByReporterIdAndTargetTypeAndTargetIdAndStatus(
                        request.getReporterId(), targetType, request.getTargetId(), ReportStatus.PENDING)
                .ifPresent(existing -> {
                    throw new ConflictException("Đã có báo cáo đang chờ xử lý cho đối tượng này");
                });

        AbuseReport report = new AbuseReport();
        report.setReporterId(request.getReporterId());
        report.setTargetType(targetType);
        report.setTargetId(request.getTargetId());
        report.setReasonCode(request.getReasonCode());
        report.setDescription(request.getDescription());
        report.setStatus(ReportStatus.PENDING);

        AbuseReport saved = abuseReportRepository.save(report);
        return toResponse(saved);
    }

    public List<ReportResponse> listReports(String statusParam) {
        List<AbuseReport> reports;
        if (statusParam == null || statusParam.isBlank()) {
            reports = abuseReportRepository.findAll();
        } else {
            reports = abuseReportRepository.findByStatus(parseStatus(statusParam));
        }
        return reports.stream().map(this::toResponse).toList();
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
                .targetType(report.getTargetType().name())
                .targetId(report.getTargetId())
                .reasonCode(report.getReasonCode())
                .status(report.getStatus().name())
                .createdAt(report.getCreatedAt())
                .build();
    }
}
