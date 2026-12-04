package com.cristian.fraudguard.messaging.event;

import java.time.Instant;
import java.util.List;

/**
 * Evento publicado cuando el Fraud Evaluator termina de puntuar un pago.
 */
public record PaymentEvaluatedEvent(
        String paymentId,
        String userId,
        int score,
        String level,
        String decision,
        List<String> reasons,
        Instant occurredAt
) {
}
