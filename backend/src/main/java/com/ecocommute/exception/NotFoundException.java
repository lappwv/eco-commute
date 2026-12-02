package com.ecocommute.exception;

/** El recurso pedido no existe. Se mapea a HTTP 404 Not Found. */
public class NotFoundException extends IllegalArgumentException {

    public NotFoundException(String message) {
        super(message);
    }
}
