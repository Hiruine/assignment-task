package com.example.settlement.domain.port.out;

public interface SettlementCommandPublisher {
    void publish(String commandId, String payload);
}
