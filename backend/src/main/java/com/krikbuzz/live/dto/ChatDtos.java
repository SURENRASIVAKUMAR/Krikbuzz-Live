package com.krikbuzz.live.dto;

import com.krikbuzz.live.entity.ChatMessage;
import com.krikbuzz.live.entity.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class ChatDtos {

    private ChatDtos() {}

    public record SendChatRequest(
            @NotBlank(message = "text is required")
            @Size(min = 1, max = 500, message = "Message must be between 1 and 500 characters")
            String text
    ) {}

    public record ChatMessageDto(
            String type,
            Long id,
            String matchId,
            Long userId,
            String userName,
            Role userRole,
            String avatarColor,
            String text,
            Instant createdAt
    ) {
        public static ChatMessageDto from(ChatMessage msg) {
            return new ChatMessageDto(
                    "chat",
                    msg.getId(),
                    msg.getMatch().getId(),
                    msg.getUser().getId(),
                    msg.getUser().getName(),
                    msg.getUser().getRole(),
                    msg.getUser().getAvatarColor(),
                    msg.getText(),
                    msg.getCreatedAt()
            );
        }
    }
}
