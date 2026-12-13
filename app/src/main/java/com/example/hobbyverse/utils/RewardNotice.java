package com.example.hobbyverse.utils;

import android.app.Activity;
import android.text.TextUtils;

import com.example.hobbyverse.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

/** Shows newly earned points, leaves and badges in a calm dialog (a toast would cut lines off). */
public final class RewardNotice {

    private RewardNotice() {
    }

    /**
     * @return true if a dialog was shown (then {@code onDone} runs when it is closed);
     * false if nothing was earned (then {@code onDone} is not called).
     */
    public static boolean show(Activity activity, List<String> earned, Runnable onDone) {
        if (earned == null || earned.isEmpty() || activity.isFinishing()) return false;
        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.reward_dialog_title)
                .setMessage(TextUtils.join("\n", earned))
                .setCancelable(false)
                .setPositiveButton(R.string.action_done, (d, w) -> {
                    if (onDone != null) onDone.run();
                })
                .show();
        return true;
    }
}
