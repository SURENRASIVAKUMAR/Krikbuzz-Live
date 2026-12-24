package com.krikbuzz.live.simulator;

import com.krikbuzz.live.dto.MatchDtos.BallDto;
import com.krikbuzz.live.entity.*;
import com.krikbuzz.live.exception.ApiException;
import com.krikbuzz.live.repository.*;
import com.krikbuzz.live.service.MatchEventListener;
import com.krikbuzz.live.service.ScoreboardService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class CricketSimulatorEngine {

    private static final String[] WICKET_TYPES = {
            "Caught", "Bowled", "LBW", "Caught Behind", "Run Out"
    };

    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final BallRepository ballRepository;
    private final PlayerRepository playerRepository;
    private final CommentaryRepository commentaryRepository;
    private final InningsSummaryRepository inningsSummaryRepository;
    private final NotificationRepository notificationRepository;
    private final ScoreboardService scoreboardService;
    private final List<MatchEventListener> eventListeners;

    public CricketSimulatorEngine(
            MatchRepository matchRepository,
            InningsRepository inningsRepository,
            BallRepository ballRepository,
            PlayerRepository playerRepository,
            CommentaryRepository commentaryRepository,
            InningsSummaryRepository inningsSummaryRepository,
            NotificationRepository notificationRepository,
            ScoreboardService scoreboardService,
            List<MatchEventListener> eventListeners) {
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.ballRepository = ballRepository;
        this.playerRepository = playerRepository;
        this.commentaryRepository = commentaryRepository;
        this.inningsSummaryRepository = inningsSummaryRepository;
        this.notificationRepository = notificationRepository;
        this.scoreboardService = scoreboardService;
        this.eventListeners = eventListeners;
    }

    public record BallOutcome(
            int runsOffBat,
            int extraRuns,
            Ball.ExtraType extraType,
            boolean wicket,
            String wicketType,
            String shortLabel
    ) {}

    @Transactional
    public List<BallDto> simulateBalls(String matchId, int count) {
        List<BallDto> generated = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Match m = matchRepository.findByIdForUpdate(matchId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found: " + matchId));
            if (m.getStatus() == Match.MatchStatus.COMPLETED) {
                break;
            }
            generated.add(simulateSingleBallInternal(m, null));
        }
        return generated;
    }

    @Transactional
    public BallDto simulateSingleBall(String matchId) {
        Match match = matchRepository.findByIdForUpdate(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found: " + matchId));
        return simulateSingleBallInternal(match, null);
    }

    @Transactional
    public BallDto simulateSpecificOutcome(String matchId, BallOutcome outcome) {
        Match match = matchRepository.findByIdForUpdate(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found: " + matchId));
        return simulateSingleBallInternal(match, outcome);
    }

    private BallDto simulateSingleBallInternal(Match match, BallOutcome forcedOutcome) {
        if (match.getStatus() == Match.MatchStatus.UPCOMING) {
            match.setStatus(Match.MatchStatus.LIVE);
            if (match.getStartedAt() == null) {
                match.setStartedAt(Instant.now());
            }
        }
        if (match.getStatus() == Match.MatchStatus.COMPLETED) {
            throw new ApiException(HttpStatus.CONFLICT, "Match is already completed");
        }

        Innings innings = inningsRepository.findByMatchIdAndInningsNumber(
                        match.getId(), match.getCurrentInningsNumber())
                .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Active innings missing"));

        if (innings.isCompleted()) {
            throw new ApiException(HttpStatus.CONFLICT, "Current innings is already completed");
        }

        List<Player> battingSquad = playerRepository.findByTeamIdOrderByBattingOrderAsc(innings.getBattingTeam().getId());
        List<Player> bowlingSquad = playerRepository.findByTeamIdOrderByBattingOrderAsc(innings.getBowlingTeam().getId());
        List<Ball> innBalls = ballRepository.findByMatchIdAndInningsNumberOrderBySeqAsc(
                match.getId(), innings.getInningsNumber());

        ScoreboardService.CreaseState crease = scoreboardService.resolveCreaseState(battingSquad, innBalls, false);
        Player striker = crease.striker();
        Player nonStriker = crease.nonStriker();

        int legalBefore = innings.getLegalBalls();
        int overNumber = (legalBefore / 6) + 1;

        List<Player> bowlers = bowlingSquad.stream()
                .filter(p -> p.getRole() == Player.PlayerRole.BOWLER || p.getRole() == Player.PlayerRole.ALL_ROUNDER)
                .toList();
        if (bowlers.isEmpty()) {
            bowlers = bowlingSquad;
        }
        Player bowler = bowlers.get((overNumber - 1) % bowlers.size());

        BallOutcome outcome = forcedOutcome != null ? forcedOutcome : generateRealisticOutcome();

        boolean legalDelivery = outcome.extraType() != Ball.ExtraType.WIDE
                && outcome.extraType() != Ball.ExtraType.NO_BALL;

        int newLegalBalls = legalBefore + (legalDelivery ? 1 : 0);
        int ballInOver = legalDelivery
                ? ((newLegalBalls - 1) % 6) + 1
                : (legalBefore % 6) + 1;

        int totalBallRuns = outcome.runsOffBat() + outcome.extraRuns();

        // Update innings totals accurately
        innings.setTotalRuns(innings.getTotalRuns() + totalBallRuns);
        innings.setLegalBalls(newLegalBalls);
        innings.setExtras(innings.getExtras() + outcome.extraRuns());
        switch (outcome.extraType()) {
            case WIDE -> innings.setWides(innings.getWides() + outcome.extraRuns());
            case NO_BALL -> innings.setNoBalls(innings.getNoBalls() + outcome.extraRuns());
            case BYE -> innings.setByes(innings.getByes() + outcome.extraRuns());
            case LEG_BYE -> innings.setLegByes(innings.getLegByes() + outcome.extraRuns());
            case NONE -> {}
        }
        if (outcome.wicket()) {
            innings.setWickets(innings.getWickets() + 1);
        }

        String scoreSnapshot = innings.getTotalRuns() + "/" + innings.getWickets();
        String oversSnapshot = ScoreboardService.formatOvers(newLegalBalls);

        int seq = match.getNextSeq();
        match.setNextSeq(seq + 1);
        match.setUpdatedAt(Instant.now());

        Ball ball = new Ball();
        ball.setMatch(match);
        ball.setInnings(innings);
        ball.setInningsNumber(innings.getInningsNumber());
        ball.setSeq(seq);
        ball.setOverNumber(overNumber);
        ball.setBallInOver(ballInOver);
        ball.setStriker(striker);
        ball.setNonStriker(nonStriker);
        ball.setBowler(bowler);
        ball.setRunsOffBat(outcome.runsOffBat());
        ball.setExtraRuns(outcome.extraRuns());
        ball.setTotalBallRuns(totalBallRuns);
        ball.setExtraType(outcome.extraType());
        ball.setLegalDelivery(legalDelivery);
        ball.setWicket(outcome.wicket());
        ball.setWicketType(outcome.wicket() ? outcome.wicketType() : null);
        ball.setDismissedPlayer(outcome.wicket() ? striker : null);
        ball.setScoreSnapshot(scoreSnapshot);
        ball.setOversSnapshot(oversSnapshot);
        ball.setShortLabel(outcome.shortLabel());

        Ball savedBall = ballRepository.save(ball);

        boolean overJustCompleted = legalDelivery && (newLegalBalls % 6 == 0);
        int completedOverRuns = 0;
        if (overJustCompleted) {
            completedOverRuns = ballRepository
                    .findByMatchIdAndInningsNumberAndOverNumberOrderBySeqAsc(
                            match.getId(), innings.getInningsNumber(), overNumber)
                    .stream()
                    .mapToInt(Ball::getTotalBallRuns)
                    .sum();
        }

        boolean inningsEnded = innings.getWickets() >= 10
                || newLegalBalls >= match.getOversLimit() * 6
                || (innings.getTargetRuns() != null && innings.getTotalRuns() >= innings.getTargetRuns());

        if (inningsEnded) {
            innings.setCompleted(true);
            if (innings.getInningsNumber() == 1) {
                Innings secondInnings = new Innings();
                secondInnings.setMatch(match);
                secondInnings.setInningsNumber(2);
                secondInnings.setBattingTeam(match.getTeamB());
                secondInnings.setBowlingTeam(match.getTeamA());
                secondInnings.setTargetRuns(innings.getTotalRuns() + 1);
                inningsRepository.save(secondInnings);
                match.setCurrentInningsNumber(2);
            } else {
                match.setStatus(Match.MatchStatus.COMPLETED);
                match.setResultSummary(buildResultSummary(match, innings));
            }
        }

        inningsRepository.save(innings);
        matchRepository.save(match);

        if (savedBall.isWicket()) {
            Notification wicketNotif = new Notification();
            wicketNotif.setMatchId(match.getId());
            wicketNotif.setTitle("WICKET! " + striker.getName());
            wicketNotif.setMessage(outcome.wicketType() + " b " + bowler.getName() + " • " + scoreSnapshot);
            wicketNotif.setType(Notification.NotificationType.WICKET);
            notificationRepository.save(wicketNotif);
        }

        BallDto dto = scoreboardService.toBallDto(savedBall, innings, null);
        boolean finalOverCompleted = overJustCompleted;
        int finalOverRuns = completedOverRuns;
        boolean finalInningsEnded = inningsEnded;
        Innings completedInningsRef = innings;

        dispatchAfterCommit(() -> {
            for (MatchEventListener listener : eventListeners) {
                listener.onBallCommitted(dto);
                if (finalOverCompleted) {
                    listener.onOverCompleted(match.getId(), innings.getInningsNumber(), overNumber, finalOverRuns);
                }
                if (finalInningsEnded) {
                    listener.onInningsCompleted(match.getId(), completedInningsRef);
                }
            }
        });

        return dto;
    }

    @Transactional
    public void resetMatchForLoop(String matchId) {
        Match match = matchRepository.findByIdForUpdate(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found: " + matchId));

        // Clean dependent match records while preserving strictly monotonic nextSeq
        commentaryRepository.deleteByMatchId(matchId);
        inningsSummaryRepository.deleteByMatchId(matchId);
        ballRepository.deleteByMatchId(matchId);

        List<Innings> existingInnings = inningsRepository.findByMatchIdOrderByInningsNumberAsc(matchId);
        inningsRepository.deleteAll(existingInnings);
        inningsRepository.flush();

        Innings inn1 = new Innings();
        inn1.setMatch(match);
        inn1.setInningsNumber(1);
        inn1.setBattingTeam(match.getTeamA());
        inn1.setBowlingTeam(match.getTeamB());
        inningsRepository.save(inn1);

        match.setStatus(Match.MatchStatus.LIVE);
        match.setCurrentInningsNumber(1);
        match.setResultSummary(null);
        match.setStartedAt(Instant.now());
        match.setUpdatedAt(Instant.now());
        matchRepository.save(match);

        dispatchAfterCommit(() -> {
            for (MatchEventListener listener : eventListeners) {
                listener.onMatchReset(matchId);
            }
        });
    }

    private String buildResultSummary(Match match, Innings secondInnings) {
        Innings firstInnings = inningsRepository.findByMatchIdAndInningsNumber(match.getId(), 1).orElse(null);
        if (firstInnings == null) return "Match completed";

        int target = firstInnings.getTotalRuns() + 1;
        if (secondInnings.getTotalRuns() >= target) {
            int wicketsLeft = Math.max(1, 10 - secondInnings.getWickets());
            return secondInnings.getBattingTeam().getName() + " won by " + wicketsLeft + " wicket(s)";
        } else if (secondInnings.getTotalRuns() == firstInnings.getTotalRuns()) {
            return "Match Tied";
        } else {
            int margin = firstInnings.getTotalRuns() - secondInnings.getTotalRuns();
            return firstInnings.getBattingTeam().getName() + " won by " + margin + " run(s)";
        }
    }

    private BallOutcome generateRealisticOutcome() {
        int roll = ThreadLocalRandom.current().nextInt(100);
        if (roll < 28) {
            return new BallOutcome(0, 0, Ball.ExtraType.NONE, false, null, "0");
        } else if (roll < 58) {
            return new BallOutcome(1, 0, Ball.ExtraType.NONE, false, null, "1");
        } else if (roll < 69) {
            return new BallOutcome(2, 0, Ball.ExtraType.NONE, false, null, "2");
        } else if (roll < 72) {
            return new BallOutcome(3, 0, Ball.ExtraType.NONE, false, null, "3");
        } else if (roll < 83) {
            return new BallOutcome(4, 0, Ball.ExtraType.NONE, false, null, "4");
        } else if (roll < 89) {
            return new BallOutcome(6, 0, Ball.ExtraType.NONE, false, null, "6");
        } else if (roll < 93) {
            String wType = WICKET_TYPES[ThreadLocalRandom.current().nextInt(WICKET_TYPES.length)];
            return new BallOutcome(0, 0, Ball.ExtraType.NONE, true, wType, "W");
        } else if (roll < 96) {
            return new BallOutcome(0, 1, Ball.ExtraType.WIDE, false, null, "1wd");
        } else if (roll < 98) {
            int nbBat = ThreadLocalRandom.current().nextBoolean() ? 1 : 4;
            return new BallOutcome(nbBat, 1, Ball.ExtraType.NO_BALL, false, null, (1 + nbBat) + "nb");
        } else if (roll < 99) {
            return new BallOutcome(0, 1, Ball.ExtraType.LEG_BYE, false, null, "1lb");
        } else {
            return new BallOutcome(0, 1, Ball.ExtraType.BYE, false, null, "1b");
        }
    }

    private void dispatchAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}
