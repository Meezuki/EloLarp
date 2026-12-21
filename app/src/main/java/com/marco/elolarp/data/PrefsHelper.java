package com.marco.elolarp.data;

import android.content.Context;
import android.content.SharedPreferences;

public class PrefsHelper {
    private static final String PREFS_NAME = "elolarp_prefs";
    private static final String KEY_PINNED_USERNAME = "pinned_username";
    private static final String KEY_ACTIVE_CIRCLE_ID = "active_circle_id";

    private final SharedPreferences prefs;

    public PrefsHelper(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public String getPinnedUsername() {
        return prefs.getString(KEY_PINNED_USERNAME, "");
    }

    public void setPinnedUsername(String username) {
        String clean = username != null ? username.trim().toLowerCase() : "";
        prefs.edit().putString(KEY_PINNED_USERNAME, clean).apply();
    }

    public long getActiveCircleId() {
        return prefs.getLong(KEY_ACTIVE_CIRCLE_ID, -1L);
    }

    public void setActiveCircleId(long circleId) {
        prefs.edit().putLong(KEY_ACTIVE_CIRCLE_ID, circleId).apply();
    }
}
