<div align="center">
  <img src="docs/assets/krikbuzz-logo.png" alt="Krikbuzz Live Logo" width="128" />
  <h1>Krikbuzz Live</h1>
  <p><strong>Real-Time Cricket Match Centre, Live Analytics &amp; Verified Match AI Platform</strong></p>

  <p>
    <img src="https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 21" />
    <img src="https://img.shields.io/badge/Spring_Boot-3.5-6DB33F?style=for-the-badge&logo=springboot&logoColor=white" alt="Spring Boot 3.5" />
    <img src="https://img.shields.io/badge/React-18-20232A?style=for-the-badge&logo=react&logoColor=61DAFB" alt="React 18" />
    <img src="https://img.shields.io/badge/Vite-6-646CFF?style=for-the-badge&logo=vite&logoColor=white" alt="Vite 6" />
    <img src="https://img.shields.io/badge/MySQL-InnoDB_UTF8MB4-4479A1?style=for-the-badge&logo=mysql&logoColor=white" alt="MySQL" />
    <img src="https://img.shields.io/badge/WebSocket-Sequence_Replay-0EA5E9?style=for-the-badge" alt="WebSocket" />
    <img src="https://img.shields.io/badge/Gemini_AI-DB_Grounded-8E75B2?style=for-the-badge&logo=googlegemini&logoColor=white" alt="Google Gemini AI" />
  </p>

  <p>
    <a href="#key-highlights">Key Highlights</a> •
    <a href="#visual-showcase">Screenshots</a> •
    <a href="#system-architecture">Architecture</a> •
    <a href="#api-and-websocket-reference">API &amp; WebSocket</a> •
    <a href="#local-installation--setup">Local Setup</a> •
    <a href="#testing--verification-results">Verification</a>
  </p>
</div>

---

## Project Overview

**Krikbuzz Live** is a full-stack real-time cricket broadcasting, match analytics, fan prediction, and AI engagement platform engineered with **Spring Boot 3**, **React 18 + Vite**, **MySQL/MariaDB**, a custom **sequence-aware WebSocket hub**, and **Google Gemini AI**.

Rather than polling static endpoints or mocking live state in the frontend, Krikbuzz Live runs a transactional backend match engine (`matchId=demo` plus admin-created fixtures) that persists every delivery to MySQL with strictly monotonic sequence numbers before broadcasting updates across connected WebSocket clients—even recovering missed deliveries cleanly after network disconnects.

---

## Key Highlights

- **Transaction-Safe Cricket Simulator**: Pessimistic row locking (`findByIdForUpdate`) ensures legal vs. illegal delivery rules (wides, no-balls, byes, leg-byes, wickets), accurate overs/run rates, strike rotation, automatic 1st-to-2nd innings chase transitions, and continuous looping.
- **Race-Free WebSocket Reconnect Recovery (`/ws`)**: Custom `TextWebSocketHandler` eliminates missed balls during reconnection by registering sessions and buffering concurrent commits into a `PriorityQueue` before querying MySQL for missed `seq > since` frames, deduplicating via `lastSentSeq`. Verified with **50 concurrent WebSocket clients**.
- **AI Win Probability & Momentum Tracker**: Real-time heuristic probability engine factoring score, target/required run rate, wickets remaining, balls left, and recent over momentum, paired with interactive ball-by-ball momentum waves and Gemini/fallback shift explanations (`heuristicModel: true` disclosed transparently).
- **Wagon Wheel Outcome Map & Partnership Duel**: Interactive stadium oval displaying delivery outcome zones (`Sixes`, `Fours`, `1s–3s`, `Dots`, `Extras/Wickets`), batter filter, live stand split progress bars resetting on every wicket, run rate, boundary %, and stand strike rate.
- **Prediction Streaks & Live Fan Polls**: Over-level prediction buckets (`0–5`, `6–10`, `11+`) locked automatically when an over begins, DB-enforced uniqueness (`uk_prediction_user_over`), tiered streak multipliers (`2x Warm Streak`, `3x On Fire`, `5x Hot Streak`, `7x Prediction Master`), and WebSocket-synchronized live polls with duplicate-vote `409 Conflict` protection.
- **Database-Grounded Gemini AI & Moderation**: Asynchronous delivery commentary, database-first **Ask the Match AI** copilot with numeric fact verification and out-of-scope refusal, automated post-innings summaries with 3 highlights, and rate-limited (`5 msgs / 10s`), moderated fan chat (`HTTP 422` rejection on abusive inputs).

---

## Visual Showcase

> Every screenshot below was captured directly from the live local stack (`http://localhost:5173` connected to Spring Boot `http://localhost:8080` and XAMPP MySQL `krikbuzz_live`).

<table>
  <tr>
    <td width="50%" align="center">
      <strong>Landing Arena Hero</strong><br/>
      <img src="docs/screenshots/01-home.png" alt="Homepage Hero" />
    </td>
    <td width="50%" align="center">
      <strong>Live Match Dashboard (Real-Time WebSocket Feed)</strong><br/>
      <img src="docs/screenshots/04-live-dashboard.png" alt="Live Match Dashboard" />
    </td>
  </tr>
  <tr>
    <td width="50%" align="center">
      <strong>AI Win Probability &amp; Momentum Tracker</strong><br/>
      <img src="docs/screenshots/07-win-probability.png" alt="Win Probability & Momentum Tracker" />
    </td>
    <td width="50%" align="center">
      <strong>Wagon Wheel Zones &amp; Partnership Tracker</strong><br/>
      <img src="docs/screenshots/08-wagon-wheel-partnership.png" alt="Wagon Wheel & Partnership Tracker" />
    </td>
  </tr>
  <tr>
    <td width="50%" align="center">
      <strong>Official Match Centre &amp; Scorecard</strong><br/>
      <img src="docs/screenshots/05-match-centre.png" alt="Official Match Centre" />
    </td>
    <td width="50%" align="center">
      <strong>Ball-by-Ball Commentary Desk</strong><br/>
      <img src="docs/screenshots/06-commentary.png" alt="Ball-by-Ball Commentary" />
    </td>
  </tr>
  <tr>
    <td width="50%" align="center">
      <strong>Over Predictions, Streaks &amp; Live Fan Polls</strong><br/>
      <img src="docs/screenshots/09-predictions-polls.png" alt="Predictions Arena and Live Polls" />
    </td>
    <td width="50%" align="center">
      <strong>Ask the Match AI (Database-Grounded Copilot)</strong><br/>
      <img src="docs/screenshots/12-ask-ai.png" alt="Ask the Match AI" />
    </td>
  </tr>
  <tr>
    <td width="50%" align="center">
      <strong>AI Innings Summaries &amp; Highlights</strong><br/>
      <img src="docs/screenshots/13-innings-summary.png" alt="AI Innings Summaries" />
    </td>
    <td width="50%" align="center">
      <strong>Admin Broadcast Operations Console</strong><br/>
      <img src="docs/screenshots/14-admin-dashboard.png" alt="Admin Broadcast Console" />
    </td>
  </tr>
  <tr>
    <td width="50%" align="center">
      <strong>Fan Community Lounge (AI Moderated)</strong><br/>
      <img src="docs/screenshots/11-fan-chat.png" alt="Fan Community Chat" />
    </td>
    <td width="50%" align="center">
      <strong>Global Fan Leaderboard</strong><br/>
      <img src="docs/screenshots/10-leaderboard.png" alt="Global Fan Leaderboard" />
    </td>
  </tr>
  <tr>
    <td width="50%" align="center">
      <strong>Member Sign In (JWT Auth)</strong><br/>
      <img src="docs/screenshots/02-login.png" alt="Member Sign In" />
    </td>
    <td width="50%" align="center">
      <strong>Create Fan Account</strong><br/>
      <img src="docs/screenshots/03-signup.png" alt="Create Fan Account" />
    </td>
  </tr>
</table>

---

## Technology Stack

| Layer | Technologies & Libraries |
| :--- | :--- |
| **Frontend** | React 18.3, Vite 6.0, React Router 7.1, Axios 1.7, Lucide React icons, Modular CSS Design Tokens |
| **Backend** | Java 21 (verified on OpenJDK 25.0.5), Spring Boot 3.5.0, Spring Web, Spring Data JPA, Spring Security, Bean Validation, JJWT 0.12.6, Spring WebSocket |
| **Database** | XAMPP MySQL / MariaDB (`krikbuzz_live`, `InnoDB`, `utf8mb4_unicode_ci`), H2 (isolated in-memory test profile) |
| **AI Integration** | Google Gemini REST API (`gemini-2.5-flash`) via Java `HttpClient` with deterministic DB-grounded fallbacks |
| **Multi-Instance Scaling** | Optional Redis Pub/Sub bridge (`REDIS_ENABLED=true`) for peer WebSocket fanout |
| **Deployment Ready** | Multi-container Docker Compose, Nginx TLS + WebSocket reverse proxy config, AWS EC2 + RDS deployment guide (`deploy/aws/`) |

---

## System Architecture

Deep-dive technical specifications live in [docs/architecture/SYSTEM_ARCHITECTURE.md](docs/architecture/SYSTEM_ARCHITECTURE.md).

```mermaid
flowchart LR
    Client["React + Vite SPA<br/>(15 Routes)"] -->|HTTP /api/*| API["Spring Boot REST Controllers"]
    Client <-->|WS /ws?matchId=...&since=...| WSHub["MatchWebSocketHandler"]
    API --> Sec["Spring Security + JWT Filter"]
    API --> Services["Domain & Analytics Services"]
    Sim["DemoMatchScheduler &<br/>CricketSimulatorEngine"] -->|Pessimistic Lock + TX| MySQL[("MySQL / MariaDB<br/>krikbuzz_live")]
    Services --> MySQL
    Sim -->|afterCommit| WSHub
    Sim -->|afterCommit Async| AI["Gemini AI Workers"]
    AI --> Gemini["Google Gemini API"]
    AI --> MySQL
    AI -->|commentary / win_probability / summary| WSHub
    WSHub <-->|Optional REDIS_ENABLED=true| Redis[("Redis Pub/Sub")]
```

### WebSocket Sequence Replay Protocol

```mermaid
sequenceDiagram
    participant Client as Fan Client
    participant WS as MatchWebSocketHandler
    participant DB as MySQL (balls)
    participant Sim as CricketSimulatorEngine

    Client->>WS: Connect /ws?matchId=demo&since=105
    WS->>WS: Register session (replayComplete=false)
    par Concurrent Live Ball #108
        Sim->>DB: Persist Ball #108 & commit TX
        Sim-->>WS: afterCommit(#108)
        WS->>WS: Buffer #108 in PriorityQueue liveBuffer
    and Replay Query
        WS->>DB: SELECT balls WHERE match_id='demo' AND seq > 105 ORDER BY seq ASC
        DB-->>WS: [106, 107, 108]
    end
    WS-->>Client: Replay #106, #107, #108 (lastSentSeq=108)
    WS->>WS: Drain liveBuffer skipping seq <= 108; replayComplete=true
    Sim-->>WS: afterCommit(#109)
    WS-->>Client: Live Frame #109
```

---

## Database Schema Overview

Spring Data JPA and [migration_f1_f4_f7.sql](backend/src/main/resources/db/migration_f1_f4_f7.sql) manage **15 relational tables** in `krikbuzz_live`:

- **Core Match Telemetry**: `teams`, `players`, `matches`, `innings`, `balls` (`uk_balls_match_seq`), `commentary` (`uk_commentary_match_seq`), `innings_summaries` (`uk_summary_match_innings`)
- **Live Analytics**: `win_probability_snapshots` (`uk_win_prob_match_seq`)
- **Fan Engagement & Competition**: `users` (`idx_users_email`), `predictions` (`uk_prediction_user_over`), `prediction_scores` (`uk_prediction_score_match_user`), `fan_polls`, `fan_poll_votes` (`uk_poll_vote_poll_user`), `chat_messages`, `notifications`

---

## Project Folder Structure

```text
krikbuzz-live/
├── backend/
│   ├── src/main/java/com/krikbuzz/live/
│   │   ├── ai/            # GeminiClient, AskMatchAiService, CommentaryAiService, ModerationAiService, InningsSummaryAiService
│   │   ├── config/        # SecurityConfig, SeedDataConfig, WebSocketConfig, AsyncConfig, RedisPubSubConfig
│   │   ├── controller/    # Auth, Match, MatchAnalytics, Prediction, FanPoll, Chat, Ai, Admin, Notification, Health
│   │   ├── dto/           # Typed Java records for API & WebSocket JSON contracts
│   │   ├── entity/        # 15 JPA entities matching krikbuzz_live tables
│   │   ├── exception/     # ApiException & GlobalExceptionHandler
│   │   ├── repository/    # Spring Data JPA repositories & pessimistic locks
│   │   ├── security/      # JwtService, JwtAuthenticationFilter, CustomUserDetailsService, UserPrincipal
│   │   ├── service/       # Auth, Match, Scoreboard, WinProbability, MatchAnalytics, Prediction, FanPoll, Chat, RateLimiter
│   │   ├── simulator/     # CricketSimulatorEngine & DemoMatchScheduler
│   │   └── websocket/     # Custom MatchWebSocketHandler (/ws?matchId=...&since=...)
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   ├── application-local.yml
│   │   └── db/migration_f1_f4_f7.sql
│   └── src/test/java/com/krikbuzz/live/  # 6 full Spring Boot integration test suites
├── frontend/
│   ├── public/images/     # Stadium photography, player portraits & brand crest
│   └── src/
│       ├── components/    # WinProbabilityPanel, WagonWheelAndPartnership, LivePollsAndStreak, Navbar, ScorecardTable, etc.
│       ├── context/       # AuthContext, ThemeContext, NotificationContext
│       ├── hooks/         # useMatchWebSocket
│       ├── pages/         # 15 routed application views
│       ├── services/      # Axios client, authService, matchService, wsClient
│       └── styles/        # tokens.css, global.css, components.css, pages.css, broadcast-features.css
├── deploy/aws/            # Production Docker Compose, Nginx TLS proxy config & AWS guide
├── docs/
│   ├── architecture/      # Deep system architecture & sequence specifications
│   ├── assets/            # Documentation logo & visual assets
│   └── screenshots/       # Verified live UI captures (14 views)
├── .env.example           # Environment template (no secrets committed)
└── README.md
```

---

## API and WebSocket Reference

### REST Endpoints

| Method & Endpoint | Access | Description |
| :--- | :--- | :--- |
| `GET /api/health` | Public | Returns `{ "status": "ok" }` |
| `POST /api/auth/signup` | Public | Registers a new account (strictly assigns `ROLE_FAN`; BCrypt hashed) |
| `POST /api/auth/login` | Public | Authenticates user and issues signed HS256 JWT + streak stats |
| `GET /api/auth/me` / `PUT /api/auth/profile` | Authenticated | Reads or updates authenticated profile & prediction streak stats |
| `GET /api/auth/predictions` | Authenticated | Returns full prediction history for the logged-in fan |
| `GET /api/matches` / `GET /api/matches/{id}` | Public | Lists matches or returns full scorecards, crease state & over chart |
| `GET /api/matches/{id}/balls?since={seq}` | Public | Returns missed deliveries with `seq > since` in ascending order |
| `GET /api/matches/{id}/analytics/win-probability` | Public | Heuristic win probability split, momentum wave timeline & AI explanation |
| `GET /api/matches/{id}/analytics/batting-breakdown` | Public | Outcome zone stats, active/past partnerships & data-scope disclosure |
| `POST /api/matches/{id}/predictions` | Authenticated | Submits over prediction (`0-5`, `6-10`, `11+`); rejects started overs (`409`) |
| `GET /api/matches/{id}/predictions/me` | Authenticated | Returns user's over predictions for a specific match |
| `GET /api/matches/{id}/leaderboard` | Public | Ranked fan leaderboard with streak tiers (`2x`–`7x`) & multipliers |
| `GET /api/matches/{id}/polls` | Public / JWT | Lists open polls with vote percentages (includes `myVote` when signed in) |
| `POST /api/matches/{id}/polls/{pollId}/vote` | Authenticated | Records one-click poll vote; blocks duplicates (`HTTP 409`) |
| `GET /api/matches/{id}/chat` / `POST .../chat` | Public / Auth | Match chat history & moderated submission (`HTTP 429` >5/10s, `HTTP 422` abuse) |
| `POST /api/matches/{id}/ask` | Authenticated | DB-grounded Ask the Match AI Q&A with out-of-scope guardrail |
| `GET /api/matches/{id}/summaries` | Public | Automated AI innings summaries with 3 verified highlights |
| `POST /api/matches/{id}/simulate` | `ADMIN` | Advances match simulation by `1..24` balls |
| `GET /api/admin/stats` / `POST /api/admin/matches` | `ADMIN` | Platform counts, match creation, demo reset & status lifecycle control |

### WebSocket Stream (`WS /ws?matchId=<id>&since=<seq>`)

Each delivery broadcasts a persisted JSON frame containing `"type": "ball"` and strictly increasing `"seq"`, alongside live event frames for `commentary`, `win_probability`, `prediction_scored`, `poll_update`, `polls_refreshed`, `chat`, and `innings_summary`.

---

## Security, AI Guardrails & Honest Scope Disclosures

- **Authentication & Role Isolation**: Stateless JWT Bearer auth, BCrypt hashing, public signup locked to `ROLE_FAN`, and backend enforcement (`SecurityFilterChain` + `@PreAuthorize("hasRole('ADMIN')")`) on simulation and admin endpoints. Zero credentials or API keys live in tracked source files.
- **Win Probability Model Disclosure**: Because no historical match training corpus is bundled in `krikbuzz_live`, `WinProbabilityService` computes a transparent heuristic model (`heuristicModel: true`) rather than claiming ML calibration.
- **Wagon Wheel Data Disclosure**: Because persisted `balls` rows store batting outcomes without X/Y spatial coordinates (`shotCoordinatesAvailable: false`), the ground map visualizes deterministic delivery outcome zones (`Sixes`, `Fours`, `1s–3s`, `Dots`, `Extras/Wickets`) rather than fabricated field coordinates.

---

## Local Installation & Setup

### Prerequisites
- **Java 21+** (tested on OpenJDK 25.0.5)
- **Node.js 20+** and `npm`
- **XAMPP MySQL / MariaDB** running on `localhost:3306`

### 1. Database Setup
Create the dedicated `krikbuzz_live` schema (existing XAMPP databases remain untouched):
```sql
CREATE DATABASE IF NOT EXISTS krikbuzz_live CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```
Hibernate (`ddl-auto: update`) initializes core tables on boot, and [backend/src/main/resources/db/migration_f1_f4_f7.sql](backend/src/main/resources/db/migration_f1_f4_f7.sql) provides idempotent DDL for `win_probability_snapshots`, `fan_polls`, `fan_poll_votes`, and prediction streak columns.

### 2. Configure Environment Variables
Copy `.env.example` to `.env` (never commit `.env`):
- `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` — local XAMPP or RDS connection
- `JWT_SECRET` — minimum 32-character HS256 signing secret
- `ADMIN_SEED_EMAIL`, `ADMIN_SEED_PASSWORD` — controlled admin provisioning
- `GEMINI_API_KEY` — optional server-side Google Gemini key (verified fallback remains active when unset)
- `REDIS_ENABLED` — set `true` with `REDIS_HOST`/`REDIS_PORT` for multi-instance WebSocket fanout

### 3. Run Backend (`http://localhost:8080`)
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```
Verify health at `http://localhost:8080/api/health` (`{"status":"ok"}`). The `demo` match simulator starts automatically every 3 seconds.

### 4. Run Frontend (`http://localhost:5173`)
```powershell
cd frontend
npm install
npm run dev
```

### Seeded Local Accounts
- **Demo Fan**: `fan@krikbuzz.live` / `Fan@12345` (`ROLE_FAN`)
- **Local Dev Admin** (configured via `ADMIN_SEED_*` env defaults): `admin@krikbuzz.live` / `Admin@Krikbuzz2026!` (`ROLE_ADMIN`)

---

## Testing & Verification Results

Observed verification results from the latest audit pass:

- **Backend Integration Suite** (`AdvancedFeaturesTest`, `AiCapabilitiesTest`, `AuthIntegrationTest`, `ChatAndModerationTest`, `SimulatorAndScoreboardTest`, `WebSocketAndPredictionsTest` using isolated H2 profile + `byte-buddy-agent`):
  - **Result**: `10 tests run, 0 failures, 0 errors, 0 skipped` (`BUILD SUCCESS`).
  - Note: On JDK 25 in restricted environments, pass `-DargLine=-javaagent:<m2_repo>/net/bytebuddy/byte-buddy-agent/1.17.5/byte-buddy-agent-1.17.5.jar -Xshare:off` to Maven Surefire so Mockito avoids dynamic self-attach pipes.
- **Frontend Production Build & Security Audit**:
  - `npm run build` (`vite build`): Passed cleanly (`1688 modules transformed`, `dist/assets/index-DqIoYG2B.js` 396.60 kB).
  - `npm audit --omit=dev`: `found 0 vulnerabilities`.
- **Live Full-Stack Smoke Check**:
  - Verified live responses on `/api/health` (`200`), unauthenticated `/api/matches/demo/predictions/me` (`401`), fan role blocked on `/simulate` (`403`), abusive chat rejection (`422`), WebSocket replay (`ws://localhost:8080/ws?matchId=demo&since=0`), MySQL `next_seq` consistency across `7,085+` deliveries, and `HTTP 200` across all 15 React routes.

---

## Future Improvements

- **Spatial Ball-Tracking Coordinates**: Extend the simulator and `balls` schema with pitch-map and wagon-wheel `(x, y)` angles to transition from outcome-zone arcs to true shot coordinates.
- **Trained Win-Probability Calibration**: Replace the transparent heuristic engine with a historical T20/ODI ball-by-ball logistic or gradient-boosted model.
- **Production AWS Deployment**: Provision the containerized stack using [deploy/aws/docker-compose.prod.yml](deploy/aws/docker-compose.prod.yml), [deploy/aws/nginx-tls.conf](deploy/aws/nginx-tls.conf), and [deploy/aws/AWS_DEPLOYMENT_GUIDE.md](deploy/aws/AWS_DEPLOYMENT_GUIDE.md) behind RDS MySQL and ElastiCache Redis.

---

## Author

**Surenra Sivakumar**  
GitHub: [@SURENRASIVAKUMAR](https://github.com/SURENRASIVAKUMAR) • Repository: [SURENRASIVAKUMAR/Krikbuzz-Live](https://github.com/SURENRASIVAKUMAR/Krikbuzz-Live)

<div align="center">
  <sub>Built with Java 21, Spring Boot 3.5, React 18, WebSockets, MySQL &amp; Google Gemini AI.</sub>
</div>
