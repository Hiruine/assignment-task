package com.example.settlement.domain.port.out;

import com.example.settlement.domain.model.Bet;

import java.util.List;
import java.util.Optional;

public interface BetRepository {
    List<Bet> findPendingByEventId(Long eventId);

    List<Bet> findByEventId(Long eventId);

    Optional<Bet> findById(Long id);
    Bet save(Bet bet);
}
