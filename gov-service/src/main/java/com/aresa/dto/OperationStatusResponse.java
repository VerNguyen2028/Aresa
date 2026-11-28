package com.aresa.dto;

import lombok.Builder;
import lombok.Data;

/** OperationResult (mục 2): state PREPARING|COMMITTED|ABORTED, UNKNOWN nếu không tìm thấy. */
@Data
@Builder
public class OperationStatusResponse {
    private String operationId;
    private String state; // PREPARING | COMMITTED | ABORTED | UNKNOWN
    private String resourceId;
    private String errorCode;
}
