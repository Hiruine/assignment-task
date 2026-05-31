package com.example.settlement.domain.service;

import com.example.settlement.domain.model.Bet;
import com.example.settlement.domain.model.BetStatus;
import com.example.settlement.domain.model.SettleBetCommand;
import com.example.settlement.domain.model.SettlementResult;
import com.example.settlement.domain.port.out.BetRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
        Bet bet = new Bet(1L, 100L, 10L, 1L,
                new BigDecimal("100"), new BigDecimal("2.50"), BetStatus.SETTLING);
        when(betRepository.findById(1L)).thenReturn(Optional.of(bet));
        when(betRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        SettleBetCommand command = new SettleBetCommand("cmd-1", 1L, 10L, 100L, 1L);
        SettlementResult result = service.settle(command);

        assertThat(result.resultStatus()).isEqualTo(BetStatus.SETTLED_WON);
        assertThat(result.payout()).isEqualByComparingTo(new BigDecimal("250.00"));
        verify(betRepository).save(bet);
    }

    @Test
    void settleLosingBetTransitionsAndPersists() {
        Bet bet = new Bet(1L, 100L, 10L, 1L,
                new BigDecimal("100"), new BigDecimal("2.50"), BetStatus.SETTLING);
        when(betRepository.findById(1L)).thenReturn(Optional.of(bet));
        when(betRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        SettleBetCommand command = new SettleBetCommand("cmd-1", 1L, 10L, 100L, 2L);
        SettlementResult result = service.settle(command);

        assertThat(result.resultStatus()).isEqualTo(BetStatus.SETTLED_LOST);
        assertThat(result.payout()).isEqualByComparingTo(BigDecimal.ZERO);
        verify(betRepository).save(bet);
    }

    @Test
    void settleBetNotFoundThrows() {
        when(betRepository.findById(99L)).thenReturn(Optional.empty());

        SettleBetCommand command = new SettleBetCommand("cmd-1", 99L, 10L, 100L, 1L);

        assertThatThrownBy(() -> service.settle(command))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
