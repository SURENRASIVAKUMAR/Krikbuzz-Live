package com.krikbuzz.live.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "commentary",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_commentary_match_seq", columnNames = {"match_id", "seq"})
        })
public class Commentary {

    public enum CommentarySource {
        GEMINI,
        TEMPLATE
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ball_id", nullable = false, unique = true)
    private Ball ball;

    @Column(nullable = false)
    private int seq;

    @Column(nullable = false, length = 500)
    private String text;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private CommentarySource source = CommentarySource.TEMPLATE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Match getMatch() { return match; }
    public void setMatch(Match match) { this.match = match; }

    public Ball getBall() { return ball; }
    public void setBall(Ball ball) { this.ball = ball; }

    public int getSeq() { return seq; }
    public void setSeq(int seq) { this.seq = seq; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }

    public CommentarySource getSource() { return source; }
    public void setSource(CommentarySource source) { this.source = source; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
