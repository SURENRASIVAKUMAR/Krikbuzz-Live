package com.krikbuzz.live.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "innings_summaries",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_summary_match_innings", columnNames = {"match_id", "innings_number"})
        })
public class InningsSummary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "innings_id", nullable = false, unique = true)
    private Innings innings;

    @Column(name = "innings_number", nullable = false)
    private int inningsNumber;

    @Column(name = "summary_text", nullable = false, columnDefinition = "TEXT")
    private String summaryText;

    @Column(name = "highlights_json", nullable = false, columnDefinition = "TEXT")
    private String highlightsJson;

    @Column(name = "verified_stats_json", nullable = false, columnDefinition = "TEXT")
    private String verifiedStatsJson;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Commentary.CommentarySource source = Commentary.CommentarySource.TEMPLATE;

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

    public String getSummaryText() { return summaryText; }
    public void setSummaryText(String summaryText) { this.summaryText = summaryText; }

    public String getHighlightsJson() { return highlightsJson; }
    public void setHighlightsJson(String highlightsJson) { this.highlightsJson = highlightsJson; }

    public String getVerifiedStatsJson() { return verifiedStatsJson; }
    public void setVerifiedStatsJson(String verifiedStatsJson) { this.verifiedStatsJson = verifiedStatsJson; }

    public Commentary.CommentarySource getSource() { return source; }
    public void setSource(Commentary.CommentarySource source) { this.source = source; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
