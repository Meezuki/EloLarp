<div align="center">

<img src="docs/logo.png" alt="EloLarp Logo" width="180" />

<h1>EloLarp</h1>

<p>
  <strong>Chess stats, clock habits, and friend-circle rankings on Android.</strong><br />
  Pulls public match archives from Chess.com, parses PGN clock data locally on-device with SQLite, and surfaces peak playing hours, time-panic habits, opening dossiers, and circle rivalries without a backend.
</p>

<p>
  <img src="https://img.shields.io/badge/Android-10%2B_(API_29)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 10+ (API 29)" />
  <img src="https://img.shields.io/badge/Java-11-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 11" />
  <img src="https://img.shields.io/badge/Chess.com-PubAPI-769656?style=for-the-badge&logo=chessdotcom&logoColor=white" alt="Chess.com PubAPI" />
  <img src="https://img.shields.io/github/last-commit/Meezuki/EloLarp?style=for-the-badge&color=FC4C02" alt="Last Commit" />
</p>

<p>
  <a href="#screenshots">Screenshots</a> ·
  <a href="#features">Features</a> ·
  <a href="#tech-stack">Tech Stack</a> ·
  <a href="#architecture">Architecture</a> ·
  <a href="#getting-started">Getting Started</a>
</p>

</div>

---

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/home.png" alt="Home Dashboard" width="200" /><br /><sub><b>Home Dashboard</b></sub></td>
    <td align="center"><img src="docs/screenshots/scout_report.png" alt="Scout Report" width="200" /><br /><sub><b>Scout Report</b></sub></td>
    <td align="center"><img src="docs/screenshots/brain_hours.png" alt="Brain Hours Heatmap" width="200" /><br /><sub><b>Brain Hours &amp; Heatmap</b></sub></td>
    <td align="center"><img src="docs/screenshots/game_detail.png" alt="Game Detail Clock Curve" width="200" /><br /><sub><b>Game Detail &amp; Biggest Tank</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/player_lookup.png" alt="Player Lookup" width="200" /><br /><sub><b>Player Lookup</b></sub></td>
    <td align="center"><img src="docs/screenshots/clock_analyzer.png" alt="Clock Analyzer" width="200" /><br /><sub><b>Clock Analyzer</b></sub></td>
    <td align="center"><img src="docs/screenshots/circle_awards.png" alt="Circle Awards" width="200" /><br /><sub><b>Circle Ranking &amp; Awards</b></sub></td>
    <td align="center"><img src="docs/screenshots/archive_sync.png" alt="Archive Sync" width="200" /><br /><sub><b>Archive Sync &amp; PGN Export</b></sub></td>
  </tr>
</table>

---

## Features

| Module | What It Does |
| --- | --- |
| **Peak Brain Hours &amp; 365-Day Heatmap** | Maps live games (`rapid`, `blitz`, `bullet`, excluding `daily`) to local device time (`ZoneId.systemDefault()`), renders a 7-row horizontal 365-day heatmap (`Volume` and `Net score` modes), and crowns a Peak Hour only after 10+ games in a time window (`05-11`, `11-17`, `17-22`, `22-05`). |
| **Clock &amp; Time Panic Analyzer** | Parses `{[%clk H:MM:SS.d]}` PGN tags and `base+increment` controls in `PgnAnalyzer.java` to measure Opening (1-10), Middlegame (11-25), and Endgame (26+) pace, Time Panic Rate (`<10s` Blitz/Bullet, `<30s` or 5% Rapid), timeout/abandon counts, and per-game Biggest Tank. |
| **Pre-Game Scout Report** | Builds a one-page dossier from synced archives: White vs. Black opening families from `[ECOUrl]`, Kryptonite Opening (lowest win rate with 5+ games), automatic Clock Persona tag (*Flag Merchant*, *Time Scrambler*, *Fast Trigger*, *Deep Thinker*, *Steady Clock*), weakest format, and best/danger windows. |
| **Friend Circles &amp; Rivalry Matrix** | Stores circles locally with zero backend, shares/imports circles via `ELOLARP1:` Base64/JSON codes (`Intent.ACTION_SEND`), ranks members across 4 tabs (`Rating`, `H2H`, `Form`, `Awards`), and renders an interactive head-to-head matrix with per-pair duel history. |
| **Serial Archive Sync &amp; PGN Export** | Downloads monthly game archives one by one on a single-thread executor with a live progress bar to avoid HTTP `429` limits, batch-caches parsed games into SQLite, and shares raw monthly or single-game PGN text. |

### Roadmap

- [x] Core SQLite storage (`circles`, `players`, `circle_members`, `games`) and `SharedPreferences`
- [x] Serial Chess.com PubAPI client (`OkHttp` + custom `User-Agent` + cache fallback)
- [x] `HomeActivity` and `PlayerLookupActivity` with pinned account and preset testing
- [x] `CircleRankingActivity` (4 tab fragments + Base64/JSON share and import) and `ArchiveSyncActivity`
- [x] On-device `PgnAnalyzer` engine, SQLite backfill, and JUnit tests (`PgnAnalyzerTest`)
- [x] `BrainHoursActivity`, `ClockAnalyzerActivity`, `GameDetailActivity`, and `ScoutReportActivity`
- [x] `CircleRivalryActivity` interactive H2H matrix and duel history
- [ ] Optional: QR code scan/generate for circle sharing
- [ ] Optional: Daily Puzzle screen (`/pub/puzzle`)

---

## Tech Stack

| Layer | Technologies |
| --- | --- |
| **Language &amp; UI** | ![Java 11](https://img.shields.io/badge/Java-11-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white) ![Android 10+](https://img.shields.io/badge/Android-10%2B_(API_29)-3DDC84?style=for-the-badge&logo=android&logoColor=white) ![Material 3 XML Views](https://img.shields.io/badge/Material_3-XML_Views-141413?style=for-the-badge&logo=materialdesign&logoColor=white) |
| **Storage** | ![SQLite](https://img.shields.io/badge/SQLite-Local_DB-003B57?style=for-the-badge&logo=sqlite&logoColor=white) (`SQLiteOpenHelper` + `SharedPreferences`) |
| **Networking &amp; Media** | ![OkHttp 4.12](https://img.shields.io/badge/OkHttp-4.12-141413?style=for-the-badge&logo=square&logoColor=white) ![Chess.com PubAPI](https://img.shields.io/badge/Chess.com-PubAPI-769656?style=for-the-badge&logo=chessdotcom&logoColor=white) (plus `Glide 4.16` for avatars and custom `Canvas` views for charts) |
| **Build, IDE &amp; Testing** | ![Gradle 9.6.0](https://img.shields.io/badge/Gradle-9.6.0-02303A?style=for-the-badge&logo=gradle&logoColor=white) ![JUnit 4.13](https://img.shields.io/badge/JUnit-4.13-25A162?style=for-the-badge&logo=junit5&logoColor=white) ![Android Studio](https://img.shields.io/badge/Android_Studio-IDE-3DDC84?style=for-the-badge&logo=androidstudio&logoColor=white) |

UI styling rules and color tokens (Light Paper &amp; Ink theme) are documented in [`DESIGN.md`](DESIGN.md).

---

## Architecture

```mermaid
flowchart LR
    Home[HomeActivity] --> Lookup[PlayerLookupActivity]
    Home --> Circle[CircleRankingActivity]
    Home --> Scout[ScoutReportActivity]
    Home --> Brain[BrainHoursActivity]
    Home --> Clock[ClockAnalyzerActivity]
    Home --> Sync[ArchiveSyncActivity]

    Circle --> Rivalry[CircleRivalryActivity]
    Circle --> Scout
    Rivalry --> Detail[GameDetailActivity]
    Clock --> Detail
    Lookup --> Scout
    Lookup --> Sync

    Lookup & Sync & Circle --> API[ChessApiClient<br/>OkHttp Serial Queue]
    API --> PubAPI[(Chess.com PubAPI)]
    Sync --> Parser[ArchiveJsonParser<br/>+ PgnAnalyzer]
    Parser --> DB[(DatabaseHelper<br/>SQLite 4 Tables)]
    Home & Circle & Rivalry & Scout & Brain & Clock & Detail --> DB
```

<details>
<summary><b>All 9 Core Activities Reference</b></summary>

| # | Activity | Responsibility |
| --- | --- | --- |
| 1 | `HomeActivity` | Launcher dashboard with logo, pinned player card, Peak Hour badge, Top 3 circle preview, and module grid |
| 2 | `CircleRankingActivity` | Circle switcher, Base64/JSON share &amp; import, serial stats refresh, and 4 tabs (`Rating`, `H2H`, `Form`, `Awards`) |
| 3 | `CircleRivalryActivity` | Interactive pairwise H2H matrix and filtered duel history between circle members |
| 4 | `ScoutReportActivity` | One-page dossier: Clock Persona, Kryptonite Opening, White/Black repertoire, and weakest time control |
| 5 | `BrainHoursActivity` | 365-day activity heatmap (`Volume` / `Net score`) and local time-window win rate bar chart |
| 6 | `ClockAnalyzerActivity` | Phase pace bar chart, Time Panic Rate, timeout/abandon metrics, and clickable live game history |
| 7 | `GameDetailActivity` | Remaining clock curve per move (`ClockLineChartView`), Biggest Tank highlight, phase comparison, and PGN share |
| 8 | `ArchiveSyncActivity` | Monthly archive selector, sequential sync progress bar, SQLite batch upsert, and raw PGN export |
| 9 | `PlayerLookupActivity` | Username lookup, 2x2 ratings/peaks card, pin account, add to circle, and direct links to Scout/Sync |

</details>

<details>
<summary><b>Chess.com PubAPI Endpoints Used (in <code>ChessApiClient.java</code>)</b></summary>

Base URL: `https://api.chess.com/pub/` (read-only, no API key required). All requests execute sequentially via `Executors.newSingleThreadExecutor()` with a custom `User-Agent` header.

- `GET /pub/player/{username}` (profile, `player_id`, avatar, title, league, followers, `last_online`)
- `GET /pub/player/{username}/stats` (`chess_rapid`, `chess_blitz`, `chess_bullet`, `chess_daily` last &amp; best ratings)
- `GET /pub/player/{username}/games/archives` (monthly archive URL list)
- `GET /pub/player/{username}/games/{YYYY}/{MM}` (monthly games JSON with `pgn`, `time_class`, `time_control`, `end_time`, `eco`, `accuracies`)
- `GET /pub/player/{username}/games/{YYYY}/{MM}/pgn` (raw monthly PGN text for sharing)

</details>

<details>
<summary><b>SQLite Schema (4 Tables in <code>DatabaseHelper.java</code>)</b></summary>

- `circles`: `circle_id` (PK), `name`, `created_at`
- `players`: `player_id` (PK), `username` (UNIQUE), `display_name`, `avatar_url`, `country_url`, `title`, `league`, `followers`, `is_online`, nullable current &amp; peak ratings (`rapid`, `blitz`, `bullet`, `daily`), `last_synced_at`
- `circle_members`: composite PK (`circle_id`, `player_id`) for many-to-many circle membership
- `games`: `game_url_id` (PK, deduplicates H2H duels), `white_username`, `black_username`, `white_result`, `black_result`, `time_class`, `time_control`, `end_time_epoch`, `opening_name`, `pgn`, `white_accuracy`, `black_accuracy`, plus 10 precomputed clock columns (`avg_opening/mid/end_sec`, `panic_moves`, `total_moves` for White and Black)

</details>

---

## Getting Started

### Environment
- **Minimum SDK:** API 29 (Android 10)
- **Compile / Target SDK:** API 37
- **Java:** JDK 11
- **Build System:** Gradle 9.6.0 / Android Gradle Plugin 9.4.1 (Kotlin DSL)

### Clone &amp; Run
1. Clone the repository:
   ```bash
   git clone https://github.com/Meezuki/EloLarp.git
   ```
2. Open the `EloLarp` folder in **Android Studio** and wait for Gradle Sync to finish.
3. Set your contact email in the Chess.com `User-Agent` header constant `USER_AGENT` inside [`app/src/main/java/com/marco/elolarp/network/ChessApiClient.java`](app/src/main/java/com/marco/elolarp/network/ChessApiClient.java):
   ```java
   public static final String USER_AGENT = "EloLarpAndroid/1.0 (contact: yourname@example.com)";
   ```
4. Run the `app` configuration on an Android emulator (API 29+) or physical device with internet access.
5. Run the unit tests for `PgnAnalyzer`:
   ```bash
   ./gradlew testDebugUnitTest
   ```

---

## Disclaimer &amp; License

EloLarp is an unofficial student companion app built for educational use on top of public, read-only data from the Chess.com Published-Data API. It is not affiliated with, endorsed by, or sponsored by Chess.com.

No license file is set for this repository yet.
