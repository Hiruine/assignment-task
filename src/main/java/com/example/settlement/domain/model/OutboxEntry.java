package com.example.settlement.domain.model;

import java.time.Instant;

public record OutboxEntry(Long id, String commandId, Long aggregateId, String payload,
                          OutboxStatus status, Instant createdAt) {
}
