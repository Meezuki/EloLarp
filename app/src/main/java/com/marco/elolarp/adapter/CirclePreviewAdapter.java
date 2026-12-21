package com.marco.elolarp.adapter;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.marco.elolarp.PlayerLookupActivity;
import com.marco.elolarp.R;
import com.marco.elolarp.model.Player;

import java.util.List;

public class CirclePreviewAdapter extends RecyclerView.Adapter<CirclePreviewAdapter.ViewHolder> {

    private final Context context;
    private final List<Player> players;

    public CirclePreviewAdapter(Context context, List<Player> players) {
        this.context = context;
        this.players = players;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_circle_preview, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Player p = players.get(position);
        holder.tvRank.setText(String.valueOf(position + 1));

        String titlePrefix = (p.getTitle() != null && !p.getTitle().isEmpty()) ? p.getTitle() + " " : "";
        holder.tvUsername.setText(titlePrefix + p.getUsername());

        String blitz = p.getBlitzRating() != null ? String.valueOf(p.getBlitzRating()) : "--";
        String bullet = p.getBulletRating() != null ? String.valueOf(p.getBulletRating()) : "--";
        holder.tvSubtitle.setText("Blitz " + blitz + " \u00B7 Bullet " + bullet);

        String rapid = p.getRapidRating() != null ? String.valueOf(p.getRapidRating()) : "--";
        holder.tvPrimaryRating.setText(rapid);

        if (p.getAvatarUrl() != null && !p.getAvatarUrl().isEmpty()) {
            Glide.with(context)
                    .load(p.getAvatarUrl())
                    .circleCrop()
                    .placeholder(R.drawable.bg_avatar_placeholder)
                    .into(holder.imgAvatar);
        } else {
            holder.imgAvatar.setImageResource(R.drawable.bg_avatar_placeholder);
        }

        // Hide bottom hairline on the last item inside the card
        holder.dividerRow.setVisibility(position == players.size() - 1 ? View.GONE : View.VISIBLE);

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, PlayerLookupActivity.class);
            intent.putExtra(PlayerLookupActivity.EXTRA_USERNAME, p.getUsername());
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return players.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvRank, tvUsername, tvSubtitle, tvPrimaryRating;
        ImageView imgAvatar;
        View dividerRow;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvRank = itemView.findViewById(R.id.tvRank);
            tvUsername = itemView.findViewById(R.id.tvUsername);
            tvSubtitle = itemView.findViewById(R.id.tvSubtitle);
            tvPrimaryRating = itemView.findViewById(R.id.tvPrimaryRating);
            imgAvatar = itemView.findViewById(R.id.imgAvatar);
            dividerRow = itemView.findViewById(R.id.dividerRow);
        }
    }
}
