package com.krikbuzz.live.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "fan_polls", indexes = {
        @Index(name = "idx_fan_polls_match_status", columnList = "match_id, status")
})
public class FanPoll {

    public enum PollStatus {
        OPEN,
        CLOSED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "match_id", nullable = false, length = 64)
    private String matchId;

    @Column(name = "poll_key", nullable = false, length = 64)
    private String pollKey;

    @Column(name = "innings_number", nullable = false)
    private int inningsNumber = 1;

    @Column(name = "over_number", nullable = false)
    private int overNumber = 1;

    @Column(nullable = false, length = 240)
    private String question;

    @Column(name = "options_json", nullable = false, columnDefinition = "TEXT")
    private String optionsJson;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private PollStatus status = PollStatus.OPEN;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getMatchId() { return matchId; }
    public void setMatchId(String matchId) { this.matchId = matchId; }

    public String getPollKey() { return pollKey; }
    public void setPollKey(String pollKey) { this.pollKey = pollKey; }

    public int getInningsNumber() { return inningsNumber; }
    public void setInningsNumber(int inningsNumber) { this.inningsNumber = inningsNumber; }

    public int getOverNumber() { return overNumber; }
    public void setOverNumber(int overNumber) { this.overNumber = overNumber; }

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public String getOptionsJson() { return optionsJson; }
    public void setOptionsJson(String optionsJson) { this.optionsJson = optionsJson; }

    public PollStatus getStatus() { return status; }
    public void setStatus(PollStatus status) { this.status = status; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
