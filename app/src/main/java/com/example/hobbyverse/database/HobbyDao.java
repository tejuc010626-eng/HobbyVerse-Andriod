package com.example.hobbyverse.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.hobbyverse.models.Hobby;
import com.example.hobbyverse.utils.DateUtils;

import java.util.ArrayList;
import java.util.List;

import static com.example.hobbyverse.database.DatabaseHelper.*;

/** CRUD and statistics queries for hobbies. Totals are always computed from sessions. */
public class HobbyDao {

    private final DatabaseHelper helper;

    public HobbyDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    /** Base SELECT including derived statistics. Two bind args: week start, week end. */
    private static final String SELECT_WITH_STATS =
            "SELECT h.*, "
                    + "(SELECT IFNULL(SUM(s." + C_DURATION + "),0) FROM " + T_SESSIONS + " s WHERE s." + C_HOBBY_ID + " = h." + C_HOBBY_ID + ") AS total_seconds, "
                    + "(SELECT IFNULL(SUM(s." + C_DURATION + "),0) FROM " + T_SESSIONS + " s WHERE s." + C_HOBBY_ID + " = h." + C_HOBBY_ID
                    + " AND s." + C_SESSION_DATE + " BETWEEN ? AND ?) AS week_seconds, "
                    + "(SELECT COUNT(*) FROM " + T_SESSIONS + " s WHERE s." + C_HOBBY_ID + " = h." + C_HOBBY_ID + ") AS session_count, "
                    + "(SELECT COUNT(*) FROM " + T_MILESTONES + " m WHERE m." + C_HOBBY_ID + " = h." + C_HOBBY_ID + ") AS ms_total, "
                    + "(SELECT COUNT(*) FROM " + T_MILESTONES + " m WHERE m." + C_HOBBY_ID + " = h." + C_HOBBY_ID + " AND m." + C_IS_COMPLETED + " = 1) AS ms_done, "
                    + "(SELECT MAX(s." + C_SESSION_DATE + ") FROM " + T_SESSIONS + " s WHERE s." + C_HOBBY_ID + " = h." + C_HOBBY_ID + ") AS last_date, "
                    + "(SELECT MAX(s." + C_END_TIME + ") FROM " + T_SESSIONS + " s WHERE s." + C_HOBBY_ID + " = h." + C_HOBBY_ID + ") AS last_end "
                    + "FROM " + T_HOBBIES + " h ";

    private static ContentValues toValues(Hobby h) {
        ContentValues v = new ContentValues();
        v.put(C_HOBBY_NAME, h.getName().trim());
        v.put(C_DESCRIPTION, h.getDescription());
        v.put(C_CATEGORY, h.getCategory());
        v.put(C_COVER_IMAGE, h.getCoverImage());
        v.put(C_WEEKLY_GOAL, Math.max(0, h.getWeeklyGoalMinutes()));
        v.put(C_LEARNING_GOAL, h.getLearningGoal());
        v.put(C_START_DATE, h.getStartDate());
        return v;
    }

    /** @return new hobby id, or -1 on failure. */
    public long insert(Hobby h) {
        ContentValues v = toValues(h);
        v.put(C_CREATED_AT, System.currentTimeMillis());
        return helper.getWritableDatabase().insert(T_HOBBIES, null, v);
    }

    public boolean update(Hobby h) {
        return helper.getWritableDatabase().update(T_HOBBIES, toValues(h),
                C_HOBBY_ID + " = ?", new String[]{String.valueOf(h.getId())}) > 0;
    }

    /** Deletes the hobby; its sessions, journal entries and milestones cascade. */
    public boolean delete(long hobbyId) {
        return helper.getWritableDatabase().delete(T_HOBBIES,
                C_HOBBY_ID + " = ?", new String[]{String.valueOf(hobbyId)}) > 0;
    }

    public Hobby getById(long hobbyId) {
        String[] week = currentWeek();
        Cursor c = helper.getReadableDatabase().rawQuery(
                SELECT_WITH_STATS + "WHERE h." + C_HOBBY_ID + " = ?",
                new String[]{week[0], week[1], String.valueOf(hobbyId)});
        try {
            return c.moveToFirst() ? read(c) : null;
        } finally {
            c.close();
        }
    }

    /**
     * All hobbies, newest first.
     * @param search   optional name filter (case-insensitive, substring); null/empty = no filter
     * @param category optional exact category; null/empty = all
     */
    public List<Hobby> getAll(String search, String category) {
        String[] week = currentWeek();
        List<String> args = new ArrayList<>();
        args.add(week[0]);
        args.add(week[1]);
        StringBuilder where = new StringBuilder("WHERE 1=1 ");
        if (search != null && !search.trim().isEmpty()) {
            where.append("AND h.").append(C_HOBBY_NAME).append(" LIKE ? ");
            args.add("%" + search.trim() + "%");
        }
        if (category != null && !category.isEmpty()) {
            where.append("AND h.").append(C_CATEGORY).append(" = ? ");
            args.add(category);
        }
        return query(SELECT_WITH_STATS + where + "ORDER BY h." + C_CREATED_AT + " DESC",
                args.toArray(new String[0]));
    }

    public List<Hobby> getAll() {
        return getAll(null, null);
    }

    /** Hobbies with at least one session, most recently practised first. */
    public List<Hobby> getRecentlyPractised(int limit) {
        String[] week = currentWeek();
        return query("SELECT * FROM (" + SELECT_WITH_STATS + ") WHERE last_end IS NOT NULL "
                        + "ORDER BY last_end DESC LIMIT " + Math.max(1, limit),
                new String[]{week[0], week[1]});
    }

    public int count() {
        Cursor c = helper.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM " + T_HOBBIES, null);
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    /** Sum of all hobbies' weekly goals, in minutes. */
    public int totalWeeklyGoalMinutes() {
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT IFNULL(SUM(" + C_WEEKLY_GOAL + "),0) FROM " + T_HOBBIES, null);
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    private List<Hobby> query(String sql, String[] args) {
        List<Hobby> list = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.rawQuery(sql, args);
        try {
            while (c.moveToNext()) list.add(read(c));
        } finally {
            c.close();
        }
        return list;
    }

    private static String[] currentWeek() {
        String today = DateUtils.today();
        return new String[]{DateUtils.startOfWeek(today), DateUtils.endOfWeek(today)};
    }

    private static Hobby read(Cursor c) {
        Hobby h = new Hobby();
        h.setId(c.getLong(c.getColumnIndexOrThrow(C_HOBBY_ID)));
        h.setName(c.getString(c.getColumnIndexOrThrow(C_HOBBY_NAME)));
        h.setDescription(c.getString(c.getColumnIndexOrThrow(C_DESCRIPTION)));
        h.setCategory(c.getString(c.getColumnIndexOrThrow(C_CATEGORY)));
        h.setCoverImage(c.getString(c.getColumnIndexOrThrow(C_COVER_IMAGE)));
        h.setWeeklyGoalMinutes(c.getInt(c.getColumnIndexOrThrow(C_WEEKLY_GOAL)));
        h.setLearningGoal(c.getString(c.getColumnIndexOrThrow(C_LEARNING_GOAL)));
        h.setStartDate(c.getString(c.getColumnIndexOrThrow(C_START_DATE)));
        h.setCreatedAt(c.getLong(c.getColumnIndexOrThrow(C_CREATED_AT)));
        h.setTotalSeconds(c.getLong(c.getColumnIndexOrThrow("total_seconds")));
        h.setWeekSeconds(c.getLong(c.getColumnIndexOrThrow("week_seconds")));
        h.setSessionCount(c.getInt(c.getColumnIndexOrThrow("session_count")));
        h.setMilestonesTotal(c.getInt(c.getColumnIndexOrThrow("ms_total")));
        h.setMilestonesCompleted(c.getInt(c.getColumnIndexOrThrow("ms_done")));
        h.setLastPracticedDate(c.getString(c.getColumnIndexOrThrow("last_date")));
        return h;
    }
}
