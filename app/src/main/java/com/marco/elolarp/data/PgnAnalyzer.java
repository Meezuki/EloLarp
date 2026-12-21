package com.marco.elolarp.data;

import com.marco.elolarp.model.GameRecord;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * On-device PGN parser for Chess.com live games.
 * Extracts opening families, per-move [%clk] timestamps, Opening/Mid/Endgame phase pace,
 * Time Panic Rate, and Biggest Tank without any backend.
 */
public class PgnAnalyzer {

    // Matches optional SAN move token before {[%clk H:MM:SS.d]}
    private static final Pattern CLK_WITH_MOVE_PATTERN = Pattern.compile(
            "(?:([A-Za-z0-9+=#\\-O]+)\\s+)?\\{\\[%clk\\s+(\\d+):(\\d+):(\\d+(?:\\.\\d+)?)\\]\\}");

    private static final Pattern ECO_URL_HEADER = Pattern.compile("\\[ECOUrl \"([^\"]+)\"\\]");

    public static class MoveClockPoint {
        public final int plyIndex;          // 0, 1, 2, ...
        public final int moveNumber;        // 1, 1, 2, 2, ...
        public final boolean isWhite;
        public final String sanMove;        // e.g. "e4", "Nf3", or ""
        public final double remainingSec;
        public final double spentSec;
        public final boolean isPanic;

        public MoveClockPoint(int plyIndex, int moveNumber, boolean isWhite, String sanMove,
                              double remainingSec, double spentSec, boolean isPanic) {
            this.plyIndex = plyIndex;
            this.moveNumber = moveNumber;
            this.isWhite = isWhite;
            this.sanMove = sanMove != null ? sanMove : "";
            this.remainingSec = remainingSec;
            this.spentSec = spentSec;
            this.isPanic = isPanic;
        }
    }

    public static class ClockAnalysis {
        public double baseSeconds;
        public double incrementSeconds;
        public double panicThresholdSeconds;

        public double avgOpeningSecWhite;
        public double avgMidSecWhite;
        public double avgEndSecWhite;
        public int panicMovesWhite;
        public int totalMovesWhite;

        public double avgOpeningSecBlack;
        public double avgMidSecBlack;
        public double avgEndSecBlack;
        public int panicMovesBlack;
        public int totalMovesBlack;

        public MoveClockPoint biggestTankWhite;
        public MoveClockPoint biggestTankBlack;
        public MoveClockPoint biggestTankOverall;

        public final List<MoveClockPoint> moves = new ArrayList<>();

        public boolean hasClockData() {
            return !moves.isEmpty();
        }
    }

    public static double[] parseTimeControl(String timeControl) {
        double base = 0.0;
        double inc = 0.0;
        if (timeControl == null || timeControl.trim().isEmpty()) {
            return new double[]{0.0, 0.0};
        }
        String clean = timeControl.trim();
        // Daily games use "1/259200" format — skip clock analysis
        if (clean.contains("/")) {
            return new double[]{0.0, 0.0};
        }
        try {
            if (clean.contains("+")) {
                String[] parts = clean.split("\\+");
                base = Double.parseDouble(parts[0].trim());
                if (parts.length > 1) {
                    inc = Double.parseDouble(parts[1].trim());
                }
            } else {
                base = Double.parseDouble(clean);
            }
        } catch (NumberFormatException ignored) {
            return new double[]{0.0, 0.0};
        }
        return new double[]{Math.max(0.0, base), Math.max(0.0, inc)};
    }

    public static double getPanicThresholdSeconds(String timeClass, double baseSeconds) {
        if ("rapid".equalsIgnoreCase(timeClass) || baseSeconds >= 600.0) {
            return Math.max(30.0, baseSeconds * 0.05);
        }
        return 10.0;
    }

    /**
     * Full clock analysis of a single game PGN. Returns empty analysis for daily or clock-less PGNs.
     */
    public static ClockAnalysis analyzeClock(String pgn, String timeClass, String timeControl) {
        ClockAnalysis result = new ClockAnalysis();
        if (pgn == null || pgn.isEmpty() || "daily".equalsIgnoreCase(timeClass)) {
            return result;
        }

        double[] tc = parseTimeControl(timeControl);
        result.baseSeconds = tc[0];
        result.incrementSeconds = tc[1];
        result.panicThresholdSeconds = getPanicThresholdSeconds(timeClass, result.baseSeconds);

        // Strip PGN header lines so we only scan the move text
        String moveText = stripHeaders(pgn);
        Matcher matcher = CLK_WITH_MOVE_PATTERN.matcher(moveText);

        double prevWhite = result.baseSeconds;
        double prevBlack = result.baseSeconds;
        boolean hasPrevWhite = result.baseSeconds > 0.0;
        boolean hasPrevBlack = result.baseSeconds > 0.0;

        double openSumW = 0, midSumW = 0, endSumW = 0;
        int openCntW = 0, midCntW = 0, endCntW = 0;

        double openSumB = 0, midSumB = 0, endSumB = 0;
        int openCntB = 0, midCntB = 0, endCntB = 0;

        int ply = 0;
        while (matcher.find()) {
            String rawToken = matcher.group(1);
            String san = cleanSanMove(rawToken);
            int hours = Integer.parseInt(matcher.group(2));
            int minutes = Integer.parseInt(matcher.group(3));
            double seconds = Double.parseDouble(matcher.group(4));
            double currClock = hours * 3600.0 + minutes * 60.0 + seconds;

            boolean isWhite = (ply % 2 == 0);
            int moveNum = (ply / 2) + 1;
            double spent;

            if (isWhite) {
                if (!hasPrevWhite) {
                    prevWhite = currClock;
                    hasPrevWhite = true;
                }
                spent = Math.max(0.0, prevWhite - currClock + result.incrementSeconds);
                prevWhite = currClock;
            } else {
                if (!hasPrevBlack) {
                    prevBlack = currClock;
                    hasPrevBlack = true;
                }
                spent = Math.max(0.0, prevBlack - currClock + result.incrementSeconds);
                prevBlack = currClock;
            }

            boolean isPanic = currClock < result.panicThresholdSeconds;
            MoveClockPoint point = new MoveClockPoint(ply, moveNum, isWhite, san, currClock, spent, isPanic);
            result.moves.add(point);

            if (isWhite) {
                result.totalMovesWhite++;
                if (isPanic) result.panicMovesWhite++;

                if (moveNum <= 10) {
                    openSumW += spent;
                    openCntW++;
                } else if (moveNum <= 25) {
                    midSumW += spent;
                    midCntW++;
                } else {
                    endSumW += spent;
                    endCntW++;
                }

                if (result.biggestTankWhite == null || spent > result.biggestTankWhite.spentSec) {
                    result.biggestTankWhite = point;
                }
            } else {
                result.totalMovesBlack++;
                if (isPanic) result.panicMovesBlack++;

                if (moveNum <= 10) {
                    openSumB += spent;
                    openCntB++;
                } else if (moveNum <= 25) {
                    midSumB += spent;
                    midCntB++;
                } else {
                    endSumB += spent;
                    endCntB++;
                }

                if (result.biggestTankBlack == null || spent > result.biggestTankBlack.spentSec) {
                    result.biggestTankBlack = point;
                }
            }

            if (result.biggestTankOverall == null || spent > result.biggestTankOverall.spentSec) {
                result.biggestTankOverall = point;
            }

            ply++;
        }

        result.avgOpeningSecWhite = openCntW > 0 ? openSumW / openCntW : 0.0;
        result.avgMidSecWhite = midCntW > 0 ? midSumW / midCntW : 0.0;
        result.avgEndSecWhite = endCntW > 0 ? endSumW / endCntW : 0.0;

        result.avgOpeningSecBlack = openCntB > 0 ? openSumB / openCntB : 0.0;
        result.avgMidSecBlack = midCntB > 0 ? midSumB / midCntB : 0.0;
        result.avgEndSecBlack = endCntB > 0 ? endSumB / endCntB : 0.0;

        return result;
    }

    /**
     * Populates precomputed clock metric columns on a GameRecord for fast SQLite queries.
     */
    public static void applyToGameRecord(GameRecord game) {
        if (game == null) return;
        ClockAnalysis analysis = analyzeClock(game.getPgn(), game.getTimeClass(), game.getTimeControl());
        game.setAvgOpeningSecWhite(analysis.avgOpeningSecWhite);
        game.setAvgMidSecWhite(analysis.avgMidSecWhite);
        game.setAvgEndSecWhite(analysis.avgEndSecWhite);
        game.setPanicMovesWhite(analysis.panicMovesWhite);
        game.setTotalMovesWhite(analysis.totalMovesWhite);

        game.setAvgOpeningSecBlack(analysis.avgOpeningSecBlack);
        game.setAvgMidSecBlack(analysis.avgMidSecBlack);
        game.setAvgEndSecBlack(analysis.avgEndSecBlack);
        game.setPanicMovesBlack(analysis.panicMovesBlack);
        game.setTotalMovesBlack(analysis.totalMovesBlack);
    }

    /**
     * Extracts any PGN header tag value, e.g. extractHeader(pgn, "UTCDate").
     */
    public static String extractHeader(String pgn, String tagName) {
        if (pgn == null || tagName == null) return null;
        Pattern p = Pattern.compile("\\[" + Pattern.quote(tagName) + " \"([^\"]+)\"\\]");
        Matcher m = p.matcher(pgn);
        return m.find() ? m.group(1) : null;
    }

    /**
     * Extracts clean 2-3 word opening family from PGN [ECOUrl] or fallback eco URL.
     */
    public static String extractOpeningFamily(String pgn, String fallbackEcoUrl) {
        String ecoUrl = null;
        if (pgn != null && !pgn.isEmpty()) {
            Matcher m = ECO_URL_HEADER.matcher(pgn);
            if (m.find()) {
                ecoUrl = m.group(1);
            }
        }
        if ((ecoUrl == null || ecoUrl.isEmpty()) && fallbackEcoUrl != null && !fallbackEcoUrl.isEmpty()) {
            ecoUrl = fallbackEcoUrl;
        }
        if (ecoUrl == null || ecoUrl.isEmpty()) {
            return "Unknown Opening";
        }

        String marker = "/openings/";
        int idx = ecoUrl.indexOf(marker);
        String slug = idx >= 0 ? ecoUrl.substring(idx + marker.length()) : ecoUrl;
        int qIdx = slug.indexOf('?');
        if (qIdx >= 0) {
            slug = slug.substring(0, qIdx);
        }
        String[] parts = slug.split("-");
        StringBuilder sb = new StringBuilder();
        int words = 0;
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (Character.isDigit(part.charAt(0))) {
                break;
            }
            if (sb.length() > 0) sb.append(' ');
            sb.append(part);
            words++;
            if (words >= 3) {
                break;
            }
        }
        return sb.length() > 0 ? sb.toString() : "Unknown Opening";
    }

    private static String stripHeaders(String pgn) {
        int lastBracket = pgn.lastIndexOf("\"]");
        if (lastBracket >= 0 && lastBracket + 2 < pgn.length()) {
            return pgn.substring(lastBracket + 2);
        }
        return pgn;
    }

    private static String cleanSanMove(String token) {
        if (token == null) return "";
        String clean = token.trim();
        // Ignore pure move numbers like "1." or "1..."
        if (clean.matches("\\d+\\.+")) {
            return "";
        }
        return clean;
    }
}
