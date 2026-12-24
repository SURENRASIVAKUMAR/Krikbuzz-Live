package com.krikbuzz.live.dto;

import java.util.List;

public final class AnalyticsDtos {

    private AnalyticsDtos() {}

    public record WinProbabilityPointDto(
            int seq,
            int inningsNumber,
            int overNumber,
            String oversSnapshot,
            String scoreSnapshot,
            double teamAWinPct,
            double teamBWinPct,
            int momentumScore,
            String eventTag,
            String explanation,
            String source
    ) {}

    public record WinProbabilityResponse(
            String matchId,
            String teamACode,
            String teamAName,
            String teamBCode,
            String teamBName,
            double teamAWinPct,
            double teamBWinPct,
            int momentumScore,
            String latestExplanation,
            String latestSource,
            boolean heuristicModel,
            String methodologyNote,
            List<WinProbabilityPointDto> timeline
    ) {}

    public record BatterContributionDto(
            String name,
            int runs,
            int balls
    ) {}

    public record PartnershipDto(
            int standNumber,
            int runs,
            int balls,
            int extras,
            boolean active,
            BatterContributionDto batterOne,
            BatterContributionDto batterTwo
    ) {}

    public record ShotDeliveryDto(
            int seq,
            String oversSnapshot,
            String striker,
            String bowler,
            int runsOffBat,
            int totalBallRuns,
            String extraType,
            boolean wicket,
            String shortLabel,
            String outcomeZone
    ) {}

    public record BattingBreakdownResponse(
            String matchId,
            int inningsNumber,
            boolean shotCoordinatesAvailable,
            String trackingDisclosure,
            PartnershipDto currentPartnership,
            List<PartnershipDto> partnerships,
            int dotBalls,
            int ones,
            int twos,
            int threes,
            int fours,
            int sixes,
            int extrasCount,
            int wides,
            int noBalls,
            int byes,
            int legByes,
            int totalDeliveries,
            List<String> batters,
            List<ShotDeliveryDto> deliveries
    ) {}
}
