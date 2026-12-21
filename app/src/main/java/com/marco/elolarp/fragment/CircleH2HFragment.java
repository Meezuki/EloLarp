package com.marco.elolarp.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.marco.elolarp.ArchiveSyncActivity;
import com.marco.elolarp.CircleRivalryActivity;
import com.marco.elolarp.R;
import com.marco.elolarp.adapter.SimpleStatRowAdapter;
import com.marco.elolarp.data.DatabaseHelper;
import com.marco.elolarp.data.PrefsHelper;
import com.marco.elolarp.model.GameRecord;
import com.marco.elolarp.model.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class CircleH2HFragment extends Fragment {

    private static class LeagueEntry {
        String username;
        int wins;
        int draws;
        int losses;

        double points() {
            return wins + draws * 0.5;
        }

        int played() {
            return wins + draws + losses;
        }
    }

    private DatabaseHelper dbHelper;
    private PrefsHelper prefsHelper;

    private RecyclerView rvStatList;
    private LinearLayout layoutEmptyState;
    private TextView tvEmptyMessage;
    private MaterialButton btnEmptyAction, btnSecondaryFooter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_circle_list, container, false);
        dbHelper = new DatabaseHelper(requireContext());
        prefsHelper = new PrefsHelper(requireContext());

        TextView tvHeading = view.findViewById(R.id.tvTabHeading);
        TextView tvSubheading = view.findViewById(R.id.tvTabSubheading);
        tvHeading.setText("Head-to-head league");
        tvSubheading.setText("Matches played between circle members (Win 1.0, Draw 0.5).");

        rvStatList = view.findViewById(R.id.rvStatList);
        rvStatList.setLayoutManager(new LinearLayoutManager(requireContext()));
        layoutEmptyState = view.findViewById(R.id.layoutEmptyState);
        tvEmptyMessage = view.findViewById(R.id.tvEmptyMessage);
        btnEmptyAction = view.findViewById(R.id.btnEmptyAction);
        btnSecondaryFooter = view.findViewById(R.id.btnSecondaryFooter);

        btnEmptyAction.setOnClickListener(v -> startActivity(new Intent(requireContext(), ArchiveSyncActivity.class)));
        btnSecondaryFooter.setVisibility(View.VISIBLE);
        btnSecondaryFooter.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), CircleRivalryActivity.class)));

        refreshData();
        return view;
    }

    public void refreshData() {
        if (getContext() == null) return;
        long circleId = dbHelper.ensureActiveCircle(prefsHelper);
        List<Player> members = dbHelper.getPlayersInCircle(circleId);

        Set<String> memberSet = new HashSet<>();
        Map<String, LeagueEntry> table = new HashMap<>();
        for (Player p : members) {
            String u = p.getUsername().toLowerCase();
            memberSet.add(u);
            LeagueEntry e = new LeagueEntry();
            e.username = u;
            table.put(u, e);
        }

        List<GameRecord> h2hGames = dbHelper.getCircleHeadToHeadGames(memberSet);
        if (h2hGames.isEmpty()) {
            rvStatList.setVisibility(View.GONE);
            layoutEmptyState.setVisibility(View.VISIBLE);
            tvEmptyMessage.setText(members.size() < 2
                    ? "Add at least 2 players to this circle to track head-to-head games."
                    : "No direct head-to-head games found in synced archives yet. Sync monthly archives for circle members first.");
            return;
        }

        for (GameRecord g : h2hGames) {
            LeagueEntry white = table.get(g.getWhiteUsername());
            LeagueEntry black = table.get(g.getBlackUsername());
            if (white == null || black == null) continue;

            if ("win".equalsIgnoreCase(g.getWhiteResult())) {
                white.wins++;
                black.losses++;
            } else if ("win".equalsIgnoreCase(g.getBlackResult())) {
                black.wins++;
                white.losses++;
            } else {
                white.draws++;
                black.draws++;
            }
        }

        List<LeagueEntry> ranked = new ArrayList<>(table.values());
        Collections.sort(ranked, (a, b) -> {
            int cmp = Double.compare(b.points(), a.points());
            if (cmp != 0) return cmp;
            return Integer.compare(b.wins, a.wins);
        });

        List<SimpleStatRowAdapter.StatRow> rows = new ArrayList<>();
        for (int i = 0; i < ranked.size(); i++) {
            LeagueEntry e = ranked.get(i);
            String sub = e.played() + " games \u00B7 " + e.wins + "W " + e.draws + "D " + e.losses + "L";
            String pts = String.format(Locale.US, "%.1f pts", e.points());
            rows.add(new SimpleStatRowAdapter.StatRow(String.valueOf(i + 1), e.username, sub, pts));
        }

        layoutEmptyState.setVisibility(View.GONE);
        rvStatList.setVisibility(View.VISIBLE);
        rvStatList.setAdapter(new SimpleStatRowAdapter(requireContext(), rows));
    }
}
