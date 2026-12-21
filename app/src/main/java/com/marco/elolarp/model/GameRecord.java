package com.marco.elolarp.model;

public class GameRecord {
    private String gameUrlId;
    private String whiteUsername;
    private String blackUsername;
    private String whiteResult;
    private String blackResult;
    private String timeClass;
    private String timeControl;
    private long endTimeEpoch;
    private String openingName;
    private String pgn;

    private Double whiteAccuracy;
    private Double blackAccuracy;

    // Precomputed clock metrics for fast analytics screens
    private double avgOpeningSecWhite;
    private double avgMidSecWhite;
    private double avgEndSecWhite;
    private int panicMovesWhite;
    private int totalMovesWhite;

    private double avgOpeningSecBlack;
    private double avgMidSecBlack;
    private double avgEndSecBlack;
    private int panicMovesBlack;
    private int totalMovesBlack;

    public GameRecord() {
    }

    public String getGameUrlId() {
        return gameUrlId;
    }

    public void setGameUrlId(String gameUrlId) {
        this.gameUrlId = gameUrlId;
    }

    public String getWhiteUsername() {
        return whiteUsername;
    }

    public void setWhiteUsername(String whiteUsername) {
        this.whiteUsername = whiteUsername != null ? whiteUsername.trim().toLowerCase() : "";
    }

    public String getBlackUsername() {
        return blackUsername;
    }

    public void setBlackUsername(String blackUsername) {
        this.blackUsername = blackUsername != null ? blackUsername.trim().toLowerCase() : "";
    }

    public String getWhiteResult() {
        return whiteResult;
    }

    public void setWhiteResult(String whiteResult) {
        this.whiteResult = whiteResult;
    }

    public String getBlackResult() {
        return blackResult;
    }

    public void setBlackResult(String blackResult) {
        this.blackResult = blackResult;
    }

    public String getTimeClass() {
        return timeClass;
    }

    public void setTimeClass(String timeClass) {
        this.timeClass = timeClass;
    }

    public String getTimeControl() {
        return timeControl;
    }

    public void setTimeControl(String timeControl) {
        this.timeControl = timeControl;
    }

    public long getEndTimeEpoch() {
        return endTimeEpoch;
    }

    public void setEndTimeEpoch(long endTimeEpoch) {
        this.endTimeEpoch = endTimeEpoch;
    }

    public String getOpeningName() {
        return openingName;
    }

    public void setOpeningName(String openingName) {
        this.openingName = openingName;
    }

    public String getPgn() {
        return pgn;
    }

    public void setPgn(String pgn) {
        this.pgn = pgn;
    }

    public Double getWhiteAccuracy() {
        return whiteAccuracy;
    }

    public void setWhiteAccuracy(Double whiteAccuracy) {
        this.whiteAccuracy = whiteAccuracy;
    }

    public Double getBlackAccuracy() {
        return blackAccuracy;
    }

    public void setBlackAccuracy(Double blackAccuracy) {
        this.blackAccuracy = blackAccuracy;
    }

    public double getAvgOpeningSecWhite() {
        return avgOpeningSecWhite;
    }

    public void setAvgOpeningSecWhite(double avgOpeningSecWhite) {
        this.avgOpeningSecWhite = avgOpeningSecWhite;
    }

    public double getAvgMidSecWhite() {
        return avgMidSecWhite;
    }

    public void setAvgMidSecWhite(double avgMidSecWhite) {
        this.avgMidSecWhite = avgMidSecWhite;
    }

    public double getAvgEndSecWhite() {
        return avgEndSecWhite;
    }

    public void setAvgEndSecWhite(double avgEndSecWhite) {
        this.avgEndSecWhite = avgEndSecWhite;
    }

    public int getPanicMovesWhite() {
        return panicMovesWhite;
    }

    public void setPanicMovesWhite(int panicMovesWhite) {
        this.panicMovesWhite = panicMovesWhite;
    }

    public int getTotalMovesWhite() {
        return totalMovesWhite;
    }

    public void setTotalMovesWhite(int totalMovesWhite) {
        this.totalMovesWhite = totalMovesWhite;
    }

    public double getAvgOpeningSecBlack() {
        return avgOpeningSecBlack;
    }

    public void setAvgOpeningSecBlack(double avgOpeningSecBlack) {
        this.avgOpeningSecBlack = avgOpeningSecBlack;
    }

    public double getAvgMidSecBlack() {
        return avgMidSecBlack;
    }

    public void setAvgMidSecBlack(double avgMidSecBlack) {
        this.avgMidSecBlack = avgMidSecBlack;
    }

    public double getAvgEndSecBlack() {
        return avgEndSecBlack;
    }

    public void setAvgEndSecBlack(double avgEndSecBlack) {
        this.avgEndSecBlack = avgEndSecBlack;
    }

    public int getPanicMovesBlack() {
        return panicMovesBlack;
    }

    public void setPanicMovesBlack(int panicMovesBlack) {
        this.panicMovesBlack = panicMovesBlack;
    }

    public int getTotalMovesBlack() {
        return totalMovesBlack;
    }

    public void setTotalMovesBlack(int totalMovesBlack) {
        this.totalMovesBlack = totalMovesBlack;
    }
}
