package com.cebuguide.backend.exception;

/** An outside system (such as the photo service) did not answer or refused the request (returned as HTTP 502). */
public class ExternalServiceException extends RuntimeException {
    public ExternalServiceException(String message, Throwable cause) {
        super(message, cause);
    }

    public ExternalServiceException(String message) {
        super(message);
    }
}
