package com.example.settlement.domain.port.out;

import com.example.settlement.domain.model.OutboxEntry;
import com.example.settlement.domain.model.SettleBetCommand;

import java.util.List;

public interface OutboxStore {
    void append(String id, String aggregateId, SettleBetCommand command);
    List<OutboxEntry> findUnsent(int limit);
    void markSent(String id);
    void recordFailure(String id);
}
