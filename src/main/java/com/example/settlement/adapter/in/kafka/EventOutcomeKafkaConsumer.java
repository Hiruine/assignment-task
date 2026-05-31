package com.example.settlement.adapter.in.kafka;

import com.example.settlement.domain.model.EventOutcome;
import com.example.settlement.domain.port.in.ProcessEventOutcomeUseCase;
import com.example.settlement.domain.port.out.IdempotencyStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class EventOutcomeKafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(EventOutcomeKafkaConsumer.class);

    private final ProcessEventOutcomeUseCase processEventOutcome;
    private final IdempotencyStore idempotencyStore;

  public EventOutcomeKafkaConsumer(ProcessEventOutcomeUseCase processEventOutcome,
                                   IdempotencyStore idempotencyStore) {
        this.processEventOutcome = processEventOutcome;
        this.idempotencyStore = idempotencyStore;
  }

    @KafkaListener(topics = "event-outcomes", groupId = "settlement-group")
    @Transactional
    public void consume(EventOutcome outcome) {
      Long eventId = outcome.eventId();

      if (idempotencyStore.seen("kafka:" + eventId)) {
        log.info("Duplicate event outcome skipped: eventId={}", eventId);
        return;
      }

      log.info("Processing event outcome: eventId={}, winnerId={}", eventId, outcome.eventWinnerId());
      processEventOutcome.process(outcome);
      idempotencyStore.remember("kafka:" + eventId, null);
    }
}
