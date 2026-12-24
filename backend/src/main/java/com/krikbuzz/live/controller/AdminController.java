package com.krikbuzz.live.controller;

import com.krikbuzz.live.ai.GeminiClient;
import com.krikbuzz.live.dto.MatchDtos.UpdateMatchStatusRequest;
import com.krikbuzz.live.entity.Innings;
import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.entity.Team;
import com.krikbuzz.live.exception.ApiException;
import com.krikbuzz.live.repository.*;
import com.krikbuzz.live.simulator.CricketSimulatorEngine;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final MatchRepository matchRepository;
    private final TeamRepository teamRepository;
    private final InningsRepository inningsRepository;
    private final UserRepository userRepository;
    private final BallRepository ballRepository;
    private final PredictionRepository predictionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final CricketSimulatorEngine simulatorEngine;
    private final GeminiClient geminiClient;

    public AdminController(
            MatchRepository matchRepository,
            TeamRepository teamRepository,
            InningsRepository inningsRepository,
            UserRepository userRepository,
            BallRepository ballRepository,
            PredictionRepository predictionRepository,
            ChatMessageRepository chatMessageRepository,
            CricketSimulatorEngine simulatorEngine,
            GeminiClient geminiClient) {
        this.matchRepository = matchRepository;
        this.teamRepository = teamRepository;
        this.inningsRepository = inningsRepository;
        this.userRepository = userRepository;
        this.ballRepository = ballRepository;
        this.predictionRepository = predictionRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.simulatorEngine = simulatorEngine;
        this.geminiClient = geminiClient;
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> platformStats() {
        return ResponseEntity.ok(Map.of(
                "totalUsers", userRepository.count(),
                "totalMatches", matchRepository.count(),
                "totalBalls", ballRepository.count(),
                "totalPredictions", predictionRepository.count(),
                "totalChatMessages", chatMessageRepository.count(),
                "geminiConfigured", geminiClient.isConfigured()
        ));
    }

    @PostMapping("/matches")
    public ResponseEntity<Map<String, Object>> createMatch(@RequestBody Map<String, Object> body) {
        String title = String.valueOf(body.getOrDefault("title", "")).trim();
        String venue = String.valueOf(body.getOrDefault("venue", "International Cricket Stadium")).trim();
        String teamACode = String.valueOf(body.getOrDefault("teamACode", "IND")).trim().toUpperCase();
        String teamBCode = String.valueOf(body.getOrDefault("teamBCode", "AUS")).trim().toUpperCase();

        int oversLimit;
        try {
            oversLimit = Integer.parseInt(String.valueOf(body.getOrDefault("oversLimit", "20")).trim());
        } catch (NumberFormatException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "oversLimit must be a valid integer");
        }

        if (title.isBlank() || title.length() > 160) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Match title is required (max 160 characters)");
        }
        if (venue.isBlank() || venue.length() > 160) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Match venue is required (max 160 characters)");
        }
        if (teamACode.equals(teamBCode)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Team A and Team B must be different");
        }

        Team teamA = teamRepository.findByCodeIgnoreCase(teamACode)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Unknown team code: " + teamACode));
        Team teamB = teamRepository.findByCodeIgnoreCase(teamBCode)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Unknown team code: " + teamBCode));

        String id = (teamACode + "-" + teamBCode + "-" + UUID.randomUUID().toString().substring(0, 6)).toLowerCase();
        Match match = new Match();
        match.setId(id);
        match.setTitle(title);
        match.setFormat(oversLimit <= 20 ? "T20" : "ODI");
        match.setOversLimit(Math.max(1, Math.min(50, oversLimit)));
        match.setVenue(venue);
        match.setStatus(Match.MatchStatus.LIVE);
        match.setTeamA(teamA);
        match.setTeamB(teamB);
        match.setCurrentInningsNumber(1);
        match.setNextSeq(1);
        match.setTossInfo(teamA.getName() + " won the toss and elected to bat");
        match.setStartedAt(Instant.now());
        match.setUpdatedAt(Instant.now());
        matchRepository.save(match);

        Innings inn1 = new Innings();
        inn1.setMatch(match);
        inn1.setInningsNumber(1);
        inn1.setBattingTeam(teamA);
        inn1.setBowlingTeam(teamB);
        inningsRepository.save(inn1);

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", match.getId(), "title", match.getTitle()));
    }

    @PostMapping("/matches/{id}/reset")
    public ResponseEntity<Map<String, String>> resetMatch(@PathVariable String id) {
        simulatorEngine.resetMatchForLoop(id);
        return ResponseEntity.ok(Map.of("status", "reset", "matchId", id));
    }

    @PatchMapping("/matches/{id}/status")
    public ResponseEntity<Map<String, Object>> updateStatus(
            @PathVariable String id,
            @RequestBody UpdateMatchStatusRequest request) {
        Match match = matchRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found: " + id));
        if (request == null || request.status() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Match status is required");
        }
        match.setStatus(request.status());
        match.setUpdatedAt(Instant.now());
        matchRepository.save(match);
        return ResponseEntity.ok(Map.of("id", match.getId(), "status", match.getStatus()));
    }
}
