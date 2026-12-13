package com.example.hobbyverse.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.appcompat.app.AppCompatActivity;

import com.example.hobbyverse.R;
import com.example.hobbyverse.database.DatabaseHelper;
import com.example.hobbyverse.utils.PrefsManager;
import com.example.hobbyverse.utils.RewardManager;

/** Splash screen: logo, name and tagline fade in softly, then routes onward. */
public class SplashActivity extends AppCompatActivity {

    private static final long SPLASH_DELAY_MS = 1800L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable navigateRunnable = this::navigateNext;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        View content = findViewById(R.id.splashContent);
        content.setAlpha(0f);
        content.setTranslationY(24f);
        content.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(700)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.postDelayed(navigateRunnable, SPLASH_DELAY_MS);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(navigateRunnable);
    }

    /** First launch goes to onboarding; afterwards straight to the dashboard. */
    private void navigateNext() {
        // Opening the database here creates the schema on first launch.
        DatabaseHelper.getInstance(this).getWritableDatabase();
        // Keep the stored streak consistent with the session history and today's date.
        new RewardManager(this).refreshStreak();
        Class<?> next = new PrefsManager(this).isOnboardingDone()
                ? HomeActivity.class : OnboardingActivity.class;
        startActivity(new Intent(this, next));
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }
}
