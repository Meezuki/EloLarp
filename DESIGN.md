# EloLarp UI Design Rules (Android XML / Material 3)

## Stack Constraints
- Project uses **Java + Android XML Views + Material Components** (NOT Jetpack Compose, NOT HTML/CSS).
- Prefer flat `LinearLayout` / `ConstraintLayout` + `ScrollView` over deeply nested `LinearLayout` hierarchies.
- Use Material 3 components (`MaterialCardView`, `MaterialButton`, `TabLayout`, `RecyclerView`).
- Never use raw emoji or ASCII symbols as icons; always use crisp 24dp vector drawables (`res/drawable/ic_*.xml`, stroke-based Material/Lucide style).

## Visual Direction: Light Paper & Ink (Minimalist Logo Green)
Inspired by clean light-mode fitness/stats trackers (e.g., Strava): bright neutral paper canvas, crisp white cards with hairline borders, bold tabular figures, and one restrained leaf-green accent matched to the EloLarp logo (`#7FB44C`).

### Color Palette (`res/values/colors.xml`)
- **Canvas / Window Background (`bg_canvas`):** `#F5F5F2` (warm off-white)
- **Card Surface (`surface_card`):** `#FFFFFF` with `app:strokeWidth="1dp"`, `app:strokeColor="@color/border_hairline"`, and `app:cardElevation="0dp"`
- **Input / Neutral Tile Surface (`surface_input`):** `#F0EFEA`
- **Hairline Border (`border_hairline`):** `#E6E5E0`
- **Internal Divider (`divider_subtle`):** `#ECEBE6`
- **Primary Ink (`text_primary`):** `#141413`
- **Secondary Text (`text_secondary`):** `#666660`
- **Muted Caption (`text_muted`):** `#8E8E87`
- **Single Accent Color (`accent_primary`):** `#5B8F29` (deep matched logo green for crisp contrast on buttons, active chips, active tabs, and primary chart lines; pairs with `#7FB44C` logo green mid-tones)
- **Soft Accent Tint (`accent_primary_soft`):** `#F1F7EA` (used for active chip fills, primary icon tile, and chart area fills)
- **Semantic Data Colors (data/metrics only, never decorative UI chrome):**
  - Win / Positive (`data_win`): `#1F7A4D`
  - Loss / Error (`data_loss`): `#B83A3A` (with soft error background `#FDF2F2` / border `#F5D0D0`)
  - Draw / Neutral (`data_draw`): `#7A7A75`

### Theme Rules (`res/values/themes.xml` & `values-night/themes.xml`)
- Force **Light Mode** (`Theme.Material3.Light.NoActionBar`) in both `values` and `values-night` so the app never flips into dark mode.
- Always configure light system bars (`windowLightStatusBar = true`, `windowLightNavigationBar = true`, and `SystemBarStyle.light(...)` in `EdgeToEdge.enable`).
- Always keep `android:clipToPadding="true"` on root `ScrollView` containers that receive system bar inset padding so footer text never overlaps the bottom navigation bar.

## Hard Bans (Do NOT Generate)
- **NO dark mode** and **NO navy/blue-tinted backgrounds** (`#0B1120`, `#151F32`, etc.).
- **NO eyebrows** (never put tiny tracked uppercase labels above titles or cards, e.g., no `"ELOLARP // INTEL DESK"`, `"PINNED OPERATIVE"`, `"PLAYER LOOKUP"`, `"MODULES"`).
- **NO dual neon accents** (never combine orange + cyan or multiple loud accent hues on the same screen).
- **NO giant text-only capsule/pill buttons** (keep card corners at `12dp` and button/chip/input corners at `10dp`).
- **NO nested bordered cards inside bordered cards** (inside a `MaterialCardView`, separate rows or stat columns with flat `1dp` `#ECEBE6` hairlines).
- **NO mixed languages:** keep 100% of visible UI text, labels, hints, empty states, errors, and Toasts in clean **English**.
- **NO duplicate navigation actions** (e.g., Search is in the `HomeActivity` header, so do not repeat a "Player Lookup" card in the Tools grid).

## Typography & Spacing
- **Horizontal screen padding:** `16dp`. **Section vertical gap:** `20dp`. **Card gap:** `12dp`.
- **Page title:** `22sp–24sp` bold, sentence case (`"EloLarp"`, `"Find player"`), with one short `13sp` secondary subtitle.
- **Section titles:** `16sp` bold sentence case (`"Campus Squad"`, `"Tools"`), `#141413` primary ink — never uppercase eyebrows, never colored neon.
- **Body copy:** `14sp` regular, `lineSpacingExtra="3dp"`.
- **Numeric ratings & stats:** `22sp–26sp` bold `#141413` with `android:fontFeatureSettings="tnum"` (tabular figures), paired with a small `12sp` `#666660` label above and optional `12sp` `#8E8E87` secondary peak/sub-stat below.
- **Touch targets:** minimum `48dp` height for buttons, inputs, header icon buttons, and clickable rows.
- **XML Preview hygiene:** always set `tools:listitem` and `tools:itemCount="3"` on every `RecyclerView`, plus `tools:text` on dynamic `TextView`s so Android Studio Layout Preview never shows generic `"Item 0..9"`.

## Component Recipes
1. **Top Header (`HomeActivity` & Sub-Activities):**
   - Home: Title `"EloLarp"` + short subtitle on the left, `48dp` bordered white `MaterialCardView` search icon button (`ic_search`) on the right.
   - Sub-pages: `48dp` bordered white `MaterialCardView` back icon button (`ic_arrow_back`) on the left, sentence-case page title + short subtitle beside it.
2. **Primary & Secondary Actions:**
   - Primary CTA: Filled `MaterialButton` (`backgroundTint="@color/accent_primary"`, white bold text, `cornerRadius="10dp"`, `48dp` height).
   - Secondary CTA: Outlined `MaterialButton` (`Widget.Material3.Button.OutlinedButton`, `strokeColor="@color/border_hairline"`, `strokeWidth="1dp"`, `#141413` text, `cornerRadius="10dp"`, `48dp` height).
3. **Filter / Preset Chips:**
   - Idle: `bg_chip_idle` (`#FFFFFF` fill, `1dp` `#E6E5E0` stroke, `10dp` radius, `#141413` text).
   - Active: `bg_chip_active` (`#F1F7EA` fill, `1dp` `#5B8F29` stroke, `10dp` radius, `#5B8F29` text).
4. **Stat Blocks:**
   - Flat horizontal columns or hairline-divided 2x2 tables inside a single `MaterialCardView` (small gray label on top, large bold tabular number below).
5. **List Rows (Circle Members, Game History, Sync Items):**
   - Flat rows inside a single `MaterialCardView`, `minHeight="64dp"`, separated by `1dp` `#ECEBE6` hairlines (hidden on the last item).
6. **Tool Grid (`HomeActivity`):**
   - 2x2 rectangular `MaterialCardView` tiles (`Circle Ranking`, `Scout Report`, `Brain Hours`, `Clock Analyzer`) + full-width `Archive Sync` row below, each with a `36dp` icon tile (`bg_icon_tile` / `bg_icon_tile_accent`), `20dp` vector icon, `14sp` bold title, and `12sp` 2–3 word subtitle.
7. **Footer Disclaimer:**
   - Centered `11sp` `#8E8E87` non-affiliation notice with comfortable bottom breathing room.

## Future Screens Guideline (Stages 2–5)
Every new Activity (`CircleRankingActivity`, `CircleRivalryActivity`, `ScoutReportActivity`, `BrainHoursActivity`, `ClockAnalyzerActivity`, `GameDetailActivity`, `ArchiveSyncActivity`) must reuse this exact palette, typography, vector icon style, flat card + hairline pattern, and light system bar setup. Charts and heatmaps should use white card containers, `#ECEBE6` gridlines, `#5B8F29` / `#7FB44C` primary series with soft `#F1F7EA` fills, and `#1F7A4D` / `#B83A3A` only for win/loss data encoding.
