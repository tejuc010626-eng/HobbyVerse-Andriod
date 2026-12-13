package com.example.hobbyverse.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * Owns the HobbyVerse SQLite schema. A single shared instance is used across the app.
 *
 * Conventions:
 *  - Dates (session_date, entry_date, start_date, completion_date, achievement_date,
 *    last_active_date) are stored as local-time "yyyy-MM-dd" text.
 *  - Timestamps (start_time, end_time, created_at) are epoch milliseconds.
 *  - Durations are seconds; weekly goals are minutes.
 *  - Images are stored as absolute paths to files in app-internal storage, never as blobs.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "hobbyverse.db";
    private static final int DB_VERSION = 1;

    // ---- Users ----
    public static final String T_USERS = "users";
    public static final String C_USER_ID = "user_id";
    public static final String C_USER_NAME = "user_name";
    public static final String C_PROFILE_IMAGE = "profile_image";

    // ---- Hobbies ----
    public static final String T_HOBBIES = "hobbies";
    public static final String C_HOBBY_ID = "hobby_id";
    public static final String C_HOBBY_NAME = "hobby_name";
    public static final String C_DESCRIPTION = "description";
    public static final String C_CATEGORY = "category";
    public static final String C_COVER_IMAGE = "cover_image";
    public static final String C_WEEKLY_GOAL = "weekly_goal";
    public static final String C_LEARNING_GOAL = "learning_goal";
    public static final String C_START_DATE = "start_date";
    public static final String C_CREATED_AT = "created_at";

    // ---- Activity sessions ----
    public static final String T_SESSIONS = "activity_sessions";
    public static final String C_SESSION_ID = "session_id";
    public static final String C_START_TIME = "start_time";
    public static final String C_END_TIME = "end_time";
    public static final String C_DURATION = "duration";
    public static final String C_SESSION_NOTES = "session_notes";
    public static final String C_SESSION_DATE = "session_date";

    // ---- Journal entries ----
    public static final String T_JOURNAL = "journal_entries";
    public static final String C_ENTRY_ID = "entry_id";
    public static final String C_TITLE = "title";
    public static final String C_IMAGE_PATH = "image_path";
    public static final String C_PROGRESS_STATUS = "progress_status";
    public static final String C_ENTRY_DATE = "entry_date";

    // ---- Milestones ----
    public static final String T_MILESTONES = "milestones";
    public static final String C_MILESTONE_ID = "milestone_id";
    public static final String C_IS_COMPLETED = "is_completed";
    public static final String C_COMPLETION_DATE = "completion_date";

    // ---- Rewards ----
    public static final String T_REWARDS = "rewards";
    public static final String C_REWARD_ID = "reward_id";
    public static final String C_REWARD_TYPE = "reward_type";
    public static final String C_REWARD_NAME = "reward_name";
    public static final String C_POINTS = "points";
    public static final String C_ACHIEVEMENT_DATE = "achievement_date";
    /** Unique key of the qualifying event; guarantees each reward is granted only once. */
    public static final String C_EVENT_KEY = "event_key";

    // ---- Streaks ----
    public static final String T_STREAKS = "streaks";
    public static final String C_STREAK_ID = "streak_id";
    public static final String C_CURRENT_STREAK = "current_streak";
    public static final String C_LONGEST_STREAK = "longest_streak";
    public static final String C_LAST_ACTIVE_DATE = "last_active_date";

    public static final long DEFAULT_USER_ID = 1L;
    public static final long DEFAULT_STREAK_ID = 1L;

    private static volatile DatabaseHelper instance;

    public static DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            synchronized (DatabaseHelper.class) {
                if (instance == null) {
                    instance = new DatabaseHelper(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + T_USERS + " ("
                + C_USER_ID + " INTEGER PRIMARY KEY, "
                + C_USER_NAME + " TEXT NOT NULL, "
                + C_PROFILE_IMAGE + " TEXT)");

        db.execSQL("CREATE TABLE " + T_HOBBIES + " ("
                + C_HOBBY_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + C_HOBBY_NAME + " TEXT NOT NULL CHECK(length(trim(" + C_HOBBY_NAME + ")) > 0), "
                + C_DESCRIPTION + " TEXT, "
                + C_CATEGORY + " TEXT NOT NULL, "
                + C_COVER_IMAGE + " TEXT, "
                + C_WEEKLY_GOAL + " INTEGER NOT NULL DEFAULT 0 CHECK(" + C_WEEKLY_GOAL + " >= 0), "
                + C_LEARNING_GOAL + " TEXT, "
                + C_START_DATE + " TEXT NOT NULL, "
                + C_CREATED_AT + " INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE " + T_SESSIONS + " ("
                + C_SESSION_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + C_HOBBY_ID + " INTEGER NOT NULL REFERENCES " + T_HOBBIES + "(" + C_HOBBY_ID + ") ON DELETE CASCADE, "
                + C_START_TIME + " INTEGER NOT NULL, "
                + C_END_TIME + " INTEGER NOT NULL, "
                + C_DURATION + " INTEGER NOT NULL CHECK(" + C_DURATION + " > 0), "
                + C_SESSION_NOTES + " TEXT, "
                + C_SESSION_DATE + " TEXT NOT NULL, "
                + "CHECK(" + C_END_TIME + " >= " + C_START_TIME + "))");

        db.execSQL("CREATE TABLE " + T_JOURNAL + " ("
                + C_ENTRY_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + C_HOBBY_ID + " INTEGER NOT NULL REFERENCES " + T_HOBBIES + "(" + C_HOBBY_ID + ") ON DELETE CASCADE, "
                + C_TITLE + " TEXT NOT NULL, "
                + C_DESCRIPTION + " TEXT, "
                + C_IMAGE_PATH + " TEXT, "
                + C_PROGRESS_STATUS + " TEXT NOT NULL CHECK(" + C_PROGRESS_STATUS
                + " IN ('Started','In Progress','Milestone Reached','Completed')), "
                + C_ENTRY_DATE + " TEXT NOT NULL, "
                + C_CREATED_AT + " INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE " + T_MILESTONES + " ("
                + C_MILESTONE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + C_HOBBY_ID + " INTEGER NOT NULL REFERENCES " + T_HOBBIES + "(" + C_HOBBY_ID + ") ON DELETE CASCADE, "
                + C_TITLE + " TEXT NOT NULL, "
                + C_DESCRIPTION + " TEXT, "
                + C_IS_COMPLETED + " INTEGER NOT NULL DEFAULT 0 CHECK(" + C_IS_COMPLETED + " IN (0,1)), "
                + C_COMPLETION_DATE + " TEXT, "
                + C_CREATED_AT + " INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE " + T_REWARDS + " ("
                + C_REWARD_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + C_REWARD_TYPE + " TEXT NOT NULL, "
                + C_REWARD_NAME + " TEXT NOT NULL, "
                + C_POINTS + " INTEGER NOT NULL DEFAULT 0 CHECK(" + C_POINTS + " >= 0), "
                + C_ACHIEVEMENT_DATE + " TEXT NOT NULL, "
                + C_EVENT_KEY + " TEXT NOT NULL UNIQUE)");

        db.execSQL("CREATE TABLE " + T_STREAKS + " ("
                + C_STREAK_ID + " INTEGER PRIMARY KEY CHECK(" + C_STREAK_ID + " = 1), "
                + C_CURRENT_STREAK + " INTEGER NOT NULL DEFAULT 0, "
                + C_LONGEST_STREAK + " INTEGER NOT NULL DEFAULT 0, "
                + C_LAST_ACTIVE_DATE + " TEXT)");

        db.execSQL("CREATE INDEX idx_sessions_hobby ON " + T_SESSIONS + "(" + C_HOBBY_ID + ")");
        db.execSQL("CREATE INDEX idx_sessions_date ON " + T_SESSIONS + "(" + C_SESSION_DATE + ")");
        db.execSQL("CREATE INDEX idx_journal_hobby ON " + T_JOURNAL + "(" + C_HOBBY_ID + ")");
        db.execSQL("CREATE INDEX idx_milestones_hobby ON " + T_MILESTONES + "(" + C_HOBBY_ID + ")");

        // Single-user app: seed the user and streak rows.
        ContentValues user = new ContentValues();
        user.put(C_USER_ID, DEFAULT_USER_ID);
        user.put(C_USER_NAME, "Friend");
        db.insert(T_USERS, null, user);

        ContentValues streak = new ContentValues();
        streak.put(C_STREAK_ID, DEFAULT_STREAK_ID);
        streak.put(C_CURRENT_STREAK, 0);
        streak.put(C_LONGEST_STREAK, 0);
        db.insert(T_STREAKS, null, streak);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Version 1 is the first schema; future versions will add ALTER-based migrations here.
    }
}
