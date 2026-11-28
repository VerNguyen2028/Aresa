package com.aresa.gov.web;

import com.aresa.gov.common.Principal;
import com.aresa.gov.dto.GovDtos.ReportResponse;
import com.aresa.gov.dto.GovDtos.SubmitReportRequest;
import com.aresa.gov.service.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class ReportController {
    private final ReportService service;

    /** UC-FE-17 / UC-ORG04 / UC-PRO-13 / UC-JOB14 / UC-MSG-07. 201 nếu tạo mới, 200 nếu đã có báo cáo (idempotent). */
    @PostMapping
    public ResponseEntity<ReportResponse> submit(@RequestHeader("X-User-Id") String userId,
                                                 @RequestHeader(value = "X-Permissions", required = false) String perms,
                                                 @Valid @RequestBody SubmitReportRequest body) {
        var res = service.submit(Principal.of(userId, perms), body);
        return ResponseEntity.status(res.created() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(ReportResponse.from(res.report()));
    }
}
