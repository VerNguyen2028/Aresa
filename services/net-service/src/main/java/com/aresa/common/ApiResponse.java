package com.aresa.common;

public record ApiResponse<T>(
        boolean success,
        T data,
        ErrorData error
) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, null);
    }

    public static <T> ApiResponse<T> created(T data) {
        return new ApiResponse<>(true, data, null);
    }

    public static <T> ApiResponse<T> fail(
            String code,
            String message) {

        return new ApiResponse<>(
                false,
                null,
                new ErrorData(code, message)
        );
    }

    public record ErrorData(
            String code,
            String message
    ) {
    }
}