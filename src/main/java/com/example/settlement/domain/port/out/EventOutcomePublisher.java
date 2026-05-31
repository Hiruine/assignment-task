package com.example.settlement.domain.port.out;

import com.example.settlement.domain.model.EventOutcome;

public interface EventOutcomePublisher {
    void publish(EventOutcome outcome);
}
