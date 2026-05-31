package com.example.settlement.adapter.out.persistence;

import com.example.settlement.adapter.out.persistence.entity.IdempotencyEntity;
import com.example.settlement.adapter.out.persistence.repository.IdempotencyJpaRepository;
import com.example.settlement.domain.port.out.IdempotencyStore;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;

@Component
public class IdempotencyStoreAdapter implements IdempotencyStore {

    private final IdempotencyJpaRepository jpa;

    public IdempotencyStoreAdapter(IdempotencyJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public boolean seen(String key) {
        return jpa.existsById(key);
    }

    @Override
    public void remember(String key, String response) {
        if (!jpa.existsById(key)) {
            jpa.save(new IdempotencyEntity(key, response, Instant.now()));
        }
    }

    @Override
    public Optional<String> getResponse(String key) {
        return jpa.findById(key).map(IdempotencyEntity::getResponse);
    }
}
