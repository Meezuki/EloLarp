package com.marco.elolarp.data;

import com.marco.elolarp.model.GameRecord;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Parses Chess.com monthly archive JSON (/games/{YYYY}/{MM}) into GameRecord objects,
 * precomputing opening family and PGN clock metrics on-device before SQLite insert.
 */
public class ArchiveJsonParser {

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
            g.setOpeningName(PgnAnalyzer.extractOpeningFamily(pgn, ecoField));

            JSONObject acc = obj.optJSONObject("accuracies");
            if (acc != null) {
                if (acc.has("white") && !acc.isNull("white")) {
                    g.setWhiteAccuracy(acc.optDouble("white"));
                }
                if (acc.has("black") && !acc.isNull("black")) {
                    g.setBlackAccuracy(acc.optDouble("black"));
                }
            }

            // Precompute Phase Pace & Time Panic Rate from PGN [%clk] tags
            PgnAnalyzer.applyToGameRecord(g);

            result.add(g);
        }
        return result;
    }

    /**
     * Extracts trailing numeric ID from game URL (e.g. .../game/live/169227053782 -> 169227053782).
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
}
