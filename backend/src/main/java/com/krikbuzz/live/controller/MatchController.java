package com.krikbuzz.live.controller;

import com.krikbuzz.live.dto.MatchDtos.*;
import com.krikbuzz.live.service.MatchService;
import com.krikbuzz.live.simulator.CricketSimulatorEngine;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchService matchService;
    private final CricketSimulatorEngine simulatorEngine;

    public MatchController(MatchService matchService, CricketSimulatorEngine simulatorEngine) {
        this.matchService = matchService;
        this.simulatorEngine = simulatorEngine;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> listMatches() {
        return ResponseEntity.ok(Map.of("matches", matchService.listMatches()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<MatchDetailDto> getMatchDetail(@PathVariable String id) {
        return ResponseEntity.ok(matchService.getMatchDetail(id));
    }

    @GetMapping("/{id}/balls")
    public ResponseEntity<Map<String, Object>> getBallsSince(
            @PathVariable String id,
            @RequestParam(name = "since", defaultValue = "0") int since) {
        List<BallDto> balls = matchService.getBallsSince(id, Math.max(0, since));
        return ResponseEntity.ok(Map.of("balls", balls));
    }

    @PostMapping("/{id}/simulate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> simulate(
            @PathVariable String id,
            @Valid @RequestBody(required = false) SimulateRequest request) {
        int count = (request != null && request.count() != null) ? request.count() : 1;
        List<BallDto> balls = simulatorEngine.simulateBalls(id, count);
        MatchDetailDto updated = matchService.getMatchDetail(id);
        return ResponseEntity.ok(Map.of(
                "balls", balls,
                "matchStatus", updated.status(),
                "nextSeq", updated.nextSeq()
        ));
    }
}
