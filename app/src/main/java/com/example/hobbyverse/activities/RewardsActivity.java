package com.example.hobbyverse.activities;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.widget.NestedScrollView;
import androidx.core.widget.TextViewCompat;

import com.example.hobbyverse.R;
import com.example.hobbyverse.database.RewardDao;
import com.example.hobbyverse.database.SessionDao;
import com.example.hobbyverse.database.StreakDao;
import com.example.hobbyverse.models.Reward;
import com.example.hobbyverse.models.Streak;
import com.example.hobbyverse.utils.DateUtils;
import com.example.hobbyverse.utils.RewardManager;
import com.example.hobbyverse.utils.RewardManager.Achievement;
import com.example.hobbyverse.utils.RewardManager.Leaf;
import com.example.hobbyverse.utils.RewardNotice;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Rewards dashboard: points, streaks, streak leaves, badges and points history. */
public class RewardsActivity extends BaseNavActivity {

    private static final int HISTORY_LIMIT = 15;

    private RewardManager rewardManager;
    private RewardDao rewardDao;

    @Override
    protected int getNavItemId() {
        return R.id.nav_rewards;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_rewards);
        setupBottomNav();
        setHeader(R.string.title_rewards, R.string.subtitle_rewards);
        rewardManager = new RewardManager(this);
        rewardDao = new RewardDao(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Bring the stored streak and achievements up to date before showing them.
        Streak streak = rewardManager.refreshStreak();
        List<String> newlyEarned = rewardManager.checkAchievements();

        // Event key -> date earned, for leaves and badges.
        Map<String, String> earned = new HashMap<>();
        for (Reward r : rewardDao.getAll(null)) earned.put(r.getEventKey(), r.getAchievementDate());

        bindSummary(earned);
        bindStreak(streak);
        bindLeaves(earned);
        bindBadges(earned);
        bindHistory();

        RewardNotice.show(this, newlyEarned, null);
    }

    @Override
    protected void onNavReselected() {
        ((NestedScrollView) findViewById(R.id.scrollRewards)).smoothScrollTo(0, 0);
    }

    // ------------------------------------------------------------------ A + B

    private void bindSummary(Map<String, String> earned) {
        ((TextView) findViewById(R.id.tvTotalPoints)).setText(String.valueOf(rewardDao.totalPoints()));
        int leaves = 0, badges = 0;
        for (Leaf l : Leaf.values()) if (earned.containsKey(l.eventKey())) leaves++;
        for (Achievement a : Achievement.values()) if (earned.containsKey(a.eventKey())) badges++;
        ((TextView) findViewById(R.id.tvAwardsSummary)).setText(getString(R.string.fmt_awards_summary,
                leaves, Leaf.values().length, badges, Achievement.values().length));
    }

    private void bindStreak(Streak streak) {
        int current = new StreakDao(this).getEffectiveCurrentStreak();
        ((TextView) findViewById(R.id.tvCurrentStreak)).setText(
                getResources().getQuantityString(R.plurals.days_count, current, current));
        ((TextView) findViewById(R.id.tvLongestStreak)).setText(
                getResources().getQuantityString(R.plurals.days_count, streak.getLongestStreak(), streak.getLongestStreak()));

        TextView hint = findViewById(R.id.tvStreakHint);
        String last = streak.getLastActiveDate();
        if (last == null) {
            hint.setText(R.string.streak_hint_none);
        } else {
            int gap = DateUtils.daysBetween(last, DateUtils.today());
            if (gap == 0) {
                hint.setText(getString(R.string.streak_hint_today, current + 1));
            } else if (gap == 1) {
                hint.setText(getResources().getQuantityString(R.plurals.streak_hint_keep, current, current));
            } else {
                hint.setText(R.string.streak_hint_restart);
            }
        }
    }

    // ------------------------------------------------------------------ C. leaves

    private void bindLeaves(Map<String, String> earned) {
        LinearLayout container = findViewById(R.id.containerLeaves);
        container.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        Leaf next = null;
        for (Leaf leaf : Leaf.values()) {
            boolean collected = earned.containsKey(leaf.eventKey());
            if (!collected && next == null) next = leaf;
            View v = inflater.inflate(R.layout.view_leaf_medal, container, false);
            View circle = v.findViewById(R.id.leafCircle);
            ImageView img = v.findViewById(R.id.imgLeaf);
            TextView name = v.findViewById(R.id.tvLeafName);
            if (collected) {
                circle.setBackgroundResource(R.drawable.bg_icon_circle);
                ViewCompat.setBackgroundTintList(circle, colorList(leafColor(leaf)));
                img.setImageResource(R.drawable.ic_leaf_filled);
                img.setImageTintList(colorList(R.color.white));
                name.setTextColor(ContextCompat.getColor(this, R.color.charcoal_text));
            } else {
                circle.setBackgroundResource(R.drawable.bg_circle_locked);
                img.setImageResource(R.drawable.ic_leaf);
                img.setImageTintList(colorList(R.color.lilac_muted));
                name.setTextColor(ContextCompat.getColor(this, R.color.secondary_text));
            }
            name.setText(leaf.title);
            ((TextView) v.findViewById(R.id.tvLeafDays)).setText(
                    getResources().getQuantityString(R.plurals.days_count, leaf.days, leaf.days));
            v.setContentDescription(getString(collected ? R.string.cd_leaf_collected : R.string.cd_leaf_locked,
                    leaf.title, leaf.days));
            container.addView(v);
        }

        TextView tvNext = findViewById(R.id.tvNextLeaf);
        LinearProgressIndicator bar = findViewById(R.id.progressNextLeaf);
        if (next == null) {
            tvNext.setText(R.string.leaves_all_collected);
            bar.setVisibility(View.GONE);
            return;
        }
        int current = new StreakDao(this).getEffectiveCurrentStreak();
        int remaining = Math.max(1, next.days - current);
        tvNext.setText(getResources().getQuantityString(R.plurals.next_leaf, remaining, next.title, remaining));
        bar.setVisibility(View.VISIBLE);
        bar.setProgressCompat(Math.min(100, current * 100 / next.days), true);
    }

    @ColorRes
    private static int leafColor(Leaf leaf) {
        switch (leaf) {
            case BRONZE:
                return R.color.leaf_bronze;
            case SILVER:
                return R.color.leaf_silver;
            case INDIGO:
                return R.color.leaf_indigo;
            case GOLDEN:
                return R.color.leaf_golden;
            default:
                return R.color.leaf_first;
        }
    }

    // ------------------------------------------------------------------ D + E. badges

    private void bindBadges(Map<String, String> earned) {
        LinearLayout container = findViewById(R.id.containerBadges);
        container.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        long totalSeconds = new SessionDao(this).totalSeconds();
        int gap = getResources().getDimensionPixelSize(R.dimen.space_m);

        Achievement next = null;
        float nextFraction = -1f;
        int unlocked = 0;
        LinearLayout row = null;
        Achievement[] all = Achievement.values();
        for (int i = 0; i < all.length; i++) {
            Achievement a = all[i];
            String date = earned.get(a.eventKey());
            boolean isUnlocked = date != null;
            if (isUnlocked) unlocked++;
            float fraction = Math.min(1f, fraction(a, totalSeconds));
            if (!isUnlocked && fraction > nextFraction) {
                next = a;
                nextFraction = fraction;
            }

            if (i % 2 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setBaselineAligned(false);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                if (i > 0) lp.topMargin = gap;
                container.addView(row, lp);
            }
            View card = inflater.inflate(R.layout.item_badge, row, false);
            LinearLayout.LayoutParams cardLp = (LinearLayout.LayoutParams) card.getLayoutParams();
            if (i % 2 == 0) cardLp.setMarginEnd(gap / 2);
            else cardLp.setMarginStart(gap / 2);
            bindBadgeCard(card, a, date, fraction, totalSeconds);
            row.addView(card);
        }
        ((TextView) findViewById(R.id.tvBadgeCount)).setText(
                getString(R.string.fmt_badge_count, unlocked, all.length));

        View nextCard = findViewById(R.id.cardNextBadge);
        if (next == null) {
            nextCard.setVisibility(View.GONE);
            return;
        }
        nextCard.setVisibility(View.VISIBLE);
        ((ImageView) findViewById(R.id.imgNextBadge)).setImageResource(badgeIcon(next));
        ((TextView) findViewById(R.id.tvNextBadgeTitle)).setText(next.title);
        ((TextView) findViewById(R.id.tvNextBadgeProgress)).setText(progressText(next, totalSeconds));
        ((LinearProgressIndicator) findViewById(R.id.progressNextBadge))
                .setProgressCompat(Math.round(nextFraction * 100), true);
    }

    private void bindBadgeCard(View card, Achievement a, String date, float fraction, long totalSeconds) {
        View circle = card.findViewById(R.id.badgeCircle);
        ImageView img = card.findViewById(R.id.imgBadge);
        TextView title = card.findViewById(R.id.tvBadgeTitle);
        TextView state = card.findViewById(R.id.tvBadgeState);
        LinearProgressIndicator bar = card.findViewById(R.id.progressBadge);
        title.setText(a.title);
        ((TextView) card.findViewById(R.id.tvBadgeDescription)).setText(a.description);

        if (date != null) {
            circle.setBackgroundResource(R.drawable.bg_icon_circle);
            ViewCompat.setBackgroundTintList(circle, colorList(R.color.lavender_primary));
            img.setImageResource(badgeIcon(a));
            img.setImageTintList(colorList(R.color.white));
            title.setTextColor(ContextCompat.getColor(this, R.color.charcoal_text));
            bar.setVisibility(View.GONE);
            state.setText(getString(R.string.fmt_badge_earned, DateUtils.formatDisplay(date)));
            state.setTextColor(ContextCompat.getColor(this, R.color.green_dark));
            card.setContentDescription(getString(R.string.cd_badge_unlocked, a.title));
        } else {
            circle.setBackgroundResource(R.drawable.bg_circle_locked);
            img.setImageResource(R.drawable.ic_lock);
            img.setImageTintList(colorList(R.color.lilac_muted));
            title.setTextColor(ContextCompat.getColor(this, R.color.secondary_text));
            bar.setVisibility(View.VISIBLE);
            bar.setProgressCompat(Math.round(fraction * 100), false);
            state.setText(progressText(a, totalSeconds));
            state.setTextColor(ContextCompat.getColor(this, R.color.secondary_text));
            card.setContentDescription(getString(R.string.cd_badge_locked, a.title, progressText(a, totalSeconds)));
        }
    }

    /** Progress towards a badge, 0..1. Hours use exact seconds so the bar moves before a full hour. */
    private float fraction(Achievement a, long totalSeconds) {
        if (a.metric == RewardManager.Metric.HOURS) return totalSeconds / (a.target * 3600f);
        return rewardManager.progress(a.metric) / (float) a.target;
    }

    private String progressText(Achievement a, long totalSeconds) {
        if (a.metric == RewardManager.Metric.HOURS) {
            return getString(R.string.fmt_progress_hours,
                    DateUtils.formatHours(Math.min(totalSeconds, a.target * 3600L)), a.target);
        }
        int value = Math.min(rewardManager.progress(a.metric), a.target);
        return getString(R.string.fmt_progress_count, value, a.target);
    }

    @DrawableRes
    private static int badgeIcon(Achievement a) {
        switch (a) {
            case FIRST_SESSION:
                return R.drawable.ic_timer;
            case FIVE_HOURS:
                return R.drawable.ic_chart;
            case TEN_SESSIONS:
                return R.drawable.ic_calendar;
            case FIRST_MILESTONE:
                return R.drawable.ic_flag;
            case SEVEN_DAY_STREAK:
                return R.drawable.ic_leaf;
            default:
                return R.drawable.ic_journal;
        }
    }

    // ------------------------------------------------------------------ F. history

    private void bindHistory() {
        LinearLayout container = findViewById(R.id.containerPoints);
        container.removeAllViews();
        List<Reward> points = rewardDao.getAll(Reward.TYPE_POINTS);
        if (points.isEmpty()) {
            TextView empty = new TextView(this);
            TextViewCompat.setTextAppearance(empty, R.style.Text_HV_Body);
            empty.setTextColor(ContextCompat.getColor(this, R.color.secondary_text));
            empty.setText(R.string.points_history_empty);
            int pad = getResources().getDimensionPixelSize(R.dimen.space_l);
            empty.setPadding(0, pad, 0, pad);
            container.addView(empty);
            return;
        }
        LayoutInflater inflater = LayoutInflater.from(this);
        int count = Math.min(points.size(), HISTORY_LIMIT);
        for (int i = 0; i < count; i++) {
            Reward r = points.get(i);
            if (i > 0) {
                View divider = new View(this);
                divider.setBackgroundColor(ContextCompat.getColor(this, R.color.divider));
                container.addView(divider, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        Math.max(1, Math.round(getResources().getDisplayMetrics().density))));
            }
            View row = inflater.inflate(R.layout.item_points_row, container, false);
            ((TextView) row.findViewById(R.id.tvPointsName)).setText(r.getName());
            ((TextView) row.findViewById(R.id.tvPointsDate)).setText(DateUtils.formatDisplay(r.getAchievementDate()));
            ((TextView) row.findViewById(R.id.tvPointsValue)).setText(getString(R.string.fmt_points_plus, r.getPoints()));
            container.addView(row);
        }
    }

    private ColorStateList colorList(@ColorRes int color) {
        return ColorStateList.valueOf(ContextCompat.getColor(this, color));
    }
}
