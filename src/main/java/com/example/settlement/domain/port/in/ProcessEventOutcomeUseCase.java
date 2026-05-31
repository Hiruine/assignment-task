package com.example.settlement.domain.port.in;

import com.example.settlement.domain.model.EventOutcome;

public interface ProcessEventOutcomeUseCase {
    void process(EventOutcome outcome);
}
