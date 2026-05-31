package com.example.settlement.adapter.out.persistence;

import com.example.settlement.adapter.out.persistence.entity.BetEntity;
import com.example.settlement.adapter.out.persistence.repository.BetJpaRepository;
import com.example.settlement.domain.model.Bet;
import com.example.settlement.domain.model.BetStatus;
import com.example.settlement.domain.model.OutboxEntry;
import com.example.settlement.domain.model.SettleBetCommand;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import({BetRepositoryAdapter.class, OutboxStoreAdapter.class, IdempotencyStoreAdapter.class,
        JacksonAutoConfiguration.class})
@TestPropertySource(properties = "spring.liquibase.contexts=schema")
class PersistenceAdapterTest {

    @Autowired
    private BetRepositoryAdapter betRepository;
    @Autowired
    private OutboxStoreAdapter outboxStore;
    @Autowired
    private IdempotencyStoreAdapter idempotencyStore;
    @Autowired
    private BetJpaRepository betJpa;

    @Test
    void betRepositoryFindPendingByEventIdReturnsOnlyPendingBets() {
        BetEntity b1 = betJpa.save(new BetEntity(1L, 10L, 1L,
            new BigDecimal("100"), new BigDecimal("2.0"), BetStatus.PENDING));
        betJpa.save(new BetEntity(1L, 20L, 2L,
            new BigDecimal("50"), new BigDecimal("1.5"), BetStatus.SETTLING));
        BetEntity b3 = betJpa.save(new BetEntity(1L, 30L, 1L,
            new BigDecimal("75"), new BigDecimal("3.0"), BetStatus.PENDING));
        betJpa.save(new BetEntity(2L, 10L, 3L,
            new BigDecimal("200"), new BigDecimal("2.5"), BetStatus.PENDING));

        List<Bet> result = betRepository.findPendingByEventId(1L);

        assertThat(result).hasSize(2);
        assertThat(result).extracting(Bet::getId)
            .containsExactlyInAnyOrder(b1.getId(), b3.getId());
    }

    @Test
    void outboxStoreAppendFindUnsentMarkSentRoundTrips() {
        SettleBetCommand cmd = new SettleBetCommand("cmd-1", 1L, 10L, 100L, 1L);
        outboxStore.append("cmd-1", 1L, cmd);

        List<OutboxEntry> unsent = outboxStore.findUnsent(10);
        assertThat(unsent).hasSize(1);
        assertThat(unsent.get(0).commandId()).isEqualTo("cmd-1");
        assertThat(unsent.get(0).payload()).contains("1");

        outboxStore.markSent("cmd-1");
        assertThat(outboxStore.findUnsent(10)).isEmpty();
    }

    @Test
    void outboxStoreRecordFailureIncrementsAttempts() {
        SettleBetCommand cmd = new SettleBetCommand("cmd-2", 2L, 20L, 200L, 1L);
        outboxStore.append("cmd-2", 2L, cmd);

        outboxStore.recordFailure("cmd-2");
        outboxStore.recordFailure("cmd-2");

        assertThat(outboxStore.findUnsent(10)).hasSize(1);
    }

    @Test
    void idempotencyStoreDetectsRepeats() {
        assertThat(idempotencyStore.seen("key-1")).isFalse();

        idempotencyStore.remember("key-1", "response-1");

        assertThat(idempotencyStore.seen("key-1")).isTrue();
        assertThat(idempotencyStore.getResponse("key-1")).contains("response-1");
    }

    @Test
    void idempotencyStoreRememberTwiceDoesNotOverwrite() {
        idempotencyStore.remember("key-2", "first");
        idempotencyStore.remember("key-2", "second");

        assertThat(idempotencyStore.getResponse("key-2")).contains("first");
    }

    @Test
    void betRepositorySaveAndFindRoundTrips() {
        BetEntity saved = betJpa.save(new BetEntity(100L, 10L, 1L,
            new BigDecimal("300"), new BigDecimal("1.75"), BetStatus.PENDING));

        Optional<Bet> found = betRepository.findById(saved.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getStatus()).isEqualTo(BetStatus.PENDING);
        assertThat(found.get().getPredictedWinnerId()).isEqualTo(1L);
    }
}
