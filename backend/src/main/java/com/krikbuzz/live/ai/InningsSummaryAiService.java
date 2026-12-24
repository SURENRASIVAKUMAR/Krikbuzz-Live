package com.krikbuzz.live.ai;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.live.dto.AiDtos.InningsSummaryDto;
import com.krikbuzz.live.dto.MatchDtos.*;
import com.krikbuzz.live.entity.Commentary;
import com.krikbuzz.live.entity.Innings;
import com.krikbuzz.live.entity.InningsSummary;
import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.exception.ApiException;
import com.krikbuzz.live.repository.InningsRepository;
import com.krikbuzz.live.repository.InningsSummaryRepository;
import com.krikbuzz.live.repository.MatchRepository;
import com.krikbuzz.live.service.MatchEventListener;
import com.krikbuzz.live.service.ScoreboardService;
import com.krikbuzz.live.websocket.MatchWebSocketHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.*;

@Service
public class InningsSummaryAiService implements MatchEventListener {

    private static final Logger log = LoggerFactory.getLogger(InningsSummaryAiService.class);

    private final GeminiClient geminiClient;
    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final InningsSummaryRepository summaryRepository;
    private final ScoreboardService scoreboardService;
    private final MatchWebSocketHandler webSocketHandler;
    private final TransactionTemplate transactionTemplate;
    private final ObjectMapper objectMapper;

    public InningsSummaryAiService(
            GeminiClient geminiClient,
            MatchRepository matchRepository,
            InningsRepository inningsRepository,
            InningsSummaryRepository summaryRepository,
            ScoreboardService scoreboardService,
            MatchWebSocketHandler webSocketHandler,
            TransactionTemplate transactionTemplate,
            ObjectMapper objectMapper) {
        this.geminiClient = geminiClient;
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.summaryRepository = summaryRepository;
        this.scoreboardService = scoreboardService;
        this.webSocketHandler = webSocketHandler;
        this.transactionTemplate = transactionTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    @Async("aiTaskExecutor")
    public void onInningsCompleted(String matchId, Innings innings) {
        try {
            generateAndPersistSummary(matchId, innings.getInningsNumber());
        } catch (Exception ex) {
            log.warn("Innings summary generation failed safely: {}", ex.getMessage());
        }
    }

    public List<InningsSummaryDto> getSummaries(String matchId) {
        if (!matchRepository.existsById(matchId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Match not found: " + matchId);
        }

        List<Innings> completedInnings = inningsRepository.findByMatchIdOrderByInningsNumberAsc(matchId)
                .stream()
                .filter(Innings::isCompleted)
                .toList();

        for (Innings inn : completedInnings) {
            if (summaryRepository.findByMatchIdAndInningsNumber(matchId, inn.getInningsNumber()).isEmpty()) {
                generateAndPersistSummary(matchId, inn.getInningsNumber());
            }
        }

        return transactionTemplate.execute(status -> summaryRepository
                .findByMatchIdOrderByInningsNumberAsc(matchId)
                .stream()
                .map(this::toDto)
                .toList());
    }

    public InningsSummaryDto generateAndPersistSummary(String matchId, int inningsNumber) {
        Optional<InningsSummaryDto> existing = transactionTemplate.execute(status ->
                summaryRepository.findByMatchIdAndInningsNumber(matchId, inningsNumber).map(this::toDto));
        if (existing != null && existing.isPresent()) {
            return existing.get();
        }

        InningsDto dto = transactionTemplate.execute(status -> {
            Match match = matchRepository.findById(matchId).orElse(null);
            Innings inn = inningsRepository.findByMatchIdAndInningsNumber(matchId, inningsNumber).orElse(null);
            if (match == null || inn == null) return null;
            return scoreboardService.buildInningsDto(match, inn);
        });

        if (dto == null) {
            return null;
        }

        Map<String, Object> verifiedStats = new LinkedHashMap<>();
        verifiedStats.put("score", dto.totalRuns() + "/" + dto.wickets());
        verifiedStats.put("overs", dto.oversDisplay());
        verifiedStats.put("runRate", dto.runRate());
        verifiedStats.put("extras", dto.extras());

        BattingRowDto topBat = dto.battingCard().stream()
                .max(Comparator.comparingInt(BattingRowDto::runs))
                .orElse(null);
        BowlingRowDto topBowl = dto.bowlingCard().stream()
                .max(Comparator.comparingInt(BowlingRowDto::wickets)
                        .thenComparingInt(b -> -b.runsConceded()))
                .orElse(null);

        List<String> highlights = new ArrayList<>();
        highlights.add(dto.battingTeam().name() + " finished on " + dto.totalRuns() + "/" + dto.wickets()
                + " in " + dto.oversDisplay() + " overs (RR " + dto.runRate() + ").");
        if (topBat != null && topBat.balls() > 0) {
            highlights.add("Top batting display: " + topBat.name() + " scored " + topBat.runs()
                    + " off " + topBat.balls() + " balls (" + topBat.fours() + "x4, " + topBat.sixes() + "x6).");
        } else {
            highlights.add("Total extras conceded: " + dto.extras() + " (wd " + dto.wides() + ", nb " + dto.noBalls() + ").");
        }
        if (topBowl != null) {
            highlights.add("Lead bowler: " + topBowl.name() + " returned figures of "
                    + topBowl.wickets() + "/" + topBowl.runsConceded() + " in " + topBowl.overs() + " overs.");
        } else {
            highlights.add("Bowling unit restricted scoring at " + dto.runRate() + " runs per over.");
        }

        String summaryText = String.format(
                "%s posted %d/%d in %s overs at a run rate of %s. %s",
                dto.battingTeam().name(),
                dto.totalRuns(),
                dto.wickets(),
                dto.oversDisplay(),
                dto.runRate(),
                topBat != null && topBat.balls() > 0
                        ? topBat.name() + " led the charge with " + topBat.runs() + " runs."
                        : "Innings wrapped up cleanly."
        );
        Commentary.CommentarySource source = Commentary.CommentarySource.TEMPLATE;

        if (geminiClient.isConfigured()) {
            String prompt = """
                    Summarize this cricket innings in 2 crisp broadcast sentences and return 3 highlights using ONLY these exact verified stats.
                    Reply with ONLY raw JSON: {"summary":"...","highlights":["...","...","..."]}
                    Batting Team: %s
                    Score: %d/%d in %s overs (RR %s)
                    Extras: %d
                    Top Batter: %s
                    Top Bowler: %s
                    """.formatted(
                    dto.battingTeam().name(),
                    dto.totalRuns(),
                    dto.wickets(),
                    dto.oversDisplay(),
                    dto.runRate(),
                    dto.extras(),
                    topBat != null ? topBat.name() + " " + topBat.runs() + "(" + topBat.balls() + ")" : "N/A",
                    topBowl != null ? topBowl.name() + " " + topBowl.wickets() + "/" + topBowl.runsConceded() : "N/A"
            );

            Optional<String> raw = geminiClient.generateText(prompt, 0.25, 220);
            if (raw.isPresent()) {
                try {
                    String cleaned = raw.get()
                            .replaceAll("^```json\\s*", "")
                            .replaceAll("^```\\s*", "")
                            .replaceAll("\\s*```$", "")
                            .trim();
                    JsonNode node = objectMapper.readTree(cleaned);
                    if (node.has("summary") && node.has("highlights") && node.get("highlights").size() == 3) {
                        summaryText = node.get("summary").asText();
                        List<String> aiHighlights = new ArrayList<>();
                        node.get("highlights").forEach(h -> aiHighlights.add(h.asText()));
                        highlights = aiHighlights;
                        source = Commentary.CommentarySource.GEMINI;
                    }
                } catch (Exception ignored) {
                    // Fall back safely to verified template summary
                }
            }
        }

        String finalSummaryText = summaryText;
        List<String> finalHighlights = highlights;
        Commentary.CommentarySource finalSource = source;

        InningsSummaryDto savedDto = transactionTemplate.execute(status -> {
            Optional<InningsSummary> recheck = summaryRepository.findByMatchIdAndInningsNumber(matchId, inningsNumber);
            if (recheck.isPresent()) return toDto(recheck.get());

            Match match = matchRepository.findById(matchId).orElseThrow();
            Innings inn = inningsRepository.findByMatchIdAndInningsNumber(matchId, inningsNumber).orElseThrow();

            try {
                InningsSummary entity = new InningsSummary();
                entity.setMatch(match);
                entity.setInnings(inn);
                entity.setInningsNumber(inningsNumber);
                entity.setSummaryText(finalSummaryText);
                entity.setHighlightsJson(objectMapper.writeValueAsString(finalHighlights));
                entity.setVerifiedStatsJson(objectMapper.writeValueAsString(verifiedStats));
                entity.setSource(finalSource);
                return toDto(summaryRepository.save(entity));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        webSocketHandler.broadcastEvent(matchId, Map.of(
                "type", "innings_summary",
                "matchId", matchId,
                "inningsNumber", inningsNumber
        ));

        return savedDto;
    }

    private InningsSummaryDto toDto(InningsSummary s) {
        try {
            List<String> highlights = objectMapper.readValue(s.getHighlightsJson(), new TypeReference<>() {});
            Map<String, Object> stats = objectMapper.readValue(s.getVerifiedStatsJson(), new TypeReference<>() {});
            String teamName = s.getInnings().getBattingTeam().getName();
            return new InningsSummaryDto(
                    s.getInningsNumber(),
                    teamName,
                    s.getSummaryText(),
                    highlights,
                    stats,
                    s.getSource(),
                    s.getCreatedAt()
            );
        } catch (Exception e) {
            return new InningsSummaryDto(
                    s.getInningsNumber(),
                    "Team",
                    s.getSummaryText(),
                    List.of(),
                    Map.of(),
                    s.getSource(),
                    s.getCreatedAt()
            );
        }
    }
}
