package com.cristian.fraudguard.common;

/** Recurso no encontrado (HTTP 404). */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
