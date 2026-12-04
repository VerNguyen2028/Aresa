package com.aresa.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.aresa.common.ApiResponse;
import com.aresa.dto.DashboardMetricsResponse;
import com.aresa.dto.ExportStatusResponse;
import com.aresa.dto.RequestExportRequest;
import com.aresa.service.DashboardMetricsService;
import com.aresa.service.ExportService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@Tag(name = "Metrics", description = "CT-GOV.GetDashboardMetrics / RequestReportExport / GetExportStatus")
public class MetricsController {

    private final DashboardMetricsService dashboardMetricsService;
    private final ExportService exportService;

    @GetMapping("/api/v1/gov/dashboard-metrics")
    @Operation(summary = "Số liệu dashboard", description = "newUsers/jobsPublished/applicationSuccessRate là GAP, trả 0/null")
    public ResponseEntity<ApiResponse<DashboardMetricsResponse>> getMetrics() {
        return ResponseEntity.ok(ApiResponse.ok(dashboardMetricsService.get()));
    }

    @PostMapping("/api/v1/gov/exports")
    @Operation(summary = "Yêu cầu xuất báo cáo", description = "MVP: tạo job QUEUED, chưa có worker sinh file thật")
    public ResponseEntity<ApiResponse<ExportStatusResponse>> requestExport(
            @Valid @RequestBody RequestExportRequest request) {
        UUID requestedBy = UUID.fromString("00000000-0000-0000-0000-000000000000"); // TODO: principal thật
        ExportStatusResponse response = exportService.requestExport(request, requestedBy);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(response));
    }

    @GetMapping("/api/v1/gov/exports/{exportId}")
    @Operation(summary = "Trạng thái export")
    public ResponseEntity<ApiResponse<ExportStatusResponse>> getExportStatus(@PathVariable UUID exportId) {
        return ResponseEntity.ok(ApiResponse.ok(exportService.getStatus(exportId)));
    }
}
