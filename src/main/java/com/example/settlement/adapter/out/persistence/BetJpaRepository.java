package com.example.settlement.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BetJpaRepository extends JpaRepository<BetEntity, String> {
    List<BetEntity> findByEventIdAndStatus(String eventId, String status);
}
