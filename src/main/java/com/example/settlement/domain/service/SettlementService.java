package com.example.settlement.domain.service;

import com.example.settlement.domain.model.Bet;
import com.example.settlement.domain.model.SettleBetCommand;
import com.example.settlement.domain.model.SettlementResult;
import com.example.settlement.domain.port.in.SettleBetUseCase;
import com.example.settlement.domain.port.out.BetRepository;

public class SettlementService implements SettleBetUseCase {

    private final BetRepository betRepository;

    public SettlementService(BetRepository betRepository) {
        this.betRepository = betRepository;
    }

    @Override
    public SettlementResult settle(SettleBetCommand command) {
        Bet bet = betRepository.findById(command.betId())
                .orElseThrow(() -> new IllegalArgumentException("Bet not found: " + command.betId()));

        SettlementResult result = bet.settle(command.eventWinnerId());
        betRepository.save(bet);
        return result;
    }
}
