package com.marco.elolarp.model;

public class Player {
    private long playerId;
    private String username;
    private String displayName;
    private String avatarUrl;
    private String countryUrl;
    private String title;
    private String league;
    private int followers;
    private boolean online;

    // Nullable rating fields so unplayed formats stay null instead of 0
    private Integer rapidRating;
    private Integer rapidBest;
    private Integer blitzRating;
    private Integer blitzBest;
    private Integer bulletRating;
    private Integer bulletBest;
    private Integer dailyRating;
    private Integer dailyBest;

    private long lastSyncedAt;

    public Player() {
    }

    public long getPlayerId() {
        return playerId;
    }

    public void setPlayerId(long playerId) {
        this.playerId = playerId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username != null ? username.trim().toLowerCase() : "";
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public String getCountryUrl() {
        return countryUrl;
    }

    public void setCountryUrl(String countryUrl) {
        this.countryUrl = countryUrl;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getLeague() {
        return league;
    }

    public void setLeague(String league) {
        this.league = league;
    }

    public int getFollowers() {
        return followers;
    }

    public void setFollowers(int followers) {
        this.followers = followers;
    }

    public boolean isOnline() {
        return online;
    }

    public void setOnline(boolean online) {
        this.online = online;
    }

    public Integer getRapidRating() {
        return rapidRating;
    }

    public void setRapidRating(Integer rapidRating) {
        this.rapidRating = rapidRating;
    }

    public Integer getRapidBest() {
        return rapidBest;
    }

    public void setRapidBest(Integer rapidBest) {
        this.rapidBest = rapidBest;
    }

    public Integer getBlitzRating() {
        return blitzRating;
    }

    public void setBlitzRating(Integer blitzRating) {
        this.blitzRating = blitzRating;
    }

    public Integer getBlitzBest() {
        return blitzBest;
    }

    public void setBlitzBest(Integer blitzBest) {
        this.blitzBest = blitzBest;
    }

    public Integer getBulletRating() {
        return bulletRating;
    }

    public void setBulletRating(Integer bulletRating) {
        this.bulletRating = bulletRating;
    }

    public Integer getBulletBest() {
        return bulletBest;
    }

    public void setBulletBest(Integer bulletBest) {
        this.bulletBest = bulletBest;
    }

    public Integer getDailyRating() {
        return dailyRating;
    }

    public void setDailyRating(Integer dailyRating) {
        this.dailyRating = dailyRating;
    }

    public Integer getDailyBest() {
        return dailyBest;
    }

    public void setDailyBest(Integer dailyBest) {
        this.dailyBest = dailyBest;
    }

    public long getLastSyncedAt() {
        return lastSyncedAt;
    }

    public void setLastSyncedAt(long lastSyncedAt) {
        this.lastSyncedAt = lastSyncedAt;
    }

    public String getBestDisplayName() {
        if (displayName != null && !displayName.trim().isEmpty()) {
            return displayName.trim();
        }
        return username != null ? username : "";
    }
}
