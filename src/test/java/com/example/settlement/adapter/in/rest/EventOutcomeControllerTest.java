package com.example.settlement.adapter.in.rest;

import com.example.settlement.domain.port.in.ReceiveEventOutcomeUseCase;
import com.example.settlement.domain.port.out.IdempotencyStore;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EventOutcomeController.class)
class EventOutcomeControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ReceiveEventOutcomeUseCase receiveEventOutcome;
    @MockitoBean
    private IdempotencyStore idempotencyStore;

  @Test
  void postOutcomeValidRequestReturns202() throws Exception {
        when(idempotencyStore.getResponse(any())).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/v1/events/outcomes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                            new EventOutcomeRequest(1L, "Match 1", 1L))))
                .andExpect(status().isAccepted())
                .andExpect(header().exists("Idempotency-Key"))
                .andExpect(jsonPath("$.message").value("Event outcome accepted for processing"));

        verify(receiveEventOutcome).receive(any());
    }

  @Test
  void postOutcomeWithIdempotencyKeyEchoesKeyBack() throws Exception {
        when(idempotencyStore.getResponse("my-key")).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/v1/events/outcomes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", "my-key")
                        .content(objectMapper.writeValueAsString(
                            new EventOutcomeRequest(1L, "Match 1", 1L))))
                .andExpect(status().isAccepted())
                .andExpect(header().string("Idempotency-Key", "my-key"))
                .andExpect(jsonPath("$.idempotencyKey").value("my-key"));

        verify(receiveEventOutcome).receive(any());
    }

  @Test
  void postOutcomeDuplicateKeyDoesNotInvokePublisher() throws Exception {
        when(idempotencyStore.getResponse("dup-key")).thenReturn(Optional.of("Event outcome accepted for processing"));

        mockMvc.perform(post("/api/v1/events/outcomes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", "dup-key")
                        .content(objectMapper.writeValueAsString(
                            new EventOutcomeRequest(1L, "Match 1", 1L))))
                .andExpect(status().isAccepted())
                .andExpect(header().string("Idempotency-Key", "dup-key"));

        verify(receiveEventOutcome, never()).receive(any());
    }
}
