package com.ecocommute.exception;

/** Demasiados inicios de sesion fallidos seguidos. Se mapea a HTTP 429 Too Many Requests. */
public class TooManyAttemptsException extends RuntimeException {

    private final long retryAfterMinutes;

    public TooManyAttemptsException(String message, long retryAfterMinutes) {
        super(message);
        this.retryAfterMinutes = retryAfterMinutes;
    }

    public long getRetryAfterMinutes() {
        return retryAfterMinutes;
    }
}
