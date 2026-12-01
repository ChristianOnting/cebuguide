package com.cebuguide.backend.exception;

/** The user is logged in but is not allowed to touch this data (returned as HTTP 403). */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
