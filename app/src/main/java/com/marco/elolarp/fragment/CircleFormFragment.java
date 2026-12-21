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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class CircleFormFragment extends Fragment {

    private static class FormEntry {
        String username;
        int wins;
        int draws;
        int losses;

        int total() {
            return wins + draws + losses;
        }

        double winRate() {
            return total() == 0 ? -1.0 : (wins * 100.0 / total());
        }
    }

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
        tvHeading.setText("30-day form");
        tvSubheading.setText("Win rate and game volume from synced archives in the last 30 days.");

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

        long thirtyDaysAgoSec = (System.currentTimeMillis() / 1000L) - (30L * 24L * 3600L);
        List<FormEntry> entries = new ArrayList<>();
        int totalSyncedAcrossCircle = 0;

        for (Player p : members) {
            String user = p.getUsername().toLowerCase();
            List<GameRecord> recent = dbHelper.getGamesForPlayerSince(user, thirtyDaysAgoSec);
            // Fallback to all cached games if none fall in last 30 days
            if (recent.isEmpty()) {
                recent = dbHelper.getGamesForPlayer(user);
            }
            FormEntry fe = new FormEntry();
            fe.username = user;
            for (GameRecord g : recent) {
                boolean isWhite = user.equals(g.getWhiteUsername());
                String myResult = isWhite ? g.getWhiteResult() : g.getBlackResult();
                if ("win".equalsIgnoreCase(myResult)) {
                    fe.wins++;
                } else if (isDrawResult(myResult)) {
                    fe.draws++;
                } else {
                    fe.losses++;
                }
            }
            totalSyncedAcrossCircle += fe.total();
            entries.add(fe);
        }

        if (members.isEmpty() || totalSyncedAcrossCircle == 0) {
            rvStatList.setVisibility(View.GONE);
            layoutEmptyState.setVisibility(View.VISIBLE);
            tvEmptyMessage.setText("No synced games yet. Download monthly archives in Archive Sync to compute monthly form.");
            return;
        }

        Collections.sort(entries, (a, b) -> Double.compare(b.winRate(), a.winRate()));

        List<SimpleStatRowAdapter.StatRow> rows = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            FormEntry fe = entries.get(i);
            String sub = fe.total() == 0
                    ? "No synced games"
                    : fe.total() + " games \u00B7 " + fe.wins + "W " + fe.draws + "D " + fe.losses + "L";
            String val = fe.total() == 0 ? "--" : String.format(Locale.US, "%.0f%%", fe.winRate());
            rows.add(new SimpleStatRowAdapter.StatRow(String.valueOf(i + 1), fe.username, sub, val));
        }

        layoutEmptyState.setVisibility(View.GONE);
        rvStatList.setVisibility(View.VISIBLE);
        rvStatList.setAdapter(new SimpleStatRowAdapter(requireContext(), rows));
    }

    public static boolean isDrawResult(String res) {
        if (res == null) return false;
        switch (res.toLowerCase()) {
            case "agreed":
            case "repetition":
            case "stalemate":
            case "insufficient":
            case "50move":
            case "timevsinsufficient":
                return true;
            default:
                return false;
        }
    }
}
