package com.example.hobbyverse.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;

import com.example.hobbyverse.R;
import com.example.hobbyverse.database.HobbyDao;
import com.example.hobbyverse.database.JournalDao;
import com.example.hobbyverse.database.MilestoneDao;
import com.example.hobbyverse.database.SessionDao;
import com.example.hobbyverse.models.ActivitySession;
import com.example.hobbyverse.models.Hobby;
import com.example.hobbyverse.models.JournalEntry;
import com.example.hobbyverse.models.Milestone;
import com.example.hobbyverse.utils.ChartUtils;
import com.example.hobbyverse.utils.DateUtils;
import com.example.hobbyverse.utils.HobbyActions;
import com.example.hobbyverse.utils.ImageUtils;
import com.example.hobbyverse.utils.MilestoneActions;
import com.example.hobbyverse.utils.StreakCalculator;
import com.github.mikephil.charting.charts.BarChart;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.List;
import java.util.Map;

/** Everything about one hobby; all values are read from SQLite on every resume. */
public class HobbyDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_HOBBY_ID = "hobby_id";

    private long hobbyId;
    private Hobby hobby;
    private boolean showMonth;

    private SessionDao sessionDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_hobby_details);
        hobbyId = getIntent().getLongExtra(EXTRA_HOBBY_ID, -1);
        sessionDao = new SessionDao(this);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnEdit).setOnClickListener(v -> startActivity(
                new Intent(this, AddEditHobbyActivity.class)
                        .putExtra(AddEditHobbyActivity.EXTRA_HOBBY_ID, hobbyId)));
        findViewById(R.id.btnStartSession).setOnClickListener(v -> startActivity(
                new Intent(this, TimerActivity.class).putExtra(TimerActivity.EXTRA_HOBBY_ID, hobbyId)));
        findViewById(R.id.btnAddMilestone).setOnClickListener(v ->
                MilestoneActions.showEditor(this, hobbyId, null, this::refresh));
        findViewById(R.id.btnAddEntry).setOnClickListener(v -> startActivity(
                new Intent(this, AddEditJournalActivity.class)
                        .putExtra(AddEditJournalActivity.EXTRA_HOBBY_ID, hobbyId)));
        findViewById(R.id.btnDelete).setOnClickListener(v -> {
            if (hobby != null) HobbyActions.confirmDelete(this, hobby, this::finish);
        });

        MaterialButtonToggleGroup toggle = findViewById(R.id.toggleRange);
        toggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            showMonth = checkedId == R.id.btnMonth;
            bindChart();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    /** Re-reads the hobby and redraws every section. */
    private void refresh() {
        hobby = new HobbyDao(this).getById(hobbyId);
        if (hobby == null) {
            Toast.makeText(this, R.string.hobby_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        bindHeader();
        bindOverview();
        bindChart();
        bindLearning();
        bindPhotos();
        bindSessions();
    }

    // ------------------------------------------------------------------ A. header

    private void bindHeader() {
        ImageUtils.load(findViewById(R.id.imgHeader), hobby.getCoverImage(), hobby.getCategory(), 1080);
        ((TextView) findViewById(R.id.tvCategoryBadge)).setText(hobby.getCategory());
        ((TextView) findViewById(R.id.tvName)).setText(hobby.getName());
        ((TextView) findViewById(R.id.tvSince)).setText(
                getString(R.string.label_since, DateUtils.formatDisplay(hobby.getStartDate())));
        TextView tvDescription = findViewById(R.id.tvDescription);
        if (TextUtils.isEmpty(hobby.getDescription())) {
            tvDescription.setVisibility(View.GONE);
        } else {
            tvDescription.setVisibility(View.VISIBLE);
            tvDescription.setText(hobby.getDescription());
        }
    }

    // ------------------------------------------------------------------ B. overview

    private void bindOverview() {
        StreakCalculator.Result streak = StreakCalculator.compute(
                sessionDao.activeDates(hobbyId), DateUtils.today());

        setMini(R.id.ovHours, DateUtils.formatHours(hobby.getTotalSeconds()), R.string.ov_hours);
        setMini(R.id.ovWeek, DateUtils.formatDuration(hobby.getWeekSeconds()), R.string.ov_week);
        setMini(R.id.ovStreak, String.valueOf(streak.current), R.string.ov_streak);
        setMini(R.id.ovMilestones, hobby.getMilestonesCompleted() + "/" + hobby.getMilestonesTotal(),
                R.string.ov_milestones);

        LinearProgressIndicator bar = findViewById(R.id.progressWeeklyGoal);
        TextView label = findViewById(R.id.tvWeeklyProgress);
        if (hobby.getWeeklyGoalMinutes() > 0) {
            bar.setVisibility(View.VISIBLE);
            bar.setProgressCompat(hobby.getWeeklyGoalPercent(), true);
            label.setText(getString(R.string.fmt_weekly_progress, hobby.getWeeklyGoalPercent(),
                    DateUtils.formatHours(hobby.getWeekSeconds()),
                    DateUtils.formatHours(hobby.getWeeklyGoalMinutes() * 60L)));
        } else {
            bar.setVisibility(View.GONE);
            label.setText(R.string.weekly_no_goal);
        }
    }

    private void setMini(int includeId, String value, @StringRes int label) {
        View v = findViewById(includeId);
        ((TextView) v.findViewById(R.id.tvMiniValue)).setText(value);
        ((TextView) v.findViewById(R.id.tvMiniLabel)).setText(label);
    }

    // ------------------------------------------------------------------ C. time

    private void bindChart() {
        if (hobby == null) return;
        BarChart chart = findViewById(R.id.chartTime);
        String today = DateUtils.today();
        String start, end;
        String[] labels;
        if (showMonth) {
            start = DateUtils.startOfMonth(today);
            end = DateUtils.endOfMonth(today);
            int days = DateUtils.daysBetween(start, end) + 1;
            labels = new String[days];
            for (int i = 0; i < days; i++) {
                int day = i + 1;
                labels[i] = (day == 1 || day % 5 == 0) ? String.valueOf(day) : "";
            }
        } else {
            start = DateUtils.startOfWeek(today);
            end = DateUtils.endOfWeek(today);
            labels = getResources().getStringArray(R.array.weekday_initials);
        }

        Map<String, Long> byDate = sessionDao.secondsByDate(start, end, hobbyId);
        float[] hours = new float[labels.length];
        for (int i = 0; i < labels.length; i++) {
            Long secs = byDate.get(DateUtils.addDays(start, i));
            hours[i] = secs == null ? 0f : secs / 3600f;
        }
        ChartUtils.showBars(chart, labels, hours, DateUtils.daysBetween(start, today));

        long total = sessionDao.secondsBetween(start, end, hobbyId);
        ((TextView) findViewById(R.id.tvChartSummary)).setText(getString(
                showMonth ? R.string.fmt_summary_month : R.string.fmt_summary_week,
                DateUtils.formatDuration(total), hobby.getSessionCount()));
    }

    // ------------------------------------------------------------------ D. learning

    private void bindLearning() {
        int percent = hobby.getProgressPercent();
        ((CircularProgressIndicator) findViewById(R.id.progressLearning)).setProgressCompat(percent, true);
        ((TextView) findViewById(R.id.tvLearningPercent)).setText(getString(R.string.fmt_percent, percent));

        TextView goal = findViewById(R.id.tvLearningGoal);
        if (TextUtils.isEmpty(hobby.getLearningGoal())) {
            goal.setText(R.string.learning_goal_none);
            goal.setTextColor(ContextCompat.getColor(this, R.color.secondary_text));
        } else {
            goal.setText(hobby.getLearningGoal());
            goal.setTextColor(ContextCompat.getColor(this, R.color.charcoal_text));
        }
        int done = hobby.getMilestonesCompleted();
        ((TextView) findViewById(R.id.tvMilestoneCounts)).setText(
                getString(R.string.fmt_milestone_counts, done, hobby.getMilestonesTotal() - done));

        LinearLayout container = findViewById(R.id.containerMilestones);
        container.removeAllViews();
        List<Milestone> milestones = new MilestoneDao(this).getAll(hobbyId);
        if (milestones.isEmpty()) {
            container.addView(emptyText(R.string.no_milestones, 0));
            return;
        }
        LayoutInflater inflater = LayoutInflater.from(this);
        for (Milestone m : milestones) {
            View row = inflater.inflate(R.layout.item_milestone_row, container, false);
            ImageView state = row.findViewById(R.id.imgMilestoneState);
            TextView meta = row.findViewById(R.id.tvMilestoneMeta);
            ((TextView) row.findViewById(R.id.tvMilestoneTitle)).setText(m.getTitle());
            TextView desc = row.findViewById(R.id.tvMilestoneDescription);
            desc.setVisibility(TextUtils.isEmpty(m.getDescription()) ? View.GONE : View.VISIBLE);
            desc.setText(m.getDescription());
            state.setOnClickListener(v -> MilestoneActions.toggle(this, m, this::refresh));
            row.setOnClickListener(v -> MilestoneActions.toggle(this, m, this::refresh));
            View more = row.findViewById(R.id.btnMilestoneMore);
            more.setOnClickListener(v -> showMilestoneMenu(more, m));
            row.setOnLongClickListener(v -> {
                showMilestoneMenu(more, m);
                return true;
            });
            state.setContentDescription(getString(m.isCompleted()
                    ? R.string.cd_mark_pending : R.string.cd_mark_complete));
            if (m.isCompleted()) {
                state.setImageResource(R.drawable.ic_check_circle);
                state.setImageTintList(null);
                meta.setText(getString(R.string.fmt_milestone_done, DateUtils.formatDisplay(m.getCompletionDate())));
                meta.setTextColor(ContextCompat.getColor(this, R.color.green_muted));
            } else {
                meta.setText(R.string.milestone_pending);
            }
            container.addView(row);
        }
    }

    private void showMilestoneMenu(View anchor, Milestone m) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(0, 1, 0, m.isCompleted() ? R.string.action_mark_pending : R.string.action_mark_complete);
        menu.getMenu().add(0, 2, 1, R.string.menu_edit);
        menu.getMenu().add(0, 3, 2, R.string.action_delete);
        menu.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1:
                    MilestoneActions.toggle(this, m, this::refresh);
                    return true;
                case 2:
                    MilestoneActions.showEditor(this, hobbyId, m, this::refresh);
                    return true;
                case 3:
                    MilestoneActions.confirmDelete(this, m, this::refresh);
                    return true;
                default:
                    return false;
            }
        });
        menu.show();
    }

    // ------------------------------------------------------------------ E. recent activity

    private void bindPhotos() {
        LinearLayout container = findViewById(R.id.containerPhotos);
        container.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        int count = 0;
        for (JournalEntry e : new JournalDao(this).getAll(hobbyId)) {
            if (TextUtils.isEmpty(e.getImagePath())) continue;
            View thumb = inflater.inflate(R.layout.item_photo_thumb, container, false);
            ImageUtils.load(thumb.findViewById(R.id.imgThumb), e.getImagePath(), hobby.getCategory(), 360);
            ((TextView) thumb.findViewById(R.id.tvThumbTitle)).setText(e.getTitle());
            ((TextView) thumb.findViewById(R.id.tvThumbDate)).setText(DateUtils.formatShort(e.getEntryDate()));
            thumb.setOnClickListener(v -> startActivity(new Intent(this, JournalDetailActivity.class)
                    .putExtra(JournalDetailActivity.EXTRA_ENTRY_ID, e.getId())));
            container.addView(thumb);
            if (++count == 12) break;
        }
        findViewById(R.id.tvNoPhotos).setVisibility(count == 0 ? View.VISIBLE : View.GONE);
        findViewById(R.id.scrollPhotos).setVisibility(count == 0 ? View.GONE : View.VISIBLE);
    }

    private void bindSessions() {
        LinearLayout container = findViewById(R.id.containerSessions);
        container.removeAllViews();
        List<ActivitySession> sessions = sessionDao.getForHobby(hobbyId, 5);
        if (sessions.isEmpty()) {
            container.addView(emptyText(R.string.no_sessions, getResources().getDimensionPixelSize(R.dimen.space_l)));
            return;
        }
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < sessions.size(); i++) {
            ActivitySession s = sessions.get(i);
            if (i > 0) container.addView(divider());
            View row = inflater.inflate(R.layout.item_session_row, container, false);
            ((TextView) row.findViewById(R.id.tvSessionDate)).setText(DateUtils.formatDisplay(s.getSessionDate()));
            ((TextView) row.findViewById(R.id.tvSessionDuration)).setText(DateUtils.formatDuration(s.getDurationSeconds()));
            ((TextView) row.findViewById(R.id.tvSessionNotes)).setText(
                    TextUtils.isEmpty(s.getNotes()) ? getString(R.string.no_notes) : s.getNotes());
            container.addView(row);
        }
    }

    // ------------------------------------------------------------------ helpers

    private TextView emptyText(@StringRes int text, int verticalPadding) {
        TextView tv = new TextView(this);
        TextViewCompat.setTextAppearance(tv, R.style.Text_HV_Body);
        tv.setTextColor(ContextCompat.getColor(this, R.color.secondary_text));
        tv.setText(text);
        tv.setPadding(0, verticalPadding, 0, verticalPadding);
        return tv;
    }

    private View divider() {
        View v = new View(this);
        v.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                Math.max(1, Math.round(getResources().getDisplayMetrics().density))));
        v.setBackgroundColor(ContextCompat.getColor(this, R.color.divider));
        return v;
    }
}
