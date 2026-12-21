package com.marco.elolarp.adapter;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.marco.elolarp.R;
import com.marco.elolarp.data.AnalyticsEngine;

import java.util.List;

public class HeatmapAdapter extends RecyclerView.Adapter<HeatmapAdapter.ViewHolder> {

    public interface OnDayClickListener {
        void onDayClick(AnalyticsEngine.HeatmapDay day);
    }

    private final Context context;
    private final List<AnalyticsEngine.HeatmapDay> days;
    private final boolean netScoreMode;
    private final int maxDailyGames;
    private final OnDayClickListener listener;

    public HeatmapAdapter(Context context, List<AnalyticsEngine.HeatmapDay> days,
                          boolean netScoreMode, int maxDailyGames, OnDayClickListener listener) {
        this.context = context;
        this.days = days;
        this.netScoreMode = netScoreMode;
        this.maxDailyGames = Math.max(1, maxDailyGames);
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_heatmap_cell, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AnalyticsEngine.HeatmapDay day = days.get(position);
        int fillColor = resolveCellColor(day);

        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setCornerRadius(3f * context.getResources().getDisplayMetrics().density);
        gd.setColor(fillColor);
        holder.viewHeatCell.setBackground(gd);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDayClick(day);
            }
        });
    }

    private int resolveCellColor(AnalyticsEngine.HeatmapDay day) {
        if (day.games == 0) {
            return 0xFFECEBE6; // Neutral empty cell
        }
        if (netScoreMode) {
            int net = day.netScore();
            if (net >= 3) return 0xFF1F7A4D;      // Strong positive win day
            if (net > 0) return 0xFF7CC49E;       // Light positive win day
            if (net == 0) return 0xFFC7C6BF;      // Even day
            if (net <= -3) return 0xFFB83A3A;     // Strong negative day
            return 0xFFE69898;                    // Light negative day
        } else {
            // Volume mode: matched logo green intensity ramp
            float ratio = (float) day.games / Math.max(4, Math.min(maxDailyGames, 16));
            if (ratio >= 0.75f) return 0xFF5B8F29;
            if (ratio >= 0.45f) return 0xFF7FB44C;
            if (ratio >= 0.20f) return 0xFFB3DC88;
            return 0xFFDDF0C8;
        }
    }

    @Override
    public int getItemCount() {
        return days.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        View viewHeatCell;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            viewHeatCell = itemView.findViewById(R.id.viewHeatCell);
        }
    }
}
