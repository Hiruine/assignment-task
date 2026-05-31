package com.example.settlement.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.example.settlement.domain.model.*;
import com.example.settlement.domain.port.out.BetRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SettlementServiceTest {

    @Mock
    private BetRepository betRepository;

    private SettlementService service;

    @BeforeEach
    void setUp() {
        service = new SettlementService(betRepository);
    }

  @Test
  void settleWinningBetTransitionsAndPersists() {
        Bet bet = new Bet("bet-1", "event-1", "user-1", "team-a",
                new BigDecimal("100"), new BigDecimal("2.50"), BetStatus.SETTLING);
        when(betRepository.findById("bet-1")).thenReturn(Optional.of(bet));
        when(betRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        SettleBetCommand command = new SettleBetCommand("cmd-1", "bet-1", "user-1", "event-1", "team-a");
        SettlementResult result = service.settle(command);

        assertThat(result.resultStatus()).isEqualTo(BetStatus.SETTLED_WON);
        assertThat(result.payout()).isEqualByComparingTo(new BigDecimal("250.00"));
        verify(betRepository).save(bet);
    }

  @Test
  void settleLosingBetTransitionsAndPersists() {
        Bet bet = new Bet("bet-1", "event-1", "user-1", "team-a",
                new BigDecimal("100"), new BigDecimal("2.50"), BetStatus.SETTLING);
        when(betRepository.findById("bet-1")).thenReturn(Optional.of(bet));
        when(betRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        SettleBetCommand command = new SettleBetCommand("cmd-1", "bet-1", "user-1", "event-1", "team-b");
        SettlementResult result = service.settle(command);

        assertThat(result.resultStatus()).isEqualTo(BetStatus.SETTLED_LOST);
        assertThat(result.payout()).isEqualByComparingTo(BigDecimal.ZERO);
        verify(betRepository).save(bet);
    }

  @Test
  void settleBetNotFoundThrows() {
        when(betRepository.findById("bet-missing")).thenReturn(Optional.empty());

        SettleBetCommand command = new SettleBetCommand("cmd-1", "bet-missing", "user-1", "event-1", "team-a");

        assertThatThrownBy(() -> service.settle(command))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
