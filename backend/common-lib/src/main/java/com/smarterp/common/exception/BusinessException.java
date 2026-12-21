package com.smarterp.common.exception;

/**
 * A business rule was violated (e.g. editing a validated invoice — RG-05).
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
