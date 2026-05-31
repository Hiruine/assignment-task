package com.example.settlement.adapter.out.persistence.repository;

import com.example.settlement.adapter.out.persistence.entity.BetEntity;
import com.example.settlement.domain.model.BetStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BetJpaRepository extends JpaRepository<BetEntity, Long> {
  List<BetEntity> findByEventIdAndStatus(Long eventId, BetStatus status);

  List<BetEntity> findByEventId(Long eventId);
}
