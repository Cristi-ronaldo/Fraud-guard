package com.cristian.fraudguard.application;

import com.cristian.fraudguard.api.dto.PaymentRequest;
import com.cristian.fraudguard.api.dto.PaymentResponse;
import com.cristian.fraudguard.api.dto.RiskResponse;
import com.cristian.fraudguard.common.IdempotencyService;
import com.cristian.fraudguard.common.NotFoundException;
import com.cristian.fraudguard.domain.model.Payment;
import com.cristian.fraudguard.messaging.event.PaymentReceivedEvent;
import com.cristian.fraudguard.messaging.producer.PaymentEventPublisher;
import com.cristian.fraudguard.persistence.PersistenceMapper;
import com.cristian.fraudguard.persistence.entity.PaymentEntity;
import com.cristian.fraudguard.persistence.entity.UserEntity;
import com.cristian.fraudguard.persistence.repository.PaymentRepository;
import com.cristian.fraudguard.persistence.repository.UserRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * Orquesta el caso de uso "recibir pago": idempotencia, persistencia y publicacion
 * del evento PaymentReceived.
 */
@Service
public class PaymentApplicationService {

    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final IdempotencyService idempotencyService;
    private final PaymentEventPublisher publisher;
    private final ObjectMapper objectMapper;

    public PaymentApplicationService(PaymentRepository paymentRepository,
                                     UserRepository userRepository,
                                     IdempotencyService idempotencyService,
                                     PaymentEventPublisher publisher,
                                     ObjectMapper objectMapper) {
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.idempotencyService = idempotencyService;
        this.publisher = publisher;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public CreatePaymentResult create(String idempotencyKey, PaymentRequest request) {
        Optional<IdempotencyService.StoredResponse> stored = idempotencyService.find(idempotencyKey);
        if (stored.isPresent()) {
            return new CreatePaymentResult(stored.get().statusCode(), stored.get().body(), true);
        }

        Payment payment = Payment.pending(UUID.randomUUID().toString(), request.userId(),
                request.amount(), request.currency().toUpperCase(), request.country(), request.ipAddress());
        paymentRepository.save(PersistenceMapper.toEntity(payment));

        publisher.publishPaymentReceived(new PaymentReceivedEvent(
                payment.getId(), payment.getUserId(), payment.getAmount(), payment.getCurrency(),
                payment.getCountry(), payment.getIpAddress(), payment.getCreatedAt()));

        PaymentResponse response = new PaymentResponse(payment.getId(), payment.getUserId(),
                payment.getAmount(), payment.getCurrency(), payment.getCountry(),
                payment.getStatus().name(), payment.getCreatedAt(),
                "Pago recibido y en evaluacion");
        String body = serialize(response);
        idempotencyService.save(idempotencyKey, 202, body);
        return new CreatePaymentResult(202, body, false);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPayment(String id) {
        PaymentEntity entity = paymentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Pago no encontrado: " + id));
        return new PaymentResponse(entity.getId(), entity.getUserId(), entity.getAmount(),
                entity.getCurrency(), entity.getCountry(), entity.getStatus().name(),
                entity.getCreatedAt(), null);
    }

    @Transactional(readOnly = true)
    public RiskResponse getUserRisk(String userId) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Usuario no encontrado: " + userId));
        String level = user.getRiskScore() >= 70 ? "HIGH" : user.getRiskScore() >= 40 ? "MEDIUM" : "LOW";
        return new RiskResponse(user.getId(), user.getRiskScore(), level, user.isBlacklisted());
    }

    private String serialize(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo serializar la respuesta", e);
        }
    }

    /** Resultado interno con la respuesta y si fue un replay idempotente. */
    public record CreatePaymentResult(int statusCode, String body, boolean replay) {
    }
}
