package com.example.settlement.domain.service;

import com.example.settlement.domain.model.Bet;
import com.example.settlement.domain.model.BetStatus;
import com.example.settlement.domain.model.EventOutcome;
import com.example.settlement.domain.model.SettleBetCommand;
import com.example.settlement.domain.port.out.BetRepository;
import com.example.settlement.domain.port.out.OutboxStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BetMatchingServiceTest {

    @Mock
    private BetRepository betRepository;
    @Mock
    private OutboxStore outboxStore;

    private BetMatchingService service;

    @BeforeEach
    void setUp() {
        service = new BetMatchingService(betRepository, outboxStore);
    }

    @Test
    void processMatchesPendingBetsMarksSettlingAndAppendsOutbox() {
        Bet bet1 = new Bet(1L, 100L, 10L, 1L,
                new BigDecimal("100"), new BigDecimal("2.5"), BetStatus.PENDING);
        Bet bet2 = new Bet(2L, 100L, 20L, 2L,
                new BigDecimal("50"), new BigDecimal("1.8"), BetStatus.PENDING);
        when(betRepository.findPendingByEventId(100L)).thenReturn(List.of(bet1, bet2));
        when(betRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        EventOutcome outcome = new EventOutcome(100L, "Match 1", 1L);
        service.process(outcome);

        assertThat(bet1.getStatus()).isEqualTo(BetStatus.SETTLING);
        assertThat(bet2.getStatus()).isEqualTo(BetStatus.SETTLING);
        verify(betRepository, times(2)).save(any(Bet.class));

        ArgumentCaptor<SettleBetCommand> cmdCaptor = ArgumentCaptor.forClass(SettleBetCommand.class);
        verify(outboxStore, times(2)).append(anyString(), anyLong(), cmdCaptor.capture());
        List<SettleBetCommand> commands = cmdCaptor.getAllValues();
        assertThat(commands).hasSize(2);
        assertThat(commands.get(0).eventWinnerId()).isEqualTo(1L);
        assertThat(commands.get(1).eventWinnerId()).isEqualTo(1L);
    }

    @Test
    void processNoPendingBetsDoesNothing() {
        when(betRepository.findPendingByEventId(999L)).thenReturn(List.of());

        service.process(new EventOutcome(999L, "No Match", 99L));

        verify(betRepository, never()).save(any());
        verify(outboxStore, never()).append(anyString(), anyLong(), any());
    }
}
