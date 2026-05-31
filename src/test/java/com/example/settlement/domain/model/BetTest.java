package com.example.settlement.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class BetTest {

    private Bet createPendingBet(String predictedWinnerId) {
        return new Bet("bet-1", "event-1", "user-1", predictedWinnerId,
                new BigDecimal("100.00"), new BigDecimal("2.50"), BetStatus.PENDING);
    }

  @Test
  void settleWinPathReturnsWonResultAndTransitionsToSettledWon() {
        Bet bet = createPendingBet("team-a");
        bet.markSettling();

        SettlementResult result = bet.settle("team-a");

        assertThat(result.resultStatus()).isEqualTo(BetStatus.SETTLED_WON);
        assertThat(result.payout()).isEqualByComparingTo(new BigDecimal("250.00"));
        assertThat(result.betId()).isEqualTo("bet-1");
        assertThat(result.userId()).isEqualTo("user-1");
        assertThat(bet.getStatus()).isEqualTo(BetStatus.SETTLED_WON);
    }

  @Test
  void settleLossPathReturnsLostResultAndTransitionsToSettledLost() {
        Bet bet = createPendingBet("team-a");
        bet.markSettling();

        SettlementResult result = bet.settle("team-b");

        assertThat(result.resultStatus()).isEqualTo(BetStatus.SETTLED_LOST);
        assertThat(result.payout()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(bet.getStatus()).isEqualTo(BetStatus.SETTLED_LOST);
    }

  @Test
  void settleOnAlreadyTerminalBetIsNoOp() {
        Bet bet = createPendingBet("team-a");
        bet.markSettling();
        SettlementResult first = bet.settle("team-a");

        SettlementResult second = bet.settle("team-a");

        assertThat(bet.getStatus()).isEqualTo(BetStatus.SETTLED_WON);
        assertThat(second.resultStatus()).isEqualTo(first.resultStatus());
        assertThat(second.payout()).isEqualByComparingTo(first.payout());
    }

  @Test
  void settleOnTerminalLostBetIsNoOp() {
        Bet bet = createPendingBet("team-a");
        bet.markSettling();
        bet.settle("team-b");

        SettlementResult result = bet.settle("team-b");

        assertThat(bet.getStatus()).isEqualTo(BetStatus.SETTLED_LOST);
        assertThat(result.resultStatus()).isEqualTo(BetStatus.SETTLED_LOST);
        assertThat(result.payout()).isEqualByComparingTo(BigDecimal.ZERO);
    }

  @Test
  void settleOnPendingBetThrowsIllegalState() {
        Bet bet = createPendingBet("team-a");

        assertThatThrownBy(() -> bet.settle("team-a"))
                .isInstanceOf(IllegalStateException.class);
    }

  @Test
  void markSettlingOnPendingBetTransitions() {
        Bet bet = createPendingBet("team-a");

        bet.markSettling();

        assertThat(bet.getStatus()).isEqualTo(BetStatus.SETTLING);
    }

  @Test
  void markSettlingOnNonPendingBetThrowsIllegalState() {
        Bet bet = createPendingBet("team-a");
        bet.markSettling();

        assertThatThrownBy(bet::markSettling)
                .isInstanceOf(IllegalStateException.class);
    }

  @Test
  void markSettlingOnTerminalBetThrowsIllegalState() {
        Bet bet = createPendingBet("team-a");
        bet.markSettling();
        bet.settle("team-a");

        assertThatThrownBy(bet::markSettling)
                .isInstanceOf(IllegalStateException.class);
    }

  @Test
  void betStatusIsTerminalCorrectForAllStates() {
        assertThat(BetStatus.PENDING.isTerminal()).isFalse();
        assertThat(BetStatus.SETTLING.isTerminal()).isFalse();
        assertThat(BetStatus.SETTLED_WON.isTerminal()).isTrue();
        assertThat(BetStatus.SETTLED_LOST.isTerminal()).isTrue();
    }
}
