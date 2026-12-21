package com.marco.elolarp.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.marco.elolarp.R;

import java.util.List;

public class SimpleStatRowAdapter extends RecyclerView.Adapter<SimpleStatRowAdapter.ViewHolder> {

    public static class StatRow {
        public final String leading;
        public final String title;
        public final String subtitle;
        public final String value;

        public StatRow(String leading, String title, String subtitle, String value) {
            this.leading = leading;
            this.title = title;
            this.subtitle = subtitle;
            this.value = value;
        }
    }

    private final Context context;
    private final List<StatRow> rows;

    public SimpleStatRowAdapter(Context context, List<StatRow> rows) {
        this.context = context;
        this.rows = rows;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_circle_stat_row, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        StatRow row = rows.get(position);
        if (row.leading == null || row.leading.isEmpty()) {
            holder.tvLeading.setVisibility(View.GONE);
        } else {
            holder.tvLeading.setVisibility(View.VISIBLE);
            holder.tvLeading.setText(row.leading);
        }
        holder.tvTitle.setText(row.title);
        holder.tvSubtitle.setText(row.subtitle);
        holder.tvValue.setText(row.value);
        holder.dividerRow.setVisibility(position == rows.size() - 1 ? View.GONE : View.VISIBLE);
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvLeading, tvTitle, tvSubtitle, tvValue;
        View dividerRow;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvLeading = itemView.findViewById(R.id.tvLeading);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvSubtitle = itemView.findViewById(R.id.tvSubtitle);
            tvValue = itemView.findViewById(R.id.tvValue);
            dividerRow = itemView.findViewById(R.id.dividerRow);
        }
    }
}
