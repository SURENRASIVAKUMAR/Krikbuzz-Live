package com.krikbuzz.live.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "players", indexes = {
        @Index(name = "idx_players_team", columnList = "team_id")
})
public class Player {

    public enum PlayerRole {
        BATTER,
        BOWLER,
        ALL_ROUNDER,
        WICKET_KEEPER
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @Column(nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private PlayerRole role;

    @Column(name = "batting_style", length = 64)
    private String battingStyle;

    @Column(name = "bowling_style", length = 64)
    private String bowlingStyle;

    @Column(name = "jersey_number")
    private Integer jerseyNumber;

    @Column(name = "batting_order", nullable = false)
    private int battingOrder = 1;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Team getTeam() { return team; }
    public void setTeam(Team team) { this.team = team; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public PlayerRole getRole() { return role; }
    public void setRole(PlayerRole role) { this.role = role; }

    public String getBattingStyle() { return battingStyle; }
    public void setBattingStyle(String battingStyle) { this.battingStyle = battingStyle; }

    public String getBowlingStyle() { return bowlingStyle; }
    public void setBowlingStyle(String bowlingStyle) { this.bowlingStyle = bowlingStyle; }

    public Integer getJerseyNumber() { return jerseyNumber; }
    public void setJerseyNumber(Integer jerseyNumber) { this.jerseyNumber = jerseyNumber; }

    public int getBattingOrder() { return battingOrder; }
    public void setBattingOrder(int battingOrder) { this.battingOrder = battingOrder; }
}
