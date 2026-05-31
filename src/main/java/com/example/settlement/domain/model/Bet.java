package com.example.settlement.domain.model;

import java.math.BigDecimal;

public class Bet {

    private final String id;
    private final String eventId;
    private final String userId;
    private final String predictedWinnerId;
    private final BigDecimal stake;
    private final BigDecimal odds;
    private BetStatus status;

    public Bet(String id, String eventId, String userId, String predictedWinnerId,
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

    public SettlementResult settle(String eventWinnerId) {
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

    public String getId() { return id; }
    public String getEventId() { return eventId; }
    public String getUserId() { return userId; }
    public String getPredictedWinnerId() { return predictedWinnerId; }
    public BigDecimal getStake() { return stake; }
    public BigDecimal getOdds() { return odds; }
    public BetStatus getStatus() { return status; }
}
