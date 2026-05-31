package com.example.settlement.adapter.out.persistence;

import com.example.settlement.adapter.out.persistence.entity.BetEntity;
import com.example.settlement.adapter.out.persistence.repository.BetJpaRepository;
import com.example.settlement.domain.model.Bet;
import com.example.settlement.domain.model.BetStatus;
import com.example.settlement.domain.port.out.BetRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class BetRepositoryAdapter implements BetRepository {

    private final BetJpaRepository jpa;

    public BetRepositoryAdapter(BetJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<Bet> findPendingByEventId(Long eventId) {
        return jpa.findByEventIdAndStatus(eventId, BetStatus.PENDING)
            .stream()
            .map(this::toDomain)
            .toList();
    }

    @Override
    public List<Bet> findByEventId(Long eventId) {
        return jpa.findByEventId(eventId).stream()
            .map(this::toDomain)
            .toList();
    }

    @Override
    public Optional<Bet> findById(Long id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public Bet save(Bet bet) {
        BetEntity entity = jpa.findById(bet.getId())
            .orElseThrow(() -> new IllegalStateException("Bet entity not found: " + bet.getId()));
        entity.setStatus(bet.getStatus());
        jpa.save(entity);
        return bet;
    }

    private Bet toDomain(BetEntity e) {
        return new Bet(e.getId(), e.getEventId(), e.getUserId(), e.getPredictedWinnerId(),
            e.getStake(), e.getOdds(), e.getStatus());
    }
}
