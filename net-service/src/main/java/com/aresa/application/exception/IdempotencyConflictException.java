package com.aresa.application.exception;

/** Cùng idempotency key nhưng payload khác (Contract mục 2: IDEMPOTENCY_CONFLICT, HTTP 409). */
public class IdempotencyConflictException extends ConflictException {
    public IdempotencyConflictException(String message) {
        super(message);
    }
}
