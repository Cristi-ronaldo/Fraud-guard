package com.cristian.fraudguard.domain.model;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Modelo de dominio de un pago. Sin dependencias de frameworks.
 */
public class Payment {

    private final String id;
    private final String userId;
    private final BigDecimal amount;
    private final String currency;
    private final String country;
    private final String ipAddress;
    private final Instant createdAt;
    private PaymentStatus status;

    public Payment(String id, String userId, BigDecimal amount, String currency,
                   String country, String ipAddress, Instant createdAt, PaymentStatus status) {
        this.id = id;
        this.userId = userId;
        this.amount = amount;
        this.currency = currency;
        this.country = country;
        this.ipAddress = ipAddress;
        this.createdAt = createdAt;
        this.status = status;
    }

    public static Payment pending(String id, String userId, BigDecimal amount, String currency,
                                  String country, String ipAddress) {
        return new Payment(id, userId, amount, currency, country, ipAddress,
                Instant.now(), PaymentStatus.PENDING);
    }

    public String getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public String getCountry() {
        return country;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public void markAs(PaymentStatus newStatus) {
        this.status = newStatus;
    }
}
