package com.smarterp.sales.exception;

/** Explicit failure when a remote dependency is required to validate a business write. */
public class ExternalServiceUnavailableException extends RuntimeException {
    public ExternalServiceUnavailableException(String message) {
        super(message);
    }
}
