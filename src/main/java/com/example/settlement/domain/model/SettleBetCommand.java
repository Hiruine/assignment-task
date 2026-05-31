package com.example.settlement.domain.model;

public record SettleBetCommand(
        String commandId,
        String betId,
        String userId,
        String eventId,
        String eventWinnerId
) {
}
