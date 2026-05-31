package com.example.settlement.adapter.in.rest;

import java.math.BigDecimal;

public record BetResponse(
    String id,
    String eventId,
    String userId,
    String predictedWinnerId,
    String status,
    BigDecimal stake,
    BigDecimal odds,
    BigDecimal payout) {}
