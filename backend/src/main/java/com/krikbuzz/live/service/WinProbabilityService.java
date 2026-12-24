package com.krikbuzz.live.service;

import com.krikbuzz.live.ai.GeminiClient;
import com.krikbuzz.live.dto.AnalyticsDtos.*;
import com.krikbuzz.live.dto.MatchDtos.BallDto;
import com.krikbuzz.live.entity.*;
import com.krikbuzz.live.exception.ApiException;
import com.krikbuzz.live.repository.*;
import com.krikbuzz.live.websocket.MatchWebSocketHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.*;

@Service
public class WinProbabilityService implements MatchEventListener {

    private static final Logger log = LoggerFactory.getLogger(WinProbabilityService.class);
    private static final String METHODOLOGY_NOTE =
            "Heuristic real-time estimate derived from runs, target/RRR, wickets in hand, balls remaining, and recent over momentum (non-ML heuristic model).";

    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final BallRepository ballRepository;
    private final WinProbabilitySnapshotRepository snapshotRepository;
    private final GeminiClient geminiClient;
    private final MatchWebSocketHandler webSocketHandler;
    private final TransactionTemplate transactionTemplate;

    public WinProbabilityService(
            MatchRepository matchRepository,
            InningsRepository inningsRepository,
            BallRepository ballRepository,
            WinProbabilitySnapshotRepository snapshotRepository,
            GeminiClient geminiClient,
            MatchWebSocketHandler webSocketHandler,
            TransactionTemplate transactionTemplate) {
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.ballRepository = ballRepository;
        this.snapshotRepository = snapshotRepository;
        this.geminiClient = geminiClient;
        this.webSocketHandler = webSocketHandler;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    @Async("aiTaskExecutor")
    public void onBallCommitted(BallDto ballDto) {
        try {
            processBallProbability(ballDto);
        } catch (Exception ex) {
            log.warn("Win probability update failed safely for seq {}: {}", ballDto.seq(), ex.getMessage());
        }
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onMatchReset(String matchId) {
        TransactionTemplate freshTx = new TransactionTemplate(transactionTemplate.getTransactionManager());
        freshTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        freshTx.executeWithoutResult(status -> snapshotRepository.deleteByMatchId(matchId));
    }

    public WinProbabilityResponse getWinProbability(String matchId) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found: " + matchId));

        List<WinProbabilitySnapshot> persisted = snapshotRepository.findByMatchIdOrderBySeqAsc(matchId);
        List<WinProbabilityPointDto> timeline;

        if (!persisted.isEmpty()) {
            timeline = persisted.stream()
                    .map(s -> new WinProbabilityPointDto(
                            s.getSeq(),
                            s.getInningsNumber(),
                            s.getOverNumber(),
                            s.getOversSnapshot(),
                            s.getScoreSnapshot(),
                            s.getTeamAWinPct(),
                            s.getTeamBWinPct(),
                            s.getMomentumScore(),
                            s.getEventTag(),
                            s.getExplanation(),
                            s.getSource()
                    ))
                    .toList();
        } else {
            timeline = computeHeuristicTimelineFromBalls(match);
        }

        double aPct = 50.0;
        double bPct = 50.0;
        int momentum = 0;
        String explanation = match.getTossInfo() != null && !match.getTossInfo().isBlank()
                ? match.getTossInfo() + " Match opening evenly balanced."
                : "Both sides start level at 50% heuristic win probability.";
        String source = "HEURISTIC";

        if (!timeline.isEmpty()) {
            WinProbabilityPointDto latest = timeline.get(timeline.size() - 1);
            aPct = latest.teamAWinPct();
            bPct = latest.teamBWinPct();
            momentum = latest.momentumScore();
            if (latest.explanation() != null && !latest.explanation().isBlank()) {
                explanation = latest.explanation();
            }
            source = latest.source() != null ? latest.source() : "HEURISTIC";
        }

        return new WinProbabilityResponse(
                match.getId(),
                match.getTeamA().getCode(),
                match.getTeamA().getName(),
                match.getTeamB().getCode(),
                match.getTeamB().getName(),
                aPct,
                bPct,
                momentum,
                explanation,
                source,
                true,
                METHODOLOGY_NOTE,
                timeline
        );
    }

    private void processBallProbability(BallDto ballDto) {
        Match match = matchRepository.findById(ballDto.matchId()).orElse(null);
        if (match == null) return;

        List<Innings> inningsList = inningsRepository.findByMatchIdOrderByInningsNumberAsc(match.getId());
        Innings inn = inningsList.stream()
                .filter(i -> i.getInningsNumber() == ballDto.inningsNumber())
                .findFirst()
                .orElse(null);
        if (inn == null) return;

        List<Ball> innBalls = ballRepository.findByMatchIdAndInningsNumberOrderBySeqAsc(
                match.getId(), ballDto.inningsNumber());

        int totalRuns = 0;
        int wickets = 0;
        int legalBalls = 0;
        List<Ball> upToBall = new ArrayList<>();
        for (Ball b : innBalls) {
            if (b.getSeq() <= ballDto.seq()) {
                upToBall.add(b);
                totalRuns += b.getTotalBallRuns();
                if (b.isLegalDelivery()) legalBalls++;
                if (b.isWicket()) wickets++;
            }
        }

        CalcResult calc = calculateHeuristic(
                match, inn.getInningsNumber(), inn.getTargetRuns(), totalRuns, wickets, legalBalls, upToBall);

        Optional<WinProbabilitySnapshot> prevOpt = snapshotRepository.findTopByMatchIdOrderBySeqDesc(match.getId());
        double delta = prevOpt.map(p -> Math.abs(calc.teamAWinPct - p.getTeamAWinPct())).orElse(0.0);

        String eventTag = resolveEventTag(ballDto, upToBall);
        boolean keyMoment = !"NONE".equals(eventTag) || delta >= 4.0;

        String prevOverTeam = inn.getInningsNumber() == 1 ? match.getTeamA().getName() : match.getTeamB().getName();
        String otherTeam = inn.getInningsNumber() == 1 ? match.getTeamB().getName() : match.getTeamA().getName();
        double battingPct = inn.getInningsNumber() == 1 ? calc.teamAWinPct : calc.teamBWinPct;

        String explanation = buildFallbackExplanation(
                prevOverTeam, otherTeam, battingPct, ballDto, eventTag, upToBall);
        String source = "HEURISTIC";

        if (keyMoment && geminiClient.isConfigured()) {
            String prompt = """
                    You are a live cricket broadcast analyst.
                    Write ONE sharp factual sentence (max 22 words) explaining why win probability shifted.
                    Use ONLY these verified match figures—do NOT invent any other score, over, or player:
                    - Batting Team: %s (Current heuristic win probability: %.1f%%)
                    - Bowling Team: %s (Current heuristic win probability: %.1f%%)
                    - Score: %s in %s overs (Innings %d)
                    - Delivery: %s (%s to %s)
                    - Target: %s
                    """.formatted(
                    prevOverTeam,
                    battingPct,
                    otherTeam,
                    100.0 - battingPct,
                    ballDto.scoreSnapshot(),
                    ballDto.oversSnapshot(),
                    ballDto.inningsNumber(),
                    ballDto.shortLabel(),
                    ballDto.bowler(),
                    ballDto.striker(),
                    inn.getTargetRuns() != null ? String.valueOf(inn.getTargetRuns()) : "Setting first innings total"
            );
            Optional<String> aiText = geminiClient.generateText(prompt, 0.3, 64);
            if (aiText.isPresent()) {
                explanation = aiText.get().replace("\n", " ").trim();
                if (explanation.length() > 480) explanation = explanation.substring(0, 480);
                source = "GEMINI";
            }
        }

        String finalExplanation = explanation;
        String finalSource = source;

        WinProbabilitySnapshot saved = transactionTemplate.execute(status -> {
            if (snapshotRepository.findByMatchIdAndSeq(match.getId(), ballDto.seq()).isPresent()) {
                return null;
            }
            WinProbabilitySnapshot snap = new WinProbabilitySnapshot();
            snap.setMatchId(match.getId());
            snap.setSeq(ballDto.seq());
            snap.setInningsNumber(ballDto.inningsNumber());
            snap.setOverNumber(ballDto.overNumber());
            snap.setOversSnapshot(ballDto.oversSnapshot());
            snap.setScoreSnapshot(ballDto.scoreSnapshot());
            snap.setTeamAWinPct(calc.teamAWinPct);
            snap.setTeamBWinPct(calc.teamBWinPct);
            snap.setMomentumScore(calc.momentumScore);
            snap.setEventTag(eventTag);
            snap.setExplanation(finalExplanation);
            snap.setSource(finalSource);
            return snapshotRepository.save(snap);
        });

        if (saved != null) {
            webSocketHandler.broadcastEvent(match.getId(), Map.of(
                    "type", "win_probability",
                    "matchId", match.getId(),
                    "seq", saved.getSeq(),
                    "teamAWinPct", saved.getTeamAWinPct(),
                    "teamBWinPct", saved.getTeamBWinPct(),
                    "momentumScore", saved.getMomentumScore(),
                    "eventTag", saved.getEventTag(),
                    "explanation", saved.getExplanation(),
                    "source", saved.getSource(),
                    "point", new WinProbabilityPointDto(
                            saved.getSeq(),
                            saved.getInningsNumber(),
                            saved.getOverNumber(),
                            saved.getOversSnapshot(),
                            saved.getScoreSnapshot(),
                            saved.getTeamAWinPct(),
                            saved.getTeamBWinPct(),
                            saved.getMomentumScore(),
                            saved.getEventTag(),
                            saved.getExplanation(),
                            saved.getSource()
                    )
            ));
        }
    }

    private List<WinProbabilityPointDto> computeHeuristicTimelineFromBalls(Match match) {
        List<Ball> allBalls = ballRepository.findByMatchIdOrderBySeqAsc(match.getId());
        if (allBalls.isEmpty()) return List.of();

        List<Innings> inningsList = inningsRepository.findByMatchIdOrderByInningsNumberAsc(match.getId());
        List<WinProbabilityPointDto> points = new ArrayList<>();

        Map<Integer, List<Ball>> byInnings = new HashMap<>();
        int runsInn1 = 0, wktInn1 = 0, legInn1 = 0;
        int runsInn2 = 0, wktInn2 = 0, legInn2 = 0;

        for (Ball b : allBalls) {
            List<Ball> innSoFar = byInnings.computeIfAbsent(b.getInningsNumber(), k -> new ArrayList<>());
            innSoFar.add(b);
            Innings inn = inningsList.stream()
                    .filter(i -> i.getInningsNumber() == b.getInningsNumber())
                    .findFirst().orElse(null);

            int r, w, l;
            if (b.getInningsNumber() == 1) {
                runsInn1 += b.getTotalBallRuns();
                if (b.isWicket()) wktInn1++;
                if (b.isLegalDelivery()) legInn1++;
                r = runsInn1; w = wktInn1; l = legInn1;
            } else {
                runsInn2 += b.getTotalBallRuns();
                if (b.isWicket()) wktInn2++;
                if (b.isLegalDelivery()) legInn2++;
                r = runsInn2; w = wktInn2; l = legInn2;
            }

            CalcResult calc = calculateHeuristic(
                    match, b.getInningsNumber(), inn != null ? inn.getTargetRuns() : null, r, w, l, innSoFar);
            String eventTag = b.isWicket() ? "WICKET" : (b.getRunsOffBat() == 6 ? "SIX" : (b.getRunsOffBat() == 4 ? "FOUR" : "NONE"));
            BallDto dto = new BallDto("ball", b.getId(), match.getId(), b.getSeq(), b.getInningsNumber(),
                    b.getOverNumber(), b.getBallInOver(), b.getStriker().getName(), b.getNonStriker().getName(),
                    b.getBowler().getName(), b.getRunsOffBat(), b.getExtraRuns(), b.getTotalBallRuns(),
                    b.getExtraType(), b.isLegalDelivery(), b.isWicket(), b.getWicketType(), null,
                    b.getScoreSnapshot(), b.getOversSnapshot(), "0.00", b.getShortLabel(), null, b.getCreatedAt());

            String teamBat = b.getInningsNumber() == 1 ? match.getTeamA().getName() : match.getTeamB().getName();
            String teamBowl = b.getInningsNumber() == 1 ? match.getTeamB().getName() : match.getTeamA().getName();
            double batPct = b.getInningsNumber() == 1 ? calc.teamAWinPct : calc.teamBWinPct;

            points.add(new WinProbabilityPointDto(
                    b.getSeq(), b.getInningsNumber(), b.getOverNumber(), b.getOversSnapshot(),
                    b.getScoreSnapshot(), calc.teamAWinPct, calc.teamBWinPct, calc.momentumScore,
                    eventTag, buildFallbackExplanation(teamBat, teamBowl, batPct, dto, eventTag, innSoFar), "HEURISTIC"
            ));
        }
        return points;
    }

    private CalcResult calculateHeuristic(
            Match match, int inningsNum, Integer targetRuns, int runs, int wickets, int legalBalls, List<Ball> innBalls) {
        int totalMatchBalls = Math.max(6, match.getOversLimit() * 6);
        int recentRuns = 0;
        int recentWickets = 0;
        int recentWindow = Math.min(12, innBalls.size());
        for (int i = innBalls.size() - recentWindow; i < innBalls.size(); i++) {
            Ball b = innBalls.get(i);
            recentRuns += b.getTotalBallRuns();
            if (b.isWicket()) recentWickets++;
        }

        double crr = legalBalls > 0 ? (runs * 6.0) / legalBalls : 8.0;
        double battingWinPct;

        if (inningsNum == 1 || targetRuns == null) {
            double parRate = 8.4;
            double rateDelta = crr - parRate;
            double wicketEdge = (3 - wickets) * 2.4;
            double recentBoost = ((recentRuns * 6.0 / Math.max(1, recentWindow)) - 8.5) * 1.15;
            double raw = 50.0 + (rateDelta * 4.1) + wicketEdge + recentBoost - (wickets >= 7 ? 14.0 : 0.0);
            battingWinPct = Math.max(8.0, Math.min(92.0, raw));
        } else {
            int runsNeeded = targetRuns - runs;
            int ballsLeft = totalMatchBalls - legalBalls;
            if (runsNeeded <= 0) {
                battingWinPct = 100.0;
            } else if (wickets >= 10 || ballsLeft <= 0) {
                battingWinPct = 0.0;
            } else {
                double rrr = (runsNeeded * 6.0) / ballsLeft;
                double rrrDiff = crr - rrr;
                double wicketsInHandBonus = (10 - wickets - 5) * 4.2;
                double pressurePenalty = Math.max(0.0, rrr - 11.0) * 3.5;
                double raw = 50.0 + (rrrDiff * 6.2) + wicketsInHandBonus - pressurePenalty;
                battingWinPct = Math.max(3.0, Math.min(97.0, raw));
            }
        }

        double teamAPct = roundOne(inningsNum == 1 ? battingWinPct : (100.0 - battingWinPct));
        double teamBPct = roundOne(100.0 - teamAPct);

        // Momentum (-100 to +100 relative to batting side)
        double m = (recentRuns - recentWindow * 1.35) * 4.8 - (recentWickets * 26.0);
        int momentum = (int) Math.max(-100, Math.min(100, Math.round(inningsNum == 1 ? m : -m)));

        return new CalcResult(teamAPct, teamBPct, momentum);
    }

    private String resolveEventTag(BallDto ballDto, List<Ball> innBalls) {
        if (ballDto.wicket()) return "WICKET";
        if (ballDto.runsOffBat() == 6) return "SIX";
        if (ballDto.runsOffBat() == 4) return "FOUR";
        if (ballDto.legalDelivery() && ballDto.ballInOver() == 6) {
            int overRuns = innBalls.stream()
                    .filter(b -> b.getOverNumber() == ballDto.overNumber())
                    .mapToInt(Ball::getTotalBallRuns)
                    .sum();
            if (overRuns >= 12) return "BIG_OVER";
        }
        return "NONE";
    }

    private String buildFallbackExplanation(
            String batTeam, String bowlTeam, double batWinPct, BallDto ballDto, String eventTag, List<Ball> innBalls) {
        if ("WICKET".equals(eventTag)) {
            return String.format(Locale.US, "%s struck with %s falling at %s (%s ov) — momentum tilts toward %s.",
                    bowlTeam, ballDto.striker(), ballDto.scoreSnapshot(), ballDto.oversSnapshot(), bowlTeam);
        }
        if ("SIX".equals(eventTag)) {
            return String.format(Locale.US, "%s blasted a six off %s, lifting %s to %.1f%% heuristic win probability.",
                    ballDto.striker(), ballDto.bowler(), batTeam, batWinPct);
        }
        if ("FOUR".equals(eventTag)) {
            return String.format(Locale.US, "%s found the rope off %s; %s reach %s (%s ov).",
                    ballDto.striker(), ballDto.bowler(), batTeam, ballDto.scoreSnapshot(), ballDto.oversSnapshot());
        }
        if ("BIG_OVER".equals(eventTag)) {
            int overRuns = innBalls.stream()
                    .filter(b -> b.getOverNumber() == ballDto.overNumber())
                    .mapToInt(Ball::getTotalBallRuns)
                    .sum();
            return String.format(Locale.US, "%s gained momentum after scoring %d runs in over %d.",
                    batTeam, overRuns, ballDto.overNumber());
        }
        return String.format(Locale.US, "Steady progress at %s (%s ov) — %s hold %.1f%% vs %s %.1f%%.",
                ballDto.scoreSnapshot(), ballDto.oversSnapshot(), batTeam, batWinPct, bowlTeam, 100.0 - batWinPct);
    }

    private double roundOne(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private record CalcResult(double teamAWinPct, double teamBWinPct, int momentumScore) {}
}
