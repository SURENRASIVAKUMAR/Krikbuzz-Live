package com.krikbuzz.live.ai;

import com.krikbuzz.live.dto.MatchDtos.BallDto;
import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.entity.Commentary;
import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.repository.BallRepository;
import com.krikbuzz.live.repository.CommentaryRepository;
import com.krikbuzz.live.repository.MatchRepository;
import com.krikbuzz.live.service.MatchEventListener;
import com.krikbuzz.live.websocket.MatchWebSocketHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Map;
import java.util.Optional;

@Service
public class CommentaryAiService implements MatchEventListener {

    private static final Logger log = LoggerFactory.getLogger(CommentaryAiService.class);

    private final GeminiClient geminiClient;
    private final CommentaryRepository commentaryRepository;
    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;
    private final MatchWebSocketHandler webSocketHandler;
    private final TransactionTemplate transactionTemplate;

    public CommentaryAiService(
            GeminiClient geminiClient,
            CommentaryRepository commentaryRepository,
            MatchRepository matchRepository,
            BallRepository ballRepository,
            MatchWebSocketHandler webSocketHandler,
            TransactionTemplate transactionTemplate) {
        this.geminiClient = geminiClient;
        this.commentaryRepository = commentaryRepository;
        this.matchRepository = matchRepository;
        this.ballRepository = ballRepository;
        this.webSocketHandler = webSocketHandler;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    @Async("aiTaskExecutor")
    public void onBallCommitted(BallDto ballDto) {
        try {
            generateAndSaveCommentary(ballDto);
        } catch (Exception ex) {
            log.warn("Async ball commentary failed safely for seq {}: {}", ballDto.seq(), ex.getMessage());
        }
    }

    public void generateAndSaveCommentary(BallDto b) {
        Commentary.CommentarySource source = Commentary.CommentarySource.TEMPLATE;
        String text = buildTemplateCommentary(b);

        if (geminiClient.isConfigured()) {
            String prompt = """
                    You are a professional cricket TV commentator.
                    Write ONE crisp, vivid commentary sentence (max 22 words) describing ONLY this delivery.
                    Do NOT invent any other events, players, scores, or outcomes.
                    Facts:
                    - Over: %s (Innings %d)
                    - Bowler: %s
                    - Striker: %s
                    - Runs off bat: %d
                    - Extra type: %s (extra runs: %d)
                    - Wicket: %s (%s)
                    - New Team Score: %s
                    """.formatted(
                    b.oversSnapshot(),
                    b.inningsNumber(),
                    b.bowler(),
                    b.striker(),
                    b.runsOffBat(),
                    b.extraType().name(),
                    b.extraRuns(),
                    b.wicket(),
                    b.wicketType() != null ? b.wicketType() : "none",
                    b.scoreSnapshot()
            );

            Optional<String> aiText = geminiClient.generateText(prompt, 0.35, 70);
            if (aiText.isPresent()) {
                text = aiText.get().replace("\n", " ").trim();
                if (text.length() > 480) {
                    text = text.substring(0, 480);
                }
                source = Commentary.CommentarySource.GEMINI;
            }
        }

        String finalText = text;
        Commentary.CommentarySource finalSource = source;

        Boolean saved = transactionTemplate.execute(status -> {
            if (commentaryRepository.findByBallId(b.id()).isPresent()) {
                return false;
            }
            Match match = matchRepository.findById(b.matchId()).orElse(null);
            Ball ball = ballRepository.findById(b.id()).orElse(null);
            if (match == null || ball == null) {
                return false;
            }
            Commentary c = new Commentary();
            c.setMatch(match);
            c.setBall(ball);
            c.setSeq(b.seq());
            c.setText(finalText);
            c.setSource(finalSource);
            commentaryRepository.save(c);
            return true;
        });

        if (Boolean.TRUE.equals(saved)) {
            webSocketHandler.broadcastEvent(b.matchId(), Map.of(
                    "type", "commentary",
                    "matchId", b.matchId(),
                    "seq", b.seq(),
                    "text", finalText,
                    "source", finalSource.name()
            ));
        }
    }

    private String buildTemplateCommentary(BallDto b) {
        if (b.wicket()) {
            return String.format("%s strikes! %s is dismissed (%s), leaving the score at %s.",
                    b.bowler(), b.striker(), b.wicketType() != null ? b.wicketType() : "out", b.scoreSnapshot());
        }
        if (b.extraType() == Ball.ExtraType.WIDE) {
            return String.format("%s drifts down the leg side; called a wide, %s moves to %s.",
                    b.bowler(), b.oversSnapshot(), b.scoreSnapshot());
        }
        if (b.extraType() == Ball.ExtraType.NO_BALL) {
            return String.format("No-ball from %s! %s collects %d off the bat as the total reaches %s.",
                    b.bowler(), b.striker(), b.runsOffBat(), b.scoreSnapshot());
        }
        if (b.extraType() == Ball.ExtraType.BYE || b.extraType() == Ball.ExtraType.LEG_BYE) {
            return String.format("%s sneaks %d %s off %s; scoreboard reads %s.",
                    b.striker(), b.extraRuns(), b.extraType().name().toLowerCase().replace('_', '-'),
                    b.bowler(), b.scoreSnapshot());
        }
        return switch (b.runsOffBat()) {
            case 6 -> String.format("MAXIMUM! %s launches %s clean over the ropes for six (%s)!",
                    b.striker(), b.bowler(), b.scoreSnapshot());
            case 4 -> String.format("FOUR! %s finds the gap with precision off %s (%s).",
                    b.striker(), b.bowler(), b.scoreSnapshot());
            case 0 -> String.format("Dot ball! %s keeps %s quiet on %s.",
                    b.bowler(), b.striker(), b.scoreSnapshot());
            default -> String.format("%s works %s for %d run(s); score moves to %s.",
                    b.striker(), b.bowler(), b.runsOffBat(), b.scoreSnapshot());
        };
    }
}
