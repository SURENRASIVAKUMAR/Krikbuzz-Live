package com.krikbuzz.live.service;

import com.krikbuzz.live.dto.PredictionDtos.*;
import com.krikbuzz.live.entity.*;
import com.krikbuzz.live.exception.ApiException;
import com.krikbuzz.live.repository.*;
import com.krikbuzz.live.websocket.MatchWebSocketHandler;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class PredictionService implements MatchEventListener {

    private final PredictionRepository predictionRepository;
    private final PredictionScoreRepository predictionScoreRepository;
    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final BallRepository ballRepository;
    private final UserRepository userRepository;
    private final MatchWebSocketHandler webSocketHandler;

    public PredictionService(
            PredictionRepository predictionRepository,
            PredictionScoreRepository predictionScoreRepository,
            MatchRepository matchRepository,
            InningsRepository inningsRepository,
            BallRepository ballRepository,
            UserRepository userRepository,
            MatchWebSocketHandler webSocketHandler) {
        this.predictionRepository = predictionRepository;
        this.predictionScoreRepository = predictionScoreRepository;
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.ballRepository = ballRepository;
        this.userRepository = userRepository;
        this.webSocketHandler = webSocketHandler;
    }

    @Transactional
    public PredictionDto submitPrediction(String matchId, Long userId, CreatePredictionRequest request) {
        Match match = matchRepository.findByIdForUpdate(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found: " + matchId));

        if (match.getStatus() == Match.MatchStatus.COMPLETED) {
            throw new ApiException(HttpStatus.CONFLICT, "Match is already completed");
        }

        int inningsNum = request.innings();
        int overNum = request.over();

        if (inningsNum < 1 || inningsNum > 2) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Innings must be 1 or 2");
        }
        if (overNum > match.getOversLimit()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Over exceeds match overs limit (" + match.getOversLimit() + ")");
        }
        if (inningsNum < match.getCurrentInningsNumber()) {
            throw new ApiException(HttpStatus.CONFLICT, "Innings " + inningsNum + " is already completed");
        }

        if (inningsNum == match.getCurrentInningsNumber()) {
            Innings activeInn = inningsRepository.findByMatchIdAndInningsNumber(matchId, inningsNum)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Innings not found"));
            int completedOvers = activeInn.getLegalBalls() / 6;
            if (overNum <= completedOvers) {
                throw new ApiException(HttpStatus.CONFLICT, "Over " + overNum + " has already completed");
            }
            List<Ball> existingBallsInOver = ballRepository
                    .findByMatchIdAndInningsNumberAndOverNumberOrderBySeqAsc(matchId, inningsNum, overNum);
            if (!existingBallsInOver.isEmpty()) {
                throw new ApiException(HttpStatus.CONFLICT, "Predictions are locked: Over " + overNum + " has already started");
            }
        }

        if (predictionRepository.findByMatchIdAndUserIdAndInningsNumberAndOverNumber(
                matchId, userId, inningsNum, overNum).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Duplicate prediction: you already predicted this over");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));

        Prediction prediction = new Prediction();
        prediction.setMatch(match);
        prediction.setUser(user);
        prediction.setInningsNumber(inningsNum);
        prediction.setOverNumber(overNum);
        prediction.setBucket(request.bucket());
        prediction.setStatus(Prediction.PredictionStatus.PENDING);

        try {
            Prediction saved = predictionRepository.saveAndFlush(prediction);
            return PredictionDto.from(saved);
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(HttpStatus.CONFLICT, "Duplicate prediction: you already predicted this over");
        }
    }

    @Transactional(readOnly = true)
    public List<PredictionDto> getUserPredictions(String matchId, Long userId) {
        return predictionRepository.findByMatchIdAndUserIdOrderByCreatedAtDesc(matchId, userId)
                .stream()
                .map(PredictionDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PredictionDto> getAllUserPredictions(Long userId) {
        return predictionRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(PredictionDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntryDto> getLeaderboard(String matchId) {
        if (!matchRepository.existsById(matchId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Match not found: " + matchId);
        }
        List<PredictionScore> scores = predictionScoreRepository
                .findByMatchIdOrderByTotalPointsDescCorrectPredictionsDescUpdatedAtAsc(matchId);

        List<LeaderboardEntryDto> entries = new ArrayList<>();
        int rank = 1;
        for (PredictionScore score : scores) {
            List<PredictionDto> history = predictionRepository
                    .findByMatchIdAndUserIdOrderByCreatedAtDesc(matchId, score.getUser().getId())
                    .stream()
                    .limit(10)
                    .map(PredictionDto::from)
                    .toList();

            entries.add(new LeaderboardEntryDto(
                    rank++,
                    score.getUser().getId(),
                    score.getUser().getName(),
                    score.getUser().getAvatarColor(),
                    score.getTotalPoints(),
                    score.getCorrectPredictions(),
                    score.getAdjacentPredictions(),
                    score.getTotalPredictions(),
                    score.getCurrentStreak(),
                    score.getBestStreak(),
                    score.getStreakTier(),
                    multiplierForStreak(score.getCurrentStreak()),
                    history
            ));
        }
        return entries;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onOverCompleted(String matchId, int inningsNumber, int overNumber, int overRuns) {
        scoreOverPredictions(matchId, inningsNumber, overNumber, overRuns);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void scoreOverPredictions(String matchId, int inningsNumber, int overNumber, int overRuns) {
        List<Prediction> pending = predictionRepository.findByMatchIdAndInningsNumberAndOverNumberAndStatus(
                matchId, inningsNumber, overNumber, Prediction.PredictionStatus.PENDING);
        if (pending.isEmpty()) {
            return;
        }

        String actualBucket = bucketForRuns(overRuns);
        int actualIdx = bucketIndex(actualBucket);
        Instant now = Instant.now();

        for (Prediction p : pending) {
            int predIdx = bucketIndex(p.getBucket());
            int diff = Math.abs(predIdx - actualIdx);
            int basePoints = switch (diff) {
                case 0 -> 10;
                case 1 -> 3;
                default -> 0;
            };

            PredictionScore score = predictionScoreRepository
                    .findByMatchIdAndUserId(matchId, p.getUser().getId())
                    .orElseGet(() -> {
                        PredictionScore ps = new PredictionScore();
                        ps.setMatch(p.getMatch());
                        ps.setUser(p.getUser());
                        return ps;
                    });

            int pointsAwarded = basePoints;
            User user = p.getUser();
            if (diff == 0) {
                int nextStreak = score.getCurrentStreak() + 1;
                int mult = multiplierForStreak(nextStreak);
                pointsAwarded = basePoints * mult;
                score.setCurrentStreak(nextStreak);
                score.setBestStreak(Math.max(score.getBestStreak(), nextStreak));
                String tier = tierForStreak(nextStreak);
                score.setStreakTier(tier);
                score.setCorrectPredictions(score.getCorrectPredictions() + 1);

                user.setCurrentPredictionStreak(nextStreak);
                user.setBestPredictionStreak(Math.max(user.getBestPredictionStreak(), nextStreak));
                user.setStreakTier(tier);
            } else {
                score.setCurrentStreak(0);
                score.setStreakTier(null);
                user.setCurrentPredictionStreak(0);
                user.setStreakTier(null);
                if (diff == 1) {
                    score.setAdjacentPredictions(score.getAdjacentPredictions() + 1);
                }
            }
            userRepository.save(user);

            p.setActualRuns(overRuns);
            p.setPointsAwarded(pointsAwarded);
            p.setStatus(Prediction.PredictionStatus.SCORED);
            p.setScoredAt(now);
            predictionRepository.save(p);

            score.setTotalPoints(score.getTotalPoints() + pointsAwarded);
            score.setTotalPredictions(score.getTotalPredictions() + 1);
            score.setUpdatedAt(now);
            predictionScoreRepository.save(score);
        }

        webSocketHandler.broadcastEvent(matchId, Map.of(
                "type", "prediction_scored",
                "matchId", matchId,
                "inningsNumber", inningsNumber,
                "overNumber", overNumber,
                "actualRuns", overRuns,
                "actualBucket", actualBucket
        ));
    }

    public static int multiplierForStreak(int streak) {
        if (streak >= 7) return 7;
        if (streak >= 5) return 5;
        if (streak >= 3) return 3;
        if (streak >= 2) return 2;
        return 1;
    }

    public static String tierForStreak(int streak) {
        if (streak >= 7) return "Prediction Master";
        if (streak >= 5) return "Hot Streak";
        if (streak >= 3) return "On Fire";
        if (streak >= 2) return "Warm Streak";
        return null;
    }

    public static String bucketForRuns(int runs) {
        if (runs <= 5) return "0-5";
        if (runs <= 10) return "6-10";
        return "11+";
    }

    public static int bucketIndex(String bucket) {
        return switch (bucket) {
            case "0-5" -> 0;
            case "6-10" -> 1;
            case "11+" -> 2;
            default -> throw new IllegalArgumentException("Invalid bucket: " + bucket);
        };
    }
}
