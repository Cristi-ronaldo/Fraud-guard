package com.cristian.fraudguard.persistence;

import com.cristian.fraudguard.domain.model.Payment;
import com.cristian.fraudguard.domain.model.User;
import com.cristian.fraudguard.persistence.entity.PaymentEntity;
import com.cristian.fraudguard.persistence.entity.UserEntity;

/** Mapeos entre entidades JPA y modelos de dominio. */
public final class PersistenceMapper {

    private PersistenceMapper() {
    }

    public static Payment toDomain(PaymentEntity entity) {
        return new Payment(entity.getId(), entity.getUserId(), entity.getAmount(), entity.getCurrency(),
                entity.getCountry(), entity.getIpAddress(), entity.getCreatedAt(), entity.getStatus());
    }

    public static PaymentEntity toEntity(Payment payment) {
        return new PaymentEntity(payment.getId(), payment.getUserId(), payment.getAmount(),
                payment.getCurrency(), payment.getCountry(), payment.getIpAddress(),
                payment.getCreatedAt(), payment.getStatus());
    }

    public static User toDomain(UserEntity entity) {
        return new User(entity.getId(), entity.getEmail(), entity.isBlacklisted(),
                entity.getUsualCountries(), entity.getRiskScore());
    }
}
