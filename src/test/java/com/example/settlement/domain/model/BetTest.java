package com.example.settlement.domain.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BetTest {

    private Bet createPendingBet(Long predictedWinnerId) {
        return new Bet(1L, 100L, 10L, predictedWinnerId,
                new BigDecimal("100.00"), new BigDecimal("2.50"), BetStatus.PENDING);
    }

    @Test
    void settleWinPathReturnsWonResultAndTransitionsToSettledWon() {
        Bet bet = createPendingBet(1L);
        bet.markSettling();

        SettlementResult result = bet.settle(1L);

        assertThat(result.resultStatus()).isEqualTo(BetStatus.SETTLED_WON);
        assertThat(result.payout()).isEqualByComparingTo(new BigDecimal("250.00"));
        assertThat(result.betId()).isEqualTo(1L);
        assertThat(result.userId()).isEqualTo(10L);
        assertThat(bet.getStatus()).isEqualTo(BetStatus.SETTLED_WON);
    }

    @Test
    void settleLossPathReturnsLostResultAndTransitionsToSettledLost() {
        Bet bet = createPendingBet(1L);
        bet.markSettling();

        SettlementResult result = bet.settle(2L);

        assertThat(result.resultStatus()).isEqualTo(BetStatus.SETTLED_LOST);
        assertThat(result.payout()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(bet.getStatus()).isEqualTo(BetStatus.SETTLED_LOST);
    }

    @Test
    void settleOnAlreadyTerminalBetIsNoOp() {
        Bet bet = createPendingBet(1L);
        bet.markSettling();
        SettlementResult first = bet.settle(1L);

        SettlementResult second = bet.settle(1L);

        assertThat(bet.getStatus()).isEqualTo(BetStatus.SETTLED_WON);
        assertThat(second.resultStatus()).isEqualTo(first.resultStatus());
        assertThat(second.payout()).isEqualByComparingTo(first.payout());
    }

    @Test
    void settleOnTerminalLostBetIsNoOp() {
        Bet bet = createPendingBet(1L);
        bet.markSettling();
        bet.settle(2L);

        SettlementResult result = bet.settle(2L);

        assertThat(bet.getStatus()).isEqualTo(BetStatus.SETTLED_LOST);
        assertThat(result.resultStatus()).isEqualTo(BetStatus.SETTLED_LOST);
        assertThat(result.payout()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void settleOnPendingBetThrowsIllegalState() {
        Bet bet = createPendingBet(1L);

        assertThatThrownBy(() -> bet.settle(1L))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void markSettlingOnPendingBetTransitions() {
        Bet bet = createPendingBet(1L);

        bet.markSettling();

        assertThat(bet.getStatus()).isEqualTo(BetStatus.SETTLING);
    }

    @Test
    void markSettlingOnNonPendingBetThrowsIllegalState() {
        Bet bet = createPendingBet(1L);
        bet.markSettling();

        assertThatThrownBy(bet::markSettling)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void markSettlingOnTerminalBetThrowsIllegalState() {
        Bet bet = createPendingBet(1L);
        bet.markSettling();
        bet.settle(1L);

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
