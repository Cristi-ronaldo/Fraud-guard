package com.cristian.fraudguard.messaging.consumer;

import com.cristian.fraudguard.domain.model.Payment;
import com.cristian.fraudguard.domain.model.User;
import com.cristian.fraudguard.domain.rules.RiskContext;
import com.cristian.fraudguard.domain.service.FraudEvaluationService;
import com.cristian.fraudguard.domain.service.FraudEvaluationService.EvaluationResult;
import com.cristian.fraudguard.messaging.event.PaymentEvaluatedEvent;
import com.cristian.fraudguard.messaging.event.PaymentReceivedEvent;
import com.cristian.fraudguard.messaging.producer.PaymentEventPublisher;
import com.cristian.fraudguard.persistence.PersistenceMapper;
import com.cristian.fraudguard.persistence.entity.PaymentEntity;
import com.cristian.fraudguard.persistence.entity.UserEntity;
import com.cristian.fraudguard.persistence.repository.PaymentRepository;
import com.cristian.fraudguard.persistence.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * FRAUD EVALUATOR: consume PaymentReceived, aplica las reglas y publica
 * PaymentEvaluated.
 */
@Component
public class PaymentReceivedListener {

    private static final Logger log = LoggerFactory.getLogger(PaymentReceivedListener.class);

    private final ObjectMapper objectMapper;
    private final FraudEvaluationService evaluationService;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final PaymentEventPublisher publisher;
    private final long velocityWindowSeconds;

    public PaymentReceivedListener(ObjectMapper objectMapper,
                                   FraudEvaluationService evaluationService,
                                   PaymentRepository paymentRepository,
                                   UserRepository userRepository,
                                   PaymentEventPublisher publisher,
                                   @Value("${app.risk.velocity-window-seconds:60}") long velocityWindowSeconds) {
        this.objectMapper = objectMapper;
        this.evaluationService = evaluationService;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.publisher = publisher;
        this.velocityWindowSeconds = velocityWindowSeconds;
    }

    @KafkaListener(topics = "${app.kafka.topics.payment-received}",
            groupId = "${spring.kafka.consumer.group-id}")
    public void onPaymentReceived(String payload) throws Exception {
        PaymentReceivedEvent event = objectMapper.readValue(payload, PaymentReceivedEvent.class);
        log.info("PaymentReceived recibido paymentId={}", event.paymentId());

        PaymentEntity paymentEntity = paymentRepository.findById(event.paymentId()).orElse(null);
        if (paymentEntity == null) {
            log.warn("Pago no encontrado, se ignora paymentId={}", event.paymentId());
            return;
        }

        Payment payment = PersistenceMapper.toDomain(paymentEntity);
        UserEntity userEntity = userRepository.findById(event.userId()).orElse(null);
        User user = userEntity == null ? null : PersistenceMapper.toDomain(userEntity);

        Instant windowStart = Instant.now().minusSeconds(velocityWindowSeconds);
        int recentPayments = (int) paymentRepository
                .countByUserIdAndCreatedAtAfter(event.userId(), windowStart);

        RiskContext context = new RiskContext(payment, user, recentPayments);
        EvaluationResult result = evaluationService.evaluateAndDecide(context);

        PaymentEvaluatedEvent evaluated = new PaymentEvaluatedEvent(
                payment.getId(),
                payment.getUserId(),
                result.riskScore().score(),
                result.riskScore().level().name(),
                result.decision().name(),
                result.riskScore().reasons(),
                Instant.now());

        publisher.publishPaymentEvaluated(evaluated);
        log.info("Pago evaluado paymentId={} score={} decision={}",
                payment.getId(), result.riskScore().score(), result.decision());
    }
}
