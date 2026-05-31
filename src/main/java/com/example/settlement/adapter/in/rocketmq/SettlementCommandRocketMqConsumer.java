package com.example.settlement.adapter.in.rocketmq;

import com.example.settlement.domain.model.SettleBetCommand;
import com.example.settlement.domain.port.in.SettleBetUseCase;
import com.example.settlement.domain.port.out.IdempotencyStore;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("real-mq")
@RocketMQMessageListener(topic = "bet-settlements", consumerGroup = "settlement-consumer-group")
public class SettlementCommandRocketMqConsumer implements RocketMQListener<String> {

    private static final Logger log = LoggerFactory.getLogger(SettlementCommandRocketMqConsumer.class);

    private final SettleBetUseCase settleBetUseCase;
    private final IdempotencyStore idempotencyStore;
    private final ObjectMapper objectMapper;

    public SettlementCommandRocketMqConsumer(SettleBetUseCase settleBetUseCase,
                                             IdempotencyStore idempotencyStore,
                                             ObjectMapper objectMapper) {
        this.settleBetUseCase = settleBetUseCase;
        this.idempotencyStore = idempotencyStore;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void onMessage(String message) {
        SettleBetCommand command;
        try {
            command = objectMapper.readValue(message, SettleBetCommand.class);
        } catch (JsonProcessingException e) {
            log.error("Malformed settlement command, discarding: {}", message, e);
            return;
        }

        String idempotencyKey = "rmq:" + command.commandId();
        if (idempotencyStore.seen(idempotencyKey)) {
            log.info("Duplicate settlement command skipped: commandId={}", command.commandId());
            return;
        }

        log.info("Processing settlement: commandId={}, betId={}", command.commandId(), command.betId());
        settleBetUseCase.settle(command);
        idempotencyStore.remember(idempotencyKey, null);
    }
}
