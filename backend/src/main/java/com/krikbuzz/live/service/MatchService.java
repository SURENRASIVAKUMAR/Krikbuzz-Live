package com.krikbuzz.live.service;

import com.krikbuzz.live.dto.MatchDtos.*;
import com.krikbuzz.live.entity.*;
import com.krikbuzz.live.exception.ApiException;
import com.krikbuzz.live.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class MatchService {

    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final BallRepository ballRepository;
    private final PlayerRepository playerRepository;
    private final ScoreboardService scoreboardService;

    public MatchService(
            MatchRepository matchRepository,
            InningsRepository inningsRepository,
            BallRepository ballRepository,
            PlayerRepository playerRepository,
            ScoreboardService scoreboardService) {
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.ballRepository = ballRepository;
        this.playerRepository = playerRepository;
        this.scoreboardService = scoreboardService;
    }

    @Transactional(readOnly = true)
    public List<MatchSummaryDto> listMatches() {
        return matchRepository.findAllByOrderByUpdatedAtDesc().stream()
                .map(this::toSummaryDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public MatchDetailDto getMatchDetail(String matchId) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found: " + matchId));

        List<Innings> inningsEntities = inningsRepository.findByMatchIdOrderByInningsNumberAsc(matchId);
        List<InningsDto> inningsDtos = inningsEntities.stream()
                .map(inn -> scoreboardService.buildInningsDto(match, inn))
                .toList();

        Innings currentInnEntity = inningsEntities.stream()
                .filter(i -> i.getInningsNumber() == match.getCurrentInningsNumber())
                .findFirst()
                .orElse(inningsEntities.isEmpty() ? null : inningsEntities.get(0));

        InningsDto currentInnDto = inningsDtos.stream()
                .filter(i -> i.inningsNumber() == match.getCurrentInningsNumber())
                .findFirst()
                .orElse(inningsDtos.isEmpty() ? null : inningsDtos.get(0));

        BattingRowDto striker = null;
        BattingRowDto nonStriker = null;
        BowlingRowDto currentBowler = null;
        int predictionOpenOver = 1;
        boolean predictionLocked = false;

        if (currentInnDto != null && currentInnEntity != null) {
            List<BattingRowDto> activeBatters = currentInnDto.battingCard().stream()
                    .filter(b -> !b.out())
                    .toList();
            striker = activeBatters.stream().filter(BattingRowDto::onStrike).findFirst()
                    .orElse(activeBatters.isEmpty() ? null : activeBatters.get(0));
            BattingRowDto finalStriker = striker;
            nonStriker = activeBatters.stream()
                    .filter(b -> finalStriker == null || !Objects.equals(b.playerId(), finalStriker.playerId()))
                    .findFirst()
                    .orElse(null);

            int legalBalls = currentInnEntity.getLegalBalls();
            int currentOverNum = (legalBalls / 6) + 1;
            int ballsIntoOver = legalBalls % 6;

            // Check if any ball (even illegal) was already bowled in currentOverNum
            List<Ball> currentOverBalls = ballRepository.findByMatchIdAndInningsNumberAndOverNumberOrderBySeqAsc(
                    matchId, currentInnEntity.getInningsNumber(), currentOverNum);

            if (ballsIntoOver == 0 && currentOverBalls.isEmpty()) {
                predictionOpenOver = Math.min(match.getOversLimit(), currentOverNum);
                predictionLocked = false;
            } else {
                // Over already started -> lock current over and advertise next over if within limit
                predictionOpenOver = Math.min(match.getOversLimit(), currentOverNum + 1);
                predictionLocked = currentOverNum >= match.getOversLimit();
            }

            List<Player> bowlingSquad = playerRepository.findByTeamIdOrderByBattingOrderAsc(
                    currentInnEntity.getBowlingTeam().getId());
            List<Player> bowlers = bowlingSquad.stream()
                    .filter(p -> p.getRole() == Player.PlayerRole.BOWLER || p.getRole() == Player.PlayerRole.ALL_ROUNDER)
                    .toList();
            if (!bowlers.isEmpty()) {
                Player activeBowler = bowlers.get((Math.max(1, currentOverNum) - 1) % bowlers.size());
                currentBowler = currentInnDto.bowlingCard().stream()
                        .filter(bw -> Objects.equals(bw.playerId(), activeBowler.getId()))
                        .findFirst()
                        .orElse(new BowlingRowDto(activeBowler.getId(), activeBowler.getName(), "0.0", 0, 0, 0, 0, "0.00"));
            }
        }

        List<OverSummaryDto> overChart = scoreboardService.buildOverSummaries(matchId);

        return new MatchDetailDto(
                match.getId(),
                match.getTitle(),
                match.getFormat(),
                match.getOversLimit(),
                match.getVenue(),
                match.getStatus(),
                scoreboardService.toTeamDto(match.getTeamA()),
                scoreboardService.toTeamDto(match.getTeamB()),
                match.getCurrentInningsNumber(),
                match.getNextSeq(),
                match.getTossInfo(),
                match.getResultSummary(),
                inningsDtos,
                striker,
                nonStriker,
                currentBowler,
                overChart,
                predictionOpenOver,
                predictionLocked
        );
    }

    @Transactional(readOnly = true)
    public List<BallDto> getBallsSince(String matchId, int since) {
        if (!matchRepository.existsById(matchId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Match not found: " + matchId);
        }
        List<Ball> balls = ballRepository.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(matchId, since);
        Map<Integer, String> commentaryMap = scoreboardService.getCommentaryMap(matchId);
        List<Innings> inningsList = inningsRepository.findByMatchIdOrderByInningsNumberAsc(matchId);

        return balls.stream()
                .map(b -> {
                    Innings inn = inningsList.stream()
                            .filter(i -> i.getInningsNumber() == b.getInningsNumber())
                            .findFirst()
                            .orElse(null);
                    return scoreboardService.toBallDto(b, inn, commentaryMap.get(b.getSeq()));
                })
                .toList();
    }

    private MatchSummaryDto toSummaryDto(Match m) {
        List<Innings> innings = inningsRepository.findByMatchIdOrderByInningsNumberAsc(m.getId());
        Innings inn1 = innings.stream().filter(i -> i.getInningsNumber() == 1).findFirst().orElse(null);
        Innings inn2 = innings.stream().filter(i -> i.getInningsNumber() == 2).findFirst().orElse(null);
        Innings active = m.getCurrentInningsNumber() == 2 && inn2 != null ? inn2 : inn1;

        return new MatchSummaryDto(
                m.getId(),
                m.getTitle(),
                m.getFormat(),
                m.getOversLimit(),
                m.getVenue(),
                m.getStatus(),
                scoreboardService.toTeamDto(m.getTeamA()),
                scoreboardService.toTeamDto(m.getTeamB()),
                m.getCurrentInningsNumber(),
                m.getNextSeq(),
                m.getTossInfo(),
                m.getResultSummary(),
                inn1 != null ? inn1.getTotalRuns() + "/" + inn1.getWickets() : "0/0",
                inn1 != null ? ScoreboardService.formatOvers(inn1.getLegalBalls()) : "0.0",
                inn2 != null ? inn2.getTotalRuns() + "/" + inn2.getWickets() : null,
                inn2 != null ? ScoreboardService.formatOvers(inn2.getLegalBalls()) : null,
                active != null ? ScoreboardService.calculateRunRate(active.getTotalRuns(), active.getLegalBalls()) : "0.00"
        );
    }
}
