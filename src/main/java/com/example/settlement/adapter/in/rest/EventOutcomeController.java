package com.example.settlement.adapter.in.rest;

import com.example.settlement.adapter.in.rest.dto.EventOutcomeRequest;
import com.example.settlement.adapter.in.rest.dto.EventOutcomeResponse;
import com.example.settlement.domain.model.EventOutcome;
import com.example.settlement.domain.port.in.ReceiveEventOutcomeUseCase;
import com.example.settlement.domain.port.out.IdempotencyStore;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/events")
public class EventOutcomeController {

    private final ReceiveEventOutcomeUseCase receiveEventOutcome;
    private final IdempotencyStore idempotencyStore;

    public EventOutcomeController(ReceiveEventOutcomeUseCase receiveEventOutcome,
                                  IdempotencyStore idempotencyStore) {
        this.receiveEventOutcome = receiveEventOutcome;
        this.idempotencyStore = idempotencyStore;
    }

    @PostMapping("/outcomes")
    public ResponseEntity<EventOutcomeResponse> postOutcome(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody EventOutcomeRequest request) {

        String effectiveKey = (idempotencyKey != null && !idempotencyKey.isBlank())
                ? idempotencyKey
                : UUID.randomUUID().toString();

        Optional<String> priorResponse = idempotencyStore.getResponse(effectiveKey);
        if (priorResponse.isPresent()) {
            EventOutcomeResponse cached = new EventOutcomeResponse(priorResponse.get(), effectiveKey);
            return ResponseEntity.status(HttpStatus.ACCEPTED)
                    .header("Idempotency-Key", effectiveKey)
                    .body(cached);
        }

        EventOutcome outcome = new EventOutcome(
                request.eventId(), request.eventName(), request.eventWinnerId());
        receiveEventOutcome.receive(outcome);

        String message = "Event outcome accepted for processing";
        idempotencyStore.remember(effectiveKey, message);

        EventOutcomeResponse response = new EventOutcomeResponse(message, effectiveKey);
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .header("Idempotency-Key", effectiveKey)
                .body(response);
    }
}
