package com.krikbuzz.live.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.live.dto.MatchDtos.BallDto;
import com.krikbuzz.live.service.MatchEventListener;
import com.krikbuzz.live.service.MatchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

@Component
public class MatchWebSocketHandler extends TextWebSocketHandler implements MatchEventListener {

    private static final Logger log = LoggerFactory.getLogger(MatchWebSocketHandler.class);

    private final MatchService matchService;
    private final ObjectMapper objectMapper;
    private final ConcurrentHashMap<String, CopyOnWriteArraySet<ClientSessionState>> sessionsByMatch = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, ClientSessionState> stateBySessionId = new ConcurrentHashMap<>();

    public MatchWebSocketHandler(MatchService matchService, ObjectMapper objectMapper) {
        this.matchService = matchService;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        QueryParams params = parseQueryParams(session.getUri());
        ClientSessionState state = new ClientSessionState(params.matchId(), session);

        // Register BEFORE reading DB snapshot so concurrent commits buffer instead of being missed
        stateBySessionId.put(session.getId(), state);
        sessionsByMatch.computeIfAbsent(params.matchId(), k -> new CopyOnWriteArraySet<>()).add(state);

        try {
            List<BallDto> missed = matchService.getBallsSince(params.matchId(), params.since());
            synchronized (state.sendLock) {
                for (BallDto ball : missed) {
                    if (ball.seq() > state.lastSentSeq) {
                        sendJsonLocked(state.session, ball);
                        state.lastSentSeq = ball.seq();
                    }
                }
                while (!state.liveBuffer.isEmpty()) {
                    BallDto buffered = state.liveBuffer.poll();
                    if (buffered != null && buffered.seq() > state.lastSentSeq) {
                        sendJsonLocked(state.session, buffered);
                        state.lastSentSeq = buffered.seq();
                    }
                }
                state.replayComplete = true;
            }
        } catch (Exception ex) {
            log.warn("WebSocket replay failed for session {}: {}", session.getId(), ex.getMessage());
            try {
                session.close(CloseStatus.SERVER_ERROR);
            } catch (IOException ignored) {
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        cleanupSession(session);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        cleanupSession(session);
    }

    @Override
    public void onBallCommitted(BallDto ballDto) {
        CopyOnWriteArraySet<ClientSessionState> states = sessionsByMatch.get(ballDto.matchId());
        if (states == null || states.isEmpty()) {
            return;
        }
        String payload;
        try {
            payload = objectMapper.writeValueAsString(ballDto);
        } catch (IOException ex) {
            log.error("Failed to serialize ball DTO", ex);
            return;
        }

        for (ClientSessionState state : states) {
            if (!state.session.isOpen()) {
                cleanupSession(state.session);
                continue;
            }
            synchronized (state.sendLock) {
                if (!state.replayComplete) {
                    state.liveBuffer.offer(ballDto);
                    continue;
                }
                if (ballDto.seq() > state.lastSentSeq) {
                    try {
                        state.session.sendMessage(new TextMessage(payload));
                        state.lastSentSeq = ballDto.seq();
                    } catch (IOException ex) {
                        cleanupSession(state.session);
                    }
                }
            }
        }
    }

    public void broadcastEvent(String matchId, Object eventPayload) {
        CopyOnWriteArraySet<ClientSessionState> states = sessionsByMatch.get(matchId);
        if (states == null || states.isEmpty()) {
            return;
        }
        String json;
        try {
            json = objectMapper.writeValueAsString(eventPayload);
        } catch (IOException ex) {
            log.error("Failed to serialize event payload", ex);
            return;
        }

        for (ClientSessionState state : states) {
            if (!state.session.isOpen()) {
                cleanupSession(state.session);
                continue;
            }
            synchronized (state.sendLock) {
                try {
                    state.session.sendMessage(new TextMessage(json));
                } catch (IOException ex) {
                    cleanupSession(state.session);
                }
            }
        }
    }

    public int getActiveClientCount(String matchId) {
        CopyOnWriteArraySet<ClientSessionState> states = sessionsByMatch.get(matchId);
        return states == null ? 0 : states.size();
    }

    private void sendJsonLocked(WebSocketSession session, Object payload) throws IOException {
        if (session.isOpen()) {
            session.sendMessage(new TextMessage(objectMapper.writeValueAsString(payload)));
        }
    }

    private void cleanupSession(WebSocketSession session) {
        ClientSessionState removed = stateBySessionId.remove(session.getId());
        if (removed != null) {
            CopyOnWriteArraySet<ClientSessionState> set = sessionsByMatch.get(removed.matchId);
            if (set != null) {
                set.remove(removed);
            }
        }
    }

    private QueryParams parseQueryParams(URI uri) {
        String matchId = "demo";
        int since = 0;
        if (uri != null) {
            var params = UriComponentsBuilder.fromUri(uri).build().getQueryParams();
            String m = params.getFirst("matchId");
            if (m != null && !m.isBlank()) {
                matchId = m.trim();
            }
            String s = params.getFirst("since");
            if (s != null && !s.isBlank()) {
                try {
                    since = Math.max(0, Integer.parseInt(s.trim()));
                } catch (NumberFormatException ignored) {
                    since = 0;
                }
            }
        }
        return new QueryParams(matchId, since);
    }

    private record QueryParams(String matchId, int since) {}

    private static class ClientSessionState {
        final String matchId;
        final WebSocketSession session;
        final Object sendLock = new Object();
        final PriorityQueue<BallDto> liveBuffer = new PriorityQueue<>(Comparator.comparingInt(BallDto::seq));
        int lastSentSeq = 0;
        boolean replayComplete = false;

        ClientSessionState(String matchId, WebSocketSession session) {
            this.matchId = matchId;
            this.session = session;
        }
    }
}
