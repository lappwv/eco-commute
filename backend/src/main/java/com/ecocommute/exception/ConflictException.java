package com.ecocommute.exception;

/** El dato ya existe (correo o codigo repetido). Se mapea a HTTP 409 Conflict. */
public class ConflictException extends IllegalArgumentException {

    public ConflictException(String message) {
        super(message);
    }
}
