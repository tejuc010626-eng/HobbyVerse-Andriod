package com.example.hobbyverse.activities;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;

import com.example.hobbyverse.R;
import com.example.hobbyverse.database.HobbyDao;
import com.example.hobbyverse.database.RewardDao;
import com.example.hobbyverse.database.SessionDao;
import com.example.hobbyverse.database.UserDao;
import com.example.hobbyverse.models.User;
import com.example.hobbyverse.utils.DateUtils;
import com.example.hobbyverse.utils.ImageUtils;
import com.example.hobbyverse.utils.PrefsManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Profile: photo, name, totals, statistics link, settings and the app's SDG purpose. */
public class ProfileActivity extends BaseNavActivity {

    private static final int MAX_NAME = 30;
    private static final int MIN_GOAL = 5, MAX_GOAL = 600;

    private UserDao userDao;
    private PrefsManager prefs;
    private User user;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickImage =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), this::onPhotoPicked);

    @Override
    protected int getNavItemId() {
        return R.id.nav_profile;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        setupBottomNav();
        setHeader(R.string.title_profile, R.string.subtitle_profile);
        userDao = new UserDao(this);
        prefs = new PrefsManager(this);

        findViewById(R.id.imgAvatar).setOnClickListener(v -> onAvatarClick());
        findViewById(R.id.btnEditName).setOnClickListener(v -> editName());

        setupRow(R.id.rowStatistics, R.drawable.ic_chart, R.string.setting_statistics,
                v -> startActivity(new Intent(this, StatisticsActivity.class)));
        setupRow(R.id.rowDailyGoal, R.drawable.ic_timer, R.string.setting_daily_goal, v -> editDailyGoal());
        setupRow(R.id.rowAbout, R.drawable.ic_logo_leaf, R.string.setting_about, v -> showAbout());
        // The brand mark carries its own colours.
        ((ImageView) findViewById(R.id.rowAbout).findViewById(R.id.imgSetting)).setImageTintList(null);

        MaterialSwitch reminders = findViewById(R.id.switchReminders);
        reminders.setChecked(prefs.isNotificationsEnabled());
        reminders.setOnCheckedChangeListener((b, checked) -> prefs.setNotificationsEnabled(checked));

        ((TextView) findViewById(R.id.tvVersion)).setText(getString(R.string.fmt_version, versionName()));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        user = userDao.get();
        ((TextView) findViewById(R.id.tvProfileName)).setText(user.getName());
        int hobbies = new HobbyDao(this).count();
        ((TextView) findViewById(R.id.tvProfileSince)).setText(
                getResources().getQuantityString(R.plurals.hobbies_tracking, hobbies, hobbies));
        bindAvatar();

        bindStat(R.id.statProfileHobbies, R.drawable.ic_hobbies, R.string.label_total_hobbies, String.valueOf(hobbies));
        bindStat(R.id.statProfileHours, R.drawable.ic_timer, R.string.label_total_hours,
                DateUtils.formatHours(new SessionDao(this).totalSeconds()));
        bindStat(R.id.statProfileAchievements, R.drawable.ic_leaf, R.string.label_achievements,
                String.valueOf(new RewardDao(this).achievementCount()));
        ((TextView) findViewById(R.id.rowDailyGoal).findViewById(R.id.tvSettingValue))
                .setText(getString(R.string.fmt_minutes, prefs.getDailyGoalMinutes()));
    }

    @Override
    protected void onNavReselected() {
        ((NestedScrollView) findViewById(R.id.scrollProfile)).smoothScrollTo(0, 0);
    }

    // ------------------------------------------------------------------ avatar

    private void bindAvatar() {
        ShapeableImageView avatar = findViewById(R.id.imgAvatar);
        avatar.setPadding(0, 0, 0, 0);
        if (ImageUtils.exists(user.getProfileImage())) {
            avatar.setContentPadding(0, 0, 0, 0);
            avatar.setImageTintList(null);
            ImageUtils.load(avatar, user.getProfileImage(), null, 320);
        } else {
            int pad = Math.round(22 * getResources().getDisplayMetrics().density);
            avatar.setTag(R.id.tag_image_path, null);
            avatar.setContentPadding(pad, pad, pad, pad);
            avatar.setScaleType(ImageView.ScaleType.FIT_CENTER);
            avatar.setImageResource(R.drawable.ic_profile);
            avatar.setImageTintList(ContextCompat.getColorStateList(this, R.color.lavender_primary));
        }
    }

    private void onAvatarClick() {
        if (!ImageUtils.exists(user.getProfileImage())) {
            launchPicker();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.profile_photo)
                .setItems(new CharSequence[]{getString(R.string.change_photo), getString(R.string.remove_photo)},
                        (d, which) -> {
                            if (which == 0) {
                                launchPicker();
                            } else {
                                ImageUtils.delete(this, user.getProfileImage());
                                userDao.update(user.getName(), null);
                                refresh();
                            }
                        })
                .show();
    }

    private void launchPicker() {
        pickImage.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private void onPhotoPicked(Uri uri) {
        if (uri == null) return;
        ImageUtils.importImage(this, uri, path -> {
            if (path == null) {
                Toast.makeText(this, R.string.toast_image_failed, Toast.LENGTH_LONG).show();
                return;
            }
            User current = userDao.get();
            String old = current.getProfileImage();
            userDao.update(current.getName(), path);
            if (old != null && !old.equals(path)) ImageUtils.delete(this, old);
            if (!isFinishing() && !isDestroyed()) refresh();
        });
    }

    // ------------------------------------------------------------------ dialogs

    private void editName() {
        showInputDialog(R.string.edit_name_title, R.string.hint_your_name, user.getName(),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS, MAX_NAME, text -> {
                    if (text.isEmpty()) return getString(R.string.err_name_empty);
                    userDao.update(text, user.getProfileImage());
                    refresh();
                    return null;
                });
    }

    private void editDailyGoal() {
        showInputDialog(R.string.daily_goal_title, R.string.hint_daily_goal,
                String.valueOf(prefs.getDailyGoalMinutes()), InputType.TYPE_CLASS_NUMBER, 3, text -> {
                    int minutes;
                    try {
                        minutes = Integer.parseInt(text);
                    } catch (NumberFormatException e) {
                        minutes = -1;
                    }
                    if (minutes < MIN_GOAL || minutes > MAX_GOAL) {
                        return getString(R.string.err_daily_goal, MIN_GOAL, MAX_GOAL);
                    }
                    prefs.setDailyGoalMinutes(minutes);
                    refresh();
                    return null;
                });
    }

    /** Validator returns an error message, or null when the value was accepted and saved. */
    private interface InputHandler {
        String accept(String text);
    }

    private void showInputDialog(@StringRes int title, @StringRes int hint, String value,
                                 int inputType, int maxLength, InputHandler handler) {
        View form = getLayoutInflater().inflate(R.layout.dialog_text_input, null);
        TextInputLayout til = form.findViewById(R.id.tilDialogInput);
        TextInputEditText et = form.findViewById(R.id.etDialogInput);
        til.setHint(hint);
        til.setCounterEnabled(inputType != InputType.TYPE_CLASS_NUMBER);
        til.setCounterMaxLength(maxLength);
        et.setInputType(inputType);
        et.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(maxLength)});
        et.setText(value);
        if (value != null) et.setSelection(et.length());

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setView(form)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_save, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String text = et.getText() == null ? "" : et.getText().toString().trim();
            String error = handler.accept(text);
            if (error == null) dialog.dismiss();
            else til.setError(error);
        }));
        dialog.show();
        et.requestFocus();
    }

    private void showAbout() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.app_name)
                .setMessage(getString(R.string.about_body, versionName()))
                .setPositiveButton(R.string.action_done, null)
                .show();
    }

    // ------------------------------------------------------------------ helpers

    private void setupRow(int id, @DrawableRes int icon, @StringRes int title, View.OnClickListener click) {
        View row = findViewById(id);
        ((ImageView) row.findViewById(R.id.imgSetting)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.tvSettingTitle)).setText(title);
        row.setOnClickListener(click);
    }

    private String versionName() {
        try {
            String v = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            return TextUtils.isEmpty(v) ? "1.0" : v;
        } catch (PackageManager.NameNotFoundException e) {
            return "1.0";
        }
    }
}
