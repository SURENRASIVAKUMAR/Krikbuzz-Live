package com.krikbuzz.live.controller;

import com.krikbuzz.live.dto.AnalyticsDtos.*;
import com.krikbuzz.live.service.MatchAnalyticsService;
import com.krikbuzz.live.service.WinProbabilityService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches/{id}/analytics")
public class MatchAnalyticsController {

    private final WinProbabilityService winProbabilityService;
    private final MatchAnalyticsService matchAnalyticsService;

    public MatchAnalyticsController(
            WinProbabilityService winProbabilityService,
            MatchAnalyticsService matchAnalyticsService) {
        this.winProbabilityService = winProbabilityService;
        this.matchAnalyticsService = matchAnalyticsService;
    }

    @GetMapping("/win-probability")
    public ResponseEntity<WinProbabilityResponse> getWinProbability(@PathVariable String id) {
        return ResponseEntity.ok(winProbabilityService.getWinProbability(id));
    }

    @GetMapping("/batting-breakdown")
    public ResponseEntity<BattingBreakdownResponse> getBattingBreakdown(
            @PathVariable String id,
            @RequestParam(name = "innings", required = false) Integer innings) {
        return ResponseEntity.ok(matchAnalyticsService.getBattingBreakdown(id, innings));
    }
}
