package com.krikbuzz.live.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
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

import java.util.*;

@Service
public class FanPollService implements MatchEventListener {

    private final FanPollRepository pollRepository;
    private final FanPollVoteRepository voteRepository;
    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final PlayerRepository playerRepository;
    private final UserRepository userRepository;
    private final MatchWebSocketHandler webSocketHandler;
    private final ObjectMapper objectMapper;

    public FanPollService(
            FanPollRepository pollRepository,
            FanPollVoteRepository voteRepository,
            MatchRepository matchRepository,
            InningsRepository inningsRepository,
            PlayerRepository playerRepository,
            UserRepository userRepository,
            MatchWebSocketHandler webSocketHandler,
            ObjectMapper objectMapper) {
        this.pollRepository = pollRepository;
        this.voteRepository = voteRepository;
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.playerRepository = playerRepository;
        this.userRepository = userRepository;
        this.webSocketHandler = webSocketHandler;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onOverCompleted(String matchId, int inningsNumber, int overNumber, int overRuns) {
        Match match = matchRepository.findById(matchId).orElse(null);
        if (match == null || match.getStatus() == Match.MatchStatus.COMPLETED) {
            return;
        }
        int nextOver = Math.min(match.getOversLimit(), overNumber + 1);
        List<FanPoll> active = pollRepository.findByMatchIdAndStatusOrderByIdAsc(matchId, FanPoll.PollStatus.OPEN);
        boolean rotated = false;
        for (FanPoll p : active) {
            if (!"POTM".equals(p.getPollKey()) && p.getOverNumber() < nextOver) {
                p.setStatus(FanPoll.PollStatus.CLOSED);
                pollRepository.save(p);
                rotated = true;
            }
        }
        if (rotated || active.isEmpty()) {
            ensureActivePolls(matchId);
            broadcastPolls(matchId);
        }
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onMatchReset(String matchId) {
        voteRepository.deleteByMatchId(matchId);
        pollRepository.deleteByMatchId(matchId);
    }

    @Transactional
    public List<FanPollDto> getPolls(String matchId, Long currentUserId) {
        if (!matchRepository.existsById(matchId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Match not found: " + matchId);
        }
        ensureActivePolls(matchId);
        List<FanPoll> openPolls = pollRepository.findByMatchIdAndStatusOrderByIdAsc(matchId, FanPoll.PollStatus.OPEN);
        return openPolls.stream()
                .map(p -> toDto(p, currentUserId))
                .toList();
    }

    @Transactional
    public FanPollDto vote(String matchId, Long pollId, Long userId, String option) {
        FanPoll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Poll not found"));

        if (!poll.getMatchId().equals(matchId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Poll does not belong to match " + matchId);
        }
        if (poll.getStatus() != FanPoll.PollStatus.OPEN) {
            throw new ApiException(HttpStatus.CONFLICT, "This poll is closed");
        }

        List<String> validOptions = parseOptions(poll.getOptionsJson());
        String trimmedOption = option == null ? "" : option.trim();
        if (!validOptions.contains(trimmedOption)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid poll option selected");
        }

        if (voteRepository.findByPollIdAndUserId(pollId, userId).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Duplicate vote: you have already voted in this poll");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));

        FanPollVote vote = new FanPollVote();
        vote.setPoll(poll);
        vote.setUser(user);
        vote.setSelectedOption(trimmedOption);

        try {
            voteRepository.saveAndFlush(vote);
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(HttpStatus.CONFLICT, "Duplicate vote: you have already voted in this poll");
        }

        FanPollDto dtoPublic = toDto(poll, null);
        webSocketHandler.broadcastEvent(matchId, Map.of(
                "type", "poll_update",
                "matchId", matchId,
                "poll", dtoPublic
        ));

        return toDto(poll, userId);
    }

    private void ensureActivePolls(String matchId) {
        Match match = matchRepository.findById(matchId).orElse(null);
        if (match == null) return;

        Innings inn = inningsRepository.findByMatchIdAndInningsNumber(matchId, match.getCurrentInningsNumber())
                .orElseGet(() -> inningsRepository.findByMatchIdOrderByInningsNumberAsc(matchId)
                        .stream().findFirst().orElse(null));

        int inningsNum = inn != null ? inn.getInningsNumber() : 1;
        int currentOver = inn != null ? Math.min(match.getOversLimit(), (inn.getLegalBalls() / 6) + 1) : 1;

        createIfMissing(matchId, "BOUNDARY_OVER", inningsNum, currentOver,
                "Will the batter hit a boundary in Over #" + currentOver + "?",
                List.of("Yes — 4 or 6!", "No Boundary"));

        createIfMissing(matchId, "WICKET_OVER", inningsNum, currentOver,
                "Will a wicket fall in Over #" + currentOver + "?",
                List.of("Yes — Wicket!", "Safe Over"));

        createIfMissing(matchId, "TEN_PLUS_OVER", inningsNum, currentOver,
                "Will the batting team score 10+ runs in Over #" + currentOver + "?",
                List.of("Yes (10+ Runs)", "Under 10 Runs"));

        List<String> potmCandidates = buildPotmCandidates(match);
        createIfMissing(matchId, "POTM", inningsNum, 1,
                "Who will win Player of the Match?",
                potmCandidates);
    }

    private void createIfMissing(
            String matchId, String pollKey, int inningsNum, int overNum, String question, List<String> options) {
        if (pollRepository.findByMatchIdAndPollKeyAndStatus(matchId, pollKey, FanPoll.PollStatus.OPEN).isPresent()) {
            return;
        }
        try {
            FanPoll poll = new FanPoll();
            poll.setMatchId(matchId);
            poll.setPollKey(pollKey);
            poll.setInningsNumber(inningsNum);
            poll.setOverNumber(overNum);
            poll.setQuestion(question);
            poll.setOptionsJson(objectMapper.writeValueAsString(options));
            poll.setStatus(FanPoll.PollStatus.OPEN);
            pollRepository.save(poll);
        } catch (Exception ignored) {
        }
    }

    private List<String> buildPotmCandidates(Match match) {
        List<String> names = new ArrayList<>();
        if (match.getTeamA() != null) {
            playerRepository.findByTeamIdOrderByBattingOrderAsc(match.getTeamA().getId())
                    .stream().limit(2).map(Player::getName).forEach(names::add);
        }
        if (match.getTeamB() != null) {
            playerRepository.findByTeamIdOrderByBattingOrderAsc(match.getTeamB().getId())
                    .stream().limit(2).map(Player::getName).forEach(names::add);
        }
        if (names.size() < 2) {
            return List.of("Team A Captain", "Team B Captain");
        }
        return names;
    }

    private FanPollDto toDto(FanPoll poll, Long currentUserId) {
        List<String> options = parseOptions(poll.getOptionsJson());
        List<FanPollVote> votes = voteRepository.findByPollId(poll.getId());
        int total = votes.size();

        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String opt : options) {
            counts.put(opt, 0);
        }
        String myVote = null;
        for (FanPollVote v : votes) {
            counts.computeIfPresent(v.getSelectedOption(), (k, val) -> val + 1);
            if (currentUserId != null && currentUserId.equals(v.getUser().getId())) {
                myVote = v.getSelectedOption();
            }
        }

        List<PollOptionDto> optDtos = options.stream()
                .map(opt -> {
                    int c = counts.getOrDefault(opt, 0);
                    double pct = total > 0 ? Math.round((c * 1000.0) / total) / 10.0 : 0.0;
                    return new PollOptionDto(opt, c, pct);
                })
                .toList();

        return new FanPollDto(
                poll.getId(),
                poll.getMatchId(),
                poll.getPollKey(),
                poll.getInningsNumber(),
                poll.getOverNumber(),
                poll.getQuestion(),
                poll.getStatus(),
                total,
                myVote,
                optDtos
        );
    }

    private void broadcastPolls(String matchId) {
        List<FanPollDto> updated = pollRepository.findByMatchIdAndStatusOrderByIdAsc(matchId, FanPoll.PollStatus.OPEN)
                .stream()
                .map(p -> toDto(p, null))
                .toList();
        webSocketHandler.broadcastEvent(matchId, Map.of(
                "type", "polls_refreshed",
                "matchId", matchId,
                "polls", updated
        ));
    }

    private List<String> parseOptions(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return List.of("Yes", "No");
        }
    }
}
