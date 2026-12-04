package com.aresa.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.aresa.common.ApiResponse;
import com.aresa.dto.AbortFileUsageRequest;
import com.aresa.dto.FinalizeFileUsageRequest;
import com.aresa.dto.ReleaseFileUsageRequest;
import com.aresa.dto.ReserveFileUsageRequest;
import com.aresa.dto.UsageOperationResponse;
import com.aresa.dto.UsageOperationStatusResponse;
import com.aresa.service.FileUsageService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@Tag(name = "FileUsage", description = "CT-MED mục 7 — Reserve/Finalize/Abort/Release/GetOperationStatus")
public class FileUsageController {

    private final FileUsageService fileUsageService;

    @PostMapping("/api/v1/med/file-usages:reserve")
    @Operation(summary = "ReserveFileUsage", description = "unique(ownerService,operationId,purpose)")
    public ResponseEntity<ApiResponse<UsageOperationResponse>> reserve(
            @Valid @RequestBody ReserveFileUsageRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(fileUsageService.reserve(request)));
    }

    @PostMapping("/api/v1/med/file-usages:finalize")
    @Operation(summary = "FinalizeFileUsage", description = "Retry no-op nếu đã COMMITTED")
    public ResponseEntity<ApiResponse<UsageOperationResponse>> finalizeUsage(
            @Valid @RequestBody FinalizeFileUsageRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(fileUsageService.finalizeUsage(request)));
    }

    @PostMapping("/api/v1/med/file-usages:abort")
    @Operation(summary = "AbortFileUsage", description = "Tạo tombstone kể cả khi chưa từng Reserve")
    public ResponseEntity<ApiResponse<UsageOperationResponse>> abort(
            @Valid @RequestBody AbortFileUsageRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(fileUsageService.abort(request)));
    }

    @PostMapping("/api/v1/med/file-usages/{usageId}:release")
    @Operation(summary = "ReleaseFileUsage", description = "Chỉ Release được usage đang COMMITTED")
    public ResponseEntity<ApiResponse<UsageOperationResponse>> release(
            @PathVariable UUID usageId, @Valid @RequestBody ReleaseFileUsageRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(fileUsageService.release(usageId, request)));
    }

    @GetMapping("/api/v1/med/file-usages/operation-status")
    @Operation(summary = "GetOperationStatus (usage)", description = "Trả NOT_FOUND thay vì 404 nếu chưa từng Reserve/Abort")
    public ResponseEntity<ApiResponse<UsageOperationStatusResponse>> getOperationStatus(
            @RequestParam String ownerService, @RequestParam String operationId, @RequestParam String purpose) {
        return ResponseEntity.ok(ApiResponse.ok(
                fileUsageService.getOperationStatus(ownerService, operationId, purpose)));
    }
}
