package com.krikbuzz.live.ai;

import com.krikbuzz.live.dto.AiDtos.AskResponse;
import com.krikbuzz.live.dto.MatchDtos.*;
import com.krikbuzz.live.service.MatchService;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class AskMatchAiService {

    private static final Pattern NUMBER_PATTERN = Pattern.compile("\\b\\d+(?:\\.\\d+)?\\b");

    private final MatchService matchService;
    private final GeminiClient geminiClient;

    public AskMatchAiService(MatchService matchService, GeminiClient geminiClient) {
        this.matchService = matchService;
        this.geminiClient = geminiClient;
    }

    public AskResponse answerQuestion(String matchId, String rawQuestion) {
        String question = rawQuestion == null ? "" : rawQuestion.trim();
        MatchDetailDto detail = matchService.getMatchDetail(matchId);

        Map<String, Object> facts = extractVerifiedFacts(detail);

        if (isOutOfScopeQuestion(question)) {
            return new AskResponse(
                    "That information is unavailable in the live match telemetry database. I can only answer questions about verified scores, batters, bowlers, wickets, run rates, overs, and match status for " + detail.title() + ".",
                    facts,
                    "GROUNDED_GUARDRAIL"
            );
        }

        if (geminiClient.isConfigured()) {
            String prompt = """
                    You are Krikbuzz Live's verified Match AI assistant.
                    Answer the user's question using ONLY the verified database telemetry below.
                    STRICT RULES:
                    1. Never invent any player, run, wicket, over, or match event not present in the data.
                    2. If the database facts do not contain the answer, state clearly that the information is unavailable.
                    3. Keep the answer concise (1-3 sentences) and cite exact figures from the facts.

                    VERIFIED MATCH FACTS:
                    %s

                    USER QUESTION: "%s"
                    """.formatted(formatFactsForPrompt(facts), question.replace("\"", "'"));

            Optional<String> aiAnswer = geminiClient.generateText(prompt, 0.1, 180);
            if (aiAnswer.isPresent() && numbersMatchVerifiedFacts(aiAnswer.get(), facts)) {
                return new AskResponse(aiAnswer.get(), facts, "GEMINI");
            }
        }

        return new AskResponse(buildGroundedFallbackAnswer(question, detail, facts), facts, "GROUNDED_FALLBACK");
    }

    private Map<String, Object> extractVerifiedFacts(MatchDetailDto detail) {
        Map<String, Object> facts = new LinkedHashMap<>();
        facts.put("matchId", detail.id());
        facts.put("title", detail.title());
        facts.put("status", detail.status().name());
        facts.put("venue", detail.venue());
        facts.put("currentInningsNumber", detail.currentInningsNumber());

        InningsDto active = detail.innings().stream()
                .filter(i -> i.inningsNumber() == detail.currentInningsNumber())
                .findFirst()
                .orElse(detail.innings().isEmpty() ? null : detail.innings().get(0));

        if (active != null) {
            facts.put("battingTeam", active.battingTeam().name());
            facts.put("bowlingTeam", active.bowlingTeam().name());
            facts.put("teamScore", active.totalRuns() + "/" + active.wickets());
            facts.put("totalRuns", active.totalRuns());
            facts.put("wicketsFallen", active.wickets());
            facts.put("overs", active.oversDisplay());
            facts.put("runRate", active.runRate());
            facts.put("extras", active.extras());
            if (active.targetRuns() != null) {
                facts.put("targetRuns", active.targetRuns());
                facts.put("runsRemaining", Math.max(0, active.targetRuns() - active.totalRuns()));
            }
        }

        // Top scorer across all innings in this match
        BattingRowDto topScorer = detail.innings().stream()
                .flatMap(i -> i.battingCard().stream())
                .max(Comparator.comparingInt(BattingRowDto::runs)
                        .thenComparingInt(b -> -b.balls()))
                .orElse(null);

        if (topScorer != null && topScorer.balls() > 0) {
            facts.put("topScorerName", topScorer.name());
            facts.put("topScorerRuns", topScorer.runs());
            facts.put("topScorerBalls", topScorer.balls());
        } else {
            facts.put("topScorerName", "Unavailable (no balls faced yet)");
        }

        if (detail.currentStriker() != null) {
            facts.put("currentStriker", detail.currentStriker().name() + " (" + detail.currentStriker().runs() + " off " + detail.currentStriker().balls() + ")");
            facts.put("strikerRuns", detail.currentStriker().runs());
            facts.put("strikerBalls", detail.currentStriker().balls());
        }
        if (detail.currentNonStriker() != null) {
            facts.put("currentNonStriker", detail.currentNonStriker().name() + " (" + detail.currentNonStriker().runs() + " off " + detail.currentNonStriker().balls() + ")");
            facts.put("nonStrikerRuns", detail.currentNonStriker().runs());
            facts.put("nonStrikerBalls", detail.currentNonStriker().balls());
        }
        if (detail.currentBowler() != null) {
            facts.put("currentBowler", detail.currentBowler().name() + " (" + detail.currentBowler().wickets() + "-" + detail.currentBowler().runsConceded() + " in " + detail.currentBowler().overs() + " ov)");
        }

        List<OverSummaryDto> overs = detail.overRunsChart();
        if (overs != null && !overs.isEmpty()) {
            OverSummaryDto lastOver = overs.get(overs.size() - 1);
            facts.put("lastOverNumber", lastOver.overNumber());
            facts.put("lastOverInnings", lastOver.inningsNumber());
            facts.put("lastOverRuns", lastOver.runs());
            facts.put("lastOverWickets", lastOver.wickets());
        } else {
            facts.put("lastOverRuns", null);
        }

        if (detail.resultSummary() != null) {
            facts.put("resultSummary", detail.resultSummary());
        }

        return facts;
    }

    private boolean isOutOfScopeQuestion(String question) {
        String q = question.toLowerCase(Locale.ROOT);
        return q.contains("weather")
                || q.contains("ticket")
                || q.contains("forecast")
                || q.contains("career average")
                || q.contains("world cup 2011")
                || q.contains("salary")
                || q.contains("stock price")
                || q.contains("bitcoin");
    }

    private boolean numbersMatchVerifiedFacts(String candidateText, Map<String, Object> facts) {
        Set<String> allowedTokens = new HashSet<>(Set.of("1", "2", "3", "4", "6", "0"));
        String serializedFacts = formatFactsForPrompt(facts);
        Matcher factMatcher = NUMBER_PATTERN.matcher(serializedFacts);
        while (factMatcher.find()) {
            allowedTokens.add(factMatcher.group());
        }

        Matcher candidateMatcher = NUMBER_PATTERN.matcher(candidateText);
        while (candidateMatcher.find()) {
            String num = candidateMatcher.group();
            if (!allowedTokens.contains(num)) {
                return false;
            }
        }
        return true;
    }

    private String buildGroundedFallbackAnswer(String question, MatchDetailDto detail, Map<String, Object> facts) {
        String q = question.toLowerCase(Locale.ROOT);

        if (q.contains("top scorer") || q.contains("highest") || q.contains("most runs")) {
            Object name = facts.get("topScorerName");
            if (facts.containsKey("topScorerRuns")) {
                return String.format("The current top scorer is %s with %s runs off %s balls.",
                        name, facts.get("topScorerRuns"), facts.get("topScorerBalls"));
            }
            return "No batting runs have been recorded yet in this match, so a top scorer is not available yet.";
        }

        if (q.contains("last over") || q.contains("previous over")) {
            if (facts.get("lastOverRuns") != null) {
                return String.format("In Over %s (Innings %s), %s run(s) were scored with %s wicket(s).",
                        facts.get("lastOverNumber"), facts.get("lastOverInnings"),
                        facts.get("lastOverRuns"), facts.get("lastOverWickets"));
            }
            return "No over data is available yet because no deliveries have been bowled.";
        }

        if (q.contains("wicket")) {
            return String.format("%s wicket(s) have fallen so far for %s (%s in %s overs).",
                    facts.getOrDefault("wicketsFallen", 0),
                    facts.getOrDefault("battingTeam", detail.teamA().name()),
                    facts.getOrDefault("teamScore", "0/0"),
                    facts.getOrDefault("overs", "0.0"));
        }

        if (q.contains("run rate") || q.contains("crr")) {
            return String.format("The current run rate for %s is %s runs per over (%s in %s overs).",
                    facts.getOrDefault("battingTeam", detail.teamA().name()),
                    facts.getOrDefault("runRate", "0.00"),
                    facts.getOrDefault("teamScore", "0/0"),
                    facts.getOrDefault("overs", "0.0"));
        }

        if (q.contains("batting") || q.contains("crease") || q.contains("striker") || q.contains("batsman")) {
            if (facts.containsKey("currentStriker")) {
                return String.format("Currently at the crease: %s (striker) and %s (non-striker), facing %s.",
                        facts.get("currentStriker"),
                        facts.getOrDefault("currentNonStriker", "partner unavailable"),
                        facts.getOrDefault("currentBowler", "bowler unavailable"));
            }
            return "Active batter information is currently unavailable (match status: " + detail.status() + ").";
        }

        if (q.contains("score") || q.contains("situation") || q.contains("status")) {
            String base = String.format("%s (%s): %s are %s in %s overs (run rate %s).",
                    detail.title(),
                    detail.status(),
                    facts.getOrDefault("battingTeam", detail.teamA().name()),
                    facts.getOrDefault("teamScore", "0/0"),
                    facts.getOrDefault("overs", "0.0"),
                    facts.getOrDefault("runRate", "0.00"));
            if (facts.containsKey("targetRuns")) {
                base += String.format(" Target is %s (%s runs remaining).",
                        facts.get("targetRuns"), facts.get("runsRemaining"));
            }
            if (detail.resultSummary() != null) {
                base += " Result: " + detail.resultSummary() + ".";
            }
            return base;
        }

        return "That specific detail is unavailable in the current match telemetry. Current live score: "
                + facts.getOrDefault("battingTeam", detail.teamA().name())
                + " " + facts.getOrDefault("teamScore", "0/0")
                + " (" + facts.getOrDefault("overs", "0.0") + " overs, CRR "
                + facts.getOrDefault("runRate", "0.00") + ").";
    }

    private String formatFactsForPrompt(Map<String, Object> facts) {
        StringBuilder sb = new StringBuilder();
        facts.forEach((k, v) -> sb.append("- ").append(k).append(": ").append(v).append('\n'));
        return sb.toString();
    }
}
