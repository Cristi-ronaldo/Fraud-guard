package com.cristian.fraudguard.messaging.producer;

import com.cristian.fraudguard.messaging.event.PaymentEvaluatedEvent;
import com.cristian.fraudguard.messaging.event.PaymentReceivedEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Productor de eventos. Serializa a JSON y publica en los topics configurados.
 */
@Component
public class PaymentEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String receivedTopic;
    private final String evaluatedTopic;

    public PaymentEventPublisher(KafkaTemplate<String, String> kafkaTemplate,
                                 ObjectMapper objectMapper,
                                 @Value("${app.kafka.topics.payment-received}") String receivedTopic,
                                 @Value("${app.kafka.topics.payment-evaluated}") String evaluatedTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.receivedTopic = receivedTopic;
        this.evaluatedTopic = evaluatedTopic;
    }

    public void publishPaymentReceived(PaymentReceivedEvent event) {
        publish(receivedTopic, event.paymentId(), event);
    }

    public void publishPaymentEvaluated(PaymentEvaluatedEvent event) {
        publish(evaluatedTopic, event.paymentId(), event);
    }

    private void publish(String topic, String key, Object event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(topic, key, payload);
            log.info("Evento publicado topic={} key={}", topic, key);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo serializar el evento para el topic " + topic, e);
        }
    }
}
