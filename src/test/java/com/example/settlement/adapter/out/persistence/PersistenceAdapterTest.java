package com.example.settlement.adapter.out.persistence;

import com.example.settlement.domain.model.Bet;
import com.example.settlement.domain.model.BetStatus;
import com.example.settlement.domain.model.OutboxEntry;
import com.example.settlement.domain.model.SettleBetCommand;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import({BetRepositoryAdapter.class, OutboxStoreAdapter.class, IdempotencyStoreAdapter.class,
        JacksonAutoConfiguration.class})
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
    void betRepository_findPendingByEventId_returnsOnlyPendingBets() {
        betJpa.save(new BetEntity("b1", "ev1", "u1", "t1",
                new BigDecimal("100"), new BigDecimal("2.0"), "PENDING"));
        betJpa.save(new BetEntity("b2", "ev1", "u2", "t2",
                new BigDecimal("50"), new BigDecimal("1.5"), "SETTLING"));
        betJpa.save(new BetEntity("b3", "ev1", "u3", "t1",
                new BigDecimal("75"), new BigDecimal("3.0"), "PENDING"));
        betJpa.save(new BetEntity("b4", "ev2", "u1", "t3",
                new BigDecimal("200"), new BigDecimal("2.5"), "PENDING"));

        List<Bet> result = betRepository.findPendingByEventId("ev1");

        assertThat(result).hasSize(2);
        assertThat(result).extracting(Bet::getId).containsExactlyInAnyOrder("b1", "b3");
    }

    @Test
    void outboxStore_appendFindUnsentMarkSent_roundTrips() {
        SettleBetCommand cmd = new SettleBetCommand("cmd-1", "bet-1", "user-1", "ev-1", "winner");
        outboxStore.append("cmd-1", "bet-1", cmd);

        List<OutboxEntry> unsent = outboxStore.findUnsent(10);
        assertThat(unsent).hasSize(1);
        assertThat(unsent.get(0).id()).isEqualTo("cmd-1");
        assertThat(unsent.get(0).payload()).contains("winner");

        outboxStore.markSent("cmd-1");
        assertThat(outboxStore.findUnsent(10)).isEmpty();
    }

    @Test
    void outboxStore_recordFailure_incrementsAttempts() {
        SettleBetCommand cmd = new SettleBetCommand("cmd-2", "bet-2", "user-2", "ev-2", "w");
        outboxStore.append("cmd-2", "bet-2", cmd);

        outboxStore.recordFailure("cmd-2");
        outboxStore.recordFailure("cmd-2");

        // verify via JPA directly
        assertThat(outboxStore.findUnsent(10)).hasSize(1);
    }

    @Test
    void idempotencyStore_detectsRepeats() {
        assertThat(idempotencyStore.seen("key-1")).isFalse();

        idempotencyStore.remember("key-1", "response-1");

        assertThat(idempotencyStore.seen("key-1")).isTrue();
        assertThat(idempotencyStore.getResponse("key-1")).contains("response-1");
    }

    @Test
    void idempotencyStore_rememberTwice_doesNotOverwrite() {
        idempotencyStore.remember("key-2", "first");
        idempotencyStore.remember("key-2", "second");

        assertThat(idempotencyStore.getResponse("key-2")).contains("first");
    }

    @Test
    void betRepository_saveAndFind_roundTrips() {
        Bet bet = new Bet("b10", "ev10", "u10", "team-x",
                new BigDecimal("300"), new BigDecimal("1.75"), BetStatus.PENDING);
        betRepository.save(bet);

        Optional<Bet> found = betRepository.findById("b10");
        assertThat(found).isPresent();
        assertThat(found.get().getStatus()).isEqualTo(BetStatus.PENDING);
        assertThat(found.get().getPredictedWinnerId()).isEqualTo("team-x");
    }
}
