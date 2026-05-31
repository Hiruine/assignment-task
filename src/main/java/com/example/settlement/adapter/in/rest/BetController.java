package com.example.settlement.adapter.in.rest;

import com.example.settlement.domain.model.Bet;
import com.example.settlement.domain.port.out.BetRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/bets")
public class BetController {

    private final BetRepository betRepository;

    public BetController(BetRepository betRepository) {
        this.betRepository = betRepository;
    }

    @GetMapping("/{betId}")
    public ResponseEntity<BetResponse> getBet(@PathVariable Long betId) {
        return betRepository.findById(betId)
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public List<BetResponse> getBetsByEvent(@RequestParam Long eventId) {
        return betRepository.findByEventId(eventId).stream()
                .map(this::toResponse)
                .toList();
    }

    private BetResponse toResponse(Bet bet) {
        BigDecimal payout = switch (bet.getStatus()) {
            case SETTLED_WON -> bet.getStake().multiply(bet.getOdds());
            case SETTLED_LOST -> BigDecimal.ZERO;
            default -> null;
        };
        return new BetResponse(bet.getId(), bet.getEventId(), bet.getUserId(),
                bet.getPredictedWinnerId(), bet.getStatus().name(),
                bet.getStake(), bet.getOdds(), payout);
    }
}
