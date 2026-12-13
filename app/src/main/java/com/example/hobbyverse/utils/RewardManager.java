package com.example.hobbyverse.utils;

import android.content.Context;

import com.example.hobbyverse.R;
import com.example.hobbyverse.database.HobbyDao;
import com.example.hobbyverse.database.JournalDao;
import com.example.hobbyverse.database.MilestoneDao;
import com.example.hobbyverse.database.RewardDao;
import com.example.hobbyverse.database.SessionDao;
import com.example.hobbyverse.database.StreakDao;
import com.example.hobbyverse.models.Hobby;
import com.example.hobbyverse.models.Reward;
import com.example.hobbyverse.models.Streak;

import java.util.ArrayList;
import java.util.List;

/**
 * The gamification rules. Every grant goes through {@link RewardDao#award} with a unique
 * event key, so repeating an action (or re-running a check) can never pay out twice.
 *
 * Points: session 10, daily goal 5, weekly hobby goal 25, milestone 20.
 * Leaves: streak of 1 / 3 / 7 / 14 / 30 days. Badges: see {@link Achievement}.
 */
public class RewardManager {

    public static final int POINTS_SESSION = 10;
    public static final int POINTS_DAILY_GOAL = 5;
    public static final int POINTS_WEEKLY_GOAL = 25;
    public static final int POINTS_MILESTONE = 20;

    /** Streak leaves, in order. */
    public enum Leaf {
        FIRST_STEP("First Step", 1),
        BRONZE("Bronze Leaf", 3),
        SILVER("Silver Leaf", 7),
        INDIGO("Indigo Leaf", 14),
        GOLDEN("Golden Leaf", 30);

        public final String title;
        public final int days;

        Leaf(String title, int days) {
            this.title = title;
            this.days = days;
        }

        public String eventKey() {
            return "leaf:" + days;
        }
    }

    public enum Metric { SESSIONS, HOURS, MILESTONES, LONGEST_STREAK, COMPLETED_PROJECTS }

    /** Badges, with the metric and target that unlock them. */
    public enum Achievement {
        FIRST_SESSION("First Session", "Complete your first session", Metric.SESSIONS, 1),
        FIVE_HOURS("Five Hours Invested", "Spend five hours on your hobbies", Metric.HOURS, 5),
        TEN_SESSIONS("Ten Sessions Completed", "Complete ten sessions", Metric.SESSIONS, 10),
        FIRST_MILESTONE("First Milestone", "Complete your first milestone", Metric.MILESTONES, 1),
        SEVEN_DAY_STREAK("Seven-Day Streak", "Practise seven days in a row", Metric.LONGEST_STREAK, 7),
        FIRST_PROJECT("First Project Completed", "Mark a journal entry as Completed", Metric.COMPLETED_PROJECTS, 1);

        public final String title;
        public final String description;
        public final Metric metric;
        public final int target;

        Achievement(String title, String description, Metric metric, int target) {
            this.title = title;
            this.description = description;
            this.metric = metric;
            this.target = target;
        }

        public String eventKey() {
            return "badge:" + name().toLowerCase();
        }
    }

    private final Context context;
    private final RewardDao rewardDao;
    private final SessionDao sessionDao;
    private final StreakDao streakDao;

    public RewardManager(Context context) {
        this.context = context.getApplicationContext();
        rewardDao = new RewardDao(context);
        sessionDao = new SessionDao(context);
        streakDao = new StreakDao(context);
    }

    /**
     * Recomputes the streak from the real session dates (local calendar days).
     * The longest streak never decreases, even if old sessions are deleted later.
     */
    public Streak refreshStreak() {
        StreakCalculator.Result r = StreakCalculator.compute(sessionDao.activeDates(), DateUtils.today());
        Streak previous = streakDao.get();
        Streak updated = new Streak(r.current, Math.max(previous.getLongestStreak(), r.longest), r.lastActiveDate);
        streakDao.save(updated);
        return updated;
    }

    /** Applies every rule triggered by a newly saved session. @return messages for newly earned rewards. */
    public List<String> onSessionSaved(long sessionId, long hobbyId, String sessionDate) {
        List<String> earned = new ArrayList<>();
        String today = DateUtils.today();

        grantPoints(earned, "Session completed", POINTS_SESSION, "session:" + sessionId, today);

        int dailyGoalMinutes = new PrefsManager(context).getDailyGoalMinutes();
        if (sessionDao.secondsOnDate(sessionDate) >= dailyGoalMinutes * 60L) {
            grantPoints(earned, "Daily goal reached", POINTS_DAILY_GOAL, "daily_goal:" + sessionDate, today);
        }

        Hobby hobby = new HobbyDao(context).getById(hobbyId);
        if (hobby != null && hobby.getWeeklyGoalMinutes() > 0) {
            String weekStart = DateUtils.startOfWeek(sessionDate);
            long weekSeconds = sessionDao.secondsBetween(weekStart, DateUtils.endOfWeek(sessionDate), hobbyId);
            if (weekSeconds >= hobby.getWeeklyGoalMinutes() * 60L) {
                grantPoints(earned, "Weekly goal: " + hobby.getName(), POINTS_WEEKLY_GOAL,
                        "weekly_goal:" + hobbyId + ":" + weekStart, today);
            }
        }

        refreshStreak();
        earned.addAll(checkAchievements());
        return earned;
    }

    /** Milestone completion pays once per milestone, even if it is later un-completed and re-completed. */
    public List<String> onMilestoneCompleted(long milestoneId, String title) {
        List<String> earned = new ArrayList<>();
        grantPoints(earned, "Milestone: " + title, POINTS_MILESTONE, "milestone:" + milestoneId, DateUtils.today());
        earned.addAll(checkAchievements());
        return earned;
    }

    /** Grants any leaves and badges whose condition is now met. Safe to call at any time. */
    public List<String> checkAchievements() {
        List<String> earned = new ArrayList<>();
        String today = DateUtils.today();
        int longest = streakDao.get().getLongestStreak();
        for (Leaf leaf : Leaf.values()) {
            if (longest >= leaf.days && rewardDao.award(Reward.TYPE_LEAF, leaf.title, 0, today, leaf.eventKey())) {
                earned.add(context.getString(R.string.earned_leaf, leaf.title));
            }
        }
        for (Achievement a : Achievement.values()) {
            if (progress(a.metric) >= a.target
                    && rewardDao.award(Reward.TYPE_BADGE, a.title, 0, today, a.eventKey())) {
                earned.add(context.getString(R.string.earned_badge, a.title));
            }
        }
        return earned;
    }

    /** Current value of a metric (used for unlocking and for "progress to next" on the Rewards screen). */
    public int progress(Metric metric) {
        switch (metric) {
            case SESSIONS:
                return sessionDao.count();
            case HOURS:
                return (int) (sessionDao.totalSeconds() / 3600L);
            case MILESTONES:
                return new MilestoneDao(context).countCompleted();
            case LONGEST_STREAK:
                return streakDao.get().getLongestStreak();
            case COMPLETED_PROJECTS:
                return new JournalDao(context).countCompleted();
            default:
                return 0;
        }
    }

    private void grantPoints(List<String> earned, String name, int points, String key, String date) {
        if (rewardDao.award(Reward.TYPE_POINTS, name, points, date, key)) {
            earned.add(context.getString(R.string.earned_points, points, name));
        }
    }
}
