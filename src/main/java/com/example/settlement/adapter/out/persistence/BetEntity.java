package com.example.settlement.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "bets")
public class BetEntity {

    @Id
    private String id;

    @Column(nullable = false)
    private String eventId;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private String predictedWinnerId;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal stake;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal odds;

    @Column(nullable = false)
    private String status;

    protected BetEntity() {}

    public BetEntity(String id, String eventId, String userId, String predictedWinnerId,
                     BigDecimal stake, BigDecimal odds, String status) {
        this.id = id;
        this.eventId = eventId;
        this.userId = userId;
        this.predictedWinnerId = predictedWinnerId;
        this.stake = stake;
        this.odds = odds;
        this.status = status;
    }

    public String getId() { return id; }
    public String getEventId() { return eventId; }
    public String getUserId() { return userId; }
    public String getPredictedWinnerId() { return predictedWinnerId; }
    public BigDecimal getStake() { return stake; }
    public BigDecimal getOdds() { return odds; }
    public String getStatus() { return status; }

    public void setStatus(String status) { this.status = status; }
}
