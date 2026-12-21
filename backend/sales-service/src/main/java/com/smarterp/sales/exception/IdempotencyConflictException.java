package com.smarterp.sales.exception;

/** The same key must not be reused for a different order payload. */
public class IdempotencyConflictException extends RuntimeException {
    public IdempotencyConflictException(String message) {
        super(message);
    }
}
