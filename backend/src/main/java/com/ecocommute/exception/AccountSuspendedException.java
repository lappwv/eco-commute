package com.ecocommute.exception;

/** La cuenta existe pero fue suspendida por un administrador. Se mapea a HTTP 403 Forbidden. */
public class AccountSuspendedException extends IllegalStateException {

    public AccountSuspendedException(String message) {
        super(message);
    }
}
