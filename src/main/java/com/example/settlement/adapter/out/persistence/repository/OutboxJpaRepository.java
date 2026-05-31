package com.example.settlement.adapter.out.persistence.repository;

import com.example.settlement.adapter.out.persistence.entity.OutboxEntity;
import com.example.settlement.domain.model.OutboxStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OutboxJpaRepository extends JpaRepository<OutboxEntity, Long> {
    List<OutboxEntity> findByStatusOrderByCreatedAtAsc(OutboxStatus status);

    Optional<OutboxEntity> findByCommandId(String commandId);
}
