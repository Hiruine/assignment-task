package com.example.settlement.domain.service;

import com.example.settlement.domain.model.*;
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
import static org.mockito.Mockito.*;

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
    void process_matchesPendingBets_marksSettlingAndAppendsOutbox() {
        Bet bet1 = new Bet("bet-1", "event-1", "user-1", "team-a",
                new BigDecimal("100"), new BigDecimal("2.5"), BetStatus.PENDING);
        Bet bet2 = new Bet("bet-2", "event-1", "user-2", "team-b",
                new BigDecimal("50"), new BigDecimal("1.8"), BetStatus.PENDING);
        when(betRepository.findPendingByEventId("event-1")).thenReturn(List.of(bet1, bet2));
        when(betRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        EventOutcome outcome = new EventOutcome("event-1", "Match 1", "team-a");
        service.process(outcome);

        assertThat(bet1.getStatus()).isEqualTo(BetStatus.SETTLING);
        assertThat(bet2.getStatus()).isEqualTo(BetStatus.SETTLING);
        verify(betRepository, times(2)).save(any(Bet.class));

        ArgumentCaptor<SettleBetCommand> cmdCaptor = ArgumentCaptor.forClass(SettleBetCommand.class);
        verify(outboxStore, times(2)).append(anyString(), anyString(), cmdCaptor.capture());
        List<SettleBetCommand> commands = cmdCaptor.getAllValues();
        assertThat(commands).hasSize(2);
        assertThat(commands.get(0).eventWinnerId()).isEqualTo("team-a");
        assertThat(commands.get(1).eventWinnerId()).isEqualTo("team-a");
    }

    @Test
    void process_noPendingBets_doesNothing() {
        when(betRepository.findPendingByEventId("event-99")).thenReturn(List.of());

        service.process(new EventOutcome("event-99", "No Match", "team-x"));

        verify(betRepository, never()).save(any());
        verify(outboxStore, never()).append(anyString(), anyString(), any());
    }
}
