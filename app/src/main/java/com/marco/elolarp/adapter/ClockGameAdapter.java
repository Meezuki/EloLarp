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
import com.marco.elolarp.data.AnalyticsEngine;
import com.marco.elolarp.model.GameRecord;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class ClockGameAdapter extends RecyclerView.Adapter<ClockGameAdapter.ViewHolder> {

    private final Context context;
    private final String focusUser;
    private final List<GameRecord> games;
    private final DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("MMM dd", Locale.US)
            .withZone(ZoneId.systemDefault());

    public ClockGameAdapter(Context context, String focusUser, List<GameRecord> games) {
        this.context = context;
        this.focusUser = focusUser == null ? "" : focusUser.trim().toLowerCase();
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
        boolean isWhite = focusUser.equals(g.getWhiteUsername());
        String opponent = isWhite ? g.getBlackUsername() : g.getWhiteUsername();
        String sideLabel = isWhite ? "White" : "Black";

        holder.tvMatchTitle.setText("vs " + opponent + " (" + sideLabel + ")");

        String opening = (g.getOpeningName() != null && !g.getOpeningName().isEmpty())
                ? g.getOpeningName() : "Live game";
        String dateStr = g.getEndTimeEpoch() > 0 ? dateFmt.format(Instant.ofEpochSecond(g.getEndTimeEpoch())) : "";
        String tc = g.getTimeControl() != null ? g.getTimeControl() : g.getTimeClass();
        holder.tvMatchSub.setText(opening + " \u00B7 " + tc + (dateStr.isEmpty() ? "" : " \u00B7 " + dateStr));

        String myResult = isWhite ? g.getWhiteResult() : g.getBlackResult();
        int outcome = AnalyticsEngine.classifyOutcome(myResult);
        if (outcome > 0) {
            holder.tvOutcome.setText("Win");
            holder.tvOutcome.setTextColor(ContextCompat.getColor(context, R.color.data_win));
        } else if (outcome == 0) {
            holder.tvOutcome.setText("Draw");
            holder.tvOutcome.setTextColor(ContextCompat.getColor(context, R.color.data_draw));
        } else {
            String lossLabel = "timeout".equalsIgnoreCase(myResult) ? "Timeout" : "Loss";
            holder.tvOutcome.setText(lossLabel);
            holder.tvOutcome.setTextColor(ContextCompat.getColor(context, R.color.data_loss));
        }

        int myMoves = isWhite ? g.getTotalMovesWhite() : g.getTotalMovesBlack();
        int myPanic = isWhite ? g.getPanicMovesWhite() : g.getPanicMovesBlack();
        if (myMoves > 0) {
            double pct = (myPanic * 100.0) / myMoves;
            holder.tvPanicBadge.setText(String.format(Locale.US, "%.0f%% panic (%d moves)", pct, myMoves));
        } else {
            holder.tvPanicBadge.setText("Tap for PGN");
        }

        holder.dividerRow.setVisibility(position == games.size() - 1 ? View.GONE : View.VISIBLE);

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, GameDetailActivity.class);
            intent.putExtra(GameDetailActivity.EXTRA_GAME_ID, g.getGameUrlId());
            intent.putExtra(GameDetailActivity.EXTRA_FOCUS_USER, focusUser);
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
