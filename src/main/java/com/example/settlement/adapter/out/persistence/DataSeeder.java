package com.example.settlement.adapter.out.persistence;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    private final BetJpaRepository betJpaRepository;

    public DataSeeder(BetJpaRepository betJpaRepository) {
        this.betJpaRepository = betJpaRepository;
    }

    @Override
    public void run(String... args) {
        if (betJpaRepository.count() > 0) {
            return;
        }

        betJpaRepository.save(new BetEntity("bet-001", "match-001", "user-001", "team-a",
                new BigDecimal("100.00"), new BigDecimal("2.50"), "PENDING"));
        betJpaRepository.save(new BetEntity("bet-002", "match-001", "user-002", "team-b",
                new BigDecimal("50.00"), new BigDecimal("1.80"), "PENDING"));
        betJpaRepository.save(new BetEntity("bet-003", "match-002", "user-001", "team-c",
                new BigDecimal("200.00"), new BigDecimal("3.00"), "PENDING"));
        betJpaRepository.save(new BetEntity("bet-004", "match-002", "user-003", "team-d",
                new BigDecimal("75.00"), new BigDecimal("2.00"), "PENDING"));

        log.info("Seeded {} demo bets", betJpaRepository.count());
    }
}
