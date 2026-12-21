package com.marco.elolarp.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.marco.elolarp.R;

import java.util.ArrayList;
import java.util.List;

public class ArchiveMonthAdapter extends RecyclerView.Adapter<ArchiveMonthAdapter.ViewHolder> {

    public static class ArchiveMonthItem {
        public final String url;
        public final String yearMonth; // YYYY/MM
        public int cachedCount;
        public boolean selected;

        public ArchiveMonthItem(String url, String yearMonth, int cachedCount, boolean selected) {
            this.url = url;
            this.yearMonth = yearMonth;
            this.cachedCount = cachedCount;
            this.selected = selected;
        }
    }

    public interface OnArchiveActionListener {
        void onSelectionChanged(int selectedCount);
        void onSharePgn(ArchiveMonthItem item);
    }

    private final Context context;
    private final List<ArchiveMonthItem> items;
    private final OnArchiveActionListener listener;

    public ArchiveMonthAdapter(Context context, List<ArchiveMonthItem> items, OnArchiveActionListener listener) {
        this.context = context;
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_archive_month, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ArchiveMonthItem item = items.get(position);
        holder.tvMonthLabel.setText(item.yearMonth.replace("/", " / "));
        holder.tvMonthStatus.setText(item.cachedCount > 0
                ? item.cachedCount + " games cached locally"
                : "Not synced yet");

        holder.cbSelectMonth.setOnCheckedChangeListener(null);
        holder.cbSelectMonth.setChecked(item.selected);

        holder.cbSelectMonth.setOnCheckedChangeListener((btn, isChecked) -> {
            item.selected = isChecked;
            if (listener != null) {
                listener.onSelectionChanged(getSelectedItems().size());
            }
        });

        holder.itemView.setOnClickListener(v -> {
            item.selected = !item.selected;
            holder.cbSelectMonth.setChecked(item.selected);
        });

        holder.btnSharePgn.setOnClickListener(v -> {
            if (listener != null) {
                listener.onSharePgn(item);
            }
        });

        holder.dividerRow.setVisibility(position == items.size() - 1 ? View.GONE : View.VISIBLE);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public List<ArchiveMonthItem> getSelectedItems() {
        List<ArchiveMonthItem> selected = new ArrayList<>();
        for (ArchiveMonthItem item : items) {
            if (item.selected) {
                selected.add(item);
            }
        }
        return selected;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        CheckBox cbSelectMonth;
        TextView tvMonthLabel, tvMonthStatus;
        ImageButton btnSharePgn;
        View dividerRow;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            cbSelectMonth = itemView.findViewById(R.id.cbSelectMonth);
            tvMonthLabel = itemView.findViewById(R.id.tvMonthLabel);
            tvMonthStatus = itemView.findViewById(R.id.tvMonthStatus);
            btnSharePgn = itemView.findViewById(R.id.btnSharePgn);
            dividerRow = itemView.findViewById(R.id.dividerRow);
        }
    }
}
