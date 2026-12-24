# Krikbuzz Live — System & Database Architecture

This document details the engineering architecture, concurrency controls, WebSocket sequence recovery protocol, relational database schema, and AI grounding pipeline powering **Krikbuzz Live**.

---

## 1. End-to-End System Topology

```mermaid
flowchart LR
    SPA["React 18 + Vite SPA<br/>(15 Routes, Dark/Light Theme)"]
    Nginx["Nginx / Vite Proxy"]
    REST["Spring Boot REST Controllers<br/>(/api/*)"]
    WSHub["MatchWebSocketHandler<br/>(/ws?matchId=...&since=...)"]
    Sec["Spring Security + JwtAuthenticationFilter"]
    Svc["Domain Services<br/>Match • Scoreboard • Analytics • Prediction • Poll • Chat"]
    Sim["DemoMatchScheduler &<br/>CricketSimulatorEngine"]
    MySQL[("XAMPP MySQL / MariaDB<br/>krikbuzz_live (15 Tables)")]
    AI["Async AI Workers<br/>(aiTaskExecutor)"]
    Gemini["Google Gemini REST API<br/>(gemini-2.5-flash)"]
    Redis[("Optional Redis Pub/Sub<br/>REDIS_ENABLED=true")]

    SPA -->|HTTPS / HTTP REST| Nginx
    SPA <-->|WebSocket Frames| Nginx
    Nginx --> REST
    Nginx <--> WSHub
    REST --> Sec --> Svc --> MySQL
    Sim -->|Pessimistic Write Lock + TX| MySQL
    Sim -->|afterCommit Dispatch| WSHub
    Sim -->|afterCommit Async| AI
    AI -->|REST| Gemini
    AI --> MySQL
    AI -->|commentary / win_probability / summary| WSHub
    WSHub <-->|Multi-Instance Event Fanout| Redis
```

---

## 2. Database Schema & Entity Relationships (`krikbuzz_live`)

Krikbuzz Live runs on **15 `InnoDB` tables** encoded in `utf8mb4_unicode_ci`:

```mermaid
erDiagram
    users ||--o{ predictions : places
    users ||--o{ prediction_scores : accumulates
    users ||--o{ fan_poll_votes : casts
    users ||--o{ chat_messages : writes
    users ||--o{ notifications : receives
    teams ||--o{ players : rosters
    teams ||--o{ matches : competes
    matches ||--o{ innings : contains
    matches ||--o{ balls : records
    matches ||--o{ predictions : accepts
    matches ||--o{ chat_messages : hosts
    innings ||--o{ balls : tracks
    innings ||--o| innings_summaries : summarizes
    balls ||--o| commentary : describes
    fan_polls ||--o{ fan_poll_votes : tallies

    users {
        bigint id PK
        varchar email UK
        varchar password_hash
        varchar role "FAN | ADMIN"
        int current_prediction_streak
        int best_prediction_streak
        varchar streak_tier
    }

    matches {
        varchar id PK
        varchar status "UPCOMING | LIVE | COMPLETED"
        int current_innings_number
        int next_seq
        int overs_limit
    }

    balls {
        bigint id PK
        varchar match_id FK
        int seq "UNIQUE(match_id, seq)"
        int innings_number
        int over_number
        int ball_in_over
        int total_ball_runs
        boolean legal_delivery
        boolean wicket
    }

    win_probability_snapshots {
        bigint id PK
        varchar match_id
        int seq "UNIQUE(match_id, seq)"
        double team_a_win_pct
        double team_b_win_pct
        int momentum_score
        varchar source "GEMINI | HEURISTIC"
    }

    fan_polls {
        bigint id PK
        varchar match_id
        varchar poll_key
        int over_number
        varchar status "OPEN | CLOSED"
    }

    fan_poll_votes {
        bigint id PK
        bigint poll_id FK
        bigint user_id FK
        varchar selected_option
    }
```

### Critical Relational Constraints
| Table | Constraint / Index | Purpose |
| :--- | :--- | :--- |
| `balls` | `uk_balls_match_seq (match_id, seq)` | Enforces strictly increasing, duplicate-free ball sequence numbers per match |
| `predictions` | `uk_prediction_user_over (match_id, user_id, innings_number, over_number)` | Guarantees one prediction per user per over even under concurrent submissions |
| `prediction_scores` | `uk_prediction_score_match_user (match_id, user_id)` | Prevents duplicate leaderboard score rows |
| `fan_poll_votes` | `uk_poll_vote_poll_user (poll_id, user_id)` | Prevents duplicate votes per user per poll at the database level |
| `win_probability_snapshots` | `uk_win_prob_match_seq (match_id, seq)` | Ensures idempotent async snapshot persistence per delivery |
| `innings` | `uk_innings_match_num (match_id, innings_number)` | Ensures atomic 1st/2nd innings progression |
| `innings_summaries` | `uk_summary_match_innings (match_id, innings_number)` | Prevents duplicate post-innings AI summaries |

---

## 3. Race-Free WebSocket Replay & Broadcast Protocol

Standard naive pub/sub handlers drop messages committed between the historical DB query and live subscription registration. `MatchWebSocketHandler` eliminates that window:

```mermaid
sequenceDiagram
    participant Client as Fan Client
    participant WS as MatchWebSocketHandler
    participant DB as MySQL (balls)
    participant Engine as CricketSimulatorEngine

    Client->>WS: Connect /ws?matchId=demo&since=105
    WS->>WS: Register ClientSessionState (replayComplete=false)
    par Concurrent Delivery Commit (#108)
        Engine->>DB: Insert Ball #108 & commit TX
        Engine-->>WS: TransactionSynchronization.afterCommit(#108)
        WS->>WS: replayComplete==false -> enqueue #108 in PriorityQueue liveBuffer
    and Historical Snapshot Query
        WS->>DB: SELECT * FROM balls WHERE match_id='demo' AND seq > 105 ORDER BY seq ASC
        DB-->>WS: Returns [106, 107, 108]
    end
    Note over WS: Acquire session sendLock
    WS-->>Client: Send #106, #107, #108 (lastSentSeq = 108)
    WS->>WS: Drain liveBuffer; skip any seq <= 108
    WS->>WS: Set replayComplete = true
    Engine-->>WS: afterCommit(#109)
    WS-->>Client: Immediately stream #109
```

### Design Guarantees
1. **Persistence Before Broadcast**: `CricketSimulatorEngine` dispatches events only inside `TransactionSynchronization.afterCommit()`, ensuring uncommitted rollbacks never leak to browsers.
2. **Zero Missed Events**: Registering `ClientSessionState` *before* querying `BallRepository` routes concurrent commits into `liveBuffer`.
3. **Zero Duplicates**: `lastSentSeq` + `PriorityQueue<BallDto>` strictly deduplicates overlaps between DB replay and `liveBuffer`, complemented by client-side `lastSeq` deduplication in `MatchWebSocketClient`.
4. **Decoupled Event Listeners**: Secondary post-commit handlers (`PredictionService.onOverCompleted`, `FanPollService.onOverCompleted`, `WinProbabilityService.onMatchReset`, `FanPollService.onMatchReset`) execute in isolated transactions (`Propagation.REQUIRES_NEW`) or async workers (`@Async("aiTaskExecutor")`).

---

## 4. Cricket Scoring Rules & Analytics Transparency

- **Legal Deliveries (`NONE`, `BYE`, `LEG_BYE`)**: Increment `legalBalls`, advance `ballInOver` (`1..6`), and rotate strike on odd runs or over completion.
- **Illegal Deliveries (`WIDE`, `NO_BALL`)**: Add penalty extra + any runs off the bat to `totalRuns` and team extras, **without** advancing `legalBalls`.
- **Run Rate**: Calculated strictly over legal deliveries (`(totalRuns * 6.0) / legalBalls`).
- **Heuristic Win Probability**: `WinProbabilityService` explicitly sets `heuristicModel: true` and calculates live probabilities from runs, target/RRR, wickets in hand, balls remaining, and recent over momentum—distinct from ML-trained models.
- **Outcome-Zone Wagon Wheel**: Because the `balls` table tracks scoring outcomes without spatial field coordinates (`shotCoordinatesAvailable: false`), `MatchAnalyticsService` maps deliveries deterministically into outcome zones (`SIX`, `FOUR`, `RUNNING`, `DOT`, `EXTRA`, `WICKET`) and surfaces an explicit data-scope disclosure in the UI.

---

## 5. AI Integration & Hallucination Guardrails

| Capability | Execution Model | Grounding & Failure Handling |
| :--- | :--- | :--- |
| **Ball Commentary** (`CommentaryAiService`) | `@Async("aiTaskExecutor")` post-commit | Prompt passes exact `BallDto` facts only; falls back immediately to deterministic TV commentary templates when `GEMINI_API_KEY` is absent or rate-limited |
| **Win Probability Insight** (`WinProbabilityService`) | `@Async("aiTaskExecutor")` on key moments (`WICKET`, `SIX`, `FOUR`, `BIG_OVER`, >=4% swing) | Grounded in score, overs, striker/bowler, and heuristic win %; falls back safely to deterministic analysis |
| **Ask the Match AI** (`AskMatchAiService`) | Synchronous verified DB query -> Gemini | Out-of-scope questions (weather, tickets, career trivia) trigger guardrail refusal; every numeric token in Gemini's reply is verified against DB telemetry before returning |
| **Chat Moderation** (`ModerationAiService`) | Synchronous pre-insert check | Regex baseline profanity filter + Gemini classifier rejecting abuse with `HTTP 422` before DB write; fails open on network outages so valid fan chat never stalls |
| **Innings Summary** (`InningsSummaryAiService`) | `@Async` on innings completion / on-demand | Persists 1 summary + 3 highlights grounded in innings totals, run rate, extras, top batters, and top bowlers |

---

## 6. Horizontal Scaling Bridge (Optional Redis Pub/Sub)

Setting `REDIS_ENABLED=true` activates `RedisPubSubConfig` and `RedisMatchEventBridge`:
- Committed `BallDto` frames are tagged with an ephemeral `originInstanceId` and published to Redis channel `krikbuzz:match-events`.
- Peer backend instances subscribe and fan out frames to their locally connected WebSocket sessions, ignoring frames originating from themselves to avoid echo loops.
- MySQL remains the single authoritative persistence store for sequence replay (`/ws?since=<seq>`).
