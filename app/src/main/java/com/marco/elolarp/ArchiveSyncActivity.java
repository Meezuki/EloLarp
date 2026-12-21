package com.marco.elolarp;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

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
import com.marco.elolarp.adapter.ArchiveMonthAdapter;
import com.marco.elolarp.data.ArchiveJsonParser;
import com.marco.elolarp.data.DatabaseHelper;
import com.marco.elolarp.data.PrefsHelper;
import com.marco.elolarp.model.GameRecord;
import com.marco.elolarp.model.Player;
import com.marco.elolarp.network.ChessApiClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class ArchiveSyncActivity extends AppCompatActivity {

    public static final String EXTRA_USERNAME = "extra_username";

    private DatabaseHelper dbHelper;
    private PrefsHelper prefsHelper;
    private ChessApiClient apiClient;

    private MaterialCardView btnBack, cardSyncProgress, cardArchiveList;
    private EditText edtArchiveUsername;
    private MaterialButton btnLoadArchives, btnSyncSelected;
    private HorizontalScrollView scrollSavedPlayers;
    private LinearLayout layoutSavedPlayerChips, layoutArchiveActions;
    private TextView tvSyncStatus, tvArchiveError, tvArchiveSectionTitle, tvSelectedSummary;
    private ProgressBar progressSync;
    private RecyclerView rvArchives;

    private ArchiveMonthAdapter adapter;
    private String currentUsername = "";
    private boolean isBusy = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this,
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));
        setContentView(R.layout.activity_archive_sync);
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
        populateSavedPlayerChips();

        String initial = getIntent().getStringExtra(EXTRA_USERNAME);
        if (initial == null || initial.trim().isEmpty()) {
            initial = prefsHelper.getPinnedUsername();
        }
        if (initial != null && !initial.trim().isEmpty()) {
            edtArchiveUsername.setText(initial);
            loadArchiveList(initial);
        }
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        edtArchiveUsername = findViewById(R.id.edtArchiveUsername);
        btnLoadArchives = findViewById(R.id.btnLoadArchives);
        scrollSavedPlayers = findViewById(R.id.scrollSavedPlayers);
        layoutSavedPlayerChips = findViewById(R.id.layoutSavedPlayerChips);

        cardSyncProgress = findViewById(R.id.cardSyncProgress);
        tvSyncStatus = findViewById(R.id.tvSyncStatus);
        progressSync = findViewById(R.id.progressSync);
        tvArchiveError = findViewById(R.id.tvArchiveError);

        layoutArchiveActions = findViewById(R.id.layoutArchiveActions);
        tvArchiveSectionTitle = findViewById(R.id.tvArchiveSectionTitle);
        tvSelectedSummary = findViewById(R.id.tvSelectedSummary);
        btnSyncSelected = findViewById(R.id.btnSyncSelected);

        cardArchiveList = findViewById(R.id.cardArchiveList);
        rvArchives = findViewById(R.id.rvArchives);
        rvArchives.setLayoutManager(new LinearLayoutManager(this));
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnLoadArchives.setOnClickListener(v -> loadArchiveList(edtArchiveUsername.getText().toString()));
        edtArchiveUsername.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                loadArchiveList(edtArchiveUsername.getText().toString());
                return true;
            }
            return false;
        });

        btnSyncSelected.setOnClickListener(v -> startSerialSync());
    }

    private void populateSavedPlayerChips() {
        List<Player> saved = dbHelper.getAllPlayers();
        if (saved.isEmpty()) {
            scrollSavedPlayers.setVisibility(View.GONE);
            return;
        }
        scrollSavedPlayers.setVisibility(View.VISIBLE);
        layoutSavedPlayerChips.removeAllViews();

        float density = getResources().getDisplayMetrics().density;
        int padH = (int) (12 * density);
        int heightPx = (int) (36 * density);
        int marginEnd = (int) (8 * density);

        for (Player p : saved) {
            TextView chip = new TextView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, heightPx);
            lp.setMarginEnd(marginEnd);
            chip.setLayoutParams(lp);
            chip.setGravity(android.view.Gravity.CENTER);
            chip.setPadding(padH, 0, padH, 0);
            chip.setText(p.getUsername());
            chip.setTextSize(13f);
            boolean active = p.getUsername().equalsIgnoreCase(currentUsername);
            chip.setBackgroundResource(active ? R.drawable.bg_chip_active : R.drawable.bg_chip_idle);
            chip.setTextColor(ContextCompat.getColor(this, active ? R.color.accent_primary : R.color.text_primary));
            chip.setOnClickListener(v -> {
                edtArchiveUsername.setText(p.getUsername());
                loadArchiveList(p.getUsername());
            });
            layoutSavedPlayerChips.addView(chip);
        }
    }

    private void loadArchiveList(String rawUser) {
        if (isBusy) {
            Toast.makeText(this, "Please wait for current sync to finish.", Toast.LENGTH_SHORT).show();
            return;
        }
        String cleanUser = rawUser == null ? "" : rawUser.trim().toLowerCase();
        if (cleanUser.isEmpty()) {
            Toast.makeText(this, "Enter a Chess.com username first.", Toast.LENGTH_SHORT).show();
            return;
        }

        currentUsername = cleanUser;
        populateSavedPlayerChips();

        isBusy = true;
        tvArchiveError.setVisibility(View.GONE);
        cardSyncProgress.setVisibility(View.VISIBLE);
        tvSyncStatus.setText("Loading archive list for " + cleanUser + "...");
        progressSync.setIndeterminate(true);

        apiClient.getSerialExecutor().execute(() -> {
            try {
                List<String> urls = apiClient.fetchArchiveUrlsSync(cleanUser);
                Collections.reverse(urls); // Newest months first

                Map<String, Integer> cachedCounts = dbHelper.getSyncedMonthCounts(cleanUser);
                List<ArchiveMonthAdapter.ArchiveMonthItem> items = new ArrayList<>();

                // Show latest 18 months for a clean, fast list
                int limit = Math.min(urls.size(), 18);
                for (int i = 0; i < limit; i++) {
                    String u = urls.get(i);
                    String ym = extractYearMonth(u);
                    Integer count = cachedCounts.get(ym);
                    int cached = count != null ? count : 0;
                    // Pre-check latest 3 months for quick 1-tap sync
                    boolean preselect = i < 3;
                    items.add(new ArchiveMonthAdapter.ArchiveMonthItem(u, ym, cached, preselect));
                }

                apiClient.postToMain(() -> {
                    isBusy = false;
                    cardSyncProgress.setVisibility(View.GONE);
                    if (items.isEmpty()) {
                        layoutArchiveActions.setVisibility(View.GONE);
                        cardArchiveList.setVisibility(View.GONE);
                        tvArchiveError.setText("No monthly game archives found for " + cleanUser + ".");
                        tvArchiveError.setVisibility(View.VISIBLE);
                        return;
                    }

                    tvArchiveSectionTitle.setText("Archives for " + cleanUser);
                    layoutArchiveActions.setVisibility(View.VISIBLE);
                    cardArchiveList.setVisibility(View.VISIBLE);

                    adapter = new ArchiveMonthAdapter(ArchiveSyncActivity.this, items,
                            new ArchiveMonthAdapter.OnArchiveActionListener() {
                                @Override
                                public void onSelectionChanged(int selectedCount) {
                                    updateSelectionSummary(selectedCount);
                                }

                                @Override
                                public void onSharePgn(ArchiveMonthAdapter.ArchiveMonthItem item) {
                                    exportMonthlyPgn(item);
                                }
                            });
                    rvArchives.setAdapter(adapter);
                    updateSelectionSummary(adapter.getSelectedItems().size());
                });
            } catch (Exception e) {
                apiClient.postToMain(() -> {
                    isBusy = false;
                    cardSyncProgress.setVisibility(View.GONE);
                    layoutArchiveActions.setVisibility(View.GONE);
                    cardArchiveList.setVisibility(View.GONE);
                    tvArchiveError.setText(e.getMessage() != null ? e.getMessage() : "Failed to load archives.");
                    tvArchiveError.setVisibility(View.VISIBLE);
                });
            }
        });
    }

    private void updateSelectionSummary(int selectedCount) {
        tvSelectedSummary.setText(selectedCount == 1 ? "1 month selected" : selectedCount + " months selected");
        btnSyncSelected.setEnabled(selectedCount > 0 && !isBusy);
    }

    /**
     * Strictly serial sync of selected monthly archives with progress bar.
     */
    private void startSerialSync() {
        if (isBusy || adapter == null) return;
        List<ArchiveMonthAdapter.ArchiveMonthItem> selected = adapter.getSelectedItems();
        if (selected.isEmpty()) {
            Toast.makeText(this, "Select at least one month to sync.", Toast.LENGTH_SHORT).show();
            return;
        }

        isBusy = true;
        btnSyncSelected.setEnabled(false);
        btnLoadArchives.setEnabled(false);
        tvArchiveError.setVisibility(View.GONE);
        cardSyncProgress.setVisibility(View.VISIBLE);
        progressSync.setIndeterminate(false);
        progressSync.setMax(selected.size());
        progressSync.setProgress(0);

        apiClient.getSerialExecutor().execute(() -> {
            int totalInserted = 0;
            int failedMonths = 0;

            for (int i = 0; i < selected.size(); i++) {
                final int step = i + 1;
                final ArchiveMonthAdapter.ArchiveMonthItem item = selected.get(i);

                apiClient.postToMain(() -> {
                    tvSyncStatus.setText("Syncing " + step + " of " + selected.size() + " (" + item.yearMonth + ")...");
                    progressSync.setProgress(step - 1);
                });

                try {
                    String rawJson = apiClient.fetchRawUrlSync(item.url);
                    List<GameRecord> parsed = ArchiveJsonParser.parseMonthlyGamesJson(rawJson);
                    int saved = dbHelper.upsertGamesBatch(parsed);
                    totalInserted += saved;
                    item.cachedCount = parsed.size();
                    item.selected = false;
                } catch (Exception e) {
                    failedMonths++;
                }

                apiClient.postToMain(() -> {
                    progressSync.setProgress(step);
                    adapter.notifyDataSetChanged();
                });
            }

            final int finalInserted = totalInserted;
            final int finalFailed = failedMonths;
            apiClient.postToMain(() -> {
                isBusy = false;
                btnLoadArchives.setEnabled(true);
                cardSyncProgress.setVisibility(View.GONE);
                updateSelectionSummary(adapter.getSelectedItems().size());

                String summary = "Synced " + finalInserted + " games to local database"
                        + (finalFailed > 0 ? " (" + finalFailed + " month failed)." : ".");
                Toast.makeText(this, summary, Toast.LENGTH_LONG).show();
            });
        });
    }

    private void exportMonthlyPgn(ArchiveMonthAdapter.ArchiveMonthItem item) {
        if (isBusy) {
            Toast.makeText(this, "Please wait for current sync to finish.", Toast.LENGTH_SHORT).show();
            return;
        }
        isBusy = true;
        cardSyncProgress.setVisibility(View.VISIBLE);
        progressSync.setIndeterminate(true);
        tvSyncStatus.setText("Fetching raw PGN for " + item.yearMonth + "...");

        apiClient.getSerialExecutor().execute(() -> {
            try {
                String pgnText = apiClient.fetchMonthlyPgnSync(item.url);
                // Keep Intent payload under safe Android binder size limit
                String shareBody = pgnText.length() > 150000
                        ? pgnText.substring(0, 150000) + "\n\n[Truncated for Android share limit]"
                        : pgnText;

                apiClient.postToMain(() -> {
                    isBusy = false;
                    cardSyncProgress.setVisibility(View.GONE);
                    Intent sendIntent = new Intent(Intent.ACTION_SEND);
                    sendIntent.setType("text/plain");
                    sendIntent.putExtra(Intent.EXTRA_SUBJECT,
                            "EloLarp PGN: " + currentUsername + " (" + item.yearMonth + ")");
                    sendIntent.putExtra(Intent.EXTRA_TEXT, shareBody);
                    startActivity(Intent.createChooser(sendIntent, "Share PGN archive"));
                });
            } catch (Exception e) {
                apiClient.postToMain(() -> {
                    isBusy = false;
                    cardSyncProgress.setVisibility(View.GONE);
                    Toast.makeText(this, "Failed to fetch PGN: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private String extractYearMonth(String archiveUrl) {
        if (archiveUrl == null) return "";
        String[] parts = archiveUrl.split("/");
        if (parts.length >= 2) {
            return parts[parts.length - 2] + "/" + parts[parts.length - 1];
        }
        return archiveUrl;
    }
}
