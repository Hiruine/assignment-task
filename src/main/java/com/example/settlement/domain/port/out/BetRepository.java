package com.example.settlement.domain.port.out;

import com.example.settlement.domain.model.Bet;
import java.util.List;
import java.util.Optional;

public interface BetRepository {
    List<Bet> findPendingByEventId(String eventId);

  List<Bet> findByEventId(String eventId);

    Optional<Bet> findById(String id);
    Bet save(Bet bet);
}
