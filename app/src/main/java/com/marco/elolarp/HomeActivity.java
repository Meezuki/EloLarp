package com.marco.elolarp;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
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

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.marco.elolarp.adapter.CirclePreviewAdapter;
import com.marco.elolarp.data.AnalyticsEngine;
import com.marco.elolarp.data.DatabaseHelper;
import com.marco.elolarp.data.PrefsHelper;
import com.marco.elolarp.model.Circle;
import com.marco.elolarp.model.GameRecord;
import com.marco.elolarp.model.Player;
import com.marco.elolarp.network.ChessApiClient;

import java.util.ArrayList;
import java.util.List;

public class HomeActivity extends AppCompatActivity {

    private DatabaseHelper dbHelper;
    private PrefsHelper prefsHelper;

    private MaterialCardView btnHeaderSearch;
    private LinearLayout layoutPinnedContent, layoutPinnedEmpty;
    private ImageView imgPinnedAvatar;
    private TextView tvPinnedTitleBadge, tvPinnedName, tvPinnedGamesCount, tvPinnedPeakBadge;
    private TextView tvPinnedRapid, tvPinnedBlitz, tvPinnedBullet;
    private MaterialButton btnFindPlayerEmpty;

    private TextView tvActiveCircleTitle, tvCircleCount, tvCircleEmpty;
    private RecyclerView rvCirclePreview;

    private MaterialCardView cardNavCircle, cardNavScout, cardNavBrainHours, cardNavClock, cardNavArchive;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this,
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));
        setContentView(R.layout.activity_home);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        dbHelper = new DatabaseHelper(this);
        prefsHelper = new PrefsHelper(this);

        initViews();
        setupNavigation();

        // Backfill PGN clock metrics in the background for any games cached before Stage 3
        ChessApiClient.getInstance().getSerialExecutor().execute(() -> dbHelper.recomputeMissingClockMetrics());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshDashboard();
    }

    private void initViews() {
        btnHeaderSearch = findViewById(R.id.btnHeaderSearch);

        layoutPinnedContent = findViewById(R.id.layoutPinnedContent);
        layoutPinnedEmpty = findViewById(R.id.layoutPinnedEmpty);
        imgPinnedAvatar = findViewById(R.id.imgPinnedAvatar);
        tvPinnedTitleBadge = findViewById(R.id.tvPinnedTitleBadge);
        tvPinnedName = findViewById(R.id.tvPinnedName);
        tvPinnedGamesCount = findViewById(R.id.tvPinnedGamesCount);
        tvPinnedPeakBadge = findViewById(R.id.tvPinnedPeakBadge);
        tvPinnedRapid = findViewById(R.id.tvPinnedRapid);
        tvPinnedBlitz = findViewById(R.id.tvPinnedBlitz);
        tvPinnedBullet = findViewById(R.id.tvPinnedBullet);
        btnFindPlayerEmpty = findViewById(R.id.btnFindPlayerEmpty);

        tvActiveCircleTitle = findViewById(R.id.tvActiveCircleTitle);
        tvCircleCount = findViewById(R.id.tvCircleCount);
        tvCircleEmpty = findViewById(R.id.tvCircleEmpty);
        rvCirclePreview = findViewById(R.id.rvCirclePreview);
        rvCirclePreview.setLayoutManager(new LinearLayoutManager(this));

        cardNavCircle = findViewById(R.id.cardNavCircle);
        cardNavScout = findViewById(R.id.cardNavScout);
        cardNavBrainHours = findViewById(R.id.cardNavBrainHours);
        cardNavClock = findViewById(R.id.cardNavClock);
        cardNavArchive = findViewById(R.id.cardNavArchive);
    }

    private void setupNavigation() {
        View.OnClickListener openLookup = v -> {
            Intent intent = new Intent(HomeActivity.this, PlayerLookupActivity.class);
            startActivity(intent);
        };
        btnHeaderSearch.setOnClickListener(openLookup);
        btnFindPlayerEmpty.setOnClickListener(openLookup);

        cardNavCircle.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, CircleRankingActivity.class)));
        cardNavScout.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, ScoutReportActivity.class)));
        cardNavBrainHours.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, BrainHoursActivity.class)));
        cardNavClock.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, ClockAnalyzerActivity.class)));
        cardNavArchive.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, ArchiveSyncActivity.class)));
    }

    private void refreshDashboard() {
        // 1. Pinned Account
        String pinnedUsername = prefsHelper.getPinnedUsername();
        Player pinnedPlayer = dbHelper.getPlayerByUsername(pinnedUsername);
        if (pinnedPlayer != null) {
            layoutPinnedContent.setVisibility(View.VISIBLE);
            layoutPinnedEmpty.setVisibility(View.GONE);

            if (pinnedPlayer.getTitle() != null && !pinnedPlayer.getTitle().isEmpty()) {
                tvPinnedTitleBadge.setText(pinnedPlayer.getTitle());
                tvPinnedTitleBadge.setVisibility(View.VISIBLE);
            } else {
                tvPinnedTitleBadge.setVisibility(View.GONE);
            }

            tvPinnedName.setText(pinnedPlayer.getUsername());
            tvPinnedRapid.setText(formatRating(pinnedPlayer.getRapidRating()));
            tvPinnedBlitz.setText(formatRating(pinnedPlayer.getBlitzRating()));
            tvPinnedBullet.setText(formatRating(pinnedPlayer.getBulletRating()));

            List<GameRecord> pinnedGames = dbHelper.getGamesForPlayer(pinnedPlayer.getUsername());
            tvPinnedGamesCount.setText(pinnedGames.size() + " synced games");

            AnalyticsEngine.BrainHoursResult bh = AnalyticsEngine.computeBrainHours(
                    pinnedPlayer.getUsername(), pinnedGames, "all");
            if (bh.peakBucket != null) {
                tvPinnedPeakBadge.setText(String.format(java.util.Locale.US, "Peak: %s %.0f%%",
                        bh.peakBucket.label, bh.peakBucket.winRate()));
                tvPinnedPeakBadge.setVisibility(View.VISIBLE);
                tvPinnedPeakBadge.setOnClickListener(v ->
                        startActivity(new Intent(HomeActivity.this, BrainHoursActivity.class)));
            } else {
                tvPinnedPeakBadge.setVisibility(View.GONE);
            }

            if (pinnedPlayer.getAvatarUrl() != null && !pinnedPlayer.getAvatarUrl().isEmpty()) {
                Glide.with(this)
                        .load(pinnedPlayer.getAvatarUrl())
                        .circleCrop()
                        .placeholder(R.drawable.bg_avatar_placeholder)
                        .into(imgPinnedAvatar);
            } else {
                imgPinnedAvatar.setImageResource(R.drawable.bg_avatar_placeholder);
            }
        } else {
            layoutPinnedContent.setVisibility(View.GONE);
            layoutPinnedEmpty.setVisibility(View.VISIBLE);
        }

        // 2. Active Circle Preview (Top 3)
        long activeCircleId = dbHelper.ensureActiveCircle(prefsHelper);
        Circle activeCircle = dbHelper.getCircleById(activeCircleId);
        if (activeCircle != null) {
            tvActiveCircleTitle.setText(activeCircle.getName());
        }

        List<Player> members = dbHelper.getPlayersInCircle(activeCircleId);
        String memberLabel = members.size() == 1 ? "1 member" : members.size() + " members";
        tvCircleCount.setText(memberLabel);

        if (members.isEmpty()) {
            tvCircleEmpty.setVisibility(View.VISIBLE);
            rvCirclePreview.setVisibility(View.GONE);
        } else {
            tvCircleEmpty.setVisibility(View.GONE);
            rvCirclePreview.setVisibility(View.VISIBLE);
            List<Player> topThree = new ArrayList<>();
            for (int i = 0; i < Math.min(3, members.size()); i++) {
                topThree.add(members.get(i));
            }
            rvCirclePreview.setAdapter(new CirclePreviewAdapter(this, topThree));
        }
    }

    private String formatRating(Integer rating) {
        return rating != null ? String.valueOf(rating) : "--";
    }

    private void showStageToast(String featureName) {
        Toast.makeText(this, featureName + " is coming in the next stage.", Toast.LENGTH_SHORT).show();
    }
}
