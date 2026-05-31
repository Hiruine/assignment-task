package com.example.settlement.adapter.out.rocketmq;

import com.example.settlement.domain.port.out.SettlementCommandPublisher;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

@Component
@Profile("real-mq")
public class RealSettlementCommandPublisher implements SettlementCommandPublisher {

    private static final Logger log = LoggerFactory.getLogger(RealSettlementCommandPublisher.class);
    private static final String TOPIC = "bet-settlements";

    private final RocketMQTemplate rocketMQTemplate;

    public RealSettlementCommandPublisher(RocketMQTemplate rocketMQTemplate) {
        this.rocketMQTemplate = rocketMQTemplate;
    }

    @Override
    public void publish(String commandId, String payload) {
        rocketMQTemplate.send(TOPIC, MessageBuilder.withPayload(payload)
                .setHeader("commandId", commandId)
                .build());
        log.info("Published settlement command to RocketMQ: commandId={}", commandId);
    }
}
