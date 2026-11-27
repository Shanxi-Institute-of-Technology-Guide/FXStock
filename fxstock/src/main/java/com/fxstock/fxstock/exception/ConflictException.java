package com.fxstock.fxstock.exception;

/**
 * The request is valid but clashes with the current state, e.g. a taken username
 * or selling more shares than you own. Sent as HTTP 409.
 */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
