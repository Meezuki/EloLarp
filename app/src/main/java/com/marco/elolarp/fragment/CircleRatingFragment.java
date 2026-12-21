package com.marco.elolarp.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.marco.elolarp.CircleRankingActivity;
import com.marco.elolarp.R;
import com.marco.elolarp.adapter.CircleRatingAdapter;
import com.marco.elolarp.data.DatabaseHelper;
import com.marco.elolarp.data.PrefsHelper;
import com.marco.elolarp.model.Player;

import java.util.Collections;
import java.util.List;

public class CircleRatingFragment extends Fragment {

    private DatabaseHelper dbHelper;
    private PrefsHelper prefsHelper;

    private TextView chipRapid, chipBlitz, chipBullet, chipDaily, tvEmptyRating;
    private RecyclerView rvRatingLadder;
    private String selectedMode = "rapid";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_circle_rating, container, false);
        dbHelper = new DatabaseHelper(requireContext());
        prefsHelper = new PrefsHelper(requireContext());

        chipRapid = view.findViewById(R.id.chipRapid);
        chipBlitz = view.findViewById(R.id.chipBlitz);
        chipBullet = view.findViewById(R.id.chipBullet);
        chipDaily = view.findViewById(R.id.chipDaily);
        tvEmptyRating = view.findViewById(R.id.tvEmptyRating);
        rvRatingLadder = view.findViewById(R.id.rvRatingLadder);
        rvRatingLadder.setLayoutManager(new LinearLayoutManager(requireContext()));

        chipRapid.setOnClickListener(v -> selectMode("rapid"));
        chipBlitz.setOnClickListener(v -> selectMode("blitz"));
        chipBullet.setOnClickListener(v -> selectMode("bullet"));
        chipDaily.setOnClickListener(v -> selectMode("daily"));

        refreshData();
        return view;
    }

    private void selectMode(String mode) {
        this.selectedMode = mode;
        styleChip(chipRapid, "rapid".equals(mode));
        styleChip(chipBlitz, "blitz".equals(mode));
        styleChip(chipBullet, "bullet".equals(mode));
        styleChip(chipDaily, "daily".equals(mode));
        refreshData();
    }

    private void styleChip(TextView chip, boolean active) {
        chip.setBackgroundResource(active ? R.drawable.bg_chip_active : R.drawable.bg_chip_idle);
        int color = ContextCompat.getColor(requireContext(), active ? R.color.accent_primary : R.color.text_primary);
        chip.setTextColor(color);
    }

    public void refreshData() {
        if (getContext() == null) return;
        long circleId = dbHelper.ensureActiveCircle(prefsHelper);
        List<Player> members = dbHelper.getPlayersInCircle(circleId);

        Collections.sort(members, (a, b) -> {
            Integer ra = CircleRatingAdapter.getRatingForMode(a, selectedMode);
            Integer rb = CircleRatingAdapter.getRatingForMode(b, selectedMode);
            int va = ra != null ? ra : -1;
            int vb = rb != null ? rb : -1;
            return Integer.compare(vb, va);
        });

        if (members.isEmpty()) {
            rvRatingLadder.setVisibility(View.GONE);
            tvEmptyRating.setVisibility(View.VISIBLE);
        } else {
            rvRatingLadder.setVisibility(View.VISIBLE);
            tvEmptyRating.setVisibility(View.GONE);
            rvRatingLadder.setAdapter(new CircleRatingAdapter(requireContext(), members, selectedMode, player -> {
                dbHelper.removePlayerFromCircle(circleId, player.getPlayerId());
                Toast.makeText(requireContext(), "Removed " + player.getUsername() + " from circle.", Toast.LENGTH_SHORT).show();
                refreshData();
                if (getActivity() instanceof CircleRankingActivity) {
                    ((CircleRankingActivity) getActivity()).refreshHeaderCounts();
                }
            }));
        }
    }
}
