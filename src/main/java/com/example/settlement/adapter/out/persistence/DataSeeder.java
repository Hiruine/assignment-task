package com.example.settlement.adapter.out.persistence;

import com.example.settlement.adapter.out.persistence.entity.BetEntity;
import com.example.settlement.adapter.out.persistence.repository.BetJpaRepository;
import com.example.settlement.domain.model.BetStatus;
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

        betJpaRepository.save(new BetEntity(1L, 1L, 1L,
            new BigDecimal("100.00"), new BigDecimal("2.50"), BetStatus.PENDING));
        betJpaRepository.save(new BetEntity(1L, 2L, 2L,
            new BigDecimal("50.00"), new BigDecimal("1.80"), BetStatus.PENDING));
        betJpaRepository.save(new BetEntity(2L, 1L, 3L,
            new BigDecimal("200.00"), new BigDecimal("3.00"), BetStatus.PENDING));
        betJpaRepository.save(new BetEntity(2L, 3L, 4L,
            new BigDecimal("75.00"), new BigDecimal("2.00"), BetStatus.PENDING));

        log.info("Seeded {} demo bets", betJpaRepository.count());
    }
}
