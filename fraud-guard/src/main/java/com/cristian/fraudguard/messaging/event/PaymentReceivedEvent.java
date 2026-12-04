package com.cristian.fraudguard.messaging.event;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Evento publicado cuando la API recibe un pago.
 */
public record PaymentReceivedEvent(
        String paymentId,
        String userId,
        BigDecimal amount,
        String currency,
        String country,
        String ipAddress,
        Instant occurredAt
) {
}
