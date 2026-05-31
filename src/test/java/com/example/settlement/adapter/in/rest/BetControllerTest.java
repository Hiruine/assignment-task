package com.example.settlement.adapter.in.rest;

import com.example.settlement.adapter.in.rest.mapper.BetDtoMapper;
import com.example.settlement.domain.model.Bet;
import com.example.settlement.domain.model.BetStatus;
import com.example.settlement.domain.port.out.BetRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BetController.class)
@Import(BetDtoMapper.class)
class BetControllerTest {

  @Autowired
  private MockMvc mockMvc;

  @MockitoBean
  private BetRepository betRepository;

  @Test
  void getBetsByEventReturnsMappedList() throws Exception {
    Bet won = new Bet(1L, 100L, 10L, 1L,
        new BigDecimal("100"), new BigDecimal("2.50"), BetStatus.SETTLED_WON);
    Bet lost = new Bet(2L, 100L, 20L, 2L,
        new BigDecimal("50"), new BigDecimal("1.80"), BetStatus.SETTLED_LOST);
    when(betRepository.findByEventId(100L)).thenReturn(List.of(won, lost));

    mockMvc.perform(get("/api/v1/bets").param("eventId", "100"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(2)))
        .andExpect(jsonPath("$[0].id").value(1))
        .andExpect(jsonPath("$[0].status").value("SETTLED_WON"))
        .andExpect(jsonPath("$[0].payout").value(250.0))
        .andExpect(jsonPath("$[1].id").value(2))
        .andExpect(jsonPath("$[1].status").value("SETTLED_LOST"))
        .andExpect(jsonPath("$[1].payout").value(0));
  }

  @Test
  void getBetsByEventReturnsEmptyArrayWhenNoneMatch() throws Exception {
    when(betRepository.findByEventId(404L)).thenReturn(List.of());

    mockMvc.perform(get("/api/v1/bets").param("eventId", "404"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(0)));
  }
}
