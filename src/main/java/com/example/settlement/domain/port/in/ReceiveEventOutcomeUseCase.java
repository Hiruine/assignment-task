package com.example.settlement.domain.port.in;

import com.example.settlement.domain.model.EventOutcome;

public interface ReceiveEventOutcomeUseCase {
    void receive(EventOutcome outcome);
}
