package com.krikbuzz.live.controller;

import com.krikbuzz.live.dto.PredictionDtos.*;
import com.krikbuzz.live.security.UserPrincipal;
import com.krikbuzz.live.service.FanPollService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/matches/{id}/polls")
public class FanPollController {

    private final FanPollService fanPollService;

    public FanPollController(FanPollService fanPollService) {
        this.fanPollService = fanPollService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getPolls(
            @PathVariable String id,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long userId = principal != null ? principal.getId() : null;
        return ResponseEntity.ok(Map.of("polls", fanPollService.getPolls(id, userId)));
    }

    @PostMapping("/{pollId}/vote")
    public ResponseEntity<FanPollDto> vote(
            @PathVariable String id,
            @PathVariable Long pollId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody VotePollRequest request) {
        return ResponseEntity.ok(fanPollService.vote(id, pollId, principal.getId(), request.option()));
    }
}
