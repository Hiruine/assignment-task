package com.example.settlement.adapter.in.kafka;

import com.example.settlement.adapter.out.persistence.BetEntity;
import com.example.settlement.adapter.out.persistence.BetJpaRepository;
import com.example.settlement.adapter.out.persistence.OutboxJpaRepository;
import com.example.settlement.domain.model.EventOutcome;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.math.BigDecimal;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@Testcontainers
@ActiveProfiles("mock-mq")
class KafkaIntegrationTest {

    @Container
    static KafkaContainer kafka = new KafkaContainer(
            DockerImageName.parse("apache/kafka-native:latest"));

    @DynamicPropertySource
    static void kafkaProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
    }

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;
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
    void consumingOutcome_matchesBetsAndCreatesOutboxRows() throws Exception {
        betJpaRepository.save(new BetEntity("bet-k1", "event-k1", "user-1", "team-a",
                new BigDecimal("100.00"), new BigDecimal("2.50"), "PENDING"));
        betJpaRepository.save(new BetEntity("bet-k2", "event-k1", "user-2", "team-b",
                new BigDecimal("50.00"), new BigDecimal("1.80"), "PENDING"));

        EventOutcome outcome = new EventOutcome("event-k1", "Test Match", "team-a");
        kafkaTemplate.send("event-outcomes", outcome.eventId(),
                objectMapper.writeValueAsString(outcome));

        await().atMost(15, TimeUnit.SECONDS).untilAsserted(() -> {
            assertThat(betJpaRepository.findByEventIdAndStatus("event-k1", "SETTLING"))
                    .hasSize(2);
            assertThat(outboxJpaRepository.findByStatusOrderByCreatedAtAsc("PENDING"))
                    .hasSize(2);
        });
    }

    @Test
    void duplicateOutcome_doesNotCreateAdditionalOutboxRows() throws Exception {
        betJpaRepository.save(new BetEntity("bet-k3", "event-k2", "user-1", "team-c",
                new BigDecimal("100.00"), new BigDecimal("2.00"), "PENDING"));

        EventOutcome outcome = new EventOutcome("event-k2", "Test Match 2", "team-c");
        String json = objectMapper.writeValueAsString(outcome);

        kafkaTemplate.send("event-outcomes", outcome.eventId(), json);
        await().atMost(15, TimeUnit.SECONDS).untilAsserted(() ->
                assertThat(outboxJpaRepository.findByStatusOrderByCreatedAtAsc("PENDING")).hasSize(1));

        kafkaTemplate.send("event-outcomes", outcome.eventId(), json);
        Thread.sleep(3000);

        assertThat(outboxJpaRepository.count()).isEqualTo(1);
    }
}
