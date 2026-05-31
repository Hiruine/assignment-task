package com.example.settlement.adapter.out.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BetJpaRepository extends JpaRepository<BetEntity, String> {
    List<BetEntity> findByEventIdAndStatus(String eventId, String status);

  List<BetEntity> findByEventId(String eventId);
}
