package com.example.hobbyverse.utils;

import android.content.Context;
import android.content.SharedPreferences;

/** Lightweight app settings (not user data; user data lives in SQLite). */
public class PrefsManager {

    private static final String PREFS = "hobbyverse_prefs";
    private static final String KEY_ONBOARDING_DONE = "onboarding_done";
    private static final String KEY_DAILY_GOAL_MIN = "daily_goal_minutes";
    private static final String KEY_NOTIFICATIONS = "notifications_enabled";

    public static final int DEFAULT_DAILY_GOAL_MINUTES = 30;

    private final SharedPreferences prefs;

    public PrefsManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public boolean isOnboardingDone() {
        return prefs.getBoolean(KEY_ONBOARDING_DONE, false);
    }

    public void setOnboardingDone(boolean done) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, done).apply();
    }

    public int getDailyGoalMinutes() {
        return prefs.getInt(KEY_DAILY_GOAL_MIN, DEFAULT_DAILY_GOAL_MINUTES);
    }

    public void setDailyGoalMinutes(int minutes) {
        prefs.edit().putInt(KEY_DAILY_GOAL_MIN, Math.max(1, minutes)).apply();
    }

    public boolean isNotificationsEnabled() {
        return prefs.getBoolean(KEY_NOTIFICATIONS, true);
    }

    public void setNotificationsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS, enabled).apply();
    }
}
