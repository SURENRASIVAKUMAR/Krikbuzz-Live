package com.krikbuzz.live.service;

import com.krikbuzz.live.dto.MatchDtos.*;
import com.krikbuzz.live.entity.*;
import com.krikbuzz.live.repository.BallRepository;
import com.krikbuzz.live.repository.CommentaryRepository;
import com.krikbuzz.live.repository.PlayerRepository;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ScoreboardService {

    private final BallRepository ballRepository;
    private final PlayerRepository playerRepository;
    private final CommentaryRepository commentaryRepository;

    public ScoreboardService(
            BallRepository ballRepository,
            PlayerRepository playerRepository,
            CommentaryRepository commentaryRepository) {
        this.ballRepository = ballRepository;
        this.playerRepository = playerRepository;
        this.commentaryRepository = commentaryRepository;
    }

    public static String formatOvers(int legalBalls) {
        return (legalBalls / 6) + "." + (legalBalls % 6);
    }

    public static String calculateRunRate(int totalRuns, int legalBalls) {
        if (legalBalls <= 0) {
            return "0.00";
        }
        return String.format(Locale.US, "%.2f", (totalRuns * 6.0) / legalBalls);
    }

    public TeamDto toTeamDto(Team team) {
        if (team == null) return null;
        return new TeamDto(
                team.getId(),
                team.getCode(),
                team.getName(),
                team.getShortName(),
                team.getPrimaryColor(),
                team.getSecondaryColor(),
                team.getFlagEmoji()
        );
    }

    public BallDto toBallDto(Ball ball, Innings innings, String commentaryText) {
        String rr = innings != null
                ? calculateRunRate(innings.getTotalRuns(), innings.getLegalBalls())
                : "0.00";
        return new BallDto(
                "ball",
                ball.getId(),
                ball.getMatch().getId(),
                ball.getSeq(),
                ball.getInningsNumber(),
                ball.getOverNumber(),
                ball.getBallInOver(),
                ball.getStriker().getName(),
                ball.getNonStriker().getName(),
                ball.getBowler().getName(),
                ball.getRunsOffBat(),
                ball.getExtraRuns(),
                ball.getTotalBallRuns(),
                ball.getExtraType(),
                ball.isLegalDelivery(),
                ball.isWicket(),
                ball.getWicketType(),
                ball.getDismissedPlayer() != null ? ball.getDismissedPlayer().getName() : null,
                ball.getScoreSnapshot(),
                ball.getOversSnapshot(),
                rr,
                ball.getShortLabel(),
                commentaryText,
                ball.getCreatedAt()
        );
    }

    public InningsDto buildInningsDto(Match match, Innings inn) {
        List<Ball> innBalls = ballRepository.findByMatchIdAndInningsNumberOrderBySeqAsc(
                match.getId(), inn.getInningsNumber());
        List<Player> battingSquad = playerRepository.findByTeamIdOrderByBattingOrderAsc(inn.getBattingTeam().getId());

        Map<Long, BatterAccumulator> batters = new LinkedHashMap<>();
        Map<Long, BowlerAccumulator> bowlers = new LinkedHashMap<>();

        // Pre-populate openers when match starts
        for (int i = 0; i < Math.min(2, battingSquad.size()); i++) {
            Player p = battingSquad.get(i);
            batters.put(p.getId(), new BatterAccumulator(p));
        }

        Long lastStrikerId = battingSquad.isEmpty() ? null : battingSquad.get(0).getId();

        for (Ball b : innBalls) {
            BatterAccumulator bat = batters.computeIfAbsent(
                    b.getStriker().getId(), k -> new BatterAccumulator(b.getStriker()));
            batters.computeIfAbsent(
                    b.getNonStriker().getId(), k -> new BatterAccumulator(b.getNonStriker()));

            bat.runs += b.getRunsOffBat();
            // Wides do not count as balls faced by the batter; no-balls/legal deliveries do
            if (b.getExtraType() != Ball.ExtraType.WIDE) {
                bat.balls += 1;
            }
            if (b.getRunsOffBat() == 4) bat.fours += 1;
            if (b.getRunsOffBat() == 6) bat.sixes += 1;

            if (b.isWicket() && b.getDismissedPlayer() != null) {
                BatterAccumulator outBat = batters.computeIfAbsent(
                        b.getDismissedPlayer().getId(), k -> new BatterAccumulator(b.getDismissedPlayer()));
                outBat.out = true;
                outBat.dismissalText = (b.getWicketType() != null ? b.getWicketType() : "out")
                        + " b " + b.getBowler().getName();
            }

            BowlerAccumulator bowl = bowlers.computeIfAbsent(
                    b.getBowler().getId(), k -> new BowlerAccumulator(b.getBowler()));
            if (b.isLegalDelivery()) {
                bowl.legalBalls += 1;
            }
            // Byes and leg-byes do not count against bowler's runs conceded
            if (b.getExtraType() != Ball.ExtraType.BYE && b.getExtraType() != Ball.ExtraType.LEG_BYE) {
                bowl.runsConceded += b.getTotalBallRuns();
            }
            if (b.getExtraType() == Ball.ExtraType.WIDE) bowl.wides += 1;
            if (b.getExtraType() == Ball.ExtraType.NO_BALL) bowl.noBalls += 1;
            if (b.isWicket() && !"Run Out".equalsIgnoreCase(b.getWicketType())) {
                bowl.wickets += 1;
            }

            lastStrikerId = b.getStriker().getId();
        }

        CreaseState crease = resolveCreaseState(battingSquad, innBalls, inn.isCompleted());
        if (crease.striker != null && !inn.isCompleted()) {
            batters.computeIfAbsent(crease.striker.getId(), k -> new BatterAccumulator(crease.striker));
            lastStrikerId = crease.striker.getId();
        }
        if (crease.nonStriker != null && !inn.isCompleted()) {
            batters.computeIfAbsent(crease.nonStriker.getId(), k -> new BatterAccumulator(crease.nonStriker));
        }

        Long finalLastStrikerId = lastStrikerId;
        List<BattingRowDto> battingCard = batters.values().stream()
                .map(acc -> acc.toDto(!inn.isCompleted() && !acc.out && Objects.equals(acc.player.getId(), finalLastStrikerId)))
                .toList();

        List<BowlingRowDto> bowlingCard = bowlers.values().stream()
                .map(BowlerAccumulator::toDto)
                .toList();

        return new InningsDto(
                inn.getInningsNumber(),
                toTeamDto(inn.getBattingTeam()),
                toTeamDto(inn.getBowlingTeam()),
                inn.getTotalRuns(),
                inn.getWickets(),
                inn.getLegalBalls(),
                formatOvers(inn.getLegalBalls()),
                calculateRunRate(inn.getTotalRuns(), inn.getLegalBalls()),
                inn.getExtras(),
                inn.getWides(),
                inn.getNoBalls(),
                inn.getByes(),
                inn.getLegByes(),
                inn.isCompleted(),
                inn.getTargetRuns(),
                battingCard,
                bowlingCard
        );
    }

    public CreaseState resolveCreaseState(List<Player> battingSquad, List<Ball> innBalls, boolean completed) {
        if (battingSquad.size() < 2) {
            return new CreaseState(null, null);
        }
        int strikerIdx = 0;
        int nonStrikerIdx = 1;
        int nextIdx = 2;
        int legalCount = 0;

        for (Ball b : innBalls) {
            if (b.isLegalDelivery()) {
                legalCount++;
            }
            if (b.isWicket()) {
                if (nextIdx < battingSquad.size()) {
                    if (b.getDismissedPlayer() != null
                            && Objects.equals(b.getDismissedPlayer().getId(), battingSquad.get(nonStrikerIdx).getId())) {
                        nonStrikerIdx = nextIdx++;
                    } else {
                        strikerIdx = nextIdx++;
                    }
                }
            } else {
                int runningRuns = b.getExtraType() == Ball.ExtraType.BYE || b.getExtraType() == Ball.ExtraType.LEG_BYE
                        ? b.getExtraRuns()
                        : b.getRunsOffBat();
                if (runningRuns % 2 == 1) {
                    int tmp = strikerIdx;
                    strikerIdx = nonStrikerIdx;
                    nonStrikerIdx = tmp;
                }
            }
            if (b.isLegalDelivery() && legalCount % 6 == 0) {
                int tmp = strikerIdx;
                strikerIdx = nonStrikerIdx;
                nonStrikerIdx = tmp;
            }
        }

        if (completed) {
            return new CreaseState(null, null);
        }
        return new CreaseState(battingSquad.get(strikerIdx), battingSquad.get(nonStrikerIdx));
    }

    public List<OverSummaryDto> buildOverSummaries(String matchId) {
        List<Ball> allBalls = ballRepository.findByMatchIdOrderBySeqAsc(matchId);
        Map<String, OverBucket> buckets = new LinkedHashMap<>();
        Map<Integer, Integer> cumulativeByInnings = new HashMap<>();

        for (Ball b : allBalls) {
            String key = b.getInningsNumber() + ":" + b.getOverNumber();
            OverBucket bucket = buckets.computeIfAbsent(key,
                    k -> new OverBucket(b.getInningsNumber(), b.getOverNumber()));
            bucket.runs += b.getTotalBallRuns();
            if (b.isWicket()) bucket.wickets += 1;
            int cum = cumulativeByInnings.getOrDefault(b.getInningsNumber(), 0) + b.getTotalBallRuns();
            cumulativeByInnings.put(b.getInningsNumber(), cum);
            bucket.cumulativeRuns = cum;
        }

        return buckets.values().stream()
                .map(ob -> new OverSummaryDto(ob.inningsNumber, ob.overNumber, ob.runs, ob.wickets, ob.cumulativeRuns))
                .toList();
    }

    public Map<Integer, String> getCommentaryMap(String matchId) {
        Map<Integer, String> map = new HashMap<>();
        for (Commentary c : commentaryRepository.findByMatchIdOrderBySeqDesc(matchId)) {
            map.put(c.getSeq(), c.getText());
        }
        return map;
    }

    public record CreaseState(Player striker, Player nonStriker) {}

    private static class BatterAccumulator {
        final Player player;
        int runs = 0;
        int balls = 0;
        int fours = 0;
        int sixes = 0;
        boolean out = false;
        String dismissalText = "Not out";

        BatterAccumulator(Player player) {
            this.player = player;
        }

        BattingRowDto toDto(boolean onStrike) {
            String sr = balls > 0 ? String.format(Locale.US, "%.1f", (runs * 100.0) / balls) : "0.0";
            return new BattingRowDto(player.getId(), player.getName(), runs, balls, fours, sixes, sr, out, dismissalText, onStrike);
        }
    }

    private static class BowlerAccumulator {
        final Player player;
        int legalBalls = 0;
        int runsConceded = 0;
        int wickets = 0;
        int wides = 0;
        int noBalls = 0;

        BowlerAccumulator(Player player) {
            this.player = player;
        }

        BowlingRowDto toDto() {
            String eco = legalBalls > 0
                    ? String.format(Locale.US, "%.2f", (runsConceded * 6.0) / legalBalls)
                    : "0.00";
            return new BowlingRowDto(
                    player.getId(),
                    player.getName(),
                    formatOvers(legalBalls),
                    runsConceded,
                    wickets,
                    wides,
                    noBalls,
                    eco
            );
        }
    }

    private static class OverBucket {
        final int inningsNumber;
        final int overNumber;
        int runs = 0;
        int wickets = 0;
        int cumulativeRuns = 0;

        OverBucket(int inningsNumber, int overNumber) {
            this.inningsNumber = inningsNumber;
            this.overNumber = overNumber;
        }
    }
}
