package com.aresa.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Kiểu dùng chung mục 2 của contract. operationId do CALLER cấp (không
 * phải server sinh) — server dùng chính operationId này làm khóa
 * OperationLog để hỗ trợ GetOperationStatus và replay idempotent.
 */
@Data
public class CommandContextDto {

    @NotBlank(message = "operationId không được để trống")
    private String operationId;

    @NotBlank(message = "idempotencyKey không được để trống")
    private String idempotencyKey;

    @NotBlank(message = "payloadHash không được để trống")
    private String payloadHash;

    /** V dạng chuỗi thập phân theo contract; null nếu operation không cần version guard. */
    private String expectedVersion;
}
