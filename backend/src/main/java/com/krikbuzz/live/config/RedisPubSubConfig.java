package com.krikbuzz.live.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.live.dto.MatchDtos.BallDto;
import com.krikbuzz.live.service.MatchEventListener;
import com.krikbuzz.live.websocket.MatchWebSocketHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Configuration
@ConditionalOnProperty(name = "krikbuzz.redis.enabled", havingValue = "true")
public class RedisPubSubConfig {

    public static final String CHANNEL = "krikbuzz:match-events";

    @Bean
    public LettuceConnectionFactory redisConnectionFactory(
            @Value("${krikbuzz.redis.host:localhost}") String host,
            @Value("${krikbuzz.redis.port:6379}") int port) {
        return new LettuceConnectionFactory(new RedisStandaloneConfiguration(host, port));
    }

    @Bean
    public StringRedisTemplate stringRedisTemplate(LettuceConnectionFactory factory) {
        return new StringRedisTemplate(factory);
    }

    @Bean
    public RedisMessageListenerContainer redisMessageListenerContainer(
            LettuceConnectionFactory factory,
            RedisMatchEventBridge bridge) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(factory);
        container.addMessageListener((message, pattern) -> bridge.onRemoteMessage(new String(message.getBody())),
                new ChannelTopic(CHANNEL));
        return container;
    }

    @Component
    @ConditionalOnProperty(name = "krikbuzz.redis.enabled", havingValue = "true")
    public static class RedisMatchEventBridge implements MatchEventListener {
        private static final Logger log = LoggerFactory.getLogger(RedisMatchEventBridge.class);

        private final String instanceId = UUID.randomUUID().toString();
        private final StringRedisTemplate redisTemplate;
        private final ObjectMapper objectMapper;
        private final MatchWebSocketHandler webSocketHandler;

        public RedisMatchEventBridge(
                StringRedisTemplate redisTemplate,
                ObjectMapper objectMapper,
                MatchWebSocketHandler webSocketHandler) {
            this.redisTemplate = redisTemplate;
            this.objectMapper = objectMapper;
            this.webSocketHandler = webSocketHandler;
        }

        @Override
        public void onBallCommitted(BallDto ballDto) {
            try {
                String envelope = objectMapper.writeValueAsString(Map.of(
                        "originInstanceId", instanceId,
                        "ball", ballDto
                ));
                redisTemplate.convertAndSend(CHANNEL, envelope);
            } catch (Exception ex) {
                log.warn("Redis publish failed: {}", ex.getMessage());
            }
        }

        public void onRemoteMessage(String raw) {
            try {
                var root = objectMapper.readTree(raw);
                String origin = root.path("originInstanceId").asText("");
                if (instanceId.equals(origin)) {
                    return; // Deduplicate messages originating from this instance
                }
                BallDto ball = objectMapper.treeToValue(root.path("ball"), BallDto.class);
                if (ball != null) {
                    webSocketHandler.onBallCommitted(ball);
                }
            } catch (Exception ex) {
                log.warn("Redis message parse failed: {}", ex.getMessage());
            }
        }
    }
}
