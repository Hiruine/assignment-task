package com.example.settlement.adapter.in.kafka;

import com.example.settlement.adapter.out.persistence.entity.BetEntity;
import com.example.settlement.adapter.out.persistence.repository.BetJpaRepository;
import com.example.settlement.adapter.out.persistence.repository.OutboxJpaRepository;
import com.example.settlement.domain.model.BetStatus;
import com.example.settlement.domain.model.EventOutcome;
import com.example.settlement.domain.model.OutboxStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@Testcontainers
@ActiveProfiles("mock-mq")
class KafkaIntegrationTest {

    @Container
    static KafkaContainer kafka = new KafkaContainer(
        DockerImageName.parse("apache/kafka:3.8.0"));

    @DynamicPropertySource
    static void kafkaProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
        registry.add("spring.datasource.url", () -> "jdbc:h2:mem:kafkaitdb;DB_CLOSE_DELAY=-1");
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
    void consumingOutcomeMatchesBetsAndCreatesOutboxRows() throws Exception {
        betJpaRepository.save(new BetEntity(100L, 10L, 1L,
            new BigDecimal("100.00"), new BigDecimal("2.50"), BetStatus.PENDING));
        betJpaRepository.save(new BetEntity(100L, 20L, 2L,
            new BigDecimal("50.00"), new BigDecimal("1.80"), BetStatus.PENDING));

        EventOutcome outcome = new EventOutcome(100L, "Test Match", 1L);
        kafkaTemplate.send("event-outcomes", String.valueOf(outcome.eventId()),
                objectMapper.writeValueAsString(outcome));

        await().atMost(30, TimeUnit.SECONDS).untilAsserted(() -> {
            assertThat(betJpaRepository.findByEventIdAndStatus(100L, BetStatus.SETTLING))
                    .hasSize(2);
            assertThat(outboxJpaRepository.findByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING))
                    .hasSize(2);
        });
    }

    @Test
    void duplicateOutcomeDoesNotCreateAdditionalOutboxRows() throws Exception {
        betJpaRepository.save(new BetEntity(200L, 10L, 3L,
            new BigDecimal("100.00"), new BigDecimal("2.00"), BetStatus.PENDING));

        EventOutcome outcome = new EventOutcome(200L, "Test Match 2", 3L);
        String json = objectMapper.writeValueAsString(outcome);

        kafkaTemplate.send("event-outcomes", String.valueOf(outcome.eventId()), json);
        await().atMost(30, TimeUnit.SECONDS).untilAsserted(() ->
            assertThat(outboxJpaRepository.findByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING)).hasSize(1));

        kafkaTemplate.send("event-outcomes", String.valueOf(outcome.eventId()), json);
        Thread.sleep(3000);

        assertThat(outboxJpaRepository.count()).isEqualTo(1);
    }

    @Test
    void malformedOutcomeIsRoutedToDltAndNotProcessed() {
        betJpaRepository.save(new BetEntity(300L, 10L, 4L,
            new BigDecimal("100.00"), new BigDecimal("2.00"), BetStatus.PENDING));

        // Not valid JSON -> JsonDeserializer fails -> ErrorHandlingDeserializer ->
        // DefaultErrorHandler routes the poison pill straight to the DLT (no retry).
        kafkaTemplate.send("event-outcomes", "300", "this-is-not-json");

        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "dlt-verify-group");
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        try (Consumer<String, String> dltConsumer = new DefaultKafkaConsumerFactory<>(
            props, new StringDeserializer(), new StringDeserializer()).createConsumer()) {
            dltConsumer.subscribe(List.of("event-outcomes.DLT"));
            ConsumerRecords<String, String> dltRecords =
                KafkaTestUtils.getRecords(dltConsumer, Duration.ofSeconds(20), 1);
            assertThat(dltRecords.count()).isGreaterThanOrEqualTo(1);
            assertThat(dltRecords.iterator().next().value()).isEqualTo("this-is-not-json");
        }

        // The poison pill must never have been processed into an outbox row.
        assertThat(outboxJpaRepository.count()).isZero();
    }
}
