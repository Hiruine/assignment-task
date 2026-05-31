package com.example.settlement.adapter.out.rocketmq;

import com.example.settlement.domain.model.SettleBetCommand;
import com.example.settlement.domain.port.in.SettleBetUseCase;
import com.example.settlement.domain.port.out.IdempotencyStore;
import com.example.settlement.domain.port.out.SettlementCommandPublisher;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("mock-mq")
public class MockSettlementCommandPublisher implements SettlementCommandPublisher {

    private static final Logger log = LoggerFactory.getLogger(MockSettlementCommandPublisher.class);

    private final SettleBetUseCase settleBetUseCase;
    private final IdempotencyStore idempotencyStore;
    private final ObjectMapper objectMapper;

    public MockSettlementCommandPublisher(SettleBetUseCase settleBetUseCase,
                                          IdempotencyStore idempotencyStore,
                                          ObjectMapper objectMapper) {
        this.settleBetUseCase = settleBetUseCase;
        this.idempotencyStore = idempotencyStore;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void publish(String commandId, String payload) {
        log.info("MOCK RocketMQ publish: commandId={}, payload={}", commandId, payload);

        String idempotencyKey = "rmq:" + commandId;
        if (idempotencyStore.seen(idempotencyKey)) {
            log.info("MOCK RocketMQ: duplicate commandId={} skipped", commandId);
            return;
        }

        try {
            SettleBetCommand command = objectMapper.readValue(payload, SettleBetCommand.class);
            settleBetUseCase.settle(command);
            idempotencyStore.remember(idempotencyKey, null);
            log.info("MOCK RocketMQ: settled bet={}", command.betId());
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to deserialize SettleBetCommand", e);
        }
    }
}
