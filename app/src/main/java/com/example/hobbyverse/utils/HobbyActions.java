package com.example.hobbyverse.utils;

import android.app.Activity;
import android.widget.Toast;

import com.example.hobbyverse.R;
import com.example.hobbyverse.database.HobbyDao;
import com.example.hobbyverse.database.JournalDao;
import com.example.hobbyverse.models.Hobby;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

/** Hobby operations shared by several screens. */
public final class HobbyActions {

    private HobbyActions() {
    }

    /**
     * Asks for confirmation, then deletes the hobby (sessions, journal entries and milestones
     * cascade in SQLite) and removes its stored photographs.
     */
    public static void confirmDelete(Activity activity, Hobby hobby, Runnable onDeleted) {
        new MaterialAlertDialogBuilder(activity)
                .setTitle(activity.getString(R.string.delete_title, hobby.getName()))
                .setMessage(R.string.delete_hobby_msg)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (dialog, which) -> {
                    // Collect image paths before the cascade removes the journal rows.
                    List<String> journalImages = new JournalDao(activity).imagePathsForHobby(hobby.getId());
                    if (new HobbyDao(activity).delete(hobby.getId())) {
                        ImageUtils.delete(activity, hobby.getCoverImage());
                        for (String path : journalImages) ImageUtils.delete(activity, path);
                        // A running timer for this hobby can no longer be saved.
                        TimerStore timer = new TimerStore(activity);
                        if (timer.getHobbyId() == hobby.getId()) timer.clear();
                        new RewardManager(activity).refreshStreak();
                        Toast.makeText(activity, R.string.toast_hobby_deleted, Toast.LENGTH_SHORT).show();
                        if (onDeleted != null) onDeleted.run();
                    }
                })
                .show();
    }
}
