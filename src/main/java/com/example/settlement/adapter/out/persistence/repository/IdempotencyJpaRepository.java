package com.example.settlement.adapter.out.persistence.repository;

import com.example.settlement.adapter.out.persistence.entity.IdempotencyEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IdempotencyJpaRepository extends JpaRepository<IdempotencyEntity, String> {
}
