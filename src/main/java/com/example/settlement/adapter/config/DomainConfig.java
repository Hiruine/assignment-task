package com.example.settlement.adapter.config;

import com.example.settlement.domain.port.in.ProcessEventOutcomeUseCase;
import com.example.settlement.domain.port.in.ReceiveEventOutcomeUseCase;
import com.example.settlement.domain.port.in.SettleBetUseCase;
import com.example.settlement.domain.port.out.BetRepository;
import com.example.settlement.domain.port.out.EventOutcomePublisher;
import com.example.settlement.domain.port.out.OutboxStore;
import com.example.settlement.domain.service.BetMatchingService;
import com.example.settlement.domain.service.EventOutcomeService;
import com.example.settlement.domain.service.SettlementService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DomainConfig {

    @Bean
    public ReceiveEventOutcomeUseCase receiveEventOutcomeUseCase(EventOutcomePublisher publisher) {
        return new EventOutcomeService(publisher);
    }

    @Bean
    public ProcessEventOutcomeUseCase processEventOutcomeUseCase(BetRepository betRepository,
                                                                  OutboxStore outboxStore) {
        return new BetMatchingService(betRepository, outboxStore);
    }

    @Bean
    public SettleBetUseCase settleBetUseCase(BetRepository betRepository) {
        return new SettlementService(betRepository);
    }
}
