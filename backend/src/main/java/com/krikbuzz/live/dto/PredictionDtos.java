package com.krikbuzz.live.dto;

import com.krikbuzz.live.entity.FanPoll;
import com.krikbuzz.live.entity.Prediction;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.Instant;
import java.util.List;

public final class PredictionDtos {

    private PredictionDtos() {}

    public record CreatePredictionRequest(
            @NotNull(message = "innings is required")
            @Min(value = 1, message = "innings must be >= 1")
            Integer innings,

            @NotNull(message = "over is required")
            @Min(value = 1, message = "over must be >= 1")
            Integer over,

            @NotBlank(message = "bucket is required")
            @Pattern(regexp = "^(0-5|6-10|11\\+)$", message = "bucket must be one of: 0-5, 6-10, 11+")
            String bucket
    ) {}

    public record PredictionDto(
            Long id,
            String matchId,
            int innings,
            int over,
            String bucket,
            Integer actualRuns,
            Integer pointsAwarded,
            Prediction.PredictionStatus status,
            Instant createdAt,
            Instant scoredAt
    ) {
        public static PredictionDto from(Prediction p) {
            return new PredictionDto(
                    p.getId(),
                    p.getMatch().getId(),
                    p.getInningsNumber(),
                    p.getOverNumber(),
                    p.getBucket(),
                    p.getActualRuns(),
                    p.getPointsAwarded(),
                    p.getStatus(),
                    p.getCreatedAt(),
                    p.getScoredAt()
            );
        }
    }

    public record LeaderboardEntryDto(
            int rank,
            Long userId,
            String fanName,
            String avatarColor,
            int totalPoints,
            int correctPredictions,
            int adjacentPredictions,
            int totalPredictions,
            int currentStreak,
            int bestStreak,
            String streakTier,
            int streakMultiplier,
            List<PredictionDto> history
    ) {}

    public record PollOptionDto(
            String label,
            int votes,
            double percentage
    ) {}

    public record FanPollDto(
            Long id,
            String matchId,
            String pollKey,
            int inningsNumber,
            int overNumber,
            String question,
            FanPoll.PollStatus status,
            int totalVotes,
            String myVote,
            List<PollOptionDto> options
    ) {}

    public record VotePollRequest(
            @NotBlank(message = "option is required")
            String option
    ) {}
}
