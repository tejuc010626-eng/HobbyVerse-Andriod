package com.example.hobbyverse.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hobbyverse.R;
import com.example.hobbyverse.models.JournalEntry;
import com.example.hobbyverse.utils.DateUtils;
import com.example.hobbyverse.utils.ImageUtils;
import com.example.hobbyverse.utils.StatusStyle;

import java.util.ArrayList;
import java.util.List;

/** Two-column photo gallery of journal entries. */
public class JournalAdapter extends RecyclerView.Adapter<JournalAdapter.Holder> {

    public interface Listener {
        void onEntryClick(JournalEntry entry);
    }

    private final List<JournalEntry> items = new ArrayList<>();
    private final Listener listener;

    public JournalAdapter(Listener listener) {
        this.listener = listener;
        setHasStableIds(true);
    }

    public void submit(List<JournalEntry> entries) {
        items.clear();
        items.addAll(entries);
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
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_journal_card, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        JournalEntry e = items.get(position);
        ImageUtils.load(h.img, e.getImagePath(), e.getHobbyCategory(), 480);
        StatusStyle.apply(h.status, e.getProgressStatus());
        h.title.setText(e.getTitle());
        h.meta.setText(h.itemView.getContext().getString(R.string.fmt_entry_meta,
                e.getHobbyName(), DateUtils.formatShort(e.getEntryDate())));
        h.itemView.setOnClickListener(v -> listener.onEntryClick(e));
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView img;
        final TextView status, title, meta;

        Holder(View v) {
            super(v);
            img = v.findViewById(R.id.imgJournal);
            status = v.findViewById(R.id.tvJournalStatus);
            title = v.findViewById(R.id.tvJournalTitle);
            meta = v.findViewById(R.id.tvJournalMeta);
        }
    }
}
