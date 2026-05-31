package com.example.settlement.domain.model;

import java.math.BigDecimal;

public record SettlementResult(String betId, String userId, BetStatus resultStatus, BigDecimal payout) {
}
