package com.example.hobbyverse.activities;

import android.content.Intent;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.DrawableRes;
import androidx.annotation.IdRes;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;

import com.example.hobbyverse.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Base for the five top-level screens. Switching tabs brings an existing instance to the front
 * (FLAG_ACTIVITY_REORDER_TO_FRONT) instead of stacking duplicates. Back on any tab returns Home;
 * back on Home leaves the app.
 */
public abstract class BaseNavActivity extends AppCompatActivity {

    /** The bottom-nav item that represents this screen. */
    @IdRes
    protected abstract int getNavItemId();

    /** Call after setContentView(). The layout must include @layout/view_bottom_nav. */
    protected void setupBottomNav() {
        BottomNavigationView nav = findViewById(R.id.bottomNav);
        nav.setSelectedItemId(getNavItemId());
        nav.setOnItemSelectedListener(item -> {
            navigateTo(item.getItemId());
            // Keep this screen's own item highlighted; the target screen highlights itself.
            return false;
        });
        nav.setOnItemReselectedListener(item -> onNavReselected());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (getNavItemId() == R.id.nav_home) {
                    finishAffinity();
                } else {
                    navigateTo(R.id.nav_home);
                }
            }
        });
    }

    /** Called when the current tab is tapped again; screens may scroll to top. */
    protected void onNavReselected() {
    }

    /** Fills the shared @layout/view_screen_header. */
    protected void setHeader(@StringRes int title, @StringRes int subtitle) {
        ((TextView) findViewById(R.id.tvScreenTitle)).setText(title);
        ((TextView) findViewById(R.id.tvScreenSubtitle)).setText(subtitle);
    }

    /** Fills the shared @layout/view_empty_state. */
    protected void setEmptyState(@DrawableRes int icon, @StringRes int title, @StringRes int body) {
        ((ImageView) findViewById(R.id.imgEmpty)).setImageResource(icon);
        ((TextView) findViewById(R.id.tvEmptyTitle)).setText(title);
        ((TextView) findViewById(R.id.tvEmptyBody)).setText(body);
    }

    /** Fills a @layout/view_stat_card include. */
    protected void bindStat(@IdRes int cardId, @DrawableRes int icon, @StringRes int label, String value) {
        View card = findViewById(cardId);
        ((ImageView) card.findViewById(R.id.imgStatIcon)).setImageResource(icon);
        ((TextView) card.findViewById(R.id.tvStatLabel)).setText(label);
        ((TextView) card.findViewById(R.id.tvStatValue)).setText(value);
    }

    protected void navigateTo(@IdRes int itemId) {
        if (itemId == getNavItemId()) return;
        Class<?> target = targetFor(itemId);
        if (target == null) return;
        Intent intent = new Intent(this, target);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        startActivity(intent);
        overridePendingTransition(0, 0);
    }

    private static Class<?> targetFor(@IdRes int itemId) {
        if (itemId == R.id.nav_home) return HomeActivity.class;
        if (itemId == R.id.nav_hobbies) return HobbiesActivity.class;
        if (itemId == R.id.nav_journal) return JournalActivity.class;
        if (itemId == R.id.nav_rewards) return RewardsActivity.class;
        if (itemId == R.id.nav_profile) return ProfileActivity.class;
        return null;
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(0, 0);
    }
}
