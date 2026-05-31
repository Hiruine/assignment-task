package com.example.settlement;

import com.example.settlement.adapter.out.persistence.BetEntity;
import com.example.settlement.adapter.out.persistence.BetJpaRepository;
import com.example.settlement.adapter.out.persistence.OutboxJpaRepository;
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
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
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
            DockerImageName.parse("apache/kafka-native:latest"));

    @DynamicPropertySource
    static void kafkaProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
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
    void fullPipeline_postOutcome_settlesBetsEndToEnd() throws Exception {
        betJpaRepository.save(new BetEntity("bet-e2e-1", "event-e2e", "user-1", "team-a",
                new BigDecimal("100.00"), new BigDecimal("2.50"), "PENDING"));
        betJpaRepository.save(new BetEntity("bet-e2e-2", "event-e2e", "user-2", "team-b",
                new BigDecimal("50.00"), new BigDecimal("1.80"), "PENDING"));

        String body = objectMapper.writeValueAsString(
                Map.of("eventId", "event-e2e", "eventName", "E2E Match", "eventWinnerId", "team-a"));

        mockMvc.perform(post("/api/v1/events/outcomes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isAccepted());

        await().atMost(30, TimeUnit.SECONDS).pollInterval(500, TimeUnit.MILLISECONDS).untilAsserted(() -> {
            BetEntity bet1 = betJpaRepository.findById("bet-e2e-1").orElseThrow();
            BetEntity bet2 = betJpaRepository.findById("bet-e2e-2").orElseThrow();
            assertThat(bet1.getStatus()).isEqualTo("SETTLED_WON");
            assertThat(bet2.getStatus()).isEqualTo("SETTLED_LOST");
        });

        assertThat(outboxJpaRepository.findByStatusOrderByCreatedAtAsc("PENDING")).isEmpty();
        long sentCount = outboxJpaRepository.findAll().stream()
                .filter(e -> "SENT".equals(e.getStatus()))
                .count();
        assertThat(sentCount).isEqualTo(2);
    }

    @Test
    void duplicateDelivery_doesNotSettleBetTwice() throws Exception {
        betJpaRepository.save(new BetEntity("bet-dup", "event-dup", "user-1", "team-x",
                new BigDecimal("100.00"), new BigDecimal("2.00"), "PENDING"));

        String body = objectMapper.writeValueAsString(
                Map.of("eventId", "event-dup", "eventName", "Dup Match", "eventWinnerId", "team-x"));

        String idempotencyKey = "e2e-dup-key";
        mockMvc.perform(post("/api/v1/events/outcomes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", idempotencyKey)
                        .content(body))
                .andExpect(status().isAccepted());

        await().atMost(30, TimeUnit.SECONDS).pollInterval(500, TimeUnit.MILLISECONDS).untilAsserted(() -> {
            BetEntity bet = betJpaRepository.findById("bet-dup").orElseThrow();
            assertThat(bet.getStatus()).isEqualTo("SETTLED_WON");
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
