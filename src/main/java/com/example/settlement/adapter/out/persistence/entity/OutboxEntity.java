package com.example.settlement.adapter.out.persistence.entity;

import com.example.settlement.domain.model.OutboxStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "outbox")
public class OutboxEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String commandId;

    @Column(nullable = false)
    private Long aggregateId;

    @Column(nullable = false, length = 4000)
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OutboxStatus status;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private int attempts;

    protected OutboxEntity() {}

    public OutboxEntity(String commandId, Long aggregateId, String payload, OutboxStatus status,
                        Instant createdAt, int attempts) {
        this.commandId = commandId;
        this.aggregateId = aggregateId;
        this.payload = payload;
        this.status = status;
        this.createdAt = createdAt;
        this.attempts = attempts;
    }

    public Long getId() {
        return id;
    }

    public String getCommandId() {
        return commandId;
    }

    public Long getAggregateId() {
        return aggregateId;
    }
    public String getPayload() { return payload; }

    public OutboxStatus getStatus() {
        return status;
    }
    public Instant getCreatedAt() { return createdAt; }
    public int getAttempts() { return attempts; }

    public void setStatus(OutboxStatus status) {
        this.status = status;
    }
    public void setAttempts(int attempts) { this.attempts = attempts; }
}
