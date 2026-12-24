package com.krikbuzz.live.service;

import com.krikbuzz.live.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimiterService {

    private static final int MAX_MESSAGES_PER_WINDOW = 5;
    private static final long WINDOW_MS = 10_000L;

    private final ConcurrentHashMap<Long, Deque<Long>> chatWindows = new ConcurrentHashMap<>();

    public void checkChatRateLimit(Long userId) {
        long now = System.currentTimeMillis();
        Deque<Long> timestamps = chatWindows.computeIfAbsent(userId, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && (now - timestamps.peekFirst()) >= WINDOW_MS) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= MAX_MESSAGES_PER_WINDOW) {
                throw new ApiException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Rate limit exceeded: maximum 5 chat messages per 10 seconds"
                );
            }
            timestamps.addLast(now);
        }
    }
}
