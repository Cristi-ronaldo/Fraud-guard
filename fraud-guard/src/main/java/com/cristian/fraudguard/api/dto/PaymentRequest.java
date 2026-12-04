package com.cristian.fraudguard.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * DTO de entrada versionado (v1) para crear un pago.
 */
public record PaymentRequest(
        @NotBlank String userId,
        @NotNull @Positive BigDecimal amount,
        @NotBlank @Size(min = 3, max = 3) String currency,
        @Size(min = 2, max = 2) String country,
        String ipAddress
) {
}
