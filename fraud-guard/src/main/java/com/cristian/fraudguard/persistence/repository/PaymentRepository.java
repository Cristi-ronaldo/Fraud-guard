package com.cristian.fraudguard.persistence.repository;

import com.cristian.fraudguard.persistence.entity.PaymentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface PaymentRepository extends JpaRepository<PaymentEntity, String> {

    long countByUserIdAndCreatedAtAfter(String userId, Instant after);

    List<PaymentEntity> findTop10ByUserIdOrderByCreatedAtDesc(String userId);
}
