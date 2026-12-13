package com.example.hobbyverse.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hobbyverse.R;
import com.example.hobbyverse.models.Hobby;
import com.example.hobbyverse.utils.DateUtils;
import com.example.hobbyverse.utils.ImageUtils;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.List;

/** Two-column photographic hobby grid. */
public class HobbyGridAdapter extends RecyclerView.Adapter<HobbyGridAdapter.Holder> {

    public interface Listener {
        void onHobbyClick(Hobby hobby);

        void onHobbyLongClick(Hobby hobby, View anchor);
    }

    private final List<Hobby> items = new ArrayList<>();
    private final Listener listener;

    public HobbyGridAdapter(Listener listener) {
        this.listener = listener;
        setHasStableIds(true);
    }

    public void submit(List<Hobby> hobbies) {
        items.clear();
        items.addAll(hobbies);
        notifyDataSetChanged();
    }

    @Override
    public long getItemId(int position) {
        return items.get(position).getId();
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_hobby_card, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        Hobby hobby = items.get(position);
        Context ctx = h.itemView.getContext();

        ImageUtils.load(h.imgCover, hobby.getCoverImage(), hobby.getCategory(), 480);
        h.tvName.setText(hobby.getName());
        h.tvCategory.setText(hobby.getCategory());
        h.tvHours.setText(ctx.getString(R.string.fmt_hours, DateUtils.formatHours(hobby.getTotalSeconds())));
        h.tvBadge.setText(ctx.getString(R.string.fmt_percent, hobby.getProgressPercent()));

        if (hobby.getWeeklyGoalMinutes() > 0) {
            h.progressWeekly.setProgressCompat(hobby.getWeeklyGoalPercent(), false);
            h.tvWeekly.setText(ctx.getString(R.string.fmt_weekly,
                    DateUtils.formatHours(hobby.getWeekSeconds()),
                    DateUtils.formatHours(hobby.getWeeklyGoalMinutes() * 60L)));
        } else {
            h.progressWeekly.setProgressCompat(0, false);
            h.tvWeekly.setText(R.string.weekly_no_goal);
        }

        h.itemView.setOnClickListener(v -> listener.onHobbyClick(hobby));
        h.itemView.setOnLongClickListener(v -> {
            listener.onHobbyLongClick(hobby, v);
            return true;
        });
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView imgCover;
        final TextView tvName, tvCategory, tvHours, tvBadge, tvWeekly;
        final LinearProgressIndicator progressWeekly;

        Holder(View v) {
            super(v);
            imgCover = v.findViewById(R.id.imgCover);
            tvName = v.findViewById(R.id.tvHobbyName);
            tvCategory = v.findViewById(R.id.tvHobbyCategory);
            tvHours = v.findViewById(R.id.tvHobbyHours);
            tvBadge = v.findViewById(R.id.tvProgressBadge);
            tvWeekly = v.findViewById(R.id.tvWeeklyLabel);
            progressWeekly = v.findViewById(R.id.progressWeekly);
        }
    }
}
