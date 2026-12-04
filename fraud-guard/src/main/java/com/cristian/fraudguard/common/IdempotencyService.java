package com.cristian.fraudguard.common;

import com.cristian.fraudguard.persistence.entity.IdempotencyKeyEntity;
import com.cristian.fraudguard.persistence.repository.IdempotencyKeyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/**
 * Implementa idempotencia sobre la tabla idempotency_keys.
 * Si el mismo Idempotency-Key vuelve a llegar, se devuelve la respuesta guardada.
 */
@Service
public class IdempotencyService {

    private final IdempotencyKeyRepository repository;

    public IdempotencyService(IdempotencyKeyRepository repository) {
        this.repository = repository;
    }

    public Optional<StoredResponse> find(String key) {
        return repository.findById(key)
                .map(e -> new StoredResponse(e.getStatusCode(), e.getResponseBody()));
    }

    @Transactional
    public void save(String key, int statusCode, String responseBody) {
        repository.save(new IdempotencyKeyEntity(key, statusCode, responseBody, Instant.now()));
    }

    /** Respuesta previamente almacenada para una clave. */
    public record StoredResponse(int statusCode, String body) {
    }
}
