package com.example.settlement.adapter.in.rest.mapper;

import com.example.settlement.adapter.in.rest.dto.BetResponse;
import com.example.settlement.domain.model.Bet;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class BetDtoMapper {

  public BetResponse toResponse(Bet bet) {
    BigDecimal payout = switch (bet.getStatus()) {
      case SETTLED_WON -> bet.getStake().multiply(bet.getOdds());
      case SETTLED_LOST -> BigDecimal.ZERO;
      default -> null;
    };
    return new BetResponse(bet.getId(), bet.getEventId(), bet.getUserId(),
        bet.getPredictedWinnerId(), bet.getStatus().name(),
        bet.getStake(), bet.getOdds(), payout);
  }
}
