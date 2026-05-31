package com.example.settlement.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "idempotency")
public class IdempotencyEntity {

    @Id
    @Column(name = "idempotency_key")
    private String key;

    @Column(length = 4000)
    private String response;

    @Column(nullable = false)
    private Instant createdAt;

    protected IdempotencyEntity() {}

    public IdempotencyEntity(String key, String response, Instant createdAt) {
        this.key = key;
        this.response = response;
        this.createdAt = createdAt;
    }

    public String getKey() { return key; }
    public String getResponse() { return response; }
    public Instant getCreatedAt() { return createdAt; }
}
