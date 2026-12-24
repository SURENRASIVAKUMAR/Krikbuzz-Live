package com.krikbuzz.live.controller;

import com.krikbuzz.live.entity.Notification;
import com.krikbuzz.live.repository.NotificationRepository;
import com.krikbuzz.live.security.UserPrincipal;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationRepository notificationRepository;

    public NotificationController(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> list(@AuthenticationPrincipal UserPrincipal principal) {
        List<Notification> items = principal != null
                ? notificationRepository.findTop30ByUserIdOrUserIsNullOrderByCreatedAtDesc(principal.getId())
                : notificationRepository.findTop30ByUserIsNullOrderByCreatedAtDesc();

        List<Map<String, Object>> dtos = items.stream()
                .map(n -> Map.<String, Object>of(
                        "id", n.getId(),
                        "matchId", n.getMatchId() != null ? n.getMatchId() : "",
                        "title", n.getTitle(),
                        "message", n.getMessage(),
                        "type", n.getType().name(),
                        "read", n.isRead(),
                        "createdAt", n.getCreatedAt().toString()
                ))
                .toList();

        return ResponseEntity.ok(Map.of("notifications", dtos));
    }
}
