package com.cristian.fraudguard.domain.model;

/** Estado del ciclo de vida de un pago dentro del servicio. */
public enum PaymentStatus {
    PENDING,
    APPROVED,
    REVIEW,
    BLOCKED
}
