package com.example.settlement.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OutboxJpaRepository extends JpaRepository<OutboxEntity, String> {
    List<OutboxEntity> findByStatusOrderByCreatedAtAsc(String status);
}
