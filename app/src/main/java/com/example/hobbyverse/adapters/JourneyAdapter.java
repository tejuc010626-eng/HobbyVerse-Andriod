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

/** Horizontal "Continue your journey" cards on the dashboard. */
public class JourneyAdapter extends RecyclerView.Adapter<JourneyAdapter.Holder> {

    public interface Listener {
        void onOpen(Hobby hobby);

        void onContinue(Hobby hobby);
    }

    private final List<Hobby> items = new ArrayList<>();
    private final Listener listener;

    public JourneyAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<Hobby> hobbies) {
        items.clear();
        items.addAll(hobbies);
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_journey_card, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        Hobby hobby = items.get(position);
        Context ctx = h.itemView.getContext();
        ImageUtils.load(h.img, hobby.getCoverImage(), hobby.getCategory(), 480);
        h.tvName.setText(hobby.getName());
        h.tvMeta.setText(ctx.getString(R.string.fmt_journey_meta,
                DateUtils.formatHours(hobby.getTotalSeconds()), hobby.getProgressPercent()));
        h.progress.setProgressCompat(hobby.getProgressPercent(), false);
        h.itemView.setOnClickListener(v -> listener.onOpen(hobby));
        h.btnContinue.setOnClickListener(v -> listener.onContinue(hobby));
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView img;
        final TextView tvName, tvMeta;
        final LinearProgressIndicator progress;
        final View btnContinue;

        Holder(View v) {
            super(v);
            img = v.findViewById(R.id.imgJourney);
            tvName = v.findViewById(R.id.tvJourneyName);
            tvMeta = v.findViewById(R.id.tvJourneyMeta);
            progress = v.findViewById(R.id.progressJourney);
            btnContinue = v.findViewById(R.id.btnContinue);
        }
    }
}
