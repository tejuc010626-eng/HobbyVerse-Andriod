package com.example.hobbyverse.utils;

import android.app.Activity;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.example.hobbyverse.R;
import com.example.hobbyverse.database.MilestoneDao;
import com.example.hobbyverse.models.Milestone;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;

/** Add, edit, complete and delete milestones. Every change calls {@code onChanged} afterwards. */
public final class MilestoneActions {

    private MilestoneActions() {
    }

    /** Shows the add (existing == null) or edit dialog. */
    public static void showEditor(Activity activity, long hobbyId, Milestone existing, Runnable onChanged) {
        View form = activity.getLayoutInflater().inflate(R.layout.dialog_milestone, null);
        TextInputLayout tilTitle = form.findViewById(R.id.tilMilestoneTitle);
        TextInputEditText etTitle = form.findViewById(R.id.etMilestoneTitle);
        TextInputEditText etDescription = form.findViewById(R.id.etMilestoneDescription);
        if (existing != null) {
            etTitle.setText(existing.getTitle());
            etDescription.setText(existing.getDescription());
        }
        etTitle.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tilTitle.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(existing == null ? R.string.title_new_milestone : R.string.title_edit_milestone)
                .setView(form)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_save, null)   // set below so invalid input keeps it open
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = text(etTitle);
            if (title.isEmpty()) {
                tilTitle.setError(activity.getString(R.string.err_milestone_title));
                return;
            }
            String description = text(etDescription);
            Milestone m = existing != null ? existing : new Milestone();
            m.setHobbyId(hobbyId);
            m.setTitle(title);
            m.setDescription(TextUtils.isEmpty(description) ? null : description);
            MilestoneDao dao = new MilestoneDao(activity);
            boolean ok = existing != null ? dao.update(m) : dao.insert(m) > 0;
            if (!ok) {
                Toast.makeText(activity, R.string.toast_save_failed, Toast.LENGTH_SHORT).show();
                return;
            }
            dialog.dismiss();
            onChanged.run();
        }));
        dialog.show();
        etTitle.requestFocus();
    }

    /** Ticks a milestone on or off. Completing one awards its points once (event key per milestone). */
    public static void toggle(Activity activity, Milestone m, Runnable onChanged) {
        boolean complete = !m.isCompleted();
        if (!new MilestoneDao(activity).setCompleted(m.getId(), complete, DateUtils.today())) {
            Toast.makeText(activity, R.string.toast_save_failed, Toast.LENGTH_SHORT).show();
            return;
        }
        if (complete) {
            List<String> earned = new RewardManager(activity).onMilestoneCompleted(m.getId(), m.getTitle());
            if (!RewardNotice.show(activity, earned, null)) {
                Toast.makeText(activity, R.string.toast_milestone_done, Toast.LENGTH_SHORT).show();
            }
        }
        onChanged.run();
    }

    public static void confirmDelete(Activity activity, Milestone m, Runnable onChanged) {
        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.delete_milestone_title)
                .setMessage(activity.getString(R.string.delete_milestone_msg, m.getTitle()))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (d, w) -> {
                    new MilestoneDao(activity).delete(m.getId());
                    onChanged.run();
                })
                .show();
    }

    private static String text(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }
}
