package com.marco.elolarp;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TableLayout;
import android.widget.TableRow;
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
import com.marco.elolarp.adapter.RivalryMatchAdapter;
import com.marco.elolarp.data.DatabaseHelper;
import com.marco.elolarp.data.PrefsHelper;
import com.marco.elolarp.model.Circle;
import com.marco.elolarp.model.GameRecord;
import com.marco.elolarp.model.Player;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class CircleRivalryActivity extends AppCompatActivity {

    private DatabaseHelper dbHelper;
    private PrefsHelper prefsHelper;

    private MaterialCardView btnBack, cardNeedMembers, cardPairSummary;
    private LinearLayout layoutRivalryContent, layoutEmptyDuels;
    private TextView tvRivalrySubtitle, tvPairPlayerA, tvPairScoreA, tvPairPlayerB, tvPairScoreB, tvPairTotalGames;
    private TextView tvHistoryHeading, chipShowAllDuels, tvEmptyDuelsText;
    private TableLayout tableRivalryMatrix;
    private RecyclerView rvRivalryGames;

    private List<Player> circleMembers = new ArrayList<>();
    private List<GameRecord> allCircleH2HGames = new ArrayList<>();

    private String selectedUserA = null;
    private String selectedUserB = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this,
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));
        setContentView(R.layout.activity_circle_rivalry);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        dbHelper = new DatabaseHelper(this);
        prefsHelper = new PrefsHelper(this);

        initViews();
        loadRivalryData();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        cardNeedMembers = findViewById(R.id.cardNeedMembers);
        cardPairSummary = findViewById(R.id.cardPairSummary);
        layoutRivalryContent = findViewById(R.id.layoutRivalryContent);
        layoutEmptyDuels = findViewById(R.id.layoutEmptyDuels);

        tvRivalrySubtitle = findViewById(R.id.tvRivalrySubtitle);
        tvPairPlayerA = findViewById(R.id.tvPairPlayerA);
        tvPairScoreA = findViewById(R.id.tvPairScoreA);
        tvPairPlayerB = findViewById(R.id.tvPairPlayerB);
        tvPairScoreB = findViewById(R.id.tvPairScoreB);
        tvPairTotalGames = findViewById(R.id.tvPairTotalGames);
        tvHistoryHeading = findViewById(R.id.tvHistoryHeading);
        chipShowAllDuels = findViewById(R.id.chipShowAllDuels);
        tvEmptyDuelsText = findViewById(R.id.tvEmptyDuelsText);

        tableRivalryMatrix = findViewById(R.id.tableRivalryMatrix);
        rvRivalryGames = findViewById(R.id.rvRivalryGames);
        rvRivalryGames.setLayoutManager(new LinearLayoutManager(this));

        MaterialButton btnAddPlayers = findViewById(R.id.btnAddPlayersRivalry);
        MaterialButton btnSyncForRivalry = findViewById(R.id.btnSyncForRivalry);

        btnBack.setOnClickListener(v -> finish());
        btnAddPlayers.setOnClickListener(v -> startActivity(new Intent(this, PlayerLookupActivity.class)));
        btnSyncForRivalry.setOnClickListener(v -> startActivity(new Intent(this, ArchiveSyncActivity.class)));
        chipShowAllDuels.setOnClickListener(v -> {
            selectedUserA = null;
            selectedUserB = null;
            renderMatrix();
            renderMatchHistory();
        });
    }

    private void loadRivalryData() {
        long activeCircleId = dbHelper.ensureActiveCircle(prefsHelper);
        Circle circle = dbHelper.getCircleById(activeCircleId);
        circleMembers = dbHelper.getPlayersInCircle(activeCircleId);

        String circleName = circle != null ? circle.getName() : "Circle";
        tvRivalrySubtitle.setText(circleName + " \u00B7 " + circleMembers.size() + " members");

        if (circleMembers.size() < 2) {
            cardNeedMembers.setVisibility(View.VISIBLE);
            layoutRivalryContent.setVisibility(View.GONE);
            return;
        }

        cardNeedMembers.setVisibility(View.GONE);
        layoutRivalryContent.setVisibility(View.VISIBLE);

        Set<String> memberUsernames = new HashSet<>();
        for (Player p : circleMembers) {
            memberUsernames.add(p.getUsername().toLowerCase());
        }
        allCircleH2HGames = dbHelper.getCircleHeadToHeadGames(memberUsernames);

        renderMatrix();
        renderMatchHistory();
    }

    private void renderMatrix() {
        tableRivalryMatrix.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        int nameColW = (int) (92 * d);
        int cellW = (int) (74 * d);
        int cellH = (int) (42 * d);
        int margin = (int) (3 * d);

        // Header Row
        TableRow headerRow = new TableRow(this);
        TextView corner = new TextView(this);
        corner.setWidth(nameColW);
        corner.setText("Player");
        corner.setTextSize(11f);
        corner.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
        corner.setPadding((int) (4 * d), (int) (4 * d), (int) (6 * d), (int) (6 * d));
        headerRow.addView(corner);

        for (Player colP : circleMembers) {
            TextView colHeader = new TextView(this);
            colHeader.setWidth(cellW);
            colHeader.setGravity(Gravity.CENTER);
            colHeader.setSingleLine(true);
            colHeader.setEllipsize(TextUtils.TruncateAt.END);
            colHeader.setText(shortName(colP.getUsername()));
            colHeader.setTextSize(11f);
            colHeader.setTypeface(null, Typeface.BOLD);
            colHeader.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            colHeader.setPadding((int) (4 * d), (int) (4 * d), (int) (4 * d), (int) (6 * d));
            headerRow.addView(colHeader);
        }
        tableRivalryMatrix.addView(headerRow);

        // Player Matrix Rows
        for (Player rowP : circleMembers) {
            TableRow tr = new TableRow(this);
            String uRow = rowP.getUsername().toLowerCase();

            TextView rowLabel = new TextView(this);
            rowLabel.setWidth(nameColW);
            rowLabel.setHeight(cellH);
            rowLabel.setGravity(Gravity.CENTER_VERTICAL);
            rowLabel.setSingleLine(true);
            rowLabel.setEllipsize(TextUtils.TruncateAt.END);
            rowLabel.setText(rowP.getUsername());
            rowLabel.setTextSize(12f);
            rowLabel.setTypeface(null, Typeface.BOLD);
            rowLabel.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            rowLabel.setPadding((int) (4 * d), 0, (int) (8 * d), 0);
            tr.addView(rowLabel);

            for (Player colP : circleMembers) {
                String uCol = colP.getUsername().toLowerCase();
                TextView cell = new TextView(this);
                TableRow.LayoutParams lp = new TableRow.LayoutParams(cellW, cellH);
                lp.setMargins(margin, margin, margin, margin);
                cell.setLayoutParams(lp);
                cell.setGravity(Gravity.CENTER);
                cell.setTextSize(12f);
                cell.setFontFeatureSettings("tnum");

                if (uRow.equals(uCol)) {
                    cell.setText("\u2014");
                    cell.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
                    cell.setBackgroundResource(R.drawable.bg_count_pill);
                } else {
                    int[] wdl = computePairWdl(uRow, uCol);
                    int wins = wdl[0], draws = wdl[1], losses = wdl[2];
                    int total = wins + draws + losses;

                    boolean isSelected = isPairSelected(uRow, uCol);
                    cell.setBackgroundResource(isSelected ? R.drawable.bg_chip_active : R.drawable.bg_chip_idle);

                    if (total == 0) {
                        cell.setText("0-0");
                        cell.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
                    } else {
                        String text = draws > 0 ? wins + "-" + draws + "-" + losses : wins + "-" + losses;
                        cell.setText(text);
                        cell.setTypeface(null, Typeface.BOLD);
                        if (wins > losses) {
                            cell.setTextColor(ContextCompat.getColor(this, R.color.data_win));
                        } else if (losses > wins) {
                            cell.setTextColor(ContextCompat.getColor(this, R.color.data_loss));
                        } else {
                            cell.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
                        }
                    }

                    cell.setOnClickListener(v -> {
                        selectedUserA = uRow;
                        selectedUserB = uCol;
                        renderMatrix();
                        renderMatchHistory();
                    });
                }
                tr.addView(cell);
            }
            tableRivalryMatrix.addView(tr);
        }
    }

    private void renderMatchHistory() {
        List<GameRecord> filtered = new ArrayList<>();
        if (selectedUserA != null && selectedUserB != null) {
            for (GameRecord g : allCircleH2HGames) {
                if (matchesPair(g, selectedUserA, selectedUserB)) {
                    filtered.add(g);
                }
            }
            chipShowAllDuels.setVisibility(View.VISIBLE);
            tvHistoryHeading.setText(selectedUserA + " vs " + selectedUserB);

            int[] wdl = computePairWdl(selectedUserA, selectedUserB);
            double scoreA = wdl[0] + wdl[1] * 0.5;
            double scoreB = wdl[2] + wdl[1] * 0.5;
            cardPairSummary.setVisibility(View.VISIBLE);
            tvPairPlayerA.setText(selectedUserA);
            tvPairScoreA.setText(String.format(Locale.US, "%.1f", scoreA));
            tvPairPlayerB.setText(selectedUserB);
            tvPairScoreB.setText(String.format(Locale.US, "%.1f", scoreB));
            tvPairTotalGames.setText(filtered.size() == 1 ? "1 game" : filtered.size() + " games");
        } else {
            filtered.addAll(allCircleH2HGames);
            chipShowAllDuels.setVisibility(View.GONE);
            cardPairSummary.setVisibility(View.GONE);
            tvHistoryHeading.setText("All circle duels (" + filtered.size() + ")");
        }

        if (filtered.isEmpty()) {
            rvRivalryGames.setVisibility(View.GONE);
            layoutEmptyDuels.setVisibility(View.VISIBLE);
            tvEmptyDuelsText.setText(selectedUserA != null
                    ? "No synced matches found between " + selectedUserA + " and " + selectedUserB + " yet."
                    : "No direct duels between circle members found in synced archives yet. Sync monthly archives for circle members first.");
        } else {
            layoutEmptyDuels.setVisibility(View.GONE);
            rvRivalryGames.setVisibility(View.VISIBLE);
            rvRivalryGames.setAdapter(new RivalryMatchAdapter(this, filtered));
        }
    }

    private int[] computePairWdl(String uA, String uB) {
        int wins = 0, draws = 0, losses = 0;
        for (GameRecord g : allCircleH2HGames) {
            if (!matchesPair(g, uA, uB)) continue;
            boolean aIsWhite = uA.equals(g.getWhiteUsername());
            String aRes = aIsWhite ? g.getWhiteResult() : g.getBlackResult();
            String bRes = aIsWhite ? g.getBlackResult() : g.getWhiteResult();
            if ("win".equalsIgnoreCase(aRes)) wins++;
            else if ("win".equalsIgnoreCase(bRes)) losses++;
            else draws++;
        }
        return new int[]{wins, draws, losses};
    }

    private boolean matchesPair(GameRecord g, String uA, String uB) {
        String w = g.getWhiteUsername();
        String b = g.getBlackUsername();
        return (uA.equals(w) && uB.equals(b)) || (uA.equals(b) && uB.equals(w));
    }

    private boolean isPairSelected(String uA, String uB) {
        if (selectedUserA == null || selectedUserB == null) return false;
        return (selectedUserA.equals(uA) && selectedUserB.equals(uB))
                || (selectedUserA.equals(uB) && selectedUserB.equals(uA));
    }

    private String shortName(String name) {
        if (name == null) return "";
        return name.length() <= 9 ? name : name.substring(0, 8) + "\u2026";
    }
}
