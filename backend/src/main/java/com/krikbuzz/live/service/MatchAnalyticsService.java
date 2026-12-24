package com.krikbuzz.live.service;

import com.krikbuzz.live.dto.AnalyticsDtos.*;
import com.krikbuzz.live.entity.*;
import com.krikbuzz.live.exception.ApiException;
import com.krikbuzz.live.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class MatchAnalyticsService {

    private static final String TRACKING_DISCLOSURE =
            "Ball-by-ball XY shot coordinates are not recorded in the existing MySQL schema. Radial visualization maps deterministic outcome zones (Dot, Singles/Doubles, Fours, Sixes, Extras) strictly from persisted delivery records.";

    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final BallRepository ballRepository;

    public MatchAnalyticsService(
            MatchRepository matchRepository,
            InningsRepository inningsRepository,
            BallRepository ballRepository) {
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.ballRepository = ballRepository;
    }

    @Transactional(readOnly = true)
    public BattingBreakdownResponse getBattingBreakdown(String matchId, Integer inningsNumberParam) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found: " + matchId));

        int inningsNumber = inningsNumberParam != null ? inningsNumberParam : match.getCurrentInningsNumber();
        Innings inn = inningsRepository.findByMatchIdAndInningsNumber(matchId, inningsNumber)
                .orElseGet(() -> inningsRepository.findByMatchIdOrderByInningsNumberAsc(matchId)
                        .stream().findFirst().orElse(null));

        if (inn == null) {
            return new BattingBreakdownResponse(
                    matchId, inningsNumber, false, TRACKING_DISCLOSURE,
                    null, List.of(), 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
                    List.of(), List.of()
            );
        }

        List<Ball> innBalls = ballRepository.findByMatchIdAndInningsNumberOrderBySeqAsc(
                matchId, inn.getInningsNumber());

        int dots = 0, ones = 0, twos = 0, threes = 0, fours = 0, sixes = 0;
        int extrasCount = 0, wides = 0, noBalls = 0, byes = 0, legByes = 0;
        Set<String> batterNames = new LinkedHashSet<>();
        List<ShotDeliveryDto> deliveries = new ArrayList<>();

        // Partnership tracking state resetting on every wicket
        List<PartnershipDto> partnerships = new ArrayList<>();
        int standNumber = 1;
        int standRuns = 0;
        int standBalls = 0;
        int standExtras = 0;
        Map<String, int[]> pairStats = new LinkedHashMap<>();

        for (Ball b : innBalls) {
            String striker = b.getStriker().getName();
            String nonStriker = b.getNonStriker().getName();
            batterNames.add(striker);
            batterNames.add(nonStriker);

            pairStats.putIfAbsent(striker, new int[]{0, 0});
            pairStats.putIfAbsent(nonStriker, new int[]{0, 0});

            standRuns += b.getTotalBallRuns();
            if (b.getExtraType() != Ball.ExtraType.WIDE) {
                standBalls += 1;
                pairStats.get(striker)[1] += 1;
            }
            pairStats.get(striker)[0] += b.getRunsOffBat();
            standExtras += b.getExtraRuns();

            String zone;
            if (b.isWicket()) {
                zone = "WICKET";
            } else if (b.getExtraType() != Ball.ExtraType.NONE && b.getRunsOffBat() == 0) {
                zone = "EXTRA";
            } else if (b.getRunsOffBat() == 6) {
                zone = "SIX";
            } else if (b.getRunsOffBat() == 4) {
                zone = "FOUR";
            } else if (b.getRunsOffBat() > 0) {
                zone = "RUNNING";
            } else {
                zone = "DOT";
            }

            if (b.getExtraType() != Ball.ExtraType.NONE) {
                extrasCount++;
                switch (b.getExtraType()) {
                    case WIDE -> wides += b.getExtraRuns();
                    case NO_BALL -> noBalls += b.getExtraRuns();
                    case BYE -> byes += b.getExtraRuns();
                    case LEG_BYE -> legByes += b.getExtraRuns();
                    case NONE -> {}
                }
            }

            if (b.getExtraType() == Ball.ExtraType.NONE) {
                switch (b.getRunsOffBat()) {
                    case 0 -> { if (!b.isWicket()) dots++; }
                    case 1 -> ones++;
                    case 2 -> twos++;
                    case 3 -> threes++;
                    case 4 -> fours++;
                    case 6 -> sixes++;
                    default -> {}
                }
            } else if (b.getRunsOffBat() == 4) {
                fours++;
            } else if (b.getRunsOffBat() == 6) {
                sixes++;
            }

            deliveries.add(new ShotDeliveryDto(
                    b.getSeq(),
                    b.getOversSnapshot(),
                    striker,
                    b.getBowler().getName(),
                    b.getRunsOffBat(),
                    b.getTotalBallRuns(),
                    b.getExtraType().name(),
                    b.isWicket(),
                    b.getShortLabel(),
                    zone
            ));

            if (b.isWicket()) {
                partnerships.add(buildPartnershipDto(standNumber, standRuns, standBalls, standExtras, false, pairStats));
                standNumber++;
                standRuns = 0;
                standBalls = 0;
                standExtras = 0;
                pairStats.clear();
            }
        }

        PartnershipDto currentPartnership = null;
        if (!innBalls.isEmpty() && !inn.isCompleted()) {
            currentPartnership = buildPartnershipDto(standNumber, standRuns, standBalls, standExtras, true, pairStats);
            // If wicket fell on the very last delivery, pairStats was cleared; still expose 0/0 new partnership
            if (currentPartnership.batterOne() == null) {
                Ball last = innBalls.get(innBalls.size() - 1);
                currentPartnership = new PartnershipDto(
                        standNumber, 0, 0, 0, true,
                        new BatterContributionDto(last.getNonStriker().getName(), 0, 0),
                        new BatterContributionDto("New Batter", 0, 0)
                );
            }
            partnerships.add(currentPartnership);
        }

        return new BattingBreakdownResponse(
                matchId,
                inn.getInningsNumber(),
                false,
                TRACKING_DISCLOSURE,
                currentPartnership,
                partnerships,
                dots,
                ones,
                twos,
                threes,
                fours,
                sixes,
                extrasCount,
                wides,
                noBalls,
                byes,
                legByes,
                innBalls.size(),
                new ArrayList<>(batterNames),
                deliveries
        );
    }

    private PartnershipDto buildPartnershipDto(
            int standNumber, int runs, int balls, int extras, boolean active, Map<String, int[]> pairStats) {
        List<Map.Entry<String, int[]>> entries = new ArrayList<>(pairStats.entrySet());
        BatterContributionDto b1 = entries.size() > 0
                ? new BatterContributionDto(entries.get(0).getKey(), entries.get(0).getValue()[0], entries.get(0).getValue()[1])
                : null;
        BatterContributionDto b2 = entries.size() > 1
                ? new BatterContributionDto(entries.get(1).getKey(), entries.get(1).getValue()[0], entries.get(1).getValue()[1])
                : null;
        return new PartnershipDto(standNumber, runs, balls, extras, active, b1, b2);
    }
}
