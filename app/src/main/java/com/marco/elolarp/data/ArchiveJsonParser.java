package com.marco.elolarp.data;

import com.marco.elolarp.model.GameRecord;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses Chess.com monthly archive JSON (/games/{YYYY}/{MM}) into GameRecord objects.
 * Designed so Tahap 3's PgnAnalyzer can enrich clock metrics right here during sync.
 */
public class ArchiveJsonParser {

    private static final Pattern ECO_URL_HEADER = Pattern.compile("\\[ECOUrl \"([^\"]+)\"\\]");

    public static List<GameRecord> parseMonthlyGamesJson(String rawJson) throws Exception {
        List<GameRecord> result = new ArrayList<>();
        if (rawJson == null || rawJson.trim().isEmpty()) {
            return result;
        }
        JSONObject root = new JSONObject(rawJson);
        JSONArray games = root.optJSONArray("games");
        if (games == null) {
            return result;
        }

        for (int i = 0; i < games.length(); i++) {
            JSONObject obj = games.optJSONObject(i);
            if (obj == null) continue;

            String url = obj.optString("url", "");
            String gameUrlId = extractGameUrlId(url);
            if (gameUrlId.isEmpty()) continue;

            JSONObject white = obj.optJSONObject("white");
            JSONObject black = obj.optJSONObject("black");
            if (white == null || black == null) continue;

            GameRecord g = new GameRecord();
            g.setGameUrlId(gameUrlId);
            g.setWhiteUsername(white.optString("username", ""));
            g.setWhiteResult(white.optString("result", ""));
            g.setBlackUsername(black.optString("username", ""));
            g.setBlackResult(black.optString("result", ""));
            g.setTimeClass(obj.optString("time_class", ""));
            g.setTimeControl(obj.optString("time_control", ""));
            g.setEndTimeEpoch(obj.optLong("end_time", 0L));

            String pgn = obj.optString("pgn", "");
            g.setPgn(pgn);

            String ecoField = obj.optString("eco", "");
            g.setOpeningName(extractOpeningFamily(pgn, ecoField));

            JSONObject acc = obj.optJSONObject("accuracies");
            if (acc != null) {
                if (acc.has("white") && !acc.isNull("white")) {
                    g.setWhiteAccuracy(acc.optDouble("white"));
                }
                if (acc.has("black") && !acc.isNull("black")) {
                    g.setBlackAccuracy(acc.optDouble("black"));
                }
            }

            result.add(g);
        }
        return result;
    }

    /**
     * Extracts trailing numeric ID from game URL (e.g. .../game/live/169227053782 -> live_169227053782).
     */
    public static String extractGameUrlId(String url) {
        if (url == null || url.trim().isEmpty()) {
            return "";
        }
        String clean = url.trim();
        if (clean.endsWith("/")) {
            clean = clean.substring(0, clean.length() - 1);
        }
        int lastSlash = clean.lastIndexOf('/');
        if (lastSlash >= 0 && lastSlash < clean.length() - 1) {
            return clean.substring(lastSlash + 1);
        }
        return clean;
    }

    /**
     * Extracts clean 2-3 word opening family from PGN [ECOUrl] or JSON eco URL.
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
            // Stop before move notation tokens like "2.Nf3", "3...Nc6", or digits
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
}
