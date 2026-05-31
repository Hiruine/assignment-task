package com.example.settlement.adapter.out.persistence;

import com.example.settlement.adapter.out.persistence.entity.OutboxEntity;
import com.example.settlement.adapter.out.persistence.repository.OutboxJpaRepository;
import com.example.settlement.domain.model.OutboxEntry;
import com.example.settlement.domain.model.OutboxStatus;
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
    public void append(String commandId, Long aggregateId, SettleBetCommand command) {
        try {
            String payload = objectMapper.writeValueAsString(command);
            OutboxEntity entity = new OutboxEntity(commandId, aggregateId, payload,
                OutboxStatus.PENDING, Instant.now(), 0);
            jpa.save(entity);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize SettleBetCommand", e);
        }
    }

    @Override
    public List<OutboxEntry> findUnsent(int limit) {
        return jpa.findByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING).stream()
                .limit(limit)
            .map(e -> new OutboxEntry(e.getId(), e.getCommandId(), e.getAggregateId(),
                e.getPayload(), e.getStatus(), e.getCreatedAt()))
                .toList();
    }

    @Override
    public void markSent(String commandId) {
        jpa.findByCommandId(commandId).ifPresent(e -> {
            e.setStatus(OutboxStatus.SENT);
            jpa.save(e);
        });
    }

    @Override
    public void recordFailure(String commandId) {
        jpa.findByCommandId(commandId).ifPresent(e -> {
            e.setAttempts(e.getAttempts() + 1);
            jpa.save(e);
        });
    }
}
