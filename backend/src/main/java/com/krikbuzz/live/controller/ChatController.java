package com.krikbuzz.live.controller;

import com.krikbuzz.live.dto.ChatDtos.ChatMessageDto;
import com.krikbuzz.live.dto.ChatDtos.SendChatRequest;
import com.krikbuzz.live.security.UserPrincipal;
import com.krikbuzz.live.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/matches/{id}/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> history(@PathVariable String id) {
        return ResponseEntity.ok(Map.of("messages", chatService.getRecentMessages(id)));
    }

    @PostMapping
    public ResponseEntity<ChatMessageDto> send(
            @PathVariable String id,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody SendChatRequest request) {
        ChatMessageDto saved = chatService.postMessage(id, principal.getId(), request.text());
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }
}
