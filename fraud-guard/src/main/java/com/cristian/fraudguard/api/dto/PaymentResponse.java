package com.cristian.fraudguard.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * DTO de salida versionado (v1) para un pago.
 */
public record PaymentResponse(
        String id,
        String userId,
        BigDecimal amount,
        String currency,
        String country,
        String status,
        Instant createdAt,
        String message
) {
}
