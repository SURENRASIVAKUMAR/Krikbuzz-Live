package com.krikbuzz.live.dto;

import com.krikbuzz.live.entity.Commentary;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class AiDtos {

    private AiDtos() {}

    public record AskRequest(
            @NotBlank(message = "question is required")
            @Size(min = 2, max = 300, message = "Question must be between 2 and 300 characters")
            String question
    ) {}

    public record AskResponse(
            String answer,
            Map<String, Object> verifiedFacts,
            String source
    ) {}

    public record InningsSummaryDto(
            int inningsNumber,
            String teamName,
            String summaryText,
            List<String> highlights,
            Map<String, Object> verifiedStats,
            Commentary.CommentarySource source,
            Instant createdAt
    ) {}
}
