package com.aresa.rec.adapter.in.web;

import com.aresa.rec.application.dto.*;
import com.aresa.rec.adapter.in.web.dto.ApplicationStatusRequest;
import com.aresa.rec.adapter.in.web.dto.ApplyRequest;
import com.aresa.rec.adapter.in.web.dto.CandidateDecisionRequest;
import com.aresa.rec.adapter.in.web.dto.ShortlistRequest;
import com.aresa.rec.adapter.in.web.dto.WithdrawRequest;
import com.aresa.rec.application.port.in.RecruitmentUseCases;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.json.JsonMapper;

@RestController
@RequestMapping("/api/v1")
@SecurityRequirement(name = "bearerAuth")
public class ApplicationController {
    private final RecruitmentUseCases service;
    private final JsonMapper mapper;

    public ApplicationController(RecruitmentUseCases service, JsonMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @Operation(summary = "Nộp hồ sơ ứng tuyển",
            description = "Gửi lại cùng Idempotency-Key và cùng nội dung để nhận kết quả của lần nộp trước.")
    @ApiResponse(responseCode = "200", description = "Hồ sơ đã được tiếp nhận.", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "409", description = "Tin ngừng nhận hồ sơ, đã hết hạn, đã ứng tuyển hoặc khóa nộp bị trùng.")
    @PostMapping("/jobs/{jobId}/applications")
    public ApplicationResponse apply(@PathVariable UUID jobId, @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody ApplyRequest request, @AuthenticationPrincipal Jwt jwt) {
        return service.apply(jobId, key, request.toInput(), JwtActor.from(jwt));
    }

    @GetMapping("/jobs/{jobId}/applications")
    public PageResponse<ApplicationResponse> forJob(@PathVariable UUID jobId, @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") @Min(0) @Max(100000) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size) {
        return service.jobApplications(jobId, JwtActor.from(jwt), page, size);
    }

    @Operation(summary = "Tải danh sách ứng viên của tin tuyển dụng dưới dạng CSV")
    @GetMapping("/jobs/{jobId}/applications/export")
    public ResponseEntity<byte[]> export(@PathVariable UUID jobId, @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "false") boolean hiredOnly) {
        var rows = service.exportJobApplications(jobId, JwtActor.from(jwt), hiredOnly);
        String filename = (hiredOnly ? "ung-vien-da-tuyen-" : "danh-sach-ung-vien-") + jobId + ".csv";
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(ApplicationCsv.encode(rows, mapper));
    }

    @GetMapping("/jobs/{jobId}/application-status")
    public Map<String, Boolean> applicationStatus(@PathVariable UUID jobId, @AuthenticationPrincipal Jwt jwt) {
        return Map.of("alreadyApplied", service.alreadyApplied(jobId, JwtActor.from(jwt)));
    }

    @GetMapping("/applications/mine")
    public PageResponse<ApplicationResponse> mine(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") @Min(0) @Max(100000) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size) {
        return service.myApplications(JwtActor.from(jwt), page, size);
    }

    @GetMapping("/applications/{id}")
    public ApplicationResponse detail(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return service.application(id, JwtActor.from(jwt));
    }

    @PostMapping("/applications/{id}/withdraw")
    public ApplicationResponse withdraw(@PathVariable UUID id, @Valid @RequestBody WithdrawRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.withdraw(id, request.toInput(), JwtActor.from(jwt));
    }

    @PostMapping("/applications/{id}/decision")
    public ApplicationResponse respondApproval(@PathVariable UUID id, @Valid @RequestBody CandidateDecisionRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.respondApproval(id, request.toInput(), JwtActor.from(jwt));
    }

    @PatchMapping("/applications/{id}/shortlist")
    public ApplicationResponse shortlist(@PathVariable UUID id, @Valid @RequestBody ShortlistRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.shortlist(id, request.toInput(), JwtActor.from(jwt));
    }

    @PatchMapping("/applications/{id}/status")
    public ApplicationResponse status(@PathVariable UUID id, @Valid @RequestBody ApplicationStatusRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.applicationStatus(id, request.toInput(), JwtActor.from(jwt));
    }
}
