package com.marco.elolarp;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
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

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.marco.elolarp.adapter.SimpleStatRowAdapter;
import com.marco.elolarp.data.AnalyticsEngine;
import com.marco.elolarp.data.DatabaseHelper;
import com.marco.elolarp.data.PrefsHelper;
import com.marco.elolarp.model.GameRecord;
import com.marco.elolarp.model.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ScoutReportActivity extends AppCompatActivity {

    public static final String EXTRA_USERNAME = "extra_username";

    private DatabaseHelper dbHelper;
    private PrefsHelper prefsHelper;

    private MaterialCardView btnBack, cardEmptyScout, cardKryptonite;
    private LinearLayout layoutPlayerChips, layoutScoutContent;
    private ImageView imgScoutAvatar;
    private TextView tvScoutSubtitle, tvScoutUsername, tvScoutSampleSize, tvPersonaTag, tvPersonaReason;
    private TextView tvBestWindow, tvDangerWindow;
    private TextView tvKryptoniteName, tvKryptoniteRecord, tvKryptonitePct;
    private TextView chipAsWhite, chipAsBlack;
    private MaterialButton btnSyncForScout;
    private RecyclerView rvOpenings, rvFormatBreakdown;

    private String selectedUsername = "";
    private boolean showWhiteOpenings = true;
    private AnalyticsEngine.ScoutReport currentReport;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this,
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));
        setContentView(R.layout.activity_scout_report);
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
        refreshReport();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        cardEmptyScout = findViewById(R.id.cardEmptyScout);
        cardKryptonite = findViewById(R.id.cardKryptonite);
        layoutPlayerChips = findViewById(R.id.layoutPlayerChips);
        layoutScoutContent = findViewById(R.id.layoutScoutContent);

        imgScoutAvatar = findViewById(R.id.imgScoutAvatar);
        tvScoutSubtitle = findViewById(R.id.tvScoutSubtitle);
        tvScoutUsername = findViewById(R.id.tvScoutUsername);
        tvScoutSampleSize = findViewById(R.id.tvScoutSampleSize);
        tvPersonaTag = findViewById(R.id.tvPersonaTag);
        tvPersonaReason = findViewById(R.id.tvPersonaReason);

        tvBestWindow = findViewById(R.id.tvBestWindow);
        tvDangerWindow = findViewById(R.id.tvDangerWindow);

        tvKryptoniteName = findViewById(R.id.tvKryptoniteName);
        tvKryptoniteRecord = findViewById(R.id.tvKryptoniteRecord);
        tvKryptonitePct = findViewById(R.id.tvKryptonitePct);

        chipAsWhite = findViewById(R.id.chipAsWhite);
        chipAsBlack = findViewById(R.id.chipAsBlack);
        btnSyncForScout = findViewById(R.id.btnSyncForScout);

        rvOpenings = findViewById(R.id.rvOpenings);
        rvOpenings.setLayoutManager(new LinearLayoutManager(this));
        rvFormatBreakdown = findViewById(R.id.rvFormatBreakdown);
        rvFormatBreakdown.setLayoutManager(new LinearLayoutManager(this));
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        btnSyncForScout.setOnClickListener(v -> {
            Intent intent = new Intent(this, ArchiveSyncActivity.class);
            intent.putExtra(ArchiveSyncActivity.EXTRA_USERNAME, selectedUsername);
            startActivity(intent);
        });

        chipAsWhite.setOnClickListener(v -> {
            showWhiteOpenings = true;
            styleChip(chipAsWhite, true);
            styleChip(chipAsBlack, false);
            bindOpeningList();
        });
        chipAsBlack.setOnClickListener(v -> {
            showWhiteOpenings = false;
            styleChip(chipAsWhite, false);
            styleChip(chipAsBlack, true);
            bindOpeningList();
        });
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
                refreshReport();
            });
            layoutPlayerChips.addView(chip);
        }
    }

    private void refreshReport() {
        if (selectedUsername.isEmpty()) {
            cardEmptyScout.setVisibility(View.VISIBLE);
            layoutScoutContent.setVisibility(View.GONE);
            return;
        }

        Player player = dbHelper.getPlayerByUsername(selectedUsername);
        if (player == null) {
            player = new Player();
            player.setUsername(selectedUsername);
        }

        List<GameRecord> games = dbHelper.getGamesForPlayer(selectedUsername);
        tvScoutSubtitle.setText("Dossier for " + selectedUsername);

        if (games.isEmpty()) {
            cardEmptyScout.setVisibility(View.VISIBLE);
            layoutScoutContent.setVisibility(View.GONE);
            return;
        }

        cardEmptyScout.setVisibility(View.GONE);
        layoutScoutContent.setVisibility(View.VISIBLE);

        currentReport = AnalyticsEngine.computeScoutReport(player, games);

        tvScoutUsername.setText(player.getUsername());
        tvScoutSampleSize.setText("Based on " + currentReport.totalGamesAnalyzed + " synced games");
        tvPersonaTag.setText(currentReport.personaTag);
        tvPersonaReason.setText(currentReport.personaReason);

        if (player.getAvatarUrl() != null && !player.getAvatarUrl().isEmpty()) {
            Glide.with(this)
                    .load(player.getAvatarUrl())
                    .circleCrop()
                    .placeholder(R.drawable.bg_avatar_placeholder)
                    .into(imgScoutAvatar);
        } else {
            imgScoutAvatar.setImageResource(R.drawable.bg_avatar_placeholder);
        }

        if (currentReport.bestWindow != null) {
            tvBestWindow.setText(String.format(Locale.US, "%s (%.0f%%)",
                    currentReport.bestWindow.label, currentReport.bestWindow.winRate()));
        } else {
            tvBestWindow.setText("Need 10+ games");
        }

        if (currentReport.dangerWindow != null) {
            tvDangerWindow.setText(String.format(Locale.US, "%s (%.0f%%)",
                    currentReport.dangerWindow.label, currentReport.dangerWindow.winRate()));
        } else {
            tvDangerWindow.setText("Not enough data");
        }

        if (currentReport.kryptoniteOpening != null) {
            cardKryptonite.setVisibility(View.VISIBLE);
            AnalyticsEngine.OpeningStat k = currentReport.kryptoniteOpening;
            tvKryptoniteName.setText(k.name);
            tvKryptoniteRecord.setText(String.format(Locale.US, "%d games \u00B7 %dW %dD %dL",
                    k.games, k.wins, k.draws, k.losses));
            tvKryptonitePct.setText(String.format(Locale.US, "%.0f%%", k.winRate()));
        } else {
            cardKryptonite.setVisibility(View.GONE);
        }

        bindOpeningList();

        List<SimpleStatRowAdapter.StatRow> formatRows = new ArrayList<>();
        for (AnalyticsEngine.FormatStat fs : currentReport.formatStats) {
            boolean isWeakest = (currentReport.weakestFormat == fs);
            String title = fs.name + (isWeakest ? " (Weakest)" : "");
            String ratingStr = fs.rating != null ? "Rating " + fs.rating : "Unrated";
            String sub = fs.games > 0
                    ? ratingStr + " \u00B7 " + fs.games + " games (" + fs.wins + "W " + fs.draws + "D " + fs.losses + "L)"
                    : ratingStr + " \u00B7 No synced games";
            String val = fs.games > 0
                    ? String.format(Locale.US, "%.0f%%", fs.winRate())
                    : (fs.rating != null ? String.valueOf(fs.rating) : "--");
            formatRows.add(new SimpleStatRowAdapter.StatRow("", title, sub, val));
        }
        rvFormatBreakdown.setAdapter(new SimpleStatRowAdapter(this, formatRows));
    }

    private void bindOpeningList() {
        if (currentReport == null) return;
        List<AnalyticsEngine.OpeningStat> source = showWhiteOpenings
                ? currentReport.whiteOpenings : currentReport.blackOpenings;

        List<SimpleStatRowAdapter.StatRow> rows = new ArrayList<>();
        int limit = Math.min(5, source.size());
        for (int i = 0; i < limit; i++) {
            AnalyticsEngine.OpeningStat op = source.get(i);
            String sub = String.format(Locale.US, "%d games \u00B7 %dW %dD %dL",
                    op.games, op.wins, op.draws, op.losses);
            String val = String.format(Locale.US, "%.0f%%", op.winRate());
            rows.add(new SimpleStatRowAdapter.StatRow(String.valueOf(i + 1), op.name, sub, val));
        }
        if (rows.isEmpty()) {
            rows.add(new SimpleStatRowAdapter.StatRow("", "No openings detected",
                    "Sync more monthly archives to map openings", "--"));
        }
        rvOpenings.setAdapter(new SimpleStatRowAdapter(this, rows));
    }
}
