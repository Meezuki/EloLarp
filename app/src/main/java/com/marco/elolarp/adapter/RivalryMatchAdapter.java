package com.marco.elolarp.adapter;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.marco.elolarp.GameDetailActivity;
import com.marco.elolarp.R;
import com.marco.elolarp.model.GameRecord;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class RivalryMatchAdapter extends RecyclerView.Adapter<RivalryMatchAdapter.ViewHolder> {

    private final Context context;
    private final List<GameRecord> games;
    private final DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.US)
            .withZone(ZoneId.systemDefault());

    public RivalryMatchAdapter(Context context, List<GameRecord> games) {
        this.context = context;
        this.games = games;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_clock_game, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        GameRecord g = games.get(position);
        holder.tvMatchTitle.setText(g.getWhiteUsername() + " vs " + g.getBlackUsername());

        String opening = (g.getOpeningName() != null && !g.getOpeningName().isEmpty())
                ? g.getOpeningName() : "Circle duel";
        String dateStr = g.getEndTimeEpoch() > 0 ? dateFmt.format(Instant.ofEpochSecond(g.getEndTimeEpoch())) : "";
        String tc = g.getTimeControl() != null && !g.getTimeControl().isEmpty() ? g.getTimeControl() : g.getTimeClass();
        holder.tvMatchSub.setText(opening + " \u00B7 " + tc + (dateStr.isEmpty() ? "" : " \u00B7 " + dateStr));

        if ("win".equalsIgnoreCase(g.getWhiteResult())) {
            holder.tvOutcome.setText("1-0");
            holder.tvOutcome.setTextColor(ContextCompat.getColor(context, R.color.data_win));
            holder.tvPanicBadge.setText(g.getWhiteUsername() + " won");
        } else if ("win".equalsIgnoreCase(g.getBlackResult())) {
            holder.tvOutcome.setText("0-1");
            holder.tvOutcome.setTextColor(ContextCompat.getColor(context, R.color.accent_primary));
            holder.tvPanicBadge.setText(g.getBlackUsername() + " won");
        } else {
            holder.tvOutcome.setText("1/2-1/2");
            holder.tvOutcome.setTextColor(ContextCompat.getColor(context, R.color.data_draw));
            holder.tvPanicBadge.setText("Draw");
        }

        holder.dividerRow.setVisibility(position == games.size() - 1 ? View.GONE : View.VISIBLE);

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, GameDetailActivity.class);
            intent.putExtra(GameDetailActivity.EXTRA_GAME_ID, g.getGameUrlId());
            intent.putExtra(GameDetailActivity.EXTRA_FOCUS_USER, g.getWhiteUsername());
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return games.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvMatchTitle, tvMatchSub, tvOutcome, tvPanicBadge;
        View dividerRow;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMatchTitle = itemView.findViewById(R.id.tvMatchTitle);
            tvMatchSub = itemView.findViewById(R.id.tvMatchSub);
            tvOutcome = itemView.findViewById(R.id.tvOutcome);
            tvPanicBadge = itemView.findViewById(R.id.tvPanicBadge);
            dividerRow = itemView.findViewById(R.id.dividerRow);
        }
    }
}
