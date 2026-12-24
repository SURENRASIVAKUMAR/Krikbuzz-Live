package com.krikbuzz.live.controller;

import com.krikbuzz.live.ai.AskMatchAiService;
import com.krikbuzz.live.ai.InningsSummaryAiService;
import com.krikbuzz.live.dto.AiDtos.AskRequest;
import com.krikbuzz.live.dto.AiDtos.AskResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/matches/{id}")
public class AiController {

    private final AskMatchAiService askMatchAiService;
    private final InningsSummaryAiService inningsSummaryAiService;

    public AiController(
            AskMatchAiService askMatchAiService,
            InningsSummaryAiService inningsSummaryAiService) {
        this.askMatchAiService = askMatchAiService;
        this.inningsSummaryAiService = inningsSummaryAiService;
    }

    @PostMapping("/ask")
    public ResponseEntity<AskResponse> askMatch(
            @PathVariable String id,
            @Valid @RequestBody AskRequest request) {
        return ResponseEntity.ok(askMatchAiService.answerQuestion(id, request.question()));
    }

    @GetMapping("/summaries")
    public ResponseEntity<Map<String, Object>> getSummaries(@PathVariable String id) {
        return ResponseEntity.ok(Map.of("summaries", inningsSummaryAiService.getSummaries(id)));
    }
}
