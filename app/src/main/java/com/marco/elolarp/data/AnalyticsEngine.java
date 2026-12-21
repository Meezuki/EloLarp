package com.marco.elolarp.data;

import com.marco.elolarp.fragment.CircleFormFragment;
import com.marco.elolarp.model.GameRecord;
import com.marco.elolarp.model.Player;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * On-device analytics engine for Brain Hours, Heatmap, Clock Habits, and Scout Reports.
 */
public class AnalyticsEngine {

    public static final int MIN_BUCKET_GAMES_FOR_PEAK = 10;
    public static final int MIN_OPENING_GAMES_FOR_KRYPTONITE = 5;

    // ==================== BRAIN HOURS & HEATMAP ====================

    public static class HeatmapDay {
        public final LocalDate date;
        public int games;
        public int wins;
        public int draws;
        public int losses;

        public HeatmapDay(LocalDate date) {
            this.date = date;
        }

        public int netScore() {
            return wins - losses;
        }
    }

    public static class TimeBucketStat {
        public final String label;      // Morning, Afternoon, Evening, Late Night
        public final String rangeLabel; // 05-11, 11-17, 17-22, 22-05
        public int games;
        public int wins;
        public int draws;
        public int losses;

        public TimeBucketStat(String label, String rangeLabel) {
            this.label = label;
            this.rangeLabel = rangeLabel;
        }

        public double winRate() {
            return games == 0 ? 0.0 : (wins * 100.0 / games);
        }
    }

    public static class BrainHoursResult {
        public final List<HeatmapDay> heatmapDays = new ArrayList<>();
        public final List<TimeBucketStat> buckets = new ArrayList<>();
        public TimeBucketStat peakBucket;
        public TimeBucketStat worstBucket;
        public int totalLiveGames;
        public int maxDailyGames;
        public String zoneIdName;
    }

    public static BrainHoursResult computeBrainHours(String username, List<GameRecord> allGames, String filterTimeClass) {
        BrainHoursResult res = new BrainHoursResult();
        ZoneId zone = ZoneId.systemDefault();
        res.zoneIdName = zone.getId();

        TimeBucketStat morning = new TimeBucketStat("Morning", "05-11");
        TimeBucketStat afternoon = new TimeBucketStat("Afternoon", "11-17");
        TimeBucketStat evening = new TimeBucketStat("Evening", "17-22");
        TimeBucketStat lateNight = new TimeBucketStat("Late Night", "22-05");
        res.buckets.add(morning);
        res.buckets.add(afternoon);
        res.buckets.add(evening);
        res.buckets.add(lateNight);

        // Align 365+ day grid so row 0 is Monday and last cell is today
        LocalDate today = LocalDate.now(zone);
        LocalDate rawStart = today.minusDays(364);
        while (rawStart.getDayOfWeek() != DayOfWeek.MONDAY) {
            rawStart = rawStart.minusDays(1);
        }

        Map<LocalDate, HeatmapDay> dayMap = new HashMap<>();
        LocalDate cursor = rawStart;
        while (!cursor.isAfter(today)) {
            HeatmapDay hd = new HeatmapDay(cursor);
            res.heatmapDays.add(hd);
            dayMap.put(cursor, hd);
            cursor = cursor.plusDays(1);
        }

        String user = username == null ? "" : username.trim().toLowerCase();
        for (GameRecord g : allGames) {
            if (g.getEndTimeEpoch() <= 0) continue;
            String tc = g.getTimeClass() == null ? "" : g.getTimeClass().toLowerCase();
            // Daily games MUST be excluded from Brain Hours analysis
            if ("daily".equals(tc)) continue;
            if (filterTimeClass != null && !"all".equalsIgnoreCase(filterTimeClass) && !filterTimeClass.equalsIgnoreCase(tc)) {
                continue;
            }

            boolean isWhite = user.equals(g.getWhiteUsername());
            boolean isBlack = user.equals(g.getBlackUsername());
            if (!isWhite && !isBlack) continue;

            String myResult = isWhite ? g.getWhiteResult() : g.getBlackResult();
            int outcome = classifyOutcome(myResult); // 1=win, 0=draw, -1=loss

            ZonedDateTime zdt = Instant.ofEpochSecond(g.getEndTimeEpoch()).atZone(zone);
            LocalDate date = zdt.toLocalDate();
            int hour = zdt.getHour();

            res.totalLiveGames++;

            // Heatmap update (last 365 days)
            HeatmapDay hd = dayMap.get(date);
            if (hd != null) {
                hd.games++;
                if (outcome > 0) hd.wins++;
                else if (outcome == 0) hd.draws++;
                else hd.losses++;
                if (hd.games > res.maxDailyGames) {
                    res.maxDailyGames = hd.games;
                }
            }

            // Bucket update
            TimeBucketStat bucket;
            if (hour >= 5 && hour < 11) bucket = morning;
            else if (hour >= 11 && hour < 17) bucket = afternoon;
            else if (hour >= 17 && hour < 22) bucket = evening;
            else bucket = lateNight;

            bucket.games++;
            if (outcome > 0) bucket.wins++;
            else if (outcome == 0) bucket.draws++;
            else bucket.losses++;
        }

        // Determine Peak & Danger windows (minimum 10 games per bucket)
        for (TimeBucketStat b : res.buckets) {
            if (b.games >= MIN_BUCKET_GAMES_FOR_PEAK) {
                if (res.peakBucket == null || b.winRate() > res.peakBucket.winRate()) {
                    res.peakBucket = b;
                }
                if (res.worstBucket == null || b.winRate() < res.worstBucket.winRate()) {
                    res.worstBucket = b;
                }
            }
        }
        if (res.peakBucket != null && res.peakBucket == res.worstBucket) {
            res.worstBucket = null;
        }
        return res;
    }

    // ==================== CLOCK ANALYZER ====================

    public static class ClockSummary {
        public int analyzedGames;
        public int totalLiveGames;
        public double avgOpeningSec;
        public double avgMidSec;
        public double avgEndSec;
        public int totalMoves;
        public int panicMoves;
        public int timeoutLosses;
        public int opponentTimeouts;
        public int timeVsInsufficientDraws;
        public int abandonedLosses;
        public final List<GameRecord> clockGames = new ArrayList<>();

        public double panicRatePct() {
            return totalMoves == 0 ? 0.0 : (panicMoves * 100.0 / totalMoves);
        }

        public double timeoutLossPct() {
            return totalLiveGames == 0 ? 0.0 : (timeoutLosses * 100.0 / totalLiveGames);
        }

        public double overallAvgMoveSec() {
            double sum = 0;
            int cnt = 0;
            if (avgOpeningSec > 0) { sum += avgOpeningSec; cnt++; }
            if (avgMidSec > 0) { sum += avgMidSec; cnt++; }
            if (avgEndSec > 0) { sum += avgEndSec; cnt++; }
            return cnt == 0 ? 0.0 : sum / cnt;
        }
    }

    public static ClockSummary computeClockSummary(String username, List<GameRecord> allGames, String filterTimeClass) {
        ClockSummary res = new ClockSummary();
        String user = username == null ? "" : username.trim().toLowerCase();

        double openSum = 0, midSum = 0, endSum = 0;
        int openCnt = 0, midCnt = 0, endCnt = 0;

        for (GameRecord g : allGames) {
            String tc = g.getTimeClass() == null ? "" : g.getTimeClass().toLowerCase();
            if ("daily".equals(tc)) continue;
            if (filterTimeClass != null && !"all".equalsIgnoreCase(filterTimeClass) && !filterTimeClass.equalsIgnoreCase(tc)) {
                continue;
            }
            boolean isWhite = user.equals(g.getWhiteUsername());
            boolean isBlack = user.equals(g.getBlackUsername());
            if (!isWhite && !isBlack) continue;

            res.totalLiveGames++;
            String myResult = isWhite ? g.getWhiteResult() : g.getBlackResult();
            String oppResult = isWhite ? g.getBlackResult() : g.getWhiteResult();

            if ("timeout".equalsIgnoreCase(myResult)) res.timeoutLosses++;
            if ("timeout".equalsIgnoreCase(oppResult)) res.opponentTimeouts++;
            if ("timevsinsufficient".equalsIgnoreCase(myResult)) res.timeVsInsufficientDraws++;
            if ("abandoned".equalsIgnoreCase(myResult)) res.abandonedLosses++;

            int myMoves = isWhite ? g.getTotalMovesWhite() : g.getTotalMovesBlack();
            if (myMoves > 0) {
                res.analyzedGames++;
                res.totalMoves += myMoves;
                res.panicMoves += isWhite ? g.getPanicMovesWhite() : g.getPanicMovesBlack();

                double o = isWhite ? g.getAvgOpeningSecWhite() : g.getAvgOpeningSecBlack();
                double m = isWhite ? g.getAvgMidSecWhite() : g.getAvgMidSecBlack();
                double e = isWhite ? g.getAvgEndSecWhite() : g.getAvgEndSecBlack();
                if (o > 0) { openSum += o; openCnt++; }
                if (m > 0) { midSum += m; midCnt++; }
                if (e > 0) { endSum += e; endCnt++; }

                res.clockGames.add(g);
            }
        }

        res.avgOpeningSec = openCnt > 0 ? openSum / openCnt : 0.0;
        res.avgMidSec = midCnt > 0 ? midSum / midCnt : 0.0;
        res.avgEndSec = endCnt > 0 ? endSum / endCnt : 0.0;
        return res;
    }

    // ==================== SCOUT REPORT ====================

    public static class OpeningStat {
        public final String name;
        public int games;
        public int wins;
        public int draws;
        public int losses;

        public OpeningStat(String name) {
            this.name = name;
        }

        public double winRate() {
            return games == 0 ? 0.0 : (wins * 100.0 / games);
        }
    }

    public static class FormatStat {
        public final String name; // Rapid, Blitz, Bullet
        public Integer rating;
        public int games;
        public int wins;
        public int draws;
        public int losses;

        public FormatStat(String name, Integer rating) {
            this.name = name;
            this.rating = rating;
        }

        public double winRate() {
            return games == 0 ? 0.0 : (wins * 100.0 / games);
        }
    }

    public static class ScoutReport {
        public String username;
        public int totalGamesAnalyzed;
        public String personaTag;
        public String personaReason;
        public OpeningStat kryptoniteOpening;
        public final List<OpeningStat> whiteOpenings = new ArrayList<>();
        public final List<OpeningStat> blackOpenings = new ArrayList<>();
        public final List<FormatStat> formatStats = new ArrayList<>();
        public FormatStat weakestFormat;
        public TimeBucketStat bestWindow;
        public TimeBucketStat dangerWindow;
    }

    public static ScoutReport computeScoutReport(Player player, List<GameRecord> allGames) {
        ScoutReport report = new ScoutReport();
        String user = player != null ? player.getUsername().toLowerCase() : "";
        report.username = user;
        report.totalGamesAnalyzed = allGames.size();

        Map<String, OpeningStat> whiteMap = new HashMap<>();
        Map<String, OpeningStat> blackMap = new HashMap<>();
        Map<String, OpeningStat> overallMap = new HashMap<>();

        FormatStat rapid = new FormatStat("Rapid", player != null ? player.getRapidRating() : null);
        FormatStat blitz = new FormatStat("Blitz", player != null ? player.getBlitzRating() : null);
        FormatStat bullet = new FormatStat("Bullet", player != null ? player.getBulletRating() : null);
        report.formatStats.add(rapid);
        report.formatStats.add(blitz);
        report.formatStats.add(bullet);

        int totalWins = 0;
        int oppFlagWins = 0;

        for (GameRecord g : allGames) {
            boolean isWhite = user.equals(g.getWhiteUsername());
            boolean isBlack = user.equals(g.getBlackUsername());
            if (!isWhite && !isBlack) continue;

            String myResult = isWhite ? g.getWhiteResult() : g.getBlackResult();
            String oppResult = isWhite ? g.getBlackResult() : g.getWhiteResult();
            int outcome = classifyOutcome(myResult);

            if (outcome > 0) {
                totalWins++;
                if ("timeout".equalsIgnoreCase(oppResult)) {
                    oppFlagWins++;
                }
            }

            String opening = (g.getOpeningName() != null && !g.getOpeningName().trim().isEmpty())
                    ? g.getOpeningName().trim()
                    : "Unknown Opening";
            if (!"Unknown Opening".equalsIgnoreCase(opening)) {
                updateOpeningMap(isWhite ? whiteMap : blackMap, opening, outcome);
                updateOpeningMap(overallMap, opening, outcome);
            }

            String tc = g.getTimeClass() == null ? "" : g.getTimeClass().toLowerCase();
            FormatStat target = null;
            if ("rapid".equals(tc)) target = rapid;
            else if ("blitz".equals(tc)) target = blitz;
            else if ("bullet".equals(tc)) target = bullet;
            if (target != null) {
                target.games++;
                if (outcome > 0) target.wins++;
                else if (outcome == 0) target.draws++;
                else target.losses++;
            }
        }

        report.whiteOpenings.addAll(whiteMap.values());
        Collections.sort(report.whiteOpenings, (a, b) -> Integer.compare(b.games, a.games));

        report.blackOpenings.addAll(blackMap.values());
        Collections.sort(report.blackOpenings, (a, b) -> Integer.compare(b.games, a.games));

        // Kryptonite Opening (lowest win rate with >= 5 games)
        for (OpeningStat op : overallMap.values()) {
            if (op.games >= MIN_OPENING_GAMES_FOR_KRYPTONITE) {
                if (report.kryptoniteOpening == null
                        || op.winRate() < report.kryptoniteOpening.winRate()
                        || (op.winRate() == report.kryptoniteOpening.winRate() && op.games > report.kryptoniteOpening.games)) {
                    report.kryptoniteOpening = op;
                }
            }
        }

        // Clock Persona Tag
        ClockSummary clock = computeClockSummary(user, allGames, "all");
        double flagWinRatio = totalWins > 0 ? (oppFlagWins * 100.0 / totalWins) : 0.0;
        double avgPace = clock.overallAvgMoveSec();
        double panicPct = clock.panicRatePct();

        if (totalWins >= 5 && flagWinRatio >= 22.0) {
            report.personaTag = "Flag Merchant";
            report.personaReason = String.format(java.util.Locale.US, "%.0f%% of wins come from opponent timeouts", flagWinRatio);
        } else if (clock.analyzedGames >= 5 && panicPct >= 14.0) {
            report.personaTag = "Time Scrambler";
            report.personaReason = String.format(java.util.Locale.US, "%.1f%% of live moves played under time panic", panicPct);
        } else if (clock.analyzedGames >= 5 && avgPace > 0 && avgPace <= 3.5) {
            report.personaTag = "Fast Trigger";
            report.personaReason = String.format(java.util.Locale.US, "Plays quickly at %.1fs average per move", avgPace);
        } else if (clock.analyzedGames >= 5 && avgPace >= 8.0) {
            report.personaTag = "Deep Thinker";
            report.personaReason = String.format(java.util.Locale.US, "Takes %.1fs average per move to calculate", avgPace);
        } else if (clock.analyzedGames > 0) {
            report.personaTag = "Steady Clock";
            report.personaReason = String.format(java.util.Locale.US, "Balanced %.1fs/move pace with %.1f%% panic moves", avgPace, panicPct);
        } else {
            report.personaTag = "Unscouted";
            report.personaReason = "Sync live archives to detect clock habits";
        }

        // Weakest Time Control (prefer lowest win rate among played formats, fallback to lowest rating)
        for (FormatStat fs : report.formatStats) {
            if (fs.games >= 5) {
                if (report.weakestFormat == null || fs.winRate() < report.weakestFormat.winRate()) {
                    report.weakestFormat = fs;
                }
            }
        }
        if (report.weakestFormat == null) {
            for (FormatStat fs : report.formatStats) {
                if (fs.rating != null) {
                    if (report.weakestFormat == null || fs.rating < report.weakestFormat.rating) {
                        report.weakestFormat = fs;
                    }
                }
            }
        }

        // Best & Danger Active Windows
        BrainHoursResult bh = computeBrainHours(user, allGames, "all");
        report.bestWindow = bh.peakBucket;
        report.dangerWindow = bh.worstBucket;

        return report;
    }

    private static void updateOpeningMap(Map<String, OpeningStat> map, String name, int outcome) {
        OpeningStat stat = map.get(name);
        if (stat == null) {
            stat = new OpeningStat(name);
            map.put(name, stat);
        }
        stat.games++;
        if (outcome > 0) stat.wins++;
        else if (outcome == 0) stat.draws++;
        else stat.losses++;
    }

    public static int classifyOutcome(String result) {
        if ("win".equalsIgnoreCase(result)) return 1;
        if (CircleFormFragment.isDrawResult(result)) return 0;
        return -1;
    }
}
