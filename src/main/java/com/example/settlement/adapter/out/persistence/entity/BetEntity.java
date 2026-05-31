package com.example.settlement.adapter.out.persistence.entity;

import com.example.settlement.domain.model.BetStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "bets")
public class BetEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private Long eventId;

  @Column(nullable = false)
  private Long userId;

  @Column(nullable = false)
  private Long predictedWinnerId;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal stake;

  @Column(nullable = false, precision = 8, scale = 2)
  private BigDecimal odds;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private BetStatus status;

  protected BetEntity() {
  }

  public BetEntity(Long eventId, Long userId, Long predictedWinnerId,
                   BigDecimal stake, BigDecimal odds, BetStatus status) {
    this.eventId = eventId;
    this.userId = userId;
    this.predictedWinnerId = predictedWinnerId;
    this.stake = stake;
    this.odds = odds;
    this.status = status;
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

  public BigDecimal getStake() {
    return stake;
  }

  public BigDecimal getOdds() {
    return odds;
  }

  public BetStatus getStatus() {
    return status;
  }

  public void setStatus(BetStatus status) {
    this.status = status;
  }
}
