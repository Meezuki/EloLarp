package com.marco.elolarp.adapter;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.marco.elolarp.PlayerLookupActivity;
import com.marco.elolarp.R;
import com.marco.elolarp.model.Player;

import java.util.List;

public class CircleRatingAdapter extends RecyclerView.Adapter<CircleRatingAdapter.ViewHolder> {

    public interface OnMemberActionListener {
        void onRemoveMember(Player player);
    }

    private final Context context;
    private final List<Player> players;
    private final String mode; // rapid, blitz, bullet, daily
    private final OnMemberActionListener listener;

    public CircleRatingAdapter(Context context, List<Player> players, String mode, OnMemberActionListener listener) {
        this.context = context;
        this.players = players;
        this.mode = mode;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_circle_rating, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Player p = players.get(position);
        holder.tvRank.setText(String.valueOf(position + 1));

        String titlePrefix = (p.getTitle() != null && !p.getTitle().isEmpty()) ? p.getTitle() + " " : "";
        holder.tvUsername.setText(titlePrefix + p.getUsername());

        Integer rating = getRatingForMode(p, mode);
        Integer best = getBestForMode(p, mode);

        holder.tvRating.setText(rating != null ? String.valueOf(rating) : "--");
        holder.tvPeak.setText("Peak " + (best != null ? String.valueOf(best) : "--"));

        if (p.getAvatarUrl() != null && !p.getAvatarUrl().isEmpty()) {
            Glide.with(context)
                    .load(p.getAvatarUrl())
                    .circleCrop()
                    .placeholder(R.drawable.bg_avatar_placeholder)
                    .into(holder.imgAvatar);
        } else {
            holder.imgAvatar.setImageResource(R.drawable.bg_avatar_placeholder);
        }

        holder.dividerRow.setVisibility(position == players.size() - 1 ? View.GONE : View.VISIBLE);

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, PlayerLookupActivity.class);
            intent.putExtra(PlayerLookupActivity.EXTRA_USERNAME, p.getUsername());
            context.startActivity(intent);
        });

        holder.btnRemoveMember.setOnClickListener(v -> {
            if (listener != null) {
                listener.onRemoveMember(p);
            }
        });
    }

    @Override
    public int getItemCount() {
        return players.size();
    }

    public static Integer getRatingForMode(Player p, String mode) {
        switch (mode) {
            case "blitz":
                return p.getBlitzRating();
            case "bullet":
                return p.getBulletRating();
            case "daily":
                return p.getDailyRating();
            case "rapid":
            default:
                return p.getRapidRating();
        }
    }

    public static Integer getBestForMode(Player p, String mode) {
        switch (mode) {
            case "blitz":
                return p.getBlitzBest();
            case "bullet":
                return p.getBulletBest();
            case "daily":
                return p.getDailyBest();
            case "rapid":
            default:
                return p.getRapidBest();
        }
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvRank, tvUsername, tvPeak, tvRating;
        ImageView imgAvatar;
        ImageButton btnRemoveMember;
        View dividerRow;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvRank = itemView.findViewById(R.id.tvRank);
            tvUsername = itemView.findViewById(R.id.tvUsername);
            tvPeak = itemView.findViewById(R.id.tvPeak);
            tvRating = itemView.findViewById(R.id.tvRating);
            imgAvatar = itemView.findViewById(R.id.imgAvatar);
            btnRemoveMember = itemView.findViewById(R.id.btnRemoveMember);
            dividerRow = itemView.findViewById(R.id.dividerRow);
        }
    }
}
