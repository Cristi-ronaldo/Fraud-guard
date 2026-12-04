package com.cristian.fraudguard.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Declara los topics de Kafka al arrancar la aplicacion.
 */
@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic paymentReceivedTopic(
            @Value("${app.kafka.topics.payment-received}") String name) {
        return TopicBuilder.name(name).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic paymentEvaluatedTopic(
            @Value("${app.kafka.topics.payment-evaluated}") String name) {
        return TopicBuilder.name(name).partitions(3).replicas(1).build();
    }
}
