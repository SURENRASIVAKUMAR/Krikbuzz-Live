package com.krikbuzz.live.dto;

import com.krikbuzz.live.entity.Role;
import com.krikbuzz.live.entity.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class AuthDtos {

    private AuthDtos() {}

    public record SignupRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Valid email address is required")
            String email,

            @NotBlank(message = "Password is required")
            @Size(min = 6, max = 100, message = "Password must be between 6 and 100 characters")
            String password,

            @NotBlank(message = "Name is required")
            @Size(min = 2, max = 120, message = "Name must be between 2 and 120 characters")
            String name
    ) {}

    public record LoginRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Valid email address is required")
            String email,

            @NotBlank(message = "Password is required")
            String password
    ) {}

    public record UpdateProfileRequest(
            @NotBlank(message = "Name is required")
            @Size(min = 2, max = 120, message = "Name must be between 2 and 120 characters")
            String name,
            @Size(max = 64, message = "Favorite team max 64 characters")
            String favoriteTeam,
            @Size(max = 32, message = "Avatar color max 32 characters")
            String avatarColor
    ) {}

    public record UserDto(
            Long id,
            String email,
            String name,
            Role role,
            String avatarColor,
            String favoriteTeam,
            int currentPredictionStreak,
            int bestPredictionStreak,
            String streakTier,
            Instant createdAt
    ) {
        public static UserDto from(User user) {
            return new UserDto(
                    user.getId(),
                    user.getEmail(),
                    user.getName(),
                    user.getRole(),
                    user.getAvatarColor(),
                    user.getFavoriteTeam(),
                    user.getCurrentPredictionStreak(),
                    user.getBestPredictionStreak(),
                    user.getStreakTier(),
                    user.getCreatedAt()
            );
        }
    }

    public record AuthResponse(
            String token,
            UserDto user
    ) {}
}
