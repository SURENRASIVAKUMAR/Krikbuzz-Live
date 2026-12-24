package com.krikbuzz.live.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "fan_poll_votes",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_poll_vote_poll_user", columnNames = {"poll_id", "user_id"})
        },
        indexes = {
                @Index(name = "idx_poll_votes_poll", columnList = "poll_id")
        })
public class FanPollVote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "poll_id", nullable = false)
    private FanPoll poll;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "selected_option", nullable = false, length = 120)
    private String selectedOption;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public FanPoll getPoll() { return poll; }
    public void setPoll(FanPoll poll) { this.poll = poll; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getSelectedOption() { return selectedOption; }
    public void setSelectedOption(String selectedOption) { this.selectedOption = selectedOption; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
