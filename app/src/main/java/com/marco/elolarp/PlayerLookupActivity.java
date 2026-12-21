package com.marco.elolarp;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.marco.elolarp.data.DatabaseHelper;
import com.marco.elolarp.data.PrefsHelper;
import com.marco.elolarp.model.Circle;
import com.marco.elolarp.model.Player;
import com.marco.elolarp.network.ChessApiClient;

import java.text.NumberFormat;
import java.util.Locale;

public class PlayerLookupActivity extends AppCompatActivity {

    public static final String EXTRA_USERNAME = "extra_username";

    private DatabaseHelper dbHelper;
    private PrefsHelper prefsHelper;
    private ChessApiClient apiClient;

    private MaterialCardView btnBack, layoutResultCard;
    private EditText edtUsername;
    private MaterialButton btnSearch, btnPinAccount, btnAddToCircle, btnScoutNow, btnSyncPlayerArchives;
    private TextView chipGotham, chipBluelols, chipWs7788;

    private LinearLayout layoutLoading;
    private TextView tvLoadingText, tvStatusMessage;

    private ImageView imgAvatar;
    private TextView tvTitleBadge, tvResultUsername, tvResultDisplayName, tvResultMeta;
    private TextView tvRapidRating, tvRapidBest, tvBlitzRating, tvBlitzBest;
    private TextView tvBulletRating, tvBulletBest, tvDailyRating, tvDailyBest;

    private Player currentPlayer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this,
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));
        setContentView(R.layout.activity_player_lookup);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        dbHelper = new DatabaseHelper(this);
        prefsHelper = new PrefsHelper(this);
        apiClient = ChessApiClient.getInstance();

        initViews();
        setupListeners();

        String initialUser = getIntent().getStringExtra(EXTRA_USERNAME);
        if (initialUser != null && !initialUser.trim().isEmpty()) {
            edtUsername.setText(initialUser);
            updateChipHighlight(initialUser);
            searchPlayer(initialUser);
        }
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        edtUsername = findViewById(R.id.edtUsername);
        btnSearch = findViewById(R.id.btnSearch);
        chipGotham = findViewById(R.id.chipGotham);
        chipBluelols = findViewById(R.id.chipBluelols);
        chipWs7788 = findViewById(R.id.chipWs7788);

        layoutLoading = findViewById(R.id.layoutLoading);
        tvLoadingText = findViewById(R.id.tvLoadingText);
        tvStatusMessage = findViewById(R.id.tvStatusMessage);
        layoutResultCard = findViewById(R.id.layoutResultCard);

        imgAvatar = findViewById(R.id.imgAvatar);
        tvTitleBadge = findViewById(R.id.tvTitleBadge);
        tvResultUsername = findViewById(R.id.tvResultUsername);
        tvResultDisplayName = findViewById(R.id.tvResultDisplayName);
        tvResultMeta = findViewById(R.id.tvResultMeta);

        tvRapidRating = findViewById(R.id.tvRapidRating);
        tvRapidBest = findViewById(R.id.tvRapidBest);
        tvBlitzRating = findViewById(R.id.tvBlitzRating);
        tvBlitzBest = findViewById(R.id.tvBlitzBest);
        tvBulletRating = findViewById(R.id.tvBulletRating);
        tvBulletBest = findViewById(R.id.tvBulletBest);
        tvDailyRating = findViewById(R.id.tvDailyRating);
        tvDailyBest = findViewById(R.id.tvDailyBest);

        btnPinAccount = findViewById(R.id.btnPinAccount);
        btnAddToCircle = findViewById(R.id.btnAddToCircle);
        btnScoutNow = findViewById(R.id.btnScoutNow);
        btnSyncPlayerArchives = findViewById(R.id.btnSyncPlayerArchives);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnSearch.setOnClickListener(v -> {
            String query = edtUsername.getText().toString();
            updateChipHighlight(query);
            searchPlayer(query);
        });

        edtUsername.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                String query = edtUsername.getText().toString();
                updateChipHighlight(query);
                searchPlayer(query);
                return true;
            }
            return false;
        });

        chipGotham.setOnClickListener(v -> selectPreset("gothamchess"));
        chipBluelols.setOnClickListener(v -> selectPreset("bluelols"));
        chipWs7788.setOnClickListener(v -> selectPreset("ws7788"));

        btnPinAccount.setOnClickListener(v -> {
            if (currentPlayer == null) return;
            dbHelper.upsertPlayer(currentPlayer);
            prefsHelper.setPinnedUsername(currentPlayer.getUsername());
            Toast.makeText(this, "Pinned " + currentPlayer.getUsername() + " as your account.", Toast.LENGTH_SHORT).show();
        });

        btnAddToCircle.setOnClickListener(v -> {
            if (currentPlayer == null) return;
            dbHelper.upsertPlayer(currentPlayer);
            long circleId = dbHelper.ensureActiveCircle(prefsHelper);
            dbHelper.addPlayerToCircle(circleId, currentPlayer.getPlayerId());
            Circle circle = dbHelper.getCircleById(circleId);
            String circleName = circle != null ? circle.getName() : "Circle";
            Toast.makeText(this, "Added " + currentPlayer.getUsername() + " to " + circleName + ".", Toast.LENGTH_SHORT).show();
        });

        btnScoutNow.setOnClickListener(v -> {
            if (currentPlayer == null) return;
            dbHelper.upsertPlayer(currentPlayer);
            Intent intent = new Intent(this, ScoutReportActivity.class);
            intent.putExtra(ScoutReportActivity.EXTRA_USERNAME, currentPlayer.getUsername());
            startActivity(intent);
        });

        btnSyncPlayerArchives.setOnClickListener(v -> {
            if (currentPlayer == null) return;
            dbHelper.upsertPlayer(currentPlayer);
            Intent intent = new Intent(this, ArchiveSyncActivity.class);
            intent.putExtra(ArchiveSyncActivity.EXTRA_USERNAME, currentPlayer.getUsername());
            startActivity(intent);
        });
    }

    private void selectPreset(String username) {
        edtUsername.setText(username);
        updateChipHighlight(username);
        searchPlayer(username);
    }

    private void updateChipHighlight(String query) {
        String clean = query == null ? "" : query.trim().toLowerCase();
        styleChip(chipGotham, "gothamchess".equals(clean));
        styleChip(chipBluelols, "bluelols".equals(clean));
        styleChip(chipWs7788, "ws7788".equals(clean));
    }

    private void styleChip(TextView chip, boolean active) {
        chip.setBackgroundResource(active ? R.drawable.bg_chip_active : R.drawable.bg_chip_idle);
        int textColor = ContextCompat.getColor(this, active ? R.color.accent_primary : R.color.text_primary);
        chip.setTextColor(textColor);
    }

    private void searchPlayer(String rawUsername) {
        String cleanUser = rawUsername == null ? "" : rawUsername.trim().toLowerCase();
        if (cleanUser.isEmpty()) {
            Toast.makeText(this, "Enter a Chess.com username first.", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSearch.setEnabled(false);
        layoutLoading.setVisibility(View.VISIBLE);
        tvLoadingText.setText("Loading " + cleanUser + "...");
        tvStatusMessage.setVisibility(View.GONE);

        apiClient.fetchPlayerFullProfile(cleanUser, new ChessApiClient.ApiCallback<Player>() {
            @Override
            public void onSuccess(Player player) {
                btnSearch.setEnabled(true);
                layoutLoading.setVisibility(View.GONE);
                currentPlayer = player;
                dbHelper.upsertPlayer(player);
                bindPlayerToUi(player, false);
            }

            @Override
            public void onError(int httpCode, String message) {
                btnSearch.setEnabled(true);
                layoutLoading.setVisibility(View.GONE);

                Player cached = dbHelper.getPlayerByUsername(cleanUser);
                if (cached != null && httpCode != 404 && httpCode != 410) {
                    currentPlayer = cached;
                    tvStatusMessage.setText(message + " Showing cached profile.");
                    tvStatusMessage.setVisibility(View.VISIBLE);
                    bindPlayerToUi(cached, true);
                } else {
                    currentPlayer = null;
                    layoutResultCard.setVisibility(View.GONE);
                    tvStatusMessage.setText(message);
                    tvStatusMessage.setVisibility(View.VISIBLE);
                }
            }
        });
    }

    private void bindPlayerToUi(Player p, boolean fromCache) {
        layoutResultCard.setVisibility(View.VISIBLE);

        if (p.getTitle() != null && !p.getTitle().isEmpty()) {
            tvTitleBadge.setText(p.getTitle());
            tvTitleBadge.setVisibility(View.VISIBLE);
        } else {
            tvTitleBadge.setVisibility(View.GONE);
        }

        tvResultUsername.setText(p.getUsername());
        if (p.getDisplayName() != null && !p.getDisplayName().isEmpty()) {
            tvResultDisplayName.setText(p.getDisplayName());
            tvResultDisplayName.setVisibility(View.VISIBLE);
        } else {
            tvResultDisplayName.setVisibility(View.GONE);
        }

        String league = (p.getLeague() != null && !p.getLeague().isEmpty()) ? p.getLeague() : "Unranked";
        String followers = NumberFormat.getIntegerInstance(Locale.US).format(p.getFollowers()) + " followers";
        String cacheTag = fromCache ? " \u00B7 Cached" : "";
        tvResultMeta.setText(league + " \u00B7 " + followers + cacheTag);

        if (p.getAvatarUrl() != null && !p.getAvatarUrl().isEmpty()) {
            Glide.with(this)
                    .load(p.getAvatarUrl())
                    .circleCrop()
                    .placeholder(R.drawable.bg_avatar_placeholder)
                    .into(imgAvatar);
        } else {
            imgAvatar.setImageResource(R.drawable.bg_avatar_placeholder);
        }

        tvRapidRating.setText(formatRating(p.getRapidRating()));
        tvRapidBest.setText("Peak " + formatRating(p.getRapidBest()));

        tvBlitzRating.setText(formatRating(p.getBlitzRating()));
        tvBlitzBest.setText("Peak " + formatRating(p.getBlitzBest()));

        tvBulletRating.setText(formatRating(p.getBulletRating()));
        tvBulletBest.setText("Peak " + formatRating(p.getBulletBest()));

        tvDailyRating.setText(formatRating(p.getDailyRating()));
        tvDailyBest.setText("Peak " + formatRating(p.getDailyBest()));
    }

    private String formatRating(Integer val) {
        return val != null ? String.valueOf(val) : "--";
    }
}
