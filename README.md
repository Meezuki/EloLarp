# EloLarp

**Chess Stats, Clock Habits & Circle Rankings**

EloLarp is a lightweight, zero-backend Android companion app built in **Java + Android XML Views** using the public **Chess.com Published-Data API (PubAPI)**. Instead of being a live chess board, EloLarp works like an **analytics lab and friend-circle tracker** (inspired by OP.GG and Strava) — computing all opening, clock, heatmap, and head-to-head analytics locally on-device with **SQLite**.

---

## Core Features

### 1. Peak Brain Hours & 365-Day Activity Heatmap
- **365-Day Heatmap (`BrainHoursActivity`):** GitHub-style 7-row horizontal activity grid built with `RecyclerView` (`GridLayoutManager`), supporting both **Volume** and **Net Score (`wins - losses`)** color modes. Tap any day square to inspect its exact W-D-L record.
- **Local Time Windows:** Converts game `end_time` timestamps into the device's local timezone (`ZoneId.systemDefault()`) and groups live games into four windows:
  - **Morning** (`05:00–11:00`)
  - **Afternoon** (`11:00–17:00`)
  - **Evening** (`17:00–22:00`)
  - **Late Night** (`22:00–05:00`)
- **Fair Peak Detection:** Excludes `daily` correspondence games and requires at least **10 games per window** before awarding a **Peak Hour** badge (also displayed as a mini badge on `HomeActivity`).
- **Format Filters:** Switch between `All live`, `Rapid`, `Blitz`, and `Bullet`.

### 2. Clock & "Time Panic" Analyzer
- **On-Device PGN Clock Engine (`PgnAnalyzer.java`):** Parses `{[%clk H:MM:SS.d]}` tags and `time_control` (`base+increment`, e.g., `180+2` or `600`) for every synced live game.
- **Phase Pace (`ClockAnalyzerActivity`):** Calculates average seconds spent per move across **Opening (moves 1–10)**, **Middlegame (moves 11–25)**, and **Endgame (moves 26+)** with a clean vertical bar chart.
- **Time Panic Rate & Flag Stats:** Tracks the percentage of moves played under time pressure (`< 10s` for Blitz/Bullet, `< 30s` or `5%` of base time for Rapid), along with timeout losses, opponent timeouts, abandoned losses, and `timevsinsufficient` draws.
- **Per-Game Timeline & Biggest Tank (`GameDetailActivity`):** Plots remaining clock seconds per move for White vs. Black on a custom `Canvas` area/line chart with a dashed panic threshold line, highlights the single longest think (**Biggest Tank**), shows opening & accuracy details, and lets you share the game's raw PGN.

### 3. Pre-Game "Scout Report" Mode
- **One-Page Player Dossier (`ScoutReportActivity`):** Summarizes any synced player's habits before a match.
- **Opening Repertoire (White vs. Black):** Extracts opening families (trimmed cleanly to 2–3 words from `[ECOUrl]` / `eco`) with game counts and win rates.
- **Kryptonite Opening:** Highlights the player's lowest win-rate opening (filtered to at least **5 games**).
- **Automatic Clock Persona:** Classifies clock style into tags such as **Flag Merchant**, **Time Scrambler**, **Fast Trigger**, **Deep Thinker**, or **Steady Clock**.
- **Weakest Time Control & Active Windows:** Compares Rapid, Blitz, and Bullet ratings/win rates alongside best and danger playing windows.

### 4. Friend Circle & Rivalry Ranking (Zero-Backend)
- **Local Circles (`CircleRankingActivity`):** Create and switch between multiple friend circles stored locally in SQLite.
- **Zero-Backend Share & Import (`CircleCodec.java`):** Encode a circle (name + usernames) into an `ELOLARP1:...` Base64/JSON code to share over WhatsApp/Discord via `Intent.ACTION_SEND`, and import codes on another device with automatic serial profile syncing.
- **4 Ranking Tabs (`TabLayout` + `Fragment`):**
  - **Rating:** Switchable Rapid / Blitz / Bullet / Daily rating ladder with peak ratings.
  - **H2H:** Circle League table (`Win = 1.0`, `Draw = 0.5`) deduplicated by `game_url_id`.
  - **Form:** 30-day win rate and W-D-L volume across circle members.
  - **Awards:** Auto-generated titles (*Highest Peak*, *Fastest Hand*, *Worst Time Trouble*, *Most Timeouts*, *Late-Night Warrior*, *Most Active*).
- **Interactive Rivalry Matrix (`CircleRivalryActivity`):** Head-to-head grid showing pairwise W-L scores between every circle member; tap any cell to view the two-player scoreboard and duel history (tap any duel to open `GameDetailActivity`).

---

## Architecture: 9 Core Activities

| # | Activity | Purpose |
| --- | --- | --- |
| 1 | `HomeActivity` | Main dashboard: pinned player card + Peak Hour badge, active circle Top 3 preview, tool grid, and search shortcut |
| 2 | `CircleRankingActivity` | Manage circles, Share/Import circle codes, serial stats sync, and 4 ranking tabs (`Rating`, `H2H`, `Form`, `Awards`) |
| 3 | `CircleRivalryActivity` | Interactive head-to-head matrix and filtered duel history between circle members |
| 4 | `ScoutReportActivity` | One-page player dossier: Clock Persona, Kryptonite Opening, White/Black repertoire, and weakest format |
| 5 | `BrainHoursActivity` | 365-day activity heatmap (`Volume` / `Net score`) and local time-window win rate chart |
| 6 | `ClockAnalyzerActivity` | Opening/Mid/Endgame phase pace, Time Panic Rate, timeout stats, and clickable live game list |
| 7 | `GameDetailActivity` | Remaining clock curve per move, Biggest Tank highlight, phase comparison, and PGN share |
| 8 | `ArchiveSyncActivity` | Monthly archive selector, sequential sync queue with progress bar, SQLite caching, and raw PGN export |
| 9 | `PlayerLookupActivity` | Search any Chess.com username, inspect ratings/peaks, pin account, add to circle, or jump straight to Scout/Sync |

---

## Tech Stack & Design System

- **Language & UI:** Java 11, Android XML Views, Material 3 (`MaterialCardView`, `MaterialButton`, `TabLayout`, `RecyclerView`, `MaterialCheckBox`)
- **Design System:** Light Paper & Ink minimalist UI (`#F5F5F2` warm off-white canvas, `#FFFFFF` flat hairline cards, `#141413` ink typography, single `#FC4C02` accent, 24dp vector icons) documented in [`DESIGN.md`](DESIGN.md)
- **Local Storage:** SQLite via `SQLiteOpenHelper` (`DatabaseHelper.java`) with 4 tables (`circles`, `players`, `circle_members`, `games`) + `SharedPreferences` (`PrefsHelper.java`)
- **Networking:** `OkHttp` (`ChessApiClient.java`) with a mandatory custom `User-Agent` interceptor and single-thread `ExecutorService` for **strictly serial requests** (prevents HTTP `429`), plus safe error handling for `404`, `410`, `429`, and offline cache fallback
- **Image Loading:** Glide (player avatars)
- **Custom Visualizations:** Pure Java `Canvas` views (`BarChartView.java`, `ClockLineChartView.java`) and horizontal 7-row `GridLayoutManager` heatmap (`HeatmapAdapter.java`)
- **Testing:** JUnit 4 unit tests (`PgnAnalyzerTest.java`)

---

## Project Structure

```text
app/src/main/java/com/marco/elolarp/
├── HomeActivity.java
├── PlayerLookupActivity.java
├── CircleRankingActivity.java
├── CircleRivalryActivity.java
├── ScoutReportActivity.java
├── BrainHoursActivity.java
├── ClockAnalyzerActivity.java
├── GameDetailActivity.java
├── ArchiveSyncActivity.java
├── adapter/
│   ├── ArchiveMonthAdapter.java
│   ├── CirclePreviewAdapter.java
│   ├── CircleRatingAdapter.java
│   ├── ClockGameAdapter.java
│   ├── HeatmapAdapter.java
│   ├── RivalryMatchAdapter.java
│   └── SimpleStatRowAdapter.java
├── data/
│   ├── AnalyticsEngine.java
│   ├── ArchiveJsonParser.java
│   ├── CircleCodec.java
│   ├── DatabaseHelper.java
│   ├── PgnAnalyzer.java
│   └── PrefsHelper.java
├── fragment/
│   ├── CircleRatingFragment.java
│   ├── CircleH2HFragment.java
│   ├── CircleFormFragment.java
│   └── CircleAwardsFragment.java
├── model/
│   ├── Circle.java
│   ├── GameRecord.java
│   └── Player.java
├── network/
│   └── ChessApiClient.java
└── view/
    ├── BarChartView.java
    └── ClockLineChartView.java
```

---

## Getting Started

### Requirements
- Android Studio (Koala / Ladybug or newer)
- Android SDK API 29+ (Android 10 minimum, Java 11)
- Active internet connection on the emulator or physical device (for initial Chess.com PubAPI sync)

### Run Locally
1. Clone this repository and open it in **Android Studio**:
   ```bash
   git clone https://github.com/Meezuki/EloLarp.git
   ```
2. Wait for **Gradle Sync** to finish.
3. Run the `app` configuration on an Android emulator (API 29+) or physical device.
4. *(Optional)* Customize the contact email in `ChessApiClient.USER_AGENT` (`app/src/main/java/com/marco/elolarp/network/ChessApiClient.java`).

### Quick Walkthrough
1. Tap the **Search** icon on `HomeActivity` to open **Find player**.
2. Search any public Chess.com username (or tap a preset like `gothamchess`, `bluelols`, or `ws7788`).
3. Tap **Pin account** and **Add to circle**, then tap **Sync archives** to download 1–3 monthly archives serially into SQLite.
4. Explore **Brain Hours**, **Clock Analyzer**, **Game Detail**, **Scout Report**, **Circle Ranking**, and **Rivalry Matrix**.

### Run Unit Tests
```bash
./gradlew testDebugUnitTest
```

---

## Disclaimer

**EloLarp** is an unofficial companion application built for educational purposes using public, read-only data from the [Chess.com Published-Data API](https://www.chess.com/news/view/published-data-api). It is **not affiliated with, endorsed by, or sponsored by Chess.com**.
