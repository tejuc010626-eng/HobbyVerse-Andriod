package com.example.hobbyverse.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hobbyverse.R;
import com.example.hobbyverse.adapters.JourneyAdapter;
import com.example.hobbyverse.database.HobbyDao;
import com.example.hobbyverse.database.JournalDao;
import com.example.hobbyverse.database.RewardDao;
import com.example.hobbyverse.database.SessionDao;
import com.example.hobbyverse.database.StreakDao;
import com.example.hobbyverse.database.UserDao;
import com.example.hobbyverse.models.Hobby;
import com.example.hobbyverse.models.JournalEntry;
import com.example.hobbyverse.utils.ChartUtils;
import com.example.hobbyverse.utils.DateUtils;
import com.example.hobbyverse.utils.ImageUtils;
import com.example.hobbyverse.utils.TimerStore;
import com.github.mikephil.charting.charts.BarChart;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.List;
import java.util.Map;

/** Dashboard. Every figure is read from SQLite each time the screen resumes. */
public class HomeActivity extends BaseNavActivity implements JourneyAdapter.Listener {

    private TextView tvDate, tvGreeting, tvUserName, tvActiveClock;
    private View cardActiveSession;
    private JourneyAdapter journeyAdapter;
    private TimerStore timer;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable clockTicker = new Runnable() {
        @Override
        public void run() {
            tvActiveClock.setText(DateUtils.formatClock(timer.getElapsedMs(System.currentTimeMillis())));
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected int getNavItemId() {
        return R.id.nav_home;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);
        setupBottomNav();
        timer = new TimerStore(this);

        tvDate = findViewById(R.id.tvDate);
        tvGreeting = findViewById(R.id.tvGreeting);
        tvUserName = findViewById(R.id.tvUserName);
        tvActiveClock = findViewById(R.id.tvActiveClock);
        cardActiveSession = findViewById(R.id.cardActiveSession);

        RecyclerView rvJourney = findViewById(R.id.rvJourney);
        rvJourney.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        journeyAdapter = new JourneyAdapter(this);
        rvJourney.setAdapter(journeyAdapter);

        findViewById(R.id.imgProfile).setOnClickListener(v -> navigateTo(R.id.nav_profile));
        findViewById(R.id.rowWeekHeader).setOnClickListener(v -> startActivity(new Intent(this, StatisticsActivity.class)));
        cardActiveSession.setOnClickListener(v -> startActivity(new Intent(this, TimerActivity.class)));

        setupQuickAction(R.id.qaAddHobby, R.drawable.ic_plus, R.string.qa_add_hobby,
                v -> startActivity(new Intent(this, AddEditHobbyActivity.class)));
        setupQuickAction(R.id.qaStartSession, R.drawable.ic_timer, R.string.qa_start_session,
                v -> startActivity(new Intent(this, TimerActivity.class)));
        setupQuickAction(R.id.qaAddProgress, R.drawable.ic_image_add, R.string.qa_add_progress,
                v -> startActivity(new Intent(this, AddEditJournalActivity.class)));
        setupQuickAction(R.id.qaRewards, R.drawable.ic_leaf, R.string.qa_rewards,
                v -> navigateTo(R.id.nav_rewards));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(clockTicker);
    }

    @Override
    protected void onNavReselected() {
        ((NestedScrollView) findViewById(R.id.scrollHome)).smoothScrollTo(0, 0);
    }

    private void refresh() {
        HobbyDao hobbyDao = new HobbyDao(this);
        SessionDao sessionDao = new SessionDao(this);

        // A. Greeting
        tvDate.setText(DateUtils.formatHeaderDate());
        tvGreeting.setText(getString(R.string.greeting_format, DateUtils.greeting()));
        tvUserName.setText(new UserDao(this).get().getName());

        bindActiveSession(hobbyDao);

        // B. Statistics
        bindStat(R.id.statHobbies, R.drawable.ic_hobbies, R.string.stat_hobbies,
                String.valueOf(hobbyDao.count()));
        bindStat(R.id.statHours, R.drawable.ic_timer, R.string.stat_hours,
                DateUtils.formatHours(sessionDao.totalSeconds()));
        bindStat(R.id.statStreak, R.drawable.ic_leaf, R.string.stat_streak,
                String.valueOf(new StreakDao(this).getEffectiveCurrentStreak()));
        bindStat(R.id.statPoints, R.drawable.ic_flag, R.string.stat_points,
                String.valueOf(new RewardDao(this).totalPoints()));

        bindWeek(sessionDao, hobbyDao);
        bindJourney(hobbyDao);
        bindMemories();
    }

    private void bindActiveSession(HobbyDao hobbyDao) {
        handler.removeCallbacks(clockTicker);
        Hobby active = timer.isActive() ? hobbyDao.getById(timer.getHobbyId()) : null;
        if (active == null) {
            cardActiveSession.setVisibility(View.GONE);
            return;
        }
        cardActiveSession.setVisibility(View.VISIBLE);
        TimerStore.State state = timer.getState();
        ((TextView) findViewById(R.id.tvActiveLabel)).setText(
                state == TimerStore.State.RUNNING ? R.string.active_running
                        : state == TimerStore.State.PAUSED ? R.string.active_paused : R.string.active_stopped);
        ((TextView) findViewById(R.id.tvActiveHobby)).setText(active.getName());
        handler.post(clockTicker);
    }

    private void bindWeek(SessionDao sessionDao, HobbyDao hobbyDao) {
        String today = DateUtils.today();
        String start = DateUtils.startOfWeek(today);
        String end = DateUtils.endOfWeek(today);
        String[] labels = getResources().getStringArray(R.array.weekday_initials);
        Map<String, Long> byDate = sessionDao.secondsByDate(start, end, 0);
        float[] hours = new float[7];
        for (int i = 0; i < 7; i++) {
            Long s = byDate.get(DateUtils.addDays(start, i));
            hours[i] = s == null ? 0f : s / 3600f;
        }
        ChartUtils.showBars((BarChart) findViewById(R.id.chartWeek), labels, hours,
                DateUtils.daysBetween(start, today));

        long weekSeconds = sessionDao.secondsBetween(start, end, 0);
        ((TextView) findViewById(R.id.tvWeekTotal)).setText(
                getString(R.string.fmt_week_total, DateUtils.formatDuration(weekSeconds)));

        int goalMinutes = hobbyDao.totalWeeklyGoalMinutes();
        LinearProgressIndicator bar = findViewById(R.id.progressWeekGoal);
        TextView tvGoal = findViewById(R.id.tvWeekGoal);
        if (goalMinutes > 0) {
            int pct = (int) Math.min(100, Math.round(weekSeconds / 60.0 * 100.0 / goalMinutes));
            bar.setVisibility(View.VISIBLE);
            bar.setProgressCompat(pct, true);
            tvGoal.setText(getString(R.string.fmt_week_goal, pct,
                    DateUtils.formatHours(goalMinutes * 60L)));
        } else {
            bar.setVisibility(View.GONE);
            tvGoal.setText(R.string.week_goal_none);
        }
    }

    private void bindJourney(HobbyDao hobbyDao) {
        List<Hobby> list = hobbyDao.getRecentlyPractised(8);
        if (list.isEmpty()) {
            list = hobbyDao.getAll();   // nothing practised yet: invite them to start
            if (list.size() > 8) list = list.subList(0, 8);
        }
        journeyAdapter.submit(list);
        findViewById(R.id.rvJourney).setVisibility(list.isEmpty() ? View.GONE : View.VISIBLE);
        findViewById(R.id.tvJourneyEmpty).setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void bindMemories() {
        LinearLayout container = findViewById(R.id.containerMemories);
        container.removeAllViews();
        List<JournalEntry> entries = new JournalDao(this).getRecentWithPhotos(10);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (JournalEntry e : entries) {
            View thumb = inflater.inflate(R.layout.item_photo_thumb, container, false);
            ImageUtils.load(thumb.findViewById(R.id.imgThumb), e.getImagePath(), e.getHobbyCategory(), 360);
            ((TextView) thumb.findViewById(R.id.tvThumbTitle)).setText(e.getHobbyName());
            ((TextView) thumb.findViewById(R.id.tvThumbDate)).setText(DateUtils.formatShort(e.getEntryDate()));
            thumb.setOnClickListener(v -> startActivity(new Intent(this, JournalDetailActivity.class)
                    .putExtra(JournalDetailActivity.EXTRA_ENTRY_ID, e.getId())));
            container.addView(thumb);
        }
        findViewById(R.id.scrollMemories).setVisibility(entries.isEmpty() ? View.GONE : View.VISIBLE);
        findViewById(R.id.tvMemoriesEmpty).setVisibility(entries.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void setupQuickAction(int includeId, @DrawableRes int icon, @StringRes int label,
                                  View.OnClickListener action) {
        View tile = findViewById(includeId);
        ((ImageView) tile.findViewById(R.id.imgAction)).setImageResource(icon);
        ((TextView) tile.findViewById(R.id.tvAction)).setText(label);
        tile.setOnClickListener(action);
    }

    // ---- JourneyAdapter.Listener

    @Override
    public void onOpen(Hobby hobby) {
        startActivity(new Intent(this, HobbyDetailsActivity.class)
                .putExtra(HobbyDetailsActivity.EXTRA_HOBBY_ID, hobby.getId()));
    }

    @Override
    public void onContinue(Hobby hobby) {
        startActivity(new Intent(this, TimerActivity.class)
                .putExtra(TimerActivity.EXTRA_HOBBY_ID, hobby.getId()));
    }
}
