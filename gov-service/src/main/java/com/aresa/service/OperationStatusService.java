package com.aresa.service;

import org.springframework.stereotype.Service;

import com.aresa.dto.OperationStatusResponse;
import com.aresa.entity.OperationLog;

import lombok.RequiredArgsConstructor;

/**
 * CT-GOV.GetOperationStatus dùng chung cho DecideModerationCase và
 * RequestAccountEnforcement. UNKNOWN là kết quả quan sát (mục 2) khi
 * không tìm thấy operationId — không phải lỗi 404 vì client cần phân
 * biệt "chưa từng tồn tại" và "không rõ kết quả sau timeout".
 */
@Service
@RequiredArgsConstructor
public class OperationStatusService {

    private final IdempotencyService idempotencyService;

    public OperationStatusResponse getStatus(String operationId) {
        return idempotencyService.findById(operationId)
                .map(this::toResponse)
                .orElseGet(() -> OperationStatusResponse.builder()
                        .operationId(operationId)
                        .state("UNKNOWN")
                        .build());
    }

    private OperationStatusResponse toResponse(OperationLog log) {
        return OperationStatusResponse.builder()
                .operationId(log.getId().toString())
                .state(log.getState().name())
                .resourceId(log.getResourceId())
                .errorCode(log.getErrorCode())
                .build();
    }
}
