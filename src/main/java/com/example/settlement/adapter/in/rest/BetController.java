package com.example.settlement.adapter.in.rest;

import com.example.settlement.adapter.in.rest.dto.BetResponse;
import com.example.settlement.adapter.in.rest.mapper.BetDtoMapper;
import com.example.settlement.domain.port.out.BetRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/bets")
public class BetController {

    private final BetRepository betRepository;
    private final BetDtoMapper mapper;

    public BetController(BetRepository betRepository, BetDtoMapper mapper) {
        this.betRepository = betRepository;
        this.mapper = mapper;
    }

    @GetMapping("/{betId}")
    public ResponseEntity<BetResponse> getBet(@PathVariable Long betId) {
        return betRepository.findById(betId)
            .map(mapper::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public List<BetResponse> getBetsByEvent(@RequestParam Long eventId) {
        return betRepository.findByEventId(eventId).stream()
            .map(mapper::toResponse)
                .toList();
    }
}
