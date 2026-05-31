package com.example.settlement.domain.model;

public enum BetStatus {
    PENDING,
    SETTLING,
    SETTLED_WON,
    SETTLED_LOST;

    public boolean isTerminal() {
        return this == SETTLED_WON || this == SETTLED_LOST;
    }
}
