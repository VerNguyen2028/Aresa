package com.aresa.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.aresa.common.ApiResponse;
import com.aresa.dto.CreateReportRequest;
import com.aresa.dto.ReportResponse;
import com.aresa.service.ReportService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@Tag(name = "Report", description = "Báo cáo vi phạm và kiểm duyệt (GOV)")
public class ReportController {

    private final ReportService reportService;

    @PostMapping("/api/v1/reports")
    @Operation(summary = "Gửi báo cáo vi phạm", description = "Mỗi người chỉ có 1 báo cáo đang chờ cho cùng 1 đối tượng")
    public ResponseEntity<ApiResponse<ReportResponse>> createReport(
            @Valid @RequestBody CreateReportRequest request) {
        ReportResponse response = reportService.createReport(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(response));
    }

    @GetMapping("/api/v1/admin/reports")
    @Operation(summary = "Danh sách báo cáo (admin)", description = "Lọc theo status nếu có truyền query param")
    public ResponseEntity<ApiResponse<List<ReportResponse>>> listReports(
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.listReports(status)));
    }
}
