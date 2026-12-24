-- Krikbuzz Live Migration for F1 (Win Probability), F7 (Prediction Streaks & Live Fan Polls)
-- Safe idempotent schema migration for MySQL / MariaDB (XAMPP krikbuzz_live)

ALTER TABLE users
    ADD COLUMN IF NOT EXISTS current_prediction_streak INT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS best_prediction_streak INT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS streak_tier VARCHAR(40) NULL;

ALTER TABLE prediction_scores
    ADD COLUMN IF NOT EXISTS current_streak INT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS best_streak INT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS streak_tier VARCHAR(40) NULL;

CREATE TABLE IF NOT EXISTS win_probability_snapshots (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    match_id VARCHAR(64) NOT NULL,
    seq INT NOT NULL,
    innings_number INT NOT NULL,
    over_number INT NOT NULL,
    overs_snapshot VARCHAR(16) NOT NULL,
    score_snapshot VARCHAR(32) NOT NULL,
    team_a_win_pct DOUBLE NOT NULL,
    team_b_win_pct DOUBLE NOT NULL,
    momentum_score INT NOT NULL,
    event_tag VARCHAR(32),
    explanation VARCHAR(512),
    source VARCHAR(24),
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_win_prob_match_seq UNIQUE (match_id, seq),
    INDEX idx_win_prob_match_seq (match_id, seq)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS fan_polls (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    match_id VARCHAR(64) NOT NULL,
    poll_key VARCHAR(64) NOT NULL,
    innings_number INT NOT NULL,
    over_number INT NOT NULL,
    question VARCHAR(240) NOT NULL,
    options_json TEXT NOT NULL,
    status VARCHAR(16) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    INDEX idx_fan_polls_match_status (match_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS fan_poll_votes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    poll_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    selected_option VARCHAR(120) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_poll_vote_poll_user UNIQUE (poll_id, user_id),
    INDEX idx_poll_votes_poll (poll_id),
    CONSTRAINT fk_poll_vote_poll FOREIGN KEY (poll_id) REFERENCES fan_polls(id) ON DELETE CASCADE,
    CONSTRAINT fk_poll_vote_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
