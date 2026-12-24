package com.krikbuzz.live.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "users", indexes = {
        @Index(name = "idx_users_email", columnList = "email", unique = true)
})
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 191)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role = Role.FAN;

    @Column(name = "avatar_color", length = 32)
    private String avatarColor = "#10b981";

    @Column(name = "favorite_team", length = 64)
    private String favoriteTeam;

    @Column(name = "current_prediction_streak", nullable = false)
    private int currentPredictionStreak = 0;

    @Column(name = "best_prediction_streak", nullable = false)
    private int bestPredictionStreak = 0;

    @Column(name = "streak_tier", length = 40)
    private String streakTier;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public String getAvatarColor() { return avatarColor; }
    public void setAvatarColor(String avatarColor) { this.avatarColor = avatarColor; }

    public String getFavoriteTeam() { return favoriteTeam; }
    public void setFavoriteTeam(String favoriteTeam) { this.favoriteTeam = favoriteTeam; }

    public int getCurrentPredictionStreak() { return currentPredictionStreak; }
    public void setCurrentPredictionStreak(int currentPredictionStreak) { this.currentPredictionStreak = currentPredictionStreak; }

    public int getBestPredictionStreak() { return bestPredictionStreak; }
    public void setBestPredictionStreak(int bestPredictionStreak) { this.bestPredictionStreak = bestPredictionStreak; }

    public String getStreakTier() { return streakTier; }
    public void setStreakTier(String streakTier) { this.streakTier = streakTier; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
