package com.aresa.adapter.in.web;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response envelope dùng chung toàn hệ thống: {code, message, data, correlationId}.
 * Trùng cấu trúc với FE/PRO/MSG/NOT/GOV/MED để client và service khác đọc một định dạng duy nhất.
 * code = SUCCESS khi thành công; ngược lại là mã lỗi nghiệp vụ (xem GlobalExceptionHandler).
 */
@com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T> {
    private String code;
    private String message;
    private T data;
    private String correlationId;

    public static <T> ApiResponse<T> ok(T data) {
        return ApiResponse.<T>builder().code("SUCCESS").message("OK").data(data).build();
    }

    public static <T> ApiResponse<T> created(T data) {
        return ApiResponse.<T>builder().code("SUCCESS").message("Created").data(data).build();
    }

    public static <T> ApiResponse<T> fail(String code, String message) {
        return ApiResponse.<T>builder().code(code).message(message)
                .correlationId(java.util.UUID.randomUUID().toString()).build();
    }
}