package com.example.settlement.domain.model;

public record SettleBetCommand(
        String commandId,
        Long betId,
        Long userId,
        Long eventId,
        Long eventWinnerId
) {
}
