package com.marco.elolarp.network;

import android.os.Handler;
import android.os.Looper;

import com.marco.elolarp.model.Player;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Serial client for Chess.com Published-Data API (PubAPI).
 * Uses a single-thread executor so requests always run sequentially (prevents HTTP 429).
 */
public class ChessApiClient {

    public static final String BASE_URL = "https://api.chess.com/pub/";

    // Ganti email di sini dengan emailmu jika ingin custom contact header
    public static final String USER_AGENT = "EloLarpAndroid/1.0 (contact: marco@elolarp.app)";

    private static ChessApiClient instance;
    private final OkHttpClient httpClient;
    private final ExecutorService serialExecutor;
    private final Handler mainHandler;

    public interface ApiCallback<T> {
        void onSuccess(T data);
        void onError(int httpCode, String message);
    }

    private ChessApiClient() {
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .callTimeout(15, TimeUnit.SECONDS)
                .addInterceptor(chain -> {
                    Request original = chain.request();
                    Request withUserAgent = original.newBuilder()
                            .header("User-Agent", USER_AGENT)
                            .header("Accept", "application/json")
                            .build();
                    return chain.proceed(withUserAgent);
                })
                .build();

        // Single thread guarantees serial requests (never parallel bursts)
        this.serialExecutor = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public static synchronized ChessApiClient getInstance() {
        if (instance == null) {
            instance = new ChessApiClient();
        }
        return instance;
    }

    public ExecutorService getSerialExecutor() {
        return serialExecutor;
    }

    public void postToMain(Runnable runnable) {
        mainHandler.post(runnable);
    }

    /**
     * Fetches profile, stats, and online status sequentially for a username.
     */
    public void fetchPlayerFullProfile(String rawUsername, ApiCallback<Player> callback) {
        final String username = rawUsername == null ? "" : rawUsername.trim().toLowerCase();
        if (username.isEmpty()) {
            postToMain(() -> callback.onError(400, "Username cannot be empty."));
            return;
        }

        serialExecutor.execute(() -> {
            try {
                Player player = fetchPlayerFullProfileSync(username);
                postToMain(() -> callback.onSuccess(player));
            } catch (ApiException e) {
                postToMain(() -> callback.onError(e.httpCode, e.getMessage()));
            } catch (Exception e) {
                postToMain(() -> callback.onError(-1, "Could not connect to Chess.com: " + e.getMessage()));
            }
        });
    }

    /**
     * Synchronous serial fetch (call ONLY from background/serialExecutor thread).
     */
    public Player fetchPlayerFullProfileSync(String username) throws Exception {
        String encoded = URLEncoder.encode(username.trim().toLowerCase(), StandardCharsets.UTF_8.name());

        // 1. GET /pub/player/{username}
        String profileBody = executeGet(BASE_URL + "player/" + encoded);
        JSONObject profileJson = new JSONObject(profileBody);

        Player player = new Player();
        long playerId = profileJson.optLong("player_id", Math.abs(username.hashCode()));
        player.setPlayerId(playerId);
        player.setUsername(profileJson.optString("username", username));
        player.setDisplayName(optNullableString(profileJson, "name"));
        player.setAvatarUrl(optNullableString(profileJson, "avatar"));
        player.setCountryUrl(optNullableString(profileJson, "country"));
        player.setTitle(optNullableString(profileJson, "title"));
        player.setLeague(optNullableString(profileJson, "league"));
        player.setFollowers(profileJson.optInt("followers", 0));

        // 2. GET /pub/player/{username}/stats (sequential after profile)
        String statsBody = executeGet(BASE_URL + "player/" + encoded + "/stats");
        JSONObject statsJson = new JSONObject(statsBody);

        player.setRapidRating(extractRating(statsJson, "chess_rapid", "last"));
        player.setRapidBest(extractRating(statsJson, "chess_rapid", "best"));
        player.setBlitzRating(extractRating(statsJson, "chess_blitz", "last"));
        player.setBlitzBest(extractRating(statsJson, "chess_blitz", "best"));
        player.setBulletRating(extractRating(statsJson, "chess_bullet", "last"));
        player.setBulletBest(extractRating(statsJson, "chess_bullet", "best"));
        player.setDailyRating(extractRating(statsJson, "chess_daily", "last"));
        player.setDailyBest(extractRating(statsJson, "chess_daily", "best"));

        // Online status: infer recently active if last_online within 15 minutes
        long lastOnlineSec = profileJson.optLong("last_online", 0L);
        long nowSec = System.currentTimeMillis() / 1000L;
        player.setOnline(lastOnlineSec > 0 && (nowSec - lastOnlineSec) <= 900);

        player.setLastSyncedAt(System.currentTimeMillis());
        return player;
    }

    /**
     * Fetches list of monthly archive URLs for a player (ready for Tahap 2/3).
     */
    public List<String> fetchArchiveUrlsSync(String username) throws Exception {
        String encoded = URLEncoder.encode(username.trim().toLowerCase(), StandardCharsets.UTF_8.name());
        String body = executeGet(BASE_URL + "player/" + encoded + "/games/archives");
        JSONObject json = new JSONObject(body);
        JSONArray arr = json.optJSONArray("archives");
        List<String> urls = new ArrayList<>();
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                urls.add(arr.getString(i));
            }
        }
        return urls;
    }

    /**
     * Fetches raw JSON string for a single monthly archive URL.
     */
    public String fetchRawUrlSync(String url) throws Exception {
        return executeGet(url);
    }

    /**
     * Fetches raw PGN text for a monthly archive (appends /pgn).
     */
    public String fetchMonthlyPgnSync(String archiveUrl) throws Exception {
        String pgnUrl = archiveUrl.endsWith("/pgn") ? archiveUrl : archiveUrl + "/pgn";
        Request request = new Request.Builder()
                .url(pgnUrl)
                .header("Accept", "application/x-chess-pgn, text/plain")
                .get()
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            int code = response.code();
            if (code == 404) {
                throw new ApiException(404, "PGN archive not found (404).");
            }
            if (code == 429) {
                throw new ApiException(429, "Rate limit reached (429). Please wait and try again.");
            }
            if (!response.isSuccessful() || response.body() == null) {
                throw new ApiException(code, "Chess.com returned HTTP " + code + ".");
            }
            return response.body().string();
        }
    }

    private String executeGet(String url) throws IOException, ApiException {
        Request request = new Request.Builder()
                .url(url)
                .get()
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            int code = response.code();
            if (code == 404) {
                throw new ApiException(404, "Player or archive not found on Chess.com (404).");
            }
            if (code == 410) {
                throw new ApiException(410, "Resource is no longer available (410 Gone).");
            }
            if (code == 429) {
                throw new ApiException(429, "Rate limit reached (429). Please wait a moment and try again.");
            }
            if (!response.isSuccessful()) {
                throw new ApiException(code, "Chess.com returned HTTP " + code + ".");
            }
            if (response.body() == null) {
                throw new ApiException(code, "Empty response from Chess.com.");
            }
            return response.body().string();
        }
    }

    private Integer extractRating(JSONObject statsJson, String categoryKey, String subKey) {
        JSONObject category = statsJson.optJSONObject(categoryKey);
        if (category == null) {
            return null;
        }
        JSONObject sub = category.optJSONObject(subKey);
        if (sub == null || !sub.has("rating") || sub.isNull("rating")) {
            return null;
        }
        return sub.optInt("rating");
    }

    private String optNullableString(JSONObject json, String key) {
        if (!json.has(key) || json.isNull(key)) {
            return null;
        }
        String value = json.optString(key, "");
        return value.trim().isEmpty() ? null : value.trim();
    }

    public static class ApiException extends Exception {
        public final int httpCode;

        public ApiException(int httpCode, String message) {
            super(message);
            this.httpCode = httpCode;
        }
    }
}
