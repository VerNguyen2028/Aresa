package com.aresa.exception;

/** 409, code=IDEMPOTENCY_CONFLICT. */
public class IdempotencyConflictException extends RuntimeException {
    public IdempotencyConflictException(String message) {
        super(message);
    }
}
