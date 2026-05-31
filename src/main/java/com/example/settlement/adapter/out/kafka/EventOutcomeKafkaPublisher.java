package com.example.settlement.adapter.out.kafka;

import com.example.settlement.domain.model.EventOutcome;
import com.example.settlement.domain.port.out.EventOutcomePublisher;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class EventOutcomeKafkaPublisher implements EventOutcomePublisher {

    private static final Logger log = LoggerFactory.getLogger(EventOutcomeKafkaPublisher.class);
    private static final String TOPIC = "event-outcomes";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public EventOutcomeKafkaPublisher(KafkaTemplate<String, String> kafkaTemplate,
                                      ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public void publish(EventOutcome outcome) {
        try {
            String value = objectMapper.writeValueAsString(outcome);
            kafkaTemplate.send(TOPIC, String.valueOf(outcome.eventId()), value);
            log.info("Published event outcome to Kafka: eventId={}", outcome.eventId());
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize EventOutcome", e);
        }
    }
}
