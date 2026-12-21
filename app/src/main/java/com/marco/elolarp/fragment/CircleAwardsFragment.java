package com.marco.elolarp.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.marco.elolarp.ArchiveSyncActivity;
import com.marco.elolarp.R;
import com.marco.elolarp.adapter.SimpleStatRowAdapter;
import com.marco.elolarp.data.DatabaseHelper;
import com.marco.elolarp.data.PrefsHelper;
import com.marco.elolarp.model.GameRecord;
import com.marco.elolarp.model.Player;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CircleAwardsFragment extends Fragment {

    private DatabaseHelper dbHelper;
    private PrefsHelper prefsHelper;

    private RecyclerView rvStatList;
    private LinearLayout layoutEmptyState;
    private TextView tvEmptyMessage;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_circle_list, container, false);
        dbHelper = new DatabaseHelper(requireContext());
        prefsHelper = new PrefsHelper(requireContext());

        TextView tvHeading = view.findViewById(R.id.tvTabHeading);
        TextView tvSubheading = view.findViewById(R.id.tvTabSubheading);
        tvHeading.setText("Circle awards");
        tvSubheading.setText("Titles earned from ratings and synced live games.");

        rvStatList = view.findViewById(R.id.rvStatList);
        rvStatList.setLayoutManager(new LinearLayoutManager(requireContext()));
        layoutEmptyState = view.findViewById(R.id.layoutEmptyState);
        tvEmptyMessage = view.findViewById(R.id.tvEmptyMessage);

        MaterialButton btnEmptyAction = view.findViewById(R.id.btnEmptyAction);
        btnEmptyAction.setOnClickListener(v -> startActivity(new Intent(requireContext(), ArchiveSyncActivity.class)));

        refreshData();
        return view;
    }

    public void refreshData() {
        if (getContext() == null) return;
        long circleId = dbHelper.ensureActiveCircle(prefsHelper);
        List<Player> members = dbHelper.getPlayersInCircle(circleId);

        if (members.isEmpty()) {
            rvStatList.setVisibility(View.GONE);
            layoutEmptyState.setVisibility(View.VISIBLE);
            tvEmptyMessage.setText("Add players to this circle to unlock Circle Awards.");
            return;
        }

        // 1. Highest Peak Rating across any format
        String peakWinner = null;
        int peakScore = -1;
        for (Player p : members) {
            int best = maxInt(p.getRapidBest(), p.getBlitzBest(), p.getBulletBest(), p.getDailyBest());
            if (best > peakScore) {
                peakScore = best;
                peakWinner = p.getUsername();
            }
        }

        // 2. Archive-based awards
        String timeoutWinner = null;
        int maxTimeouts = 0;

        String nightWinner = null;
        int maxNightGames = 0;

        String activeWinner = null;
        int maxGames = 0;

        String panicWinner = null;
        double maxPanicPct = 0.0;

        String fastestWinner = null;
        double fastestAvgSec = Double.MAX_VALUE;

        ZoneId localZone = ZoneId.systemDefault();

        for (Player p : members) {
            String u = p.getUsername().toLowerCase();
            List<GameRecord> games = dbHelper.getGamesForPlayer(u);
            if (games.size() > maxGames) {
                maxGames = games.size();
                activeWinner = u;
            }

            int timeouts = 0;
            int nightGames = 0;
            int panicMoves = 0;
            int totalMoves = 0;
            double paceSum = 0.0;
            int paceGames = 0;

            for (GameRecord g : games) {
                boolean isWhite = u.equals(g.getWhiteUsername());
                String myResult = isWhite ? g.getWhiteResult() : g.getBlackResult();
                if ("timeout".equalsIgnoreCase(myResult)) {
                    timeouts++;
                }

                // Late-Night Warrior (22:00 - 05:00 local time, live games only)
                if (!"daily".equalsIgnoreCase(g.getTimeClass()) && g.getEndTimeEpoch() > 0) {
                    int hour = Instant.ofEpochSecond(g.getEndTimeEpoch()).atZone(localZone).getHour();
                    if (hour >= 22 || hour < 5) {
                        nightGames++;
                    }
                }

                int myMoves = isWhite ? g.getTotalMovesWhite() : g.getTotalMovesBlack();
                panicMoves += isWhite ? g.getPanicMovesWhite() : g.getPanicMovesBlack();
                totalMoves += myMoves;

                if (myMoves > 0) {
                    double o = isWhite ? g.getAvgOpeningSecWhite() : g.getAvgOpeningSecBlack();
                    double m = isWhite ? g.getAvgMidSecWhite() : g.getAvgMidSecBlack();
                    double e = isWhite ? g.getAvgEndSecWhite() : g.getAvgEndSecBlack();
                    double sumPhases = 0;
                    int cntPhases = 0;
                    if (o > 0) { sumPhases += o; cntPhases++; }
                    if (m > 0) { sumPhases += m; cntPhases++; }
                    if (e > 0) { sumPhases += e; cntPhases++; }
                    if (cntPhases > 0) {
                        paceSum += (sumPhases / cntPhases);
                        paceGames++;
                    }
                }
            }

            if (timeouts > maxTimeouts) {
                maxTimeouts = timeouts;
                timeoutWinner = u;
            }
            if (nightGames > maxNightGames) {
                maxNightGames = nightGames;
                nightWinner = u;
            }
            if (totalMoves >= 20) {
                double pct = (panicMoves * 100.0) / totalMoves;
                if (pct > maxPanicPct) {
                    maxPanicPct = pct;
                    panicWinner = u;
                }
            }
            if (paceGames >= 3) {
                double avg = paceSum / paceGames;
                if (avg < fastestAvgSec) {
                    fastestAvgSec = avg;
                    fastestWinner = u;
                }
            }
        }

        List<SimpleStatRowAdapter.StatRow> rows = new ArrayList<>();
        if (peakWinner != null && peakScore > 0) {
            rows.add(new SimpleStatRowAdapter.StatRow("", "Highest Peak", peakWinner + " (all formats)", String.valueOf(peakScore)));
        }
        rows.add(new SimpleStatRowAdapter.StatRow("", "Fastest Hand",
                fastestWinner != null ? fastestWinner + " avg move speed" : "Sync live games to calculate",
                fastestWinner != null ? String.format(Locale.US, "%.1fs", fastestAvgSec) : "--"));
        rows.add(new SimpleStatRowAdapter.StatRow("", "Worst Time Trouble",
                panicWinner != null ? panicWinner + " panic move rate" : "Sync live games to calculate",
                panicWinner != null ? String.format(Locale.US, "%.1f%%", maxPanicPct) : "--"));
        rows.add(new SimpleStatRowAdapter.StatRow("", "Most Timeouts",
                timeoutWinner != null ? timeoutWinner + " flagged on clock" : "No timeout losses synced",
                timeoutWinner != null ? maxTimeouts + "x" : "--"));
        rows.add(new SimpleStatRowAdapter.StatRow("", "Late-Night Warrior",
                nightWinner != null ? nightWinner + " (22:00-05:00 local)" : "No live games synced",
                nightWinner != null ? maxNightGames + " games" : "--"));
        rows.add(new SimpleStatRowAdapter.StatRow("", "Most Active",
                activeWinner != null ? activeWinner : "Sync archives to calculate",
                activeWinner != null ? maxGames + " games" : "--"));

        layoutEmptyState.setVisibility(View.GONE);
        rvStatList.setVisibility(View.VISIBLE);
        rvStatList.setAdapter(new SimpleStatRowAdapter(requireContext(), rows));
    }

    private int maxInt(Integer... vals) {
        int m = -1;
        for (Integer v : vals) {
            if (v != null && v > m) {
                m = v;
            }
        }
        return m;
    }
}
