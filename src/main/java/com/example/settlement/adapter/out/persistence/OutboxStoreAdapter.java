package com.example.settlement.adapter.out.persistence;

import com.example.settlement.domain.model.OutboxEntry;
import com.example.settlement.domain.model.SettleBetCommand;
import com.example.settlement.domain.port.out.OutboxStore;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
public class OutboxStoreAdapter implements OutboxStore {

    private final OutboxJpaRepository jpa;
    private final ObjectMapper objectMapper;

    public OutboxStoreAdapter(OutboxJpaRepository jpa, ObjectMapper objectMapper) {
        this.jpa = jpa;
        this.objectMapper = objectMapper;
    }

    @Override
    public void append(String id, String aggregateId, SettleBetCommand command) {
        try {
            String payload = objectMapper.writeValueAsString(command);
            OutboxEntity entity = new OutboxEntity(id, aggregateId, payload, "PENDING", Instant.now(), 0);
            jpa.save(entity);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize SettleBetCommand", e);
        }
    }

    @Override
    public List<OutboxEntry> findUnsent(int limit) {
        return jpa.findByStatusOrderByCreatedAtAsc("PENDING").stream()
                .limit(limit)
                .map(e -> new OutboxEntry(e.getId(), e.getAggregateId(), e.getPayload(),
                        e.getStatus(), e.getCreatedAt()))
                .toList();
    }

    @Override
    public void markSent(String id) {
        jpa.findById(id).ifPresent(e -> {
            e.setStatus("SENT");
            jpa.save(e);
        });
    }

    @Override
    public void recordFailure(String id) {
        jpa.findById(id).ifPresent(e -> {
            e.setAttempts(e.getAttempts() + 1);
            jpa.save(e);
        });
    }
}
