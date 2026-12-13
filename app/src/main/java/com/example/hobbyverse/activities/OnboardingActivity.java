package com.example.hobbyverse.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;

import com.example.hobbyverse.R;
import com.example.hobbyverse.database.UserDao;
import com.example.hobbyverse.utils.PrefsManager;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Single-page introduction. Optionally captures the user's name, then opens the dashboard. */
public class OnboardingActivity extends AppCompatActivity {

    private static final int MAX_NAME = 30;

    private TextInputLayout tilName;
    private TextInputEditText etName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);

        bindFeature(R.id.featureTrack, R.drawable.ic_timer,
                R.string.onb_feature_track_title, R.string.onb_feature_track_body);
        bindFeature(R.id.featureJournal, R.drawable.ic_journal,
                R.string.onb_feature_journal_title, R.string.onb_feature_journal_body);
        bindFeature(R.id.featureRewards, R.drawable.ic_leaf,
                R.string.onb_feature_rewards_title, R.string.onb_feature_rewards_body);

        tilName = findViewById(R.id.tilName);
        etName = findViewById(R.id.etName);

        findViewById(R.id.btnGetStarted).setOnClickListener(v -> finishOnboarding());
    }

    private void bindFeature(int rowId, @DrawableRes int icon, @StringRes int title, @StringRes int body) {
        View row = findViewById(rowId);
        ((ImageView) row.findViewById(R.id.imgFeature)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.tvFeatureTitle)).setText(title);
        ((TextView) row.findViewById(R.id.tvFeatureBody)).setText(body);
    }

    private void finishOnboarding() {
        Editable text = etName.getText();
        String name = text == null ? "" : text.toString().trim();
        if (name.length() > MAX_NAME) {
            tilName.setError(getString(R.string.onb_name_too_long));
            return;
        }
        tilName.setError(null);

        UserDao userDao = new UserDao(this);
        userDao.update(name, userDao.get().getProfileImage());
        new PrefsManager(this).setOnboardingDone(true);

        Intent intent = new Intent(this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
