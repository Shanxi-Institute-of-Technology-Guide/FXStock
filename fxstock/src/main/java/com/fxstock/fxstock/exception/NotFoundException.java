package com.fxstock.fxstock.exception;

/** Something the request refers to doesn't exist. Sent as HTTP 404. */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
