package com.cristian.fraudguard.config;

import com.cristian.fraudguard.persistence.entity.UserEntity;
import com.cristian.fraudguard.persistence.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Set;

/**
 * Siembra usuarios de ejemplo para poder probar la API sin datos previos.
 */
@Configuration
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    CommandLineRunner seedUsers(UserRepository userRepository) {
        return args -> {
            if (userRepository.count() > 0) {
                return;
            }
            userRepository.save(new UserEntity("u-001", "ana@example.com", false, 0, Set.of("ES", "US")));
            userRepository.save(new UserEntity("u-002", "bruno@example.com", true, 100, Set.of("ES")));
            userRepository.save(new UserEntity("u-003", "carla@example.com", false, 0, Set.of("MX", "US")));
            log.info("Usuarios de ejemplo creados: u-001, u-002 (blacklist), u-003");
        };
    }
}
