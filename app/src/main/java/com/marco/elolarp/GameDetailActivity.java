package com.marco.elolarp;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.marco.elolarp.adapter.SimpleStatRowAdapter;
import com.marco.elolarp.data.DatabaseHelper;
import com.marco.elolarp.data.PgnAnalyzer;
import com.marco.elolarp.model.GameRecord;
import com.marco.elolarp.view.ClockLineChartView;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class GameDetailActivity extends AppCompatActivity {

    public static final String EXTRA_GAME_ID = "extra_game_id";
    public static final String EXTRA_FOCUS_USER = "extra_focus_user";

    private DatabaseHelper dbHelper;
    private GameRecord game;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this,
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));
        setContentView(R.layout.activity_game_detail);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        dbHelper = new DatabaseHelper(this);

        MaterialCardView btnBack = findViewById(R.id.btnBack);
        MaterialCardView btnShareGamePgn = findViewById(R.id.btnShareGamePgn);
        btnBack.setOnClickListener(v -> finish());

        String gameId = getIntent().getStringExtra(EXTRA_GAME_ID);
        String focusUser = getIntent().getStringExtra(EXTRA_FOCUS_USER);
        game = dbHelper.getGameById(gameId);

        if (game == null) {
            Toast.makeText(this, "Game not found in local database.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        btnShareGamePgn.setOnClickListener(v -> sharePgn());
        bindGame(focusUser);
    }

    private void bindGame(String focusUser) {
        TextView tvGameSubtitle = findViewById(R.id.tvGameSubtitle);
        TextView tvPlayersLine = findViewById(R.id.tvPlayersLine);
        TextView tvResultLine = findViewById(R.id.tvResultLine);
        TextView tvOpeningName = findViewById(R.id.tvOpeningName);
        TextView tvGameMeta = findViewById(R.id.tvGameMeta);
        TextView tvAccuracyLine = findViewById(R.id.tvAccuracyLine);

        MaterialCardView cardBiggestTank = findViewById(R.id.cardBiggestTank);
        TextView tvBiggestTankTitle = findViewById(R.id.tvBiggestTankTitle);
        TextView tvBiggestTankSub = findViewById(R.id.tvBiggestTankSub);
        MaterialCardView cardClockChart = findViewById(R.id.cardClockChart);
        ClockLineChartView clockLineChart = findViewById(R.id.clockLineChart);
        RecyclerView rvPhaseRows = findViewById(R.id.rvPhaseRows);
        rvPhaseRows.setLayoutManager(new LinearLayoutManager(this));

        tvPlayersLine.setText(game.getWhiteUsername() + " vs " + game.getBlackUsername());
        tvGameSubtitle.setText(capitalize(game.getTimeClass()) + " \u00B7 " + game.getTimeControl());

        String resultSummary;
        if ("win".equalsIgnoreCase(game.getWhiteResult())) {
            resultSummary = "White won (" + game.getWhiteUsername() + ") \u00B7 " + game.getBlackResult();
        } else if ("win".equalsIgnoreCase(game.getBlackResult())) {
            resultSummary = "Black won (" + game.getBlackUsername() + ") \u00B7 " + game.getWhiteResult();
        } else {
            resultSummary = "Draw \u00B7 " + game.getWhiteResult();
        }
        tvResultLine.setText(resultSummary);

        tvOpeningName.setText(game.getOpeningName() != null && !game.getOpeningName().isEmpty()
                ? game.getOpeningName() : "Unknown Opening");

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm", Locale.US)
                .withZone(ZoneId.systemDefault());
        String dateStr = game.getEndTimeEpoch() > 0
                ? fmt.format(Instant.ofEpochSecond(game.getEndTimeEpoch())) : "";
        tvGameMeta.setText(capitalize(game.getTimeClass()) + " " + game.getTimeControl()
                + (dateStr.isEmpty() ? "" : " \u00B7 " + dateStr));

        if (game.getWhiteAccuracy() != null && game.getBlackAccuracy() != null) {
            tvAccuracyLine.setVisibility(View.VISIBLE);
            tvAccuracyLine.setText(String.format(Locale.US, "Accuracy \u00B7 White %.1f%% \u00B7 Black %.1f%%",
                    game.getWhiteAccuracy(), game.getBlackAccuracy()));
        }

        PgnAnalyzer.ClockAnalysis analysis = PgnAnalyzer.analyzeClock(
                game.getPgn(), game.getTimeClass(), game.getTimeControl());

        if (!analysis.hasClockData()) {
            cardBiggestTank.setVisibility(View.GONE);
            cardClockChart.setVisibility(View.GONE);
        } else {
            cardClockChart.setVisibility(View.VISIBLE);
            clockLineChart.setAnalysis(analysis);

            // Pick Biggest Tank (prefer focus user's tank if passed, otherwise overall tank)
            PgnAnalyzer.MoveClockPoint tank = analysis.biggestTankOverall;
            if (focusUser != null && !focusUser.isEmpty()) {
                if (focusUser.equalsIgnoreCase(game.getWhiteUsername()) && analysis.biggestTankWhite != null) {
                    tank = analysis.biggestTankWhite;
                } else if (focusUser.equalsIgnoreCase(game.getBlackUsername()) && analysis.biggestTankBlack != null) {
                    tank = analysis.biggestTankBlack;
                }
            }

            if (tank != null) {
                cardBiggestTank.setVisibility(View.VISIBLE);
                String moveLabel = tank.sanMove.isEmpty() ? "" : " \u00B7 " + tank.sanMove;
                tvBiggestTankTitle.setText(String.format(Locale.US, "Move %d%s \u00B7 %.1fs spent",
                        tank.moveNumber, moveLabel, tank.spentSec));
                String sideUser = tank.isWhite ? "White (" + game.getWhiteUsername() + ")" : "Black (" + game.getBlackUsername() + ")";
                tvBiggestTankSub.setText(sideUser + " \u00B7 " + formatMinSec(tank.remainingSec) + " remaining");
            } else {
                cardBiggestTank.setVisibility(View.GONE);
            }
        }

        List<SimpleStatRowAdapter.StatRow> rows = new ArrayList<>();
        rows.add(new SimpleStatRowAdapter.StatRow("", "Opening pace (1-10)",
                "White vs Black avg seconds/move",
                formatPair(analysis.avgOpeningSecWhite, analysis.avgOpeningSecBlack)));
        rows.add(new SimpleStatRowAdapter.StatRow("", "Middlegame pace (11-25)",
                "White vs Black avg seconds/move",
                formatPair(analysis.avgMidSecWhite, analysis.avgMidSecBlack)));
        rows.add(new SimpleStatRowAdapter.StatRow("", "Endgame pace (26+)",
                "White vs Black avg seconds/move",
                formatPair(analysis.avgEndSecWhite, analysis.avgEndSecBlack)));
        rows.add(new SimpleStatRowAdapter.StatRow("", "Panic moves",
                String.format(Locale.US, "Under %.0fs threshold (W / B)", analysis.panicThresholdSeconds),
                analysis.panicMovesWhite + " / " + analysis.panicMovesBlack));
        rvPhaseRows.setAdapter(new SimpleStatRowAdapter(this, rows));
    }

    private void sharePgn() {
        if (game == null || game.getPgn() == null || game.getPgn().trim().isEmpty()) {
            Toast.makeText(this, "No PGN text available for this game.", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.setType("text/plain");
        sendIntent.putExtra(Intent.EXTRA_SUBJECT, "EloLarp PGN: " + game.getWhiteUsername() + " vs " + game.getBlackUsername());
        sendIntent.putExtra(Intent.EXTRA_TEXT, game.getPgn());
        startActivity(Intent.createChooser(sendIntent, "Share game PGN"));
    }

    private String formatPair(double w, double b) {
        String ws = w > 0 ? String.format(Locale.US, "%.1fs", w) : "--";
        String bs = b > 0 ? String.format(Locale.US, "%.1fs", b) : "--";
        return ws + " / " + bs;
    }

    private String formatMinSec(double totalSec) {
        int sec = (int) Math.round(totalSec);
        return String.format(Locale.US, "%d:%02d", sec / 60, sec % 60);
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return "";
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
