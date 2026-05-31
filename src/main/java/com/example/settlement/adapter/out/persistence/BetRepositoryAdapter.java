package com.example.settlement.adapter.out.persistence;

import com.example.settlement.domain.model.Bet;
import com.example.settlement.domain.model.BetStatus;
import com.example.settlement.domain.port.out.BetRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class BetRepositoryAdapter implements BetRepository {

    private final BetJpaRepository jpa;

    public BetRepositoryAdapter(BetJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<Bet> findPendingByEventId(String eventId) {
    return jpa.findByEventIdAndStatus(eventId, BetStatus.PENDING.name()).stream()
        .map(this::toDomain)
        .toList();
  }

  @Override
  public List<Bet> findByEventId(String eventId) {
    return jpa.findByEventId(eventId).stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<Bet> findById(String id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public Bet save(Bet bet) {
        BetEntity entity = jpa.findById(bet.getId()).orElse(
                new BetEntity(bet.getId(), bet.getEventId(), bet.getUserId(),
                        bet.getPredictedWinnerId(), bet.getStake(), bet.getOdds(),
                        bet.getStatus().name()));
        entity.setStatus(bet.getStatus().name());
        jpa.save(entity);
        return bet;
    }

    private Bet toDomain(BetEntity e) {
        return new Bet(e.getId(), e.getEventId(), e.getUserId(), e.getPredictedWinnerId(),
                e.getStake(), e.getOdds(), BetStatus.valueOf(e.getStatus()));
    }
}
