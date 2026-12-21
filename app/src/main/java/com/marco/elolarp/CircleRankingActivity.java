package com.marco.elolarp;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.tabs.TabLayout;
import com.marco.elolarp.data.CircleCodec;
import com.marco.elolarp.data.DatabaseHelper;
import com.marco.elolarp.data.PrefsHelper;
import com.marco.elolarp.fragment.CircleAwardsFragment;
import com.marco.elolarp.fragment.CircleFormFragment;
import com.marco.elolarp.fragment.CircleH2HFragment;
import com.marco.elolarp.fragment.CircleRatingFragment;
import com.marco.elolarp.model.Circle;
import com.marco.elolarp.model.Player;
import com.marco.elolarp.network.ChessApiClient;

import java.util.ArrayList;
import java.util.List;

public class CircleRankingActivity extends AppCompatActivity {

    private DatabaseHelper dbHelper;
    private PrefsHelper prefsHelper;
    private ChessApiClient apiClient;

    private MaterialCardView btnBack, btnShareCircle, btnAddMember;
    private TextView tvCircleTitle, tvCircleSubtitle;
    private TextView chipSwitchCircle, chipNewCircle, chipImportCircle, chipSyncStats;
    private LinearLayout layoutSyncProgress;
    private TextView tvSyncProgress;
    private TabLayout tabLayoutCircle;

    private int currentTabPosition = 0;
    private boolean isSyncing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this,
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));
        setContentView(R.layout.activity_circle_ranking);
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
        loadTab(0);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshHeaderCounts();
        loadTab(currentTabPosition);
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        btnShareCircle = findViewById(R.id.btnShareCircle);
        btnAddMember = findViewById(R.id.btnAddMember);
        tvCircleTitle = findViewById(R.id.tvCircleTitle);
        tvCircleSubtitle = findViewById(R.id.tvCircleSubtitle);

        chipSwitchCircle = findViewById(R.id.chipSwitchCircle);
        chipNewCircle = findViewById(R.id.chipNewCircle);
        chipImportCircle = findViewById(R.id.chipImportCircle);
        chipSyncStats = findViewById(R.id.chipSyncStats);

        layoutSyncProgress = findViewById(R.id.layoutSyncProgress);
        tvSyncProgress = findViewById(R.id.tvSyncProgress);
        tabLayoutCircle = findViewById(R.id.tabLayoutCircle);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        btnAddMember.setOnClickListener(v -> startActivity(new Intent(this, PlayerLookupActivity.class)));
        btnShareCircle.setOnClickListener(v -> shareActiveCircle());

        chipSwitchCircle.setOnClickListener(v -> showSwitchCircleDialog());
        chipNewCircle.setOnClickListener(v -> showCreateCircleDialog());
        chipImportCircle.setOnClickListener(v -> showImportCircleDialog());
        chipSyncStats.setOnClickListener(v -> syncActiveCircleStatsSerially());

        tabLayoutCircle.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentTabPosition = tab.getPosition();
                loadTab(currentTabPosition);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
    }

    public void refreshHeaderCounts() {
        long activeId = dbHelper.ensureActiveCircle(prefsHelper);
        Circle circle = dbHelper.getCircleById(activeId);
        List<Player> members = dbHelper.getPlayersInCircle(activeId);

        tvCircleTitle.setText(circle != null ? circle.getName() : "Campus Squad");
        tvCircleSubtitle.setText(members.size() == 1 ? "1 member" : members.size() + " members");
    }

    private void loadTab(int position) {
        Fragment fragment;
        switch (position) {
            case 1:
                fragment = new CircleH2HFragment();
                break;
            case 2:
                fragment = new CircleFormFragment();
                break;
            case 3:
                fragment = new CircleAwardsFragment();
                break;
            case 0:
            default:
                fragment = new CircleRatingFragment();
                break;
        }
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.frameCircleTab, fragment)
                .commit();
    }

    private void showSwitchCircleDialog() {
        List<Circle> circles = dbHelper.getAllCircles();
        if (circles.isEmpty()) return;

        String[] names = new String[circles.size()];
        long activeId = dbHelper.ensureActiveCircle(prefsHelper);
        int checkedIdx = 0;
        for (int i = 0; i < circles.size(); i++) {
            Circle c = circles.get(i);
            int count = dbHelper.getPlayersInCircle(c.getCircleId()).size();
            names[i] = c.getName() + " (" + count + ")";
            if (c.getCircleId() == activeId) {
                checkedIdx = i;
            }
        }

        new AlertDialog.Builder(this)
                .setTitle("Select circle")
                .setSingleChoiceItems(names, checkedIdx, (dialog, which) -> {
                    prefsHelper.setActiveCircleId(circles.get(which).getCircleId());
                    refreshHeaderCounts();
                    loadTab(currentTabPosition);
                    dialog.dismiss();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showCreateCircleDialog() {
        EditText input = new EditText(this);
        input.setHint("e.g. Dorm Chess Club");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad, pad, pad);

        new AlertDialog.Builder(this)
                .setTitle("New circle")
                .setView(input)
                .setPositiveButton("Create", (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) {
                        Toast.makeText(this, "Circle name cannot be empty.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    long newId = dbHelper.createCircle(name);
                    if (newId > 0) {
                        prefsHelper.setActiveCircleId(newId);
                        refreshHeaderCounts();
                        loadTab(currentTabPosition);
                        Toast.makeText(this, "Created circle \"" + name + "\".", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void shareActiveCircle() {
        long activeId = dbHelper.ensureActiveCircle(prefsHelper);
        Circle circle = dbHelper.getCircleById(activeId);
        List<Player> members = dbHelper.getPlayersInCircle(activeId);

        if (members.isEmpty()) {
            Toast.makeText(this, "Add at least 1 player before sharing this circle.", Toast.LENGTH_SHORT).show();
            return;
        }

        List<String> usernames = new ArrayList<>();
        for (Player p : members) {
            usernames.add(p.getUsername());
        }

        try {
            String code = CircleCodec.encode(circle != null ? circle.getName() : "EloLarp Circle", usernames);
            Intent sendIntent = new Intent(Intent.ACTION_SEND);
            sendIntent.setType("text/plain");
            sendIntent.putExtra(Intent.EXTRA_SUBJECT, "EloLarp Circle: " + (circle != null ? circle.getName() : ""));
            sendIntent.putExtra(Intent.EXTRA_TEXT, code);
            startActivity(Intent.createChooser(sendIntent, "Share circle code"));
        } catch (Exception e) {
            Toast.makeText(this, "Failed to encode circle: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void showImportCircleDialog() {
        if (isSyncing) {
            Toast.makeText(this, "Sync already in progress.", Toast.LENGTH_SHORT).show();
            return;
        }
        EditText input = new EditText(this);
        input.setHint("Paste ELOLARP1:... code or JSON");
        input.setMinLines(3);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad, pad, pad);

        new AlertDialog.Builder(this)
                .setTitle("Import circle code")
                .setView(input)
                .setPositiveButton("Import", (dialog, which) -> {
                    String raw = input.getText().toString().trim();
                    try {
                        CircleCodec.DecodedCircle decoded = CircleCodec.decode(raw);
                        if (decoded.members.isEmpty()) {
                            Toast.makeText(this, "No member usernames found in code.", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        long newCircleId = dbHelper.createCircle(decoded.name);
                        prefsHelper.setActiveCircleId(newCircleId);
                        refreshHeaderCounts();
                        syncUsernamesIntoCircleSerially(newCircleId, decoded.members);
                    } catch (Exception e) {
                        Toast.makeText(this, "Invalid circle code: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void syncActiveCircleStatsSerially() {
        if (isSyncing) {
            Toast.makeText(this, "Sync already in progress.", Toast.LENGTH_SHORT).show();
            return;
        }
        long activeId = dbHelper.ensureActiveCircle(prefsHelper);
        List<Player> members = dbHelper.getPlayersInCircle(activeId);
        if (members.isEmpty()) {
            Toast.makeText(this, "No members in this circle to sync.", Toast.LENGTH_SHORT).show();
            return;
        }

        List<String> usernames = new ArrayList<>();
        for (Player p : members) {
            usernames.add(p.getUsername());
        }
        syncUsernamesIntoCircleSerially(activeId, usernames);
    }

    /**
     * Strictly serial sync of player profiles/stats (prevents HTTP 429).
     */
    private void syncUsernamesIntoCircleSerially(long circleId, List<String> usernames) {
        isSyncing = true;
        layoutSyncProgress.setVisibility(View.VISIBLE);
        tvSyncProgress.setText("Syncing 1 of " + usernames.size() + "...");

        apiClient.getSerialExecutor().execute(() -> {
            int ok = 0;
            int failed = 0;
            int total = usernames.size();

            for (int i = 0; i < total; i++) {
                final int step = i + 1;
                final String user = usernames.get(i);
                apiClient.postToMain(() ->
                        tvSyncProgress.setText("Syncing " + step + " of " + total + " (" + user + ")..."));

                try {
                    Player fresh = apiClient.fetchPlayerFullProfileSync(user);
                    dbHelper.upsertPlayer(fresh);
                    dbHelper.addPlayerToCircle(circleId, fresh.getPlayerId());
                    ok++;
                } catch (Exception e) {
                    failed++;
                }
            }

            final int okFinal = ok;
            final int failFinal = failed;
            apiClient.postToMain(() -> {
                isSyncing = false;
                layoutSyncProgress.setVisibility(View.GONE);
                refreshHeaderCounts();
                loadTab(currentTabPosition);
                String msg = "Synced " + okFinal + " player" + (okFinal == 1 ? "" : "s")
                        + (failFinal > 0 ? " (" + failFinal + " failed)." : ".");
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            });
        });
    }
}
