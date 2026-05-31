package com.example.settlement.domain.model;

import java.math.BigDecimal;

public class Bet {

    private final Long id;
    private final Long eventId;
    private final Long userId;
    private final Long predictedWinnerId;
    private final BigDecimal stake;
    private final BigDecimal odds;
    private BetStatus status;

    public Bet(Long id, Long eventId, Long userId, Long predictedWinnerId,
               BigDecimal stake, BigDecimal odds, BetStatus status) {
        this.id = id;
        this.eventId = eventId;
        this.userId = userId;
        this.predictedWinnerId = predictedWinnerId;
        this.stake = stake;
        this.odds = odds;
        this.status = status;
    }

    public void markSettling() {
        if (status != BetStatus.PENDING) {
            throw new IllegalStateException("Only PENDING bets can transition to SETTLING, current: " + status);
        }
        this.status = BetStatus.SETTLING;
    }

    public SettlementResult settle(Long eventWinnerId) {
        if (status.isTerminal()) {
            BigDecimal payout = status == BetStatus.SETTLED_WON
                    ? stake.multiply(odds)
                    : BigDecimal.ZERO;
            return new SettlementResult(id, userId, status, payout);
        }
        if (status != BetStatus.SETTLING) {
            throw new IllegalStateException("Only SETTLING bets can be settled, current: " + status);
        }
        boolean won = predictedWinnerId.equals(eventWinnerId);
        this.status = won ? BetStatus.SETTLED_WON : BetStatus.SETTLED_LOST;
        BigDecimal payout = won ? stake.multiply(odds) : BigDecimal.ZERO;
        return new SettlementResult(id, userId, status, payout);
    }

    public Long getId() {
        return id;
    }

    public Long getEventId() {
        return eventId;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getPredictedWinnerId() {
        return predictedWinnerId;
    }
    public BigDecimal getStake() { return stake; }
    public BigDecimal getOdds() { return odds; }
    public BetStatus getStatus() { return status; }
}
