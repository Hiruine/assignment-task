package com.example.settlement.adapter.in.rest.dto;

import java.math.BigDecimal;

public record BetResponse(
    Long id,
    Long eventId,
    Long userId,
    Long predictedWinnerId,
    String status,
    BigDecimal stake,
    BigDecimal odds,
    BigDecimal payout) {}
