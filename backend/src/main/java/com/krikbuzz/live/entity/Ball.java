package com.krikbuzz.live.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "balls",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_balls_match_seq", columnNames = {"match_id", "seq"})
        },
        indexes = {
                @Index(name = "idx_balls_match_seq", columnList = "match_id, seq"),
                @Index(name = "idx_balls_match_innings_over", columnList = "match_id, innings_number, over_number")
        })
public class Ball {

    public enum ExtraType {
        NONE,
        WIDE,
        NO_BALL,
        BYE,
        LEG_BYE
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "innings_id", nullable = false)
    private Innings innings;

    @Column(name = "innings_number", nullable = false)
    private int inningsNumber;

    @Column(nullable = false)
    private int seq;

    @Column(name = "over_number", nullable = false)
    private int overNumber;

    @Column(name = "ball_in_over", nullable = false)
    private int ballInOver;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "striker_id", nullable = false)
    private Player striker;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "non_striker_id", nullable = false)
    private Player nonStriker;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "bowler_id", nullable = false)
    private Player bowler;

    @Column(name = "runs_off_bat", nullable = false)
    private int runsOffBat = 0;

    @Column(name = "extra_runs", nullable = false)
    private int extraRuns = 0;

    @Column(name = "total_ball_runs", nullable = false)
    private int totalBallRuns = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "extra_type", nullable = false, length = 16)
    private ExtraType extraType = ExtraType.NONE;

    @Column(name = "legal_delivery", nullable = false)
    private boolean legalDelivery = true;

    @Column(nullable = false)
    private boolean wicket = false;

    @Column(name = "wicket_type", length = 64)
    private String wicketType;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "dismissed_player_id")
    private Player dismissedPlayer;

    @Column(name = "score_snapshot", nullable = false, length = 32)
    private String scoreSnapshot;

    @Column(name = "overs_snapshot", nullable = false, length = 16)
    private String oversSnapshot;

    @Column(name = "short_label", nullable = false, length = 16)
    private String shortLabel;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Match getMatch() { return match; }
    public void setMatch(Match match) { this.match = match; }

    public Innings getInnings() { return innings; }
    public void setInnings(Innings innings) { this.innings = innings; }

    public int getInningsNumber() { return inningsNumber; }
    public void setInningsNumber(int inningsNumber) { this.inningsNumber = inningsNumber; }

    public int getSeq() { return seq; }
    public void setSeq(int seq) { this.seq = seq; }

    public int getOverNumber() { return overNumber; }
    public void setOverNumber(int overNumber) { this.overNumber = overNumber; }

    public int getBallInOver() { return ballInOver; }
    public void setBallInOver(int ballInOver) { this.ballInOver = ballInOver; }

    public Player getStriker() { return striker; }
    public void setStriker(Player striker) { this.striker = striker; }

    public Player getNonStriker() { return nonStriker; }
    public void setNonStriker(Player nonStriker) { this.nonStriker = nonStriker; }

    public Player getBowler() { return bowler; }
    public void setBowler(Player bowler) { this.bowler = bowler; }

    public int getRunsOffBat() { return runsOffBat; }
    public void setRunsOffBat(int runsOffBat) { this.runsOffBat = runsOffBat; }

    public int getExtraRuns() { return extraRuns; }
    public void setExtraRuns(int extraRuns) { this.extraRuns = extraRuns; }

    public int getTotalBallRuns() { return totalBallRuns; }
    public void setTotalBallRuns(int totalBallRuns) { this.totalBallRuns = totalBallRuns; }

    public ExtraType getExtraType() { return extraType; }
    public void setExtraType(ExtraType extraType) { this.extraType = extraType; }

    public boolean isLegalDelivery() { return legalDelivery; }
    public void setLegalDelivery(boolean legalDelivery) { this.legalDelivery = legalDelivery; }

    public boolean isWicket() { return wicket; }
    public void setWicket(boolean wicket) { this.wicket = wicket; }

    public String getWicketType() { return wicketType; }
    public void setWicketType(String wicketType) { this.wicketType = wicketType; }

    public Player getDismissedPlayer() { return dismissedPlayer; }
    public void setDismissedPlayer(Player dismissedPlayer) { this.dismissedPlayer = dismissedPlayer; }

    public String getScoreSnapshot() { return scoreSnapshot; }
    public void setScoreSnapshot(String scoreSnapshot) { this.scoreSnapshot = scoreSnapshot; }

    public String getOversSnapshot() { return oversSnapshot; }
    public void setOversSnapshot(String oversSnapshot) { this.oversSnapshot = oversSnapshot; }

    public String getShortLabel() { return shortLabel; }
    public void setShortLabel(String shortLabel) { this.shortLabel = shortLabel; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
