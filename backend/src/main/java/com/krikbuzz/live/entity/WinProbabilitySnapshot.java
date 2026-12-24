package com.krikbuzz.live.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "win_probability_snapshots",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_win_prob_match_seq", columnNames = {"match_id", "seq"})
        },
        indexes = {
                @Index(name = "idx_win_prob_match_seq", columnList = "match_id, seq")
        })
public class WinProbabilitySnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "match_id", nullable = false, length = 64)
    private String matchId;

    @Column(nullable = false)
    private int seq;

    @Column(name = "innings_number", nullable = false)
    private int inningsNumber;

    @Column(name = "over_number", nullable = false)
    private int overNumber;

    @Column(name = "overs_snapshot", nullable = false, length = 16)
    private String oversSnapshot;

    @Column(name = "score_snapshot", nullable = false, length = 32)
    private String scoreSnapshot;

    @Column(name = "team_a_win_pct", nullable = false)
    private double teamAWinPct;

    @Column(name = "team_b_win_pct", nullable = false)
    private double teamBWinPct;

    @Column(name = "momentum_score", nullable = false)
    private int momentumScore;

    @Column(name = "event_tag", length = 32)
    private String eventTag = "NONE";

    @Column(length = 512)
    private String explanation;

    @Column(length = 24)
    private String source = "HEURISTIC";

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getMatchId() { return matchId; }
    public void setMatchId(String matchId) { this.matchId = matchId; }

    public int getSeq() { return seq; }
    public void setSeq(int seq) { this.seq = seq; }

    public int getInningsNumber() { return inningsNumber; }
    public void setInningsNumber(int inningsNumber) { this.inningsNumber = inningsNumber; }

    public int getOverNumber() { return overNumber; }
    public void setOverNumber(int overNumber) { this.overNumber = overNumber; }

    public String getOversSnapshot() { return oversSnapshot; }
    public void setOversSnapshot(String oversSnapshot) { this.oversSnapshot = oversSnapshot; }

    public String getScoreSnapshot() { return scoreSnapshot; }
    public void setScoreSnapshot(String scoreSnapshot) { this.scoreSnapshot = scoreSnapshot; }

    public double getTeamAWinPct() { return teamAWinPct; }
    public void setTeamAWinPct(double teamAWinPct) { this.teamAWinPct = teamAWinPct; }

    public double getTeamBWinPct() { return teamBWinPct; }
    public void setTeamBWinPct(double teamBWinPct) { this.teamBWinPct = teamBWinPct; }

    public int getMomentumScore() { return momentumScore; }
    public void setMomentumScore(int momentumScore) { this.momentumScore = momentumScore; }

    public String getEventTag() { return eventTag; }
    public void setEventTag(String eventTag) { this.eventTag = eventTag; }

    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
