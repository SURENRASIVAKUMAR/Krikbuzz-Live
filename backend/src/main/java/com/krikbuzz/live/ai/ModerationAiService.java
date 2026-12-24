package com.krikbuzz.live.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.live.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class ModerationAiService {

    // Deterministic baseline abuse/profanity guard so obvious abuse is always blocked even if AI is offline
    private static final Pattern BLOCKED_PATTERN = Pattern.compile(
            "\\b(fuck|shit|bitch|asshole|bastard|slut|whore|cunt|retard|nigger|faggot|kill\\s+yourself|die\\s+idiot|hate\\s+you\\s+all)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private final GeminiClient geminiClient;
    private final ObjectMapper objectMapper;

    public ModerationAiService(GeminiClient geminiClient, ObjectMapper objectMapper) {
        this.geminiClient = geminiClient;
        this.objectMapper = objectMapper;
    }

    public void validateMessageOrThrow(String text) {
        if (text == null || text.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Chat message cannot be empty");
        }

        if (BLOCKED_PATTERN.matcher(text).find()) {
            throw new ApiException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "Message blocked by AI moderation: abusive or inappropriate language is not permitted"
            );
        }

        if (!geminiClient.isConfigured()) {
            return;
        }

        String prompt = """
                You are a strict sports chat moderator for Krikbuzz Live.
                Evaluate the following fan chat message for harassment, hate speech, slurs, threats, severe profanity, or explicit abuse.
                Normal passionate cricket banter (e.g. "terrible shot", "what a yorker!", "come on India!") IS ALLOWED.
                Reply with ONLY raw JSON (no markdown fences): {"allowed": true|false, "reason": "short reason"}
                Message: "%s"
                """.formatted(text.replace("\"", "'"));

        Optional<String> raw = geminiClient.generateText(prompt, 0.0, 100);
        if (raw.isEmpty()) {
            // Safe fail-open if Gemini API temporarily fails
            return;
        }

        try {
            String cleaned = raw.get()
                    .replaceAll("^```json\\s*", "")
                    .replaceAll("^```\\s*", "")
                    .replaceAll("\\s*```$", "")
                    .trim();
            JsonNode node = objectMapper.readTree(cleaned);
            if (node.has("allowed") && !node.get("allowed").asBoolean(true)) {
                throw new ApiException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "Message blocked by AI moderation: inappropriate or abusive content"
                );
            }
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ignored) {
            // Malformed AI output must not break normal fan chat
        }
    }
}
