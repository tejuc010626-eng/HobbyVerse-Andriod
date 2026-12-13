package com.example.hobbyverse.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.hobbyverse.R;
import com.example.hobbyverse.database.JournalDao;
import com.example.hobbyverse.models.JournalEntry;
import com.example.hobbyverse.utils.DateUtils;
import com.example.hobbyverse.utils.ImageUtils;
import com.example.hobbyverse.utils.StatusStyle;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** One journal entry, photograph first. */
public class JournalDetailActivity extends AppCompatActivity {

    public static final String EXTRA_ENTRY_ID = "entry_id";

    private long entryId;
    private JournalEntry entry;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_journal_detail);
        entryId = getIntent().getLongExtra(EXTRA_ENTRY_ID, -1);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnEdit).setOnClickListener(v -> startActivity(
                new Intent(this, AddEditJournalActivity.class)
                        .putExtra(AddEditJournalActivity.EXTRA_ENTRY_ID, entryId)));
        findViewById(R.id.btnDelete).setOnClickListener(v -> confirmDelete());
        findViewById(R.id.tvEntryMeta).setOnClickListener(v -> {
            if (entry != null) startActivity(new Intent(this, HobbyDetailsActivity.class)
                    .putExtra(HobbyDetailsActivity.EXTRA_HOBBY_ID, entry.getHobbyId()));
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        entry = new JournalDao(this).getById(entryId);
        if (entry == null) {
            Toast.makeText(this, R.string.entry_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        ImageUtils.load(findViewById(R.id.imgEntry), entry.getImagePath(), entry.getHobbyCategory(), 1080);
        StatusStyle.apply(findViewById(R.id.tvStatus), entry.getProgressStatus());
        ((TextView) findViewById(R.id.tvEntryTitle)).setText(entry.getTitle());
        ((TextView) findViewById(R.id.tvEntryMeta)).setText(getString(R.string.fmt_entry_meta,
                entry.getHobbyName(), DateUtils.formatDisplay(entry.getEntryDate())));
        TextView description = findViewById(R.id.tvEntryDescription);
        if (TextUtils.isEmpty(entry.getDescription())) {
            description.setText(R.string.entry_no_description);
            description.setTextColor(ContextCompat.getColor(this, R.color.secondary_text));
        } else {
            description.setText(entry.getDescription());
            description.setTextColor(ContextCompat.getColor(this, R.color.charcoal_text));
        }
    }

    private void confirmDelete() {
        if (entry == null) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_entry_title)
                .setMessage(getString(R.string.delete_entry_msg, entry.getTitle()))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (d, w) -> {
                    if (new JournalDao(this).delete(entry.getId())) {
                        ImageUtils.delete(this, entry.getImagePath());
                        Toast.makeText(this, R.string.toast_entry_deleted, Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(this, R.string.toast_save_failed, Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }
}
