package com.example.hobbyverse.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hobbyverse.R;
import com.example.hobbyverse.adapters.JournalAdapter;
import com.example.hobbyverse.database.HobbyDao;
import com.example.hobbyverse.database.JournalDao;
import com.example.hobbyverse.models.Hobby;
import com.example.hobbyverse.models.JournalEntry;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.List;

/** Progress journal: a photo gallery of entries, filterable by hobby. */
public class JournalActivity extends BaseNavActivity implements JournalAdapter.Listener {

    private static final String KEY_FILTER = "filter_hobby";

    private JournalAdapter adapter;
    private RecyclerView rvJournal;
    private ChipGroup chipGroup;
    private long filterHobbyId = 0;   // 0 = all hobbies
    private int hobbyCount;

    @Override
    protected int getNavItemId() {
        return R.id.nav_journal;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_journal);
        setupBottomNav();
        setHeader(R.string.title_journal, R.string.subtitle_journal);
        if (savedInstanceState != null) filterHobbyId = savedInstanceState.getLong(KEY_FILTER, 0);

        chipGroup = findViewById(R.id.chipGroupHobbies);
        rvJournal = findViewById(R.id.rvJournal);
        rvJournal.setLayoutManager(new GridLayoutManager(this, 2));
        rvJournal.setNestedScrollingEnabled(false);
        adapter = new JournalAdapter(this);
        rvJournal.setAdapter(adapter);

        findViewById(R.id.fabAddEntry).setOnClickListener(v -> {
            Intent i = new Intent(this, AddEditJournalActivity.class);
            if (filterHobbyId > 0) i.putExtra(AddEditJournalActivity.EXTRA_HOBBY_ID, filterHobbyId);
            startActivity(i);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        buildHobbyChips();   // hobbies may have been added, renamed or deleted elsewhere
        reload();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(KEY_FILTER, filterHobbyId);
    }

    @Override
    protected void onNavReselected() {
        ((NestedScrollView) findViewById(R.id.scrollJournal)).smoothScrollTo(0, 0);
    }

    private void buildHobbyChips() {
        chipGroup.setOnCheckedStateChangeListener(null);
        chipGroup.removeAllViews();
        List<Hobby> hobbies = new HobbyDao(this).getAll();
        hobbyCount = hobbies.size();
        Chip all = addChip(getString(R.string.filter_all), 0);
        Chip toCheck = all;
        for (Hobby h : hobbies) {
            Chip chip = addChip(h.getName(), h.getId());
            if (h.getId() == filterHobbyId) toCheck = chip;
        }
        if (toCheck == all) filterHobbyId = 0;   // filtered hobby no longer exists
        chipGroup.check(toCheck.getId());
        findViewById(R.id.scrollFilters).setVisibility(hobbies.size() > 1 ? View.VISIBLE : View.GONE);
        chipGroup.setOnCheckedStateChangeListener((g, ids) -> {
            if (ids.isEmpty()) return;
            Chip chip = g.findViewById(ids.get(0));
            filterHobbyId = chip == null ? 0 : (Long) chip.getTag();
            reload();
        });
    }

    private Chip addChip(String label, long hobbyId) {
        Chip chip = (Chip) getLayoutInflater().inflate(R.layout.view_filter_chip, chipGroup, false);
        chip.setId(View.generateViewId());
        chip.setText(label);
        chip.setTag(hobbyId);
        chipGroup.addView(chip);
        return chip;
    }

    private void reload() {
        List<JournalEntry> entries = new JournalDao(this).getAll(filterHobbyId);
        adapter.submit(entries);
        boolean empty = entries.isEmpty();
        rvJournal.setVisibility(empty ? View.GONE : View.VISIBLE);
        findViewById(R.id.emptyState).setVisibility(empty ? View.VISIBLE : View.GONE);
        TextView count = findViewById(R.id.tvJournalCount);
        count.setVisibility(empty ? View.GONE : View.VISIBLE);
        count.setText(getResources().getQuantityString(R.plurals.entry_count, entries.size(), entries.size()));
        if (!empty) return;
        if (hobbyCount == 0) {
            setEmptyState(R.drawable.ic_hobbies, R.string.empty_journal_nohobby_title, R.string.empty_journal_nohobby_body);
        } else if (filterHobbyId > 0) {
            setEmptyState(R.drawable.ic_journal, R.string.empty_journal_filter_title, R.string.empty_journal_filter_body);
        } else {
            setEmptyState(R.drawable.ic_journal, R.string.empty_journal_title, R.string.empty_journal_body);
        }
    }

    @Override
    public void onEntryClick(JournalEntry entry) {
        startActivity(new Intent(this, JournalDetailActivity.class)
                .putExtra(JournalDetailActivity.EXTRA_ENTRY_ID, entry.getId()));
    }
}
