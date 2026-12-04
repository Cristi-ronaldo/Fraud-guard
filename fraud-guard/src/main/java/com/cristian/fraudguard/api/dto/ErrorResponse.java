package com.cristian.fraudguard.api.dto;

import java.time.Instant;

/** Cuerpo de error uniforme para toda la API. */
public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path
) {
}
