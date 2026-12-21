package com.marco.elolarp;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.marco.elolarp.adapter.ClockGameAdapter;
import com.marco.elolarp.data.AnalyticsEngine;
import com.marco.elolarp.data.DatabaseHelper;
import com.marco.elolarp.data.PrefsHelper;
import com.marco.elolarp.model.GameRecord;
import com.marco.elolarp.model.Player;
import com.marco.elolarp.view.BarChartView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ClockAnalyzerActivity extends AppCompatActivity {

    public static final String EXTRA_USERNAME = "extra_username";

    private DatabaseHelper dbHelper;
    private PrefsHelper prefsHelper;

    private MaterialCardView btnBack, cardEmptyClock;
    private LinearLayout layoutPlayerChips, layoutClockContent;
    private TextView tvClockSubtitle, tvPaceOpening, tvPaceMid, tvPaceEnd;
    private TextView tvPanicRate, tvPanicCount, tvTimeoutLosses, tvTimeoutPct, tvOppTimeouts, tvAbandonDraws;
    private TextView chipAllLive, chipRapid, chipBlitz, chipBullet;
    private MaterialButton btnGoSyncClock;
    private BarChartView barChartPhase;
    private RecyclerView rvClockGames;

    private String selectedUsername = "";
    private String selectedFilter = "all";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this,
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));
        setContentView(R.layout.activity_clock_analyzer);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        dbHelper = new DatabaseHelper(this);
        prefsHelper = new PrefsHelper(this);

        initViews();
        setupListeners();

        String initial = getIntent().getStringExtra(EXTRA_USERNAME);
        if (initial == null || initial.trim().isEmpty()) {
            initial = prefsHelper.getPinnedUsername();
        }
        if (initial == null || initial.trim().isEmpty()) {
            List<Player> saved = dbHelper.getAllPlayers();
            if (!saved.isEmpty()) initial = saved.get(0).getUsername();
        }
        selectedUsername = initial != null ? initial.trim().toLowerCase() : "";

        populatePlayerChips();
        refreshClockStats();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        cardEmptyClock = findViewById(R.id.cardEmptyClock);
        layoutPlayerChips = findViewById(R.id.layoutPlayerChips);
        layoutClockContent = findViewById(R.id.layoutClockContent);

        tvClockSubtitle = findViewById(R.id.tvClockSubtitle);
        tvPaceOpening = findViewById(R.id.tvPaceOpening);
        tvPaceMid = findViewById(R.id.tvPaceMid);
        tvPaceEnd = findViewById(R.id.tvPaceEnd);

        tvPanicRate = findViewById(R.id.tvPanicRate);
        tvPanicCount = findViewById(R.id.tvPanicCount);
        tvTimeoutLosses = findViewById(R.id.tvTimeoutLosses);
        tvTimeoutPct = findViewById(R.id.tvTimeoutPct);
        tvOppTimeouts = findViewById(R.id.tvOppTimeouts);
        tvAbandonDraws = findViewById(R.id.tvAbandonDraws);

        chipAllLive = findViewById(R.id.chipAllLive);
        chipRapid = findViewById(R.id.chipRapid);
        chipBlitz = findViewById(R.id.chipBlitz);
        chipBullet = findViewById(R.id.chipBullet);

        btnGoSyncClock = findViewById(R.id.btnGoSyncClock);
        barChartPhase = findViewById(R.id.barChartPhase);
        rvClockGames = findViewById(R.id.rvClockGames);
        rvClockGames.setLayoutManager(new LinearLayoutManager(this));
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        btnGoSyncClock.setOnClickListener(v -> {
            Intent intent = new Intent(this, ArchiveSyncActivity.class);
            intent.putExtra(ArchiveSyncActivity.EXTRA_USERNAME, selectedUsername);
            startActivity(intent);
        });

        chipAllLive.setOnClickListener(v -> selectFilter("all"));
        chipRapid.setOnClickListener(v -> selectFilter("rapid"));
        chipBlitz.setOnClickListener(v -> selectFilter("blitz"));
        chipBullet.setOnClickListener(v -> selectFilter("bullet"));
    }

    private void selectFilter(String filter) {
        selectedFilter = filter;
        styleChip(chipAllLive, "all".equals(filter));
        styleChip(chipRapid, "rapid".equals(filter));
        styleChip(chipBlitz, "blitz".equals(filter));
        styleChip(chipBullet, "bullet".equals(filter));
        refreshClockStats();
    }

    private void styleChip(TextView chip, boolean active) {
        chip.setBackgroundResource(active ? R.drawable.bg_chip_active : R.drawable.bg_chip_idle);
        chip.setTextColor(ContextCompat.getColor(this, active ? R.color.accent_primary : R.color.text_primary));
    }

    private void populatePlayerChips() {
        List<Player> players = dbHelper.getAllPlayers();
        layoutPlayerChips.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        int padH = (int) (12 * d);
        int h = (int) (36 * d);
        int gap = (int) (8 * d);

        for (Player p : players) {
            TextView chip = new TextView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, h);
            lp.setMarginEnd(gap);
            chip.setLayoutParams(lp);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(padH, 0, padH, 0);
            chip.setText(p.getUsername());
            chip.setTextSize(13f);
            styleChip(chip, p.getUsername().equalsIgnoreCase(selectedUsername));
            chip.setOnClickListener(v -> {
                selectedUsername = p.getUsername().toLowerCase();
                populatePlayerChips();
                refreshClockStats();
            });
            layoutPlayerChips.addView(chip);
        }
    }

    private void refreshClockStats() {
        List<GameRecord> games = dbHelper.getGamesForPlayer(selectedUsername);
        AnalyticsEngine.ClockSummary s = AnalyticsEngine.computeClockSummary(selectedUsername, games, selectedFilter);

        tvClockSubtitle.setText((selectedUsername.isEmpty() ? "No player" : selectedUsername)
                + " \u00B7 " + s.analyzedGames + " clock games");

        if (s.totalLiveGames == 0) {
            cardEmptyClock.setVisibility(View.VISIBLE);
            layoutClockContent.setVisibility(View.GONE);
            return;
        }

        cardEmptyClock.setVisibility(View.GONE);
        layoutClockContent.setVisibility(View.VISIBLE);

        tvPaceOpening.setText(formatSec(s.avgOpeningSec));
        tvPaceMid.setText(formatSec(s.avgMidSec));
        tvPaceEnd.setText(formatSec(s.avgEndSec));

        double maxPhase = Math.max(s.avgOpeningSec, Math.max(s.avgMidSec, s.avgEndSec));
        List<BarChartView.BarItem> bars = new ArrayList<>();
        bars.add(new BarChartView.BarItem("Opening", (float) s.avgOpeningSec, formatSec(s.avgOpeningSec), s.avgOpeningSec >= maxPhase && maxPhase > 0));
        bars.add(new BarChartView.BarItem("Middlegame", (float) s.avgMidSec, formatSec(s.avgMidSec), s.avgMidSec >= maxPhase && maxPhase > 0));
        bars.add(new BarChartView.BarItem("Endgame", (float) s.avgEndSec, formatSec(s.avgEndSec), s.avgEndSec >= maxPhase && maxPhase > 0));
        barChartPhase.setData(bars, -1f);

        tvPanicRate.setText(String.format(Locale.US, "%.1f%%", s.panicRatePct()));
        tvPanicCount.setText(s.panicMoves + " / " + s.totalMoves + " moves");

        tvTimeoutLosses.setText(String.valueOf(s.timeoutLosses));
        tvTimeoutPct.setText(String.format(Locale.US, "%.1f%% of live games", s.timeoutLossPct()));

        tvOppTimeouts.setText(String.valueOf(s.opponentTimeouts));
        tvAbandonDraws.setText(s.abandonedLosses + " / " + s.timeVsInsufficientDraws);

        List<GameRecord> preview = new ArrayList<>();
        for (int i = 0; i < Math.min(35, s.clockGames.size()); i++) {
            preview.add(s.clockGames.get(i));
        }
        rvClockGames.setAdapter(new ClockGameAdapter(this, selectedUsername, preview));
    }

    private String formatSec(double sec) {
        return sec > 0 ? String.format(Locale.US, "%.1fs", sec) : "--";
    }
}
