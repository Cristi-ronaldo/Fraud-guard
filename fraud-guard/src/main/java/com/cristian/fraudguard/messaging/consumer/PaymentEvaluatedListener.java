package com.cristian.fraudguard.messaging.consumer;

import com.cristian.fraudguard.domain.model.FraudDecision;
import com.cristian.fraudguard.domain.model.PaymentStatus;
import com.cristian.fraudguard.messaging.event.PaymentEvaluatedEvent;
import com.cristian.fraudguard.persistence.entity.PaymentEntity;
import com.cristian.fraudguard.persistence.entity.UserEntity;
import com.cristian.fraudguard.persistence.repository.PaymentRepository;
import com.cristian.fraudguard.persistence.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * ACTION EXECUTOR: consume PaymentEvaluated y ejecuta la accion sobre el usuario
 * y el pago: aprobar, marcar para revision o bloquear y notificar.
 */
@Component
public class PaymentEvaluatedListener {

    private static final Logger log = LoggerFactory.getLogger(PaymentEvaluatedListener.class);

    private final ObjectMapper objectMapper;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;

    public PaymentEvaluatedListener(ObjectMapper objectMapper,
                                    PaymentRepository paymentRepository,
                                    UserRepository userRepository) {
        this.objectMapper = objectMapper;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
    }

    @KafkaListener(topics = "${app.kafka.topics.payment-evaluated}",
            groupId = "${spring.kafka.consumer.group-id}")
    @Transactional
    public void onPaymentEvaluated(String payload) throws Exception {
        PaymentEvaluatedEvent event = objectMapper.readValue(payload, PaymentEvaluatedEvent.class);
        log.info("PaymentEvaluated recibido paymentId={} decision={}", event.paymentId(), event.decision());

        PaymentEntity payment = paymentRepository.findById(event.paymentId()).orElse(null);
        if (payment == null) {
            log.warn("Pago no encontrado al ejecutar accion paymentId={}", event.paymentId());
            return;
        }

        FraudDecision decision = FraudDecision.valueOf(event.decision());
        PaymentStatus newStatus = switch (decision) {
            case APPROVE -> PaymentStatus.APPROVED;
            case REVIEW -> PaymentStatus.REVIEW;
            case BLOCK -> PaymentStatus.BLOCKED;
        };
        payment.setStatus(newStatus);
        paymentRepository.save(payment);

        userRepository.findById(event.userId()).ifPresent(user -> applyUserAction(user, event, decision));

        log.info("Accion ejecutada paymentId={} status={} notificacion={}",
                event.paymentId(), newStatus, notificationFor(decision));
    }

    private void applyUserAction(UserEntity user, PaymentEvaluatedEvent event, FraudDecision decision) {
        user.setRiskScore(event.score());
        if (decision == FraudDecision.BLOCK) {
            user.setBlacklisted(true);
            log.warn("Usuario bloqueado userId={} por score={}", user.getId(), event.score());
        }
        userRepository.save(user);
    }

    private String notificationFor(FraudDecision decision) {
        return switch (decision) {
            case APPROVE -> "Pago aprobado";
            case REVIEW -> "Pago en revision manual";
            case BLOCK -> "Pago bloqueado y usuario suspendido";
        };
    }
}
