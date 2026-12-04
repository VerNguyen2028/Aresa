package com.aresa.gov.adapter.in.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.aresa.gov.adapter.in.web.dto.CreateReportRequest;
import com.aresa.gov.adapter.in.web.dto.ReportResponse;
import com.aresa.gov.application.port.in.ReportUseCases;
import com.aresa.gov.application.port.in.SubmitReportCommand;
import com.aresa.gov.domain.model.ReportStatus;
import com.aresa.gov.domain.model.ReportTargetType;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Adapter vào (HTTP): chỉ đổi dữ liệu web <-> lệnh/view của cổng vào, không chứa nghiệp vụ. */
@RestController
@Tag(name = "Report", description = "Báo cáo vi phạm và kiểm duyệt (GOV)")
public class ReportController {

    private final ReportUseCases reports;

    public ReportController(ReportUseCases reports) {
        this.reports = reports;
    }

    @PostMapping("/api/v1/reports")
    @Operation(summary = "Gửi báo cáo vi phạm",
            description = "Mỗi người chỉ có 1 báo cáo đang chờ cho cùng 1 đối tượng")
    public ResponseEntity<ApiResponse<ReportResponse>> createReport(@Valid @RequestBody CreateReportRequest request) {
        var view = reports.submit(new SubmitReportCommand(
                request.getReporterId(),
                ReportTargetType.parse(request.getTargetType()),
                request.getTargetId(),
                request.getReasonCode().trim(),
                request.getDescription()));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(ReportResponse.from(view)));
    }

    @GetMapping("/api/v1/admin/reports")
    @Operation(summary = "Danh sách báo cáo (admin)", description = "Lọc theo status nếu có truyền query param")
    public ResponseEntity<ApiResponse<List<ReportResponse>>> listReports(
            @RequestParam(required = false) String status) {
        var views = (status == null || status.isBlank())
                ? reports.listAll()
                : reports.listByStatus(ReportStatus.parse(status));
        return ResponseEntity.ok(ApiResponse.ok(views.stream().map(ReportResponse::from).toList()));
    }
}
