package com.example.settlement.adapter.in.rest;

import com.example.settlement.domain.model.Bet;
import com.example.settlement.domain.port.out.BetRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/bets")
public class BetController {

    private final BetRepository betRepository;

    public BetController(BetRepository betRepository) {
        this.betRepository = betRepository;
    }

    @GetMapping("/{betId}")
    public ResponseEntity<BetResponse> getBet(@PathVariable String betId) {
        return betRepository.findById(betId)
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public List<BetResponse> getBetsByEvent(@RequestParam String eventId) {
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
