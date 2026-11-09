package com.aresa.common;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Chuẩn response dùng chung cho MSG-service (WebFlux). */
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
}
