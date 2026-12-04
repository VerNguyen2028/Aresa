package com.aresa.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.aresa.common.ApiResponse;
import com.aresa.dto.OperationStatusResponse;
import com.aresa.service.OperationStatusService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@Tag(name = "OperationStatus", description = "CT-GOV.GetOperationStatus")
public class OperationStatusController {

    private final OperationStatusService operationStatusService;

    @GetMapping("/api/v1/gov/operations/{operationId}")
    @Operation(summary = "Đối soát operation", description = "Trả UNKNOWN nếu không tìm thấy, không phải 404")
    public ResponseEntity<ApiResponse<OperationStatusResponse>> get(@PathVariable String operationId) {
        return ResponseEntity.ok(ApiResponse.ok(operationStatusService.getStatus(operationId)));
    }
}
