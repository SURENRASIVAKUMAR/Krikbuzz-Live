package com.krikbuzz.live.controller;

import com.krikbuzz.live.dto.PredictionDtos.*;
import com.krikbuzz.live.security.UserPrincipal;
import com.krikbuzz.live.service.PredictionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/matches/{id}")
public class PredictionController {

    private final PredictionService predictionService;

    public PredictionController(PredictionService predictionService) {
        this.predictionService = predictionService;
    }

    @PostMapping("/predictions")
    public ResponseEntity<PredictionDto> submitPrediction(
            @PathVariable String id,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreatePredictionRequest request) {
        PredictionDto created = predictionService.submitPrediction(id, principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/predictions/me")
    public ResponseEntity<Map<String, Object>> myPredictions(
            @PathVariable String id,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(Map.of(
                "predictions", predictionService.getUserPredictions(id, principal.getId())
        ));
    }

    @GetMapping("/leaderboard")
    public ResponseEntity<Map<String, Object>> leaderboard(@PathVariable String id) {
        return ResponseEntity.ok(Map.of(
                "leaderboard", predictionService.getLeaderboard(id)
        ));
    }
}
