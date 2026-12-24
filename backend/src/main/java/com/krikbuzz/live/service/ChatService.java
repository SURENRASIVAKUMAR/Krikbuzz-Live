package com.krikbuzz.live.service;

import com.krikbuzz.live.ai.ModerationAiService;
import com.krikbuzz.live.dto.ChatDtos.ChatMessageDto;
import com.krikbuzz.live.entity.ChatMessage;
import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.entity.User;
import com.krikbuzz.live.exception.ApiException;
import com.krikbuzz.live.repository.ChatMessageRepository;
import com.krikbuzz.live.repository.MatchRepository;
import com.krikbuzz.live.repository.UserRepository;
import com.krikbuzz.live.websocket.MatchWebSocketHandler;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class ChatService {

    private final ChatMessageRepository chatMessageRepository;
    private final MatchRepository matchRepository;
    private final UserRepository userRepository;
    private final RateLimiterService rateLimiterService;
    private final ModerationAiService moderationAiService;
    private final MatchWebSocketHandler webSocketHandler;

    public ChatService(
            ChatMessageRepository chatMessageRepository,
            MatchRepository matchRepository,
            UserRepository userRepository,
            RateLimiterService rateLimiterService,
            ModerationAiService moderationAiService,
            MatchWebSocketHandler webSocketHandler) {
        this.chatMessageRepository = chatMessageRepository;
        this.matchRepository = matchRepository;
        this.userRepository = userRepository;
        this.rateLimiterService = rateLimiterService;
        this.moderationAiService = moderationAiService;
        this.webSocketHandler = webSocketHandler;
    }

    @Transactional(readOnly = true)
    public List<ChatMessageDto> getRecentMessages(String matchId) {
        if (!matchRepository.existsById(matchId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Match not found: " + matchId);
        }
        List<ChatMessage> latest = new ArrayList<>(chatMessageRepository.findTop100ByMatchIdOrderByCreatedAtDesc(matchId));
        Collections.reverse(latest);
        return latest.stream().map(ChatMessageDto::from).toList();
    }

    @Transactional
    public ChatMessageDto postMessage(String matchId, Long userId, String rawText) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found: " + matchId));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));

        String text = rawText == null ? "" : rawText.trim();
        if (text.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Chat message cannot be empty");
        }

        // Enforce server-side rate limit (5 messages / 10 seconds / user)
        rateLimiterService.checkChatRateLimit(userId);

        // Enforce AI moderation (HTTP 422 if blocked; never saved in DB)
        moderationAiService.validateMessageOrThrow(text);

        ChatMessage message = new ChatMessage();
        message.setMatch(match);
        message.setUser(user);
        message.setText(text);

        ChatMessage saved = chatMessageRepository.save(message);
        ChatMessageDto dto = ChatMessageDto.from(saved);
        webSocketHandler.broadcastEvent(matchId, dto);
        return dto;
    }
}
