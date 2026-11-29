package com.aresa.application.exception;

/** Vượt giới hạn cấu hình (ví dụ số lời mời đang chờ); map sang HTTP 429. */
public class QuotaExceededException extends RuntimeException {
    public QuotaExceededException(String message) {
        super(message);
    }
}
