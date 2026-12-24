package com.krikbuzz.live.config;

import com.krikbuzz.live.websocket.MatchWebSocketHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final MatchWebSocketHandler matchWebSocketHandler;
    private final String[] allowedOrigins;

    public WebSocketConfig(
            MatchWebSocketHandler matchWebSocketHandler,
            @Value("${krikbuzz.cors.allowed-origins}") String allowedOriginsCsv) {
        this.matchWebSocketHandler = matchWebSocketHandler;
        this.allowedOrigins = allowedOriginsCsv.split(",");
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(matchWebSocketHandler, "/ws")
                .setAllowedOriginPatterns("*");
    }
}
