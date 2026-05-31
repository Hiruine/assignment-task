package com.example.settlement.domain.model;

import java.time.Instant;

public record OutboxEntry(String id, String aggregateId, String payload, String status, Instant createdAt) {
}
