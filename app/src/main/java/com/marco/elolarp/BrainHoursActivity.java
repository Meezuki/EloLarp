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
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.marco.elolarp.adapter.HeatmapAdapter;
import com.marco.elolarp.adapter.SimpleStatRowAdapter;
import com.marco.elolarp.data.AnalyticsEngine;
import com.marco.elolarp.data.DatabaseHelper;
import com.marco.elolarp.data.PrefsHelper;
import com.marco.elolarp.model.GameRecord;
import com.marco.elolarp.model.Player;
import com.marco.elolarp.view.BarChartView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BrainHoursActivity extends AppCompatActivity {

    public static final String EXTRA_USERNAME = "extra_username";

    private DatabaseHelper dbHelper;
    private PrefsHelper prefsHelper;

    private MaterialCardView btnBack, cardEmptyBrain;
    private LinearLayout layoutPlayerChips, layoutBrainContent;
    private TextView tvBrainSubtitle, tvPeakWindow, tvPeakDetail, tvLiveGamesCount, tvSelectedDayInfo;
    private TextView chipAllLive, chipRapid, chipBlitz, chipBullet;
    private TextView chipHeatVolume, chipHeatNet;
    private MaterialButton btnGoArchiveSync;
    private RecyclerView rvHeatmap, rvBucketRows;
    private BarChartView barChartHours;

    private String selectedUsername = "";
    private String selectedFilter = "all";
    private boolean netScoreMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this,
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));
        setContentView(R.layout.activity_brain_hours);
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
        refreshAnalytics();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        cardEmptyBrain = findViewById(R.id.cardEmptyBrain);
        layoutPlayerChips = findViewById(R.id.layoutPlayerChips);
        layoutBrainContent = findViewById(R.id.layoutBrainContent);

        tvBrainSubtitle = findViewById(R.id.tvBrainSubtitle);
        tvPeakWindow = findViewById(R.id.tvPeakWindow);
        tvPeakDetail = findViewById(R.id.tvPeakDetail);
        tvLiveGamesCount = findViewById(R.id.tvLiveGamesCount);
        tvSelectedDayInfo = findViewById(R.id.tvSelectedDayInfo);

        chipAllLive = findViewById(R.id.chipAllLive);
        chipRapid = findViewById(R.id.chipRapid);
        chipBlitz = findViewById(R.id.chipBlitz);
        chipBullet = findViewById(R.id.chipBullet);

        chipHeatVolume = findViewById(R.id.chipHeatVolume);
        chipHeatNet = findViewById(R.id.chipHeatNet);

        btnGoArchiveSync = findViewById(R.id.btnGoArchiveSync);
        rvHeatmap = findViewById(R.id.rvHeatmap);
        rvHeatmap.setLayoutManager(new GridLayoutManager(this, 7, RecyclerView.HORIZONTAL, false));

        rvBucketRows = findViewById(R.id.rvBucketRows);
        rvBucketRows.setLayoutManager(new LinearLayoutManager(this));

        barChartHours = findViewById(R.id.barChartHours);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        btnGoArchiveSync.setOnClickListener(v -> {
            Intent intent = new Intent(this, ArchiveSyncActivity.class);
            intent.putExtra(ArchiveSyncActivity.EXTRA_USERNAME, selectedUsername);
            startActivity(intent);
        });

        chipAllLive.setOnClickListener(v -> selectFilter("all"));
        chipRapid.setOnClickListener(v -> selectFilter("rapid"));
        chipBlitz.setOnClickListener(v -> selectFilter("blitz"));
        chipBullet.setOnClickListener(v -> selectFilter("bullet"));

        chipHeatVolume.setOnClickListener(v -> {
            netScoreMode = false;
            styleChip(chipHeatVolume, true);
            styleChip(chipHeatNet, false);
            refreshAnalytics();
        });
        chipHeatNet.setOnClickListener(v -> {
            netScoreMode = true;
            styleChip(chipHeatVolume, false);
            styleChip(chipHeatNet, true);
            refreshAnalytics();
        });
    }

    private void selectFilter(String filter) {
        selectedFilter = filter;
        styleChip(chipAllLive, "all".equals(filter));
        styleChip(chipRapid, "rapid".equals(filter));
        styleChip(chipBlitz, "blitz".equals(filter));
        styleChip(chipBullet, "bullet".equals(filter));
        refreshAnalytics();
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
            boolean active = p.getUsername().equalsIgnoreCase(selectedUsername);
            styleChip(chip, active);
            chip.setOnClickListener(v -> {
                selectedUsername = p.getUsername().toLowerCase();
                populatePlayerChips();
                refreshAnalytics();
            });
            layoutPlayerChips.addView(chip);
        }
    }

    private void refreshAnalytics() {
        List<GameRecord> games = dbHelper.getGamesForPlayer(selectedUsername);
        AnalyticsEngine.BrainHoursResult res = AnalyticsEngine.computeBrainHours(selectedUsername, games, selectedFilter);

        tvBrainSubtitle.setText((selectedUsername.isEmpty() ? "No player" : selectedUsername) + " \u00B7 " + res.zoneIdName);

        if (res.totalLiveGames == 0) {
            cardEmptyBrain.setVisibility(View.VISIBLE);
            layoutBrainContent.setVisibility(View.GONE);
            return;
        }

        cardEmptyBrain.setVisibility(View.GONE);
        layoutBrainContent.setVisibility(View.VISIBLE);

        tvLiveGamesCount.setText(String.valueOf(res.totalLiveGames));
        if (res.peakBucket != null) {
            tvPeakWindow.setText(res.peakBucket.label);
            tvPeakDetail.setText(String.format(Locale.US, "%s \u00B7 %.0f%% win (%d games)",
                    res.peakBucket.rangeLabel, res.peakBucket.winRate(), res.peakBucket.games));
            tvPeakDetail.setTextColor(ContextCompat.getColor(this, R.color.data_win));
        } else {
            tvPeakWindow.setText("Need sample");
            tvPeakDetail.setText("Min. " + AnalyticsEngine.MIN_BUCKET_GAMES_FOR_PEAK + " games in one window");
            tvPeakDetail.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        }

        // 365-day Heatmap (scroll to newest week on right)
        HeatmapAdapter heatAdapter = new HeatmapAdapter(this, res.heatmapDays, netScoreMode, res.maxDailyGames, day -> {
            String msg = day.games == 0
                    ? day.date + " \u00B7 No live games"
                    : String.format(Locale.US, "%s \u00B7 %d games (%dW %dD %dL, net %+d)",
                    day.date, day.games, day.wins, day.draws, day.losses, day.netScore());
            tvSelectedDayInfo.setText(msg);
        });
        rvHeatmap.setAdapter(heatAdapter);
        if (!res.heatmapDays.isEmpty()) {
            rvHeatmap.scrollToPosition(res.heatmapDays.size() - 1);
        }

        // Bar Chart + Breakdown Rows
        List<BarChartView.BarItem> bars = new ArrayList<>();
        List<SimpleStatRowAdapter.StatRow> rows = new ArrayList<>();
        for (AnalyticsEngine.TimeBucketStat b : res.buckets) {
            boolean isPeak = (res.peakBucket == b);
            String pctText = b.games > 0 ? String.format(Locale.US, "%.0f%%", b.winRate()) : "--";
            bars.add(new BarChartView.BarItem(b.rangeLabel, (float) b.winRate(), pctText, isPeak));

            String badge = isPeak ? " (Peak)" : (res.worstBucket == b ? " (Danger)" : "");
            String sub = b.games == 0
                    ? b.rangeLabel + " \u00B7 No games"
                    : String.format(Locale.US, "%s \u00B7 %d games (%dW %dD %dL)", b.rangeLabel, b.games, b.wins, b.draws, b.losses);
            rows.add(new SimpleStatRowAdapter.StatRow("", b.label + badge, sub, pctText));
        }
        barChartHours.setData(bars, 100f);
        rvBucketRows.setAdapter(new SimpleStatRowAdapter(this, rows));
    }
}
