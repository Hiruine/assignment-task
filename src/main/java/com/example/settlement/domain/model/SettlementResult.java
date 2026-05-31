package com.example.settlement.domain.model;

import java.math.BigDecimal;

public record SettlementResult(Long betId, Long userId, BetStatus resultStatus, BigDecimal payout) {
}
