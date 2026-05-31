package com.example.settlement.domain.service;

import com.example.settlement.domain.model.EventOutcome;
import com.example.settlement.domain.port.in.ReceiveEventOutcomeUseCase;
import com.example.settlement.domain.port.out.EventOutcomePublisher;

public class EventOutcomeService implements ReceiveEventOutcomeUseCase {

    private final EventOutcomePublisher publisher;

    public EventOutcomeService(EventOutcomePublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void receive(EventOutcome outcome) {
        publisher.publish(outcome);
    }
}
