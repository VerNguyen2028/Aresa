package com.aresa.exception;

/** 409, code=IDEMPOTENCY_CONFLICT — cùng idempotencyKey nhưng khác payloadHash. */
public class IdempotencyConflictException extends RuntimeException {
    public IdempotencyConflictException(String message) {
        super(message);
    }
}
