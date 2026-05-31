package com.example.settlement;

import com.example.settlement.adapter.out.persistence.entity.BetEntity;
import com.example.settlement.adapter.out.persistence.repository.BetJpaRepository;
import com.example.settlement.adapter.out.persistence.repository.OutboxJpaRepository;
import com.example.settlement.domain.model.BetStatus;
import com.example.settlement.domain.model.OutboxStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("mock-mq")
class EndToEndTest {

    @Container
    static KafkaContainer kafka = new KafkaContainer(
        DockerImageName.parse("apache/kafka:3.8.0"));

    @DynamicPropertySource
    static void kafkaProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
      registry.add("spring.datasource.url", () -> "jdbc:h2:mem:e2edb;DB_CLOSE_DELAY=-1");
    }

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private BetJpaRepository betJpaRepository;
    @Autowired
    private OutboxJpaRepository outboxJpaRepository;
    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        betJpaRepository.deleteAll();
        outboxJpaRepository.deleteAll();
    }

  @Test
  void fullPipelinePostOutcomeSettlesBetsEndToEnd() throws Exception {
    BetEntity saved1 = betJpaRepository.save(new BetEntity(100L, 10L, 1L,
        new BigDecimal("100.00"), new BigDecimal("2.50"), BetStatus.PENDING));
    BetEntity saved2 = betJpaRepository.save(new BetEntity(100L, 20L, 2L,
        new BigDecimal("50.00"), new BigDecimal("1.80"), BetStatus.PENDING));

        String body = objectMapper.writeValueAsString(
            Map.of("eventId", 100, "eventName", "E2E Match", "eventWinnerId", 1));

        mockMvc.perform(post("/api/v1/events/outcomes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isAccepted());

        await().atMost(30, TimeUnit.SECONDS).pollInterval(500, TimeUnit.MILLISECONDS).untilAsserted(() -> {
          BetEntity bet1 = betJpaRepository.findById(saved1.getId()).orElseThrow();
          BetEntity bet2 = betJpaRepository.findById(saved2.getId()).orElseThrow();
          assertThat(bet1.getStatus()).isEqualTo(BetStatus.SETTLED_WON);
          assertThat(bet2.getStatus()).isEqualTo(BetStatus.SETTLED_LOST);
        });

    assertThat(outboxJpaRepository.findByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING)).isEmpty();
        long sentCount = outboxJpaRepository.findAll().stream()
            .filter(e -> OutboxStatus.SENT.equals(e.getStatus()))
                .count();
        assertThat(sentCount).isEqualTo(2);
    }

  @Test
  void duplicateDeliveryDoesNotSettleBetTwice() throws Exception {
    BetEntity saved = betJpaRepository.save(new BetEntity(200L, 10L, 5L,
        new BigDecimal("100.00"), new BigDecimal("2.00"), BetStatus.PENDING));

        String body = objectMapper.writeValueAsString(
            Map.of("eventId", 200, "eventName", "Dup Match", "eventWinnerId", 5));

        String idempotencyKey = "e2e-dup-key";
        mockMvc.perform(post("/api/v1/events/outcomes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", idempotencyKey)
                        .content(body))
                .andExpect(status().isAccepted());

        await().atMost(30, TimeUnit.SECONDS).pollInterval(500, TimeUnit.MILLISECONDS).untilAsserted(() -> {
          BetEntity bet = betJpaRepository.findById(saved.getId()).orElseThrow();
          assertThat(bet.getStatus()).isEqualTo(BetStatus.SETTLED_WON);
        });

        mockMvc.perform(post("/api/v1/events/outcomes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", idempotencyKey)
                        .content(body))
                .andExpect(status().isAccepted());

        Thread.sleep(2000);

        assertThat(outboxJpaRepository.count()).isEqualTo(1);
    }
}
