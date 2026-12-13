package com.example.hobbyverse.utils;

import android.content.res.ColorStateList;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.example.hobbyverse.R;
import com.example.hobbyverse.models.JournalEntry;

/** Quiet colour coding for journal progress labels. */
public final class StatusStyle {

    private StatusStyle() {
    }

    public static void apply(TextView label, String status) {
        int bg, fg;
        if (JournalEntry.STATUS_COMPLETED.equals(status)) {
            bg = R.color.green_light;
            fg = R.color.green_dark;
        } else if (JournalEntry.STATUS_MILESTONE.equals(status)) {
            bg = R.color.lavender_primary;
            fg = R.color.white;
        } else if (JournalEntry.STATUS_STARTED.equals(status)) {
            bg = R.color.beige_light;
            fg = R.color.beige_dark;
        } else {
            bg = R.color.lavender_secondary;
            fg = R.color.lavender_dark;
        }
        label.setText(status);
        ViewCompat.setBackgroundTintList(label,
                ColorStateList.valueOf(ContextCompat.getColor(label.getContext(), bg)));
        label.setTextColor(ContextCompat.getColor(label.getContext(), fg));
    }
}
