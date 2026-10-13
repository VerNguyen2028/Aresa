package com.aresa.common;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Phong bì phản hồi dùng chung với FE: {success, code, message, data, error, correlationId}.
 * Giữ nguyên {@code success}/{@code data}/{@code error} để FE NetworkClientService đọc được,
 * đồng thời thêm {@code code}/{@code message}/{@code correlationId} giống ApiResponse của FE
 * và "Lỗi chuẩn" của Contract §2.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success,
        String code,
        String message,
        T data,
        ErrorData error,
        String correlationId
) {
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, "SUCCESS", "OK", data, null, newCorrelationId());
    }

    public static <T> ApiResponse<T> created(T data) {
        return new ApiResponse<>(true, "SUCCESS", "Created", data, null, newCorrelationId());
    }

    public static <T> ApiResponse<T> fail(String code, String message) {
        return new ApiResponse<>(false, code, message, null,
                new ErrorData(code, message), newCorrelationId());
    }

    private static String newCorrelationId() {
        return UUID.randomUUID().toString();
    }

    public record ErrorData(
            String code,
            String message
    ) {
    }
}
