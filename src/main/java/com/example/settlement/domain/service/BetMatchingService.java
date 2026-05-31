package com.example.settlement.domain.service;

import com.example.settlement.domain.model.Bet;
import com.example.settlement.domain.model.EventOutcome;
import com.example.settlement.domain.model.SettleBetCommand;
import com.example.settlement.domain.port.in.ProcessEventOutcomeUseCase;
import com.example.settlement.domain.port.out.BetRepository;
import com.example.settlement.domain.port.out.OutboxStore;

import java.util.List;
import java.util.UUID;

public class BetMatchingService implements ProcessEventOutcomeUseCase {

    private final BetRepository betRepository;
    private final OutboxStore outboxStore;

    public BetMatchingService(BetRepository betRepository, OutboxStore outboxStore) {
        this.betRepository = betRepository;
        this.outboxStore = outboxStore;
    }

    @Override
    public void process(EventOutcome outcome) {
        List<Bet> pendingBets = betRepository.findPendingByEventId(outcome.eventId());
        for (Bet bet : pendingBets) {
            bet.markSettling();
            betRepository.save(bet);

            String commandId = UUID.randomUUID().toString();
            SettleBetCommand command = new SettleBetCommand(
                    commandId,
                    bet.getId(),
                    bet.getUserId(),
                    bet.getEventId(),
                    outcome.eventWinnerId()
            );
            outboxStore.append(commandId, bet.getId(), command);
        }
    }
}
