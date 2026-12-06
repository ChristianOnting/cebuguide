package com.cebuguide.backend.exception;

/** Too many failed logins: the account is locked for a short time (returned as HTTP 429). */
public class TooManyAttemptsException extends RuntimeException {
    public TooManyAttemptsException(long minutesLeft) {
        super("Too many failed login attempts. Try again in " + minutesLeft + (minutesLeft == 1 ? " minute." : " minutes."));
    }
}
