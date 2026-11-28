package com.aresa.gov.common;

import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {
    private final HttpStatus status;
    private final String code;
    private final boolean retryable;

    public ApiException(HttpStatus status, String code, String message, boolean retryable) {
        super(message);
        this.status = status;
        this.code = code;
        this.retryable = retryable;
    }

    public HttpStatus getStatus() { return status; }
    public String getCode() { return code; }
    public boolean isRetryable() { return retryable; }

    public static ApiException badRequest(String code, String msg) { return new ApiException(HttpStatus.BAD_REQUEST, code, msg, false); }
    public static ApiException forbidden(String msg) { return new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", msg, false); }
    public static ApiException notFound(String msg) { return new ApiException(HttpStatus.NOT_FOUND, "RESOURCE_UNAVAILABLE", msg, false); }
    public static ApiException conflict(String code, String msg) { return new ApiException(HttpStatus.CONFLICT, code, msg, false); }
    public static ApiException tooMany(String msg) { return new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED", msg, true); }
    public static ApiException unavailable(String msg) { return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "DEPENDENCY_UNAVAILABLE", msg, true); }
}
