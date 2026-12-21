package com.marco.elolarp.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

import com.marco.elolarp.model.Circle;
import com.marco.elolarp.model.GameRecord;
import com.marco.elolarp.model.Player;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "elolarp.db";
    private static final int DB_VERSION = 1;

    public static final String TABLE_CIRCLES = "circles";
    public static final String TABLE_PLAYERS = "players";
    public static final String TABLE_CIRCLE_MEMBERS = "circle_members";
    public static final String TABLE_GAMES = "games";

    public DatabaseHelper(@Nullable Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // 1. Circles table
        db.execSQL("CREATE TABLE " + TABLE_CIRCLES + " ("
                + "circle_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "name TEXT NOT NULL, "
                + "created_at INTEGER NOT NULL)");

        // 2. Players table (player_id from Chess.com API)
        db.execSQL("CREATE TABLE " + TABLE_PLAYERS + " ("
                + "player_id INTEGER PRIMARY KEY, "
                + "username TEXT NOT NULL UNIQUE, "
                + "display_name TEXT, "
                + "avatar_url TEXT, "
                + "country_url TEXT, "
                + "title TEXT, "
                + "league TEXT, "
                + "followers INTEGER DEFAULT 0, "
                + "is_online INTEGER DEFAULT 0, "
                + "rapid_rating INTEGER, "
                + "rapid_best INTEGER, "
                + "blitz_rating INTEGER, "
                + "blitz_best INTEGER, "
                + "bullet_rating INTEGER, "
                + "bullet_best INTEGER, "
                + "daily_rating INTEGER, "
                + "daily_best INTEGER, "
                + "last_synced_at INTEGER DEFAULT 0)");

        // 3. Many-to-many join table between Circles and Players
        db.execSQL("CREATE TABLE " + TABLE_CIRCLE_MEMBERS + " ("
                + "circle_id INTEGER NOT NULL, "
                + "player_id INTEGER NOT NULL, "
                + "PRIMARY KEY (circle_id, player_id))");

        // 4. Games table (game_url_id as PK prevents duplicate H2H entries)
        db.execSQL("CREATE TABLE " + TABLE_GAMES + " ("
                + "game_url_id TEXT PRIMARY KEY, "
                + "white_username TEXT NOT NULL, "
                + "black_username TEXT NOT NULL, "
                + "white_result TEXT, "
                + "black_result TEXT, "
                + "time_class TEXT, "
                + "time_control TEXT, "
                + "end_time_epoch INTEGER DEFAULT 0, "
                + "opening_name TEXT, "
                + "pgn TEXT, "
                + "white_accuracy REAL, "
                + "black_accuracy REAL, "
                + "avg_opening_sec_white REAL DEFAULT 0, "
                + "avg_mid_sec_white REAL DEFAULT 0, "
                + "avg_end_sec_white REAL DEFAULT 0, "
                + "panic_moves_white INTEGER DEFAULT 0, "
                + "total_moves_white INTEGER DEFAULT 0, "
                + "avg_opening_sec_black REAL DEFAULT 0, "
                + "avg_mid_sec_black REAL DEFAULT 0, "
                + "avg_end_sec_black REAL DEFAULT 0, "
                + "panic_moves_black INTEGER DEFAULT 0, "
                + "total_moves_black INTEGER DEFAULT 0)");

        db.execSQL("CREATE INDEX idx_games_white ON " + TABLE_GAMES + "(white_username)");
        db.execSQL("CREATE INDEX idx_games_black ON " + TABLE_GAMES + "(black_username)");
        db.execSQL("CREATE INDEX idx_games_end_time ON " + TABLE_GAMES + "(end_time_epoch)");

        // Seed one starter circle so user can immediately add players
        ContentValues defaultCircle = new ContentValues();
        defaultCircle.put("name", "Campus Squad");
        defaultCircle.put("created_at", System.currentTimeMillis());
        db.insert(TABLE_CIRCLES, null, defaultCircle);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CIRCLE_MEMBERS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_GAMES);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PLAYERS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CIRCLES);
        onCreate(db);
    }

    // ==================== CIRCLES ====================

    public long createCircle(String name) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("name", name.trim());
        values.put("created_at", System.currentTimeMillis());
        return db.insert(TABLE_CIRCLES, null, values);
    }

    public List<Circle> getAllCircles() {
        List<Circle> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT circle_id, name, created_at FROM " + TABLE_CIRCLES + " ORDER BY circle_id ASC",
                null);
        while (cursor.moveToNext()) {
            list.add(new Circle(cursor.getLong(0), cursor.getString(1), cursor.getLong(2)));
        }
        cursor.close();
        return list;
    }

    public Circle getCircleById(long circleId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT circle_id, name, created_at FROM " + TABLE_CIRCLES + " WHERE circle_id = ?",
                new String[]{String.valueOf(circleId)});
        Circle circle = null;
        if (cursor.moveToFirst()) {
            circle = new Circle(cursor.getLong(0), cursor.getString(1), cursor.getLong(2));
        }
        cursor.close();
        return circle;
    }

    public long ensureActiveCircle(PrefsHelper prefs) {
        long activeId = prefs.getActiveCircleId();
        if (activeId > 0 && getCircleById(activeId) != null) {
            return activeId;
        }
        List<Circle> all = getAllCircles();
        if (!all.isEmpty()) {
            long firstId = all.get(0).getCircleId();
            prefs.setActiveCircleId(firstId);
            return firstId;
        }
        long created = createCircle("Campus Squad");
        prefs.setActiveCircleId(created);
        return created;
    }

    // ==================== PLAYERS ====================

    public boolean upsertPlayer(Player player) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("player_id", player.getPlayerId());
        cv.put("username", player.getUsername());
        cv.put("display_name", player.getDisplayName());
        cv.put("avatar_url", player.getAvatarUrl());
        cv.put("country_url", player.getCountryUrl());
        cv.put("title", player.getTitle());
        cv.put("league", player.getLeague());
        cv.put("followers", player.getFollowers());
        cv.put("is_online", player.isOnline() ? 1 : 0);
        putNullableInt(cv, "rapid_rating", player.getRapidRating());
        putNullableInt(cv, "rapid_best", player.getRapidBest());
        putNullableInt(cv, "blitz_rating", player.getBlitzRating());
        putNullableInt(cv, "blitz_best", player.getBlitzBest());
        putNullableInt(cv, "bullet_rating", player.getBulletRating());
        putNullableInt(cv, "bullet_best", player.getBulletBest());
        putNullableInt(cv, "daily_rating", player.getDailyRating());
        putNullableInt(cv, "daily_best", player.getDailyBest());
        cv.put("last_synced_at", player.getLastSyncedAt());

        long result = db.insertWithOnConflict(TABLE_PLAYERS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        return result != -1;
    }

    public Player getPlayerByUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return null;
        }
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT * FROM " + TABLE_PLAYERS + " WHERE username = ?",
                new String[]{username.trim().toLowerCase()});
        Player player = null;
        if (cursor.moveToFirst()) {
            player = cursorToPlayer(cursor);
        }
        cursor.close();
        return player;
    }

    public List<Player> getAllPlayers() {
        List<Player> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_PLAYERS + " ORDER BY username ASC", null);
        while (cursor.moveToNext()) {
            list.add(cursorToPlayer(cursor));
        }
        cursor.close();
        return list;
    }

    // ==================== CIRCLE MEMBERS ====================

    public boolean addPlayerToCircle(long circleId, long playerId) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("circle_id", circleId);
        cv.put("player_id", playerId);
        long res = db.insertWithOnConflict(TABLE_CIRCLE_MEMBERS, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
        return res != -1;
    }

    public boolean removePlayerFromCircle(long circleId, long playerId) {
        SQLiteDatabase db = getWritableDatabase();
        int rows = db.delete(TABLE_CIRCLE_MEMBERS, "circle_id = ? AND player_id = ?",
                new String[]{String.valueOf(circleId), String.valueOf(playerId)});
        return rows > 0;
    }

    public List<Player> getPlayersInCircle(long circleId) {
        List<Player> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT p.* FROM " + TABLE_PLAYERS + " p "
                        + "INNER JOIN " + TABLE_CIRCLE_MEMBERS + " cm ON p.player_id = cm.player_id "
                        + "WHERE cm.circle_id = ? "
                        + "ORDER BY COALESCE(p.rapid_rating, p.blitz_rating, p.bullet_rating, 0) DESC",
                new String[]{String.valueOf(circleId)});
        while (cursor.moveToNext()) {
            list.add(cursorToPlayer(cursor));
        }
        cursor.close();
        return list;
    }

    // ==================== GAMES ====================

    public boolean upsertGame(GameRecord game) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("game_url_id", game.getGameUrlId());
        cv.put("white_username", game.getWhiteUsername());
        cv.put("black_username", game.getBlackUsername());
        cv.put("white_result", game.getWhiteResult());
        cv.put("black_result", game.getBlackResult());
        cv.put("time_class", game.getTimeClass());
        cv.put("time_control", game.getTimeControl());
        cv.put("end_time_epoch", game.getEndTimeEpoch());
        cv.put("opening_name", game.getOpeningName());
        cv.put("pgn", game.getPgn());
        putNullableDouble(cv, "white_accuracy", game.getWhiteAccuracy());
        putNullableDouble(cv, "black_accuracy", game.getBlackAccuracy());
        cv.put("avg_opening_sec_white", game.getAvgOpeningSecWhite());
        cv.put("avg_mid_sec_white", game.getAvgMidSecWhite());
        cv.put("avg_end_sec_white", game.getAvgEndSecWhite());
        cv.put("panic_moves_white", game.getPanicMovesWhite());
        cv.put("total_moves_white", game.getTotalMovesWhite());
        cv.put("avg_opening_sec_black", game.getAvgOpeningSecBlack());
        cv.put("avg_mid_sec_black", game.getAvgMidSecBlack());
        cv.put("avg_end_sec_black", game.getAvgEndSecBlack());
        cv.put("panic_moves_black", game.getPanicMovesBlack());
        cv.put("total_moves_black", game.getTotalMovesBlack());

        long result = db.insertWithOnConflict(TABLE_GAMES, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        return result != -1;
    }

    public GameRecord getGameById(String gameUrlId) {
        if (gameUrlId == null || gameUrlId.trim().isEmpty()) {
            return null;
        }
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT * FROM " + TABLE_GAMES + " WHERE game_url_id = ?",
                new String[]{gameUrlId.trim()});
        GameRecord game = null;
        if (cursor.moveToFirst()) {
            game = cursorToGame(cursor);
        }
        cursor.close();
        return game;
    }

    /**
     * Backfills precomputed PGN clock metrics for cached live games synced before Stage 3.
     */
    public int recomputeMissingClockMetrics() {
        SQLiteDatabase db = getWritableDatabase();
        List<GameRecord> pending = new ArrayList<>();
        Cursor cursor = db.rawQuery(
                "SELECT * FROM " + TABLE_GAMES
                        + " WHERE total_moves_white = 0 AND total_moves_black = 0"
                        + " AND pgn IS NOT NULL AND pgn != ''"
                        + " AND LOWER(COALESCE(time_class, '')) != 'daily'",
                null);
        while (cursor.moveToNext()) {
            pending.add(cursorToGame(cursor));
        }
        cursor.close();

        if (pending.isEmpty()) {
            return 0;
        }

        int updated = 0;
        db.beginTransaction();
        try {
            for (GameRecord g : pending) {
                PgnAnalyzer.applyToGameRecord(g);
                if (g.getTotalMovesWhite() > 0 || g.getTotalMovesBlack() > 0) {
                    ContentValues cv = new ContentValues();
                    cv.put("avg_opening_sec_white", g.getAvgOpeningSecWhite());
                    cv.put("avg_mid_sec_white", g.getAvgMidSecWhite());
                    cv.put("avg_end_sec_white", g.getAvgEndSecWhite());
                    cv.put("panic_moves_white", g.getPanicMovesWhite());
                    cv.put("total_moves_white", g.getTotalMovesWhite());
                    cv.put("avg_opening_sec_black", g.getAvgOpeningSecBlack());
                    cv.put("avg_mid_sec_black", g.getAvgMidSecBlack());
                    cv.put("avg_end_sec_black", g.getAvgEndSecBlack());
                    cv.put("panic_moves_black", g.getPanicMovesBlack());
                    cv.put("total_moves_black", g.getTotalMovesBlack());
                    db.update(TABLE_GAMES, cv, "game_url_id = ?", new String[]{g.getGameUrlId()});
                    updated++;
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return updated;
    }

    public int getGameCountForPlayer(String username) {
        if (username == null || username.trim().isEmpty()) {
            return 0;
        }
        String user = username.trim().toLowerCase();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM " + TABLE_GAMES + " WHERE white_username = ? OR black_username = ?",
                new String[]{user, user});
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        cursor.close();
        return count;
    }

    public List<GameRecord> getGamesForPlayer(String username) {
        List<GameRecord> list = new ArrayList<>();
        if (username == null || username.trim().isEmpty()) {
            return list;
        }
        String user = username.trim().toLowerCase();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT * FROM " + TABLE_GAMES + " WHERE white_username = ? OR black_username = ? ORDER BY end_time_epoch DESC",
                new String[]{user, user});
        while (cursor.moveToNext()) {
            list.add(cursorToGame(cursor));
        }
        cursor.close();
        return list;
    }

    public List<GameRecord> getGamesForPlayerSince(String username, long minEpochSec) {
        List<GameRecord> list = new ArrayList<>();
        if (username == null || username.trim().isEmpty()) {
            return list;
        }
        String user = username.trim().toLowerCase();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT * FROM " + TABLE_GAMES
                        + " WHERE (white_username = ? OR black_username = ?) AND end_time_epoch >= ? "
                        + "ORDER BY end_time_epoch DESC",
                new String[]{user, user, String.valueOf(minEpochSec)});
        while (cursor.moveToNext()) {
            list.add(cursorToGame(cursor));
        }
        cursor.close();
        return list;
    }

    /**
     * Returns deduplicated head-to-head games where BOTH white and black belong to circleUsernames.
     */
    public List<GameRecord> getCircleHeadToHeadGames(Set<String> circleUsernames) {
        List<GameRecord> result = new ArrayList<>();
        if (circleUsernames == null || circleUsernames.size() < 2) {
            return result;
        }
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT * FROM " + TABLE_GAMES + " ORDER BY end_time_epoch DESC",
                null);
        while (cursor.moveToNext()) {
            String white = cursor.getString(cursor.getColumnIndexOrThrow("white_username"));
            String black = cursor.getString(cursor.getColumnIndexOrThrow("black_username"));
            if (circleUsernames.contains(white) && circleUsernames.contains(black) && !white.equals(black)) {
                result.add(cursorToGame(cursor));
            }
        }
        cursor.close();
        return result;
    }

    /**
     * Counts cached games per YYYY/MM archive month (UTC) for a player.
     */
    public Map<String, Integer> getSyncedMonthCounts(String username) {
        Map<String, Integer> map = new HashMap<>();
        if (username == null || username.trim().isEmpty()) {
            return map;
        }
        String user = username.trim().toLowerCase();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy/MM", Locale.US).withZone(ZoneOffset.UTC);
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT end_time_epoch FROM " + TABLE_GAMES + " WHERE white_username = ? OR black_username = ?",
                new String[]{user, user});
        while (cursor.moveToNext()) {
            long epoch = cursor.getLong(0);
            if (epoch > 0) {
                String ym = fmt.format(Instant.ofEpochSecond(epoch));
                Integer prev = map.get(ym);
                map.put(ym, prev == null ? 1 : prev + 1);
            }
        }
        cursor.close();
        return map;
    }

    public int upsertGamesBatch(List<GameRecord> games) {
        if (games == null || games.isEmpty()) {
            return 0;
        }
        SQLiteDatabase db = getWritableDatabase();
        int count = 0;
        db.beginTransaction();
        try {
            for (GameRecord game : games) {
                ContentValues cv = buildGameContentValues(game);
                long res = db.insertWithOnConflict(TABLE_GAMES, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
                if (res != -1) {
                    count++;
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return count;
    }

    private ContentValues buildGameContentValues(GameRecord game) {
        ContentValues cv = new ContentValues();
        cv.put("game_url_id", game.getGameUrlId());
        cv.put("white_username", game.getWhiteUsername());
        cv.put("black_username", game.getBlackUsername());
        cv.put("white_result", game.getWhiteResult());
        cv.put("black_result", game.getBlackResult());
        cv.put("time_class", game.getTimeClass());
        cv.put("time_control", game.getTimeControl());
        cv.put("end_time_epoch", game.getEndTimeEpoch());
        cv.put("opening_name", game.getOpeningName());
        cv.put("pgn", game.getPgn());
        putNullableDouble(cv, "white_accuracy", game.getWhiteAccuracy());
        putNullableDouble(cv, "black_accuracy", game.getBlackAccuracy());
        cv.put("avg_opening_sec_white", game.getAvgOpeningSecWhite());
        cv.put("avg_mid_sec_white", game.getAvgMidSecWhite());
        cv.put("avg_end_sec_white", game.getAvgEndSecWhite());
        cv.put("panic_moves_white", game.getPanicMovesWhite());
        cv.put("total_moves_white", game.getTotalMovesWhite());
        cv.put("avg_opening_sec_black", game.getAvgOpeningSecBlack());
        cv.put("avg_mid_sec_black", game.getAvgMidSecBlack());
        cv.put("avg_end_sec_black", game.getAvgEndSecBlack());
        cv.put("panic_moves_black", game.getPanicMovesBlack());
        cv.put("total_moves_black", game.getTotalMovesBlack());
        return cv;
    }

    private Double getNullableDouble(Cursor cursor, String columnName) {
        int idx = cursor.getColumnIndex(columnName);
        if (idx < 0 || cursor.isNull(idx)) {
            return null;
        }
        return cursor.getDouble(idx);
    }

    private GameRecord cursorToGame(Cursor cursor) {
        GameRecord g = new GameRecord();
        g.setGameUrlId(cursor.getString(cursor.getColumnIndexOrThrow("game_url_id")));
        g.setWhiteUsername(cursor.getString(cursor.getColumnIndexOrThrow("white_username")));
        g.setBlackUsername(cursor.getString(cursor.getColumnIndexOrThrow("black_username")));
        g.setWhiteResult(cursor.getString(cursor.getColumnIndexOrThrow("white_result")));
        g.setBlackResult(cursor.getString(cursor.getColumnIndexOrThrow("black_result")));
        g.setTimeClass(cursor.getString(cursor.getColumnIndexOrThrow("time_class")));
        g.setTimeControl(cursor.getString(cursor.getColumnIndexOrThrow("time_control")));
        g.setEndTimeEpoch(cursor.getLong(cursor.getColumnIndexOrThrow("end_time_epoch")));
        g.setOpeningName(cursor.getString(cursor.getColumnIndexOrThrow("opening_name")));
        g.setPgn(cursor.getString(cursor.getColumnIndexOrThrow("pgn")));
        g.setWhiteAccuracy(getNullableDouble(cursor, "white_accuracy"));
        g.setBlackAccuracy(getNullableDouble(cursor, "black_accuracy"));
        g.setAvgOpeningSecWhite(cursor.getDouble(cursor.getColumnIndexOrThrow("avg_opening_sec_white")));
        g.setAvgMidSecWhite(cursor.getDouble(cursor.getColumnIndexOrThrow("avg_mid_sec_white")));
        g.setAvgEndSecWhite(cursor.getDouble(cursor.getColumnIndexOrThrow("avg_end_sec_white")));
        g.setPanicMovesWhite(cursor.getInt(cursor.getColumnIndexOrThrow("panic_moves_white")));
        g.setTotalMovesWhite(cursor.getInt(cursor.getColumnIndexOrThrow("total_moves_white")));
        g.setAvgOpeningSecBlack(cursor.getDouble(cursor.getColumnIndexOrThrow("avg_opening_sec_black")));
        g.setAvgMidSecBlack(cursor.getDouble(cursor.getColumnIndexOrThrow("avg_mid_sec_black")));
        g.setAvgEndSecBlack(cursor.getDouble(cursor.getColumnIndexOrThrow("avg_end_sec_black")));
        g.setPanicMovesBlack(cursor.getInt(cursor.getColumnIndexOrThrow("panic_moves_black")));
        g.setTotalMovesBlack(cursor.getInt(cursor.getColumnIndexOrThrow("total_moves_black")));
        return g;
    }

    // ==================== HELPERS ====================

    private void putNullableInt(ContentValues cv, String key, Integer val) {
        if (val == null) {
            cv.putNull(key);
        } else {
            cv.put(key, val);
        }
    }

    private void putNullableDouble(ContentValues cv, String key, Double val) {
        if (val == null) {
            cv.putNull(key);
        } else {
            cv.put(key, val);
        }
    }

    private Integer getNullableInt(Cursor cursor, String columnName) {
        int idx = cursor.getColumnIndex(columnName);
        if (idx < 0 || cursor.isNull(idx)) {
            return null;
        }
        return cursor.getInt(idx);
    }

    private Player cursorToPlayer(Cursor cursor) {
        Player p = new Player();
        p.setPlayerId(cursor.getLong(cursor.getColumnIndexOrThrow("player_id")));
        p.setUsername(cursor.getString(cursor.getColumnIndexOrThrow("username")));
        p.setDisplayName(cursor.getString(cursor.getColumnIndexOrThrow("display_name")));
        p.setAvatarUrl(cursor.getString(cursor.getColumnIndexOrThrow("avatar_url")));
        p.setCountryUrl(cursor.getString(cursor.getColumnIndexOrThrow("country_url")));
        p.setTitle(cursor.getString(cursor.getColumnIndexOrThrow("title")));
        p.setLeague(cursor.getString(cursor.getColumnIndexOrThrow("league")));
        p.setFollowers(cursor.getInt(cursor.getColumnIndexOrThrow("followers")));
        p.setOnline(cursor.getInt(cursor.getColumnIndexOrThrow("is_online")) == 1);
        p.setRapidRating(getNullableInt(cursor, "rapid_rating"));
        p.setRapidBest(getNullableInt(cursor, "rapid_best"));
        p.setBlitzRating(getNullableInt(cursor, "blitz_rating"));
        p.setBlitzBest(getNullableInt(cursor, "blitz_best"));
        p.setBulletRating(getNullableInt(cursor, "bullet_rating"));
        p.setBulletBest(getNullableInt(cursor, "bullet_best"));
        p.setDailyRating(getNullableInt(cursor, "daily_rating"));
        p.setDailyBest(getNullableInt(cursor, "daily_best"));
        p.setLastSyncedAt(cursor.getLong(cursor.getColumnIndexOrThrow("last_synced_at")));
        return p;
    }
}
