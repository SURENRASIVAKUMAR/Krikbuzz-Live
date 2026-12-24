package com.krikbuzz.live.dto;

import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.entity.Match;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.time.Instant;
import java.util.List;

public final class MatchDtos {

    private MatchDtos() {}

    public record TeamDto(
            Long id,
            String code,
            String name,
            String shortName,
            String primaryColor,
            String secondaryColor,
            String flagEmoji
    ) {}

    public record BattingRowDto(
            Long playerId,
            String name,
            int runs,
            int balls,
            int fours,
            int sixes,
            String strikeRate,
            boolean out,
            String dismissalText,
            boolean onStrike
    ) {}

    public record BowlingRowDto(
            Long playerId,
            String name,
            String overs,
            int runsConceded,
            int wickets,
            int wides,
            int noBalls,
            String economy
    ) {}

    public record InningsDto(
            int inningsNumber,
            TeamDto battingTeam,
            TeamDto bowlingTeam,
            int totalRuns,
            int wickets,
            int legalBalls,
            String oversDisplay,
            String runRate,
            int extras,
            int wides,
            int noBalls,
            int byes,
            int legByes,
            boolean completed,
            Integer targetRuns,
            List<BattingRowDto> battingCard,
            List<BowlingRowDto> bowlingCard
    ) {}

    public record OverSummaryDto(
            int inningsNumber,
            int overNumber,
            int runs,
            int wickets,
            int cumulativeRuns
    ) {}

    public record MatchSummaryDto(
            String id,
            String title,
            String format,
            int oversLimit,
            String venue,
            Match.MatchStatus status,
            TeamDto teamA,
            TeamDto teamB,
            int currentInningsNumber,
            int nextSeq,
            String tossInfo,
            String resultSummary,
            String innings1Score,
            String innings1Overs,
            String innings2Score,
            String innings2Overs,
            String currentRunRate
    ) {}

    public record MatchDetailDto(
            String id,
            String title,
            String format,
            int oversLimit,
            String venue,
            Match.MatchStatus status,
            TeamDto teamA,
            TeamDto teamB,
            int currentInningsNumber,
            int nextSeq,
            String tossInfo,
            String resultSummary,
            List<InningsDto> innings,
            BattingRowDto currentStriker,
            BattingRowDto currentNonStriker,
            BowlingRowDto currentBowler,
            List<OverSummaryDto> overRunsChart,
            int predictionOpenOver,
            boolean predictionLocked
    ) {}

    public record BallDto(
            String type,
            Long id,
            String matchId,
            int seq,
            int inningsNumber,
            int overNumber,
            int ballInOver,
            String striker,
            String nonStriker,
            String bowler,
            int runsOffBat,
            int extraRuns,
            int totalBallRuns,
            Ball.ExtraType extraType,
            boolean legalDelivery,
            boolean wicket,
            String wicketType,
            String dismissedPlayer,
            String scoreSnapshot,
            String oversSnapshot,
            String runRate,
            String shortLabel,
            String commentary,
            Instant createdAt
    ) {}

    public record SimulateRequest(
            @Min(1) @Max(24) Integer count
    ) {}

    public record UpdateMatchStatusRequest(
            Match.MatchStatus status
    ) {}
}
