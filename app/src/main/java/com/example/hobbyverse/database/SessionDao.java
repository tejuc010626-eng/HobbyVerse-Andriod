package com.example.hobbyverse.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

import com.example.hobbyverse.models.ActivitySession;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.example.hobbyverse.database.DatabaseHelper.*;

/**
 * Activity sessions. Sessions are append-only history: there is no update method.
 * All hour totals across the app are SUMs over this table, so they stay accurate automatically.
 */
public class SessionDao {

    private final DatabaseHelper helper;

    public SessionDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    /** @return new session id, or -1 on failure (e.g. invalid duration). */
    public long insert(ActivitySession s) {
        ContentValues v = new ContentValues();
        v.put(C_HOBBY_ID, s.getHobbyId());
        v.put(C_START_TIME, s.getStartTime());
        v.put(C_END_TIME, s.getEndTime());
        v.put(C_DURATION, s.getDurationSeconds());
        v.put(C_SESSION_NOTES, s.getNotes());
        v.put(C_SESSION_DATE, s.getSessionDate());
        return helper.getWritableDatabase().insert(T_SESSIONS, null, v);
    }

    public List<ActivitySession> getForHobby(long hobbyId, int limit) {
        return query("WHERE s." + C_HOBBY_ID + " = ? ORDER BY s." + C_START_TIME + " DESC LIMIT " + Math.max(1, limit),
                new String[]{String.valueOf(hobbyId)});
    }

    public List<ActivitySession> getRecent(int limit) {
        return query("ORDER BY s." + C_START_TIME + " DESC LIMIT " + Math.max(1, limit), null);
    }

    private List<ActivitySession> query(String tail, String[] args) {
        List<ActivitySession> list = new ArrayList<>();
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT s.*, h." + C_HOBBY_NAME + " FROM " + T_SESSIONS + " s JOIN " + T_HOBBIES
                        + " h ON h." + C_HOBBY_ID + " = s." + C_HOBBY_ID + " " + tail, args);
        try {
            while (c.moveToNext()) {
                ActivitySession s = new ActivitySession();
                s.setId(c.getLong(c.getColumnIndexOrThrow(C_SESSION_ID)));
                s.setHobbyId(c.getLong(c.getColumnIndexOrThrow(C_HOBBY_ID)));
                s.setStartTime(c.getLong(c.getColumnIndexOrThrow(C_START_TIME)));
                s.setEndTime(c.getLong(c.getColumnIndexOrThrow(C_END_TIME)));
                s.setDurationSeconds(c.getLong(c.getColumnIndexOrThrow(C_DURATION)));
                s.setNotes(c.getString(c.getColumnIndexOrThrow(C_SESSION_NOTES)));
                s.setSessionDate(c.getString(c.getColumnIndexOrThrow(C_SESSION_DATE)));
                s.setHobbyName(c.getString(c.getColumnIndexOrThrow(C_HOBBY_NAME)));
                list.add(s);
            }
        } finally {
            c.close();
        }
        return list;
    }

    // ---------- Aggregates ----------

    public long totalSeconds() {
        return longQuery("SELECT IFNULL(SUM(" + C_DURATION + "),0) FROM " + T_SESSIONS, null);
    }

    /** Seconds between two dates inclusive; hobbyId <= 0 means all hobbies. */
    public long secondsBetween(String from, String to, long hobbyId) {
        if (hobbyId > 0) {
            return longQuery("SELECT IFNULL(SUM(" + C_DURATION + "),0) FROM " + T_SESSIONS
                            + " WHERE " + C_SESSION_DATE + " BETWEEN ? AND ? AND " + C_HOBBY_ID + " = ?",
                    new String[]{from, to, String.valueOf(hobbyId)});
        }
        return longQuery("SELECT IFNULL(SUM(" + C_DURATION + "),0) FROM " + T_SESSIONS
                + " WHERE " + C_SESSION_DATE + " BETWEEN ? AND ?", new String[]{from, to});
    }

    public long secondsOnDate(String date) {
        return secondsBetween(date, date, 0);
    }

    public int count() {
        return (int) longQuery("SELECT COUNT(*) FROM " + T_SESSIONS, null);
    }

    /** Sessions whose date falls in [from, to] (inclusive, yyyy-MM-dd). */
    public int countBetween(String from, String to) {
        return (int) longQuery("SELECT COUNT(*) FROM " + T_SESSIONS + " WHERE " + C_SESSION_DATE + " BETWEEN ? AND ?",
                new String[]{from, to});
    }

    public int countForHobby(long hobbyId) {
        return (int) longQuery("SELECT COUNT(*) FROM " + T_SESSIONS + " WHERE " + C_HOBBY_ID + " = ?",
                new String[]{String.valueOf(hobbyId)});
    }

    /** date -> seconds, for days that have sessions in [from, to]. hobbyId <= 0 means all. */
    public Map<String, Long> secondsByDate(String from, String to, long hobbyId) {
        Map<String, Long> map = new LinkedHashMap<>();
        String sql = "SELECT " + C_SESSION_DATE + ", SUM(" + C_DURATION + ") FROM " + T_SESSIONS
                + " WHERE " + C_SESSION_DATE + " BETWEEN ? AND ?"
                + (hobbyId > 0 ? " AND " + C_HOBBY_ID + " = ?" : "")
                + " GROUP BY " + C_SESSION_DATE + " ORDER BY " + C_SESSION_DATE;
        String[] args = hobbyId > 0 ? new String[]{from, to, String.valueOf(hobbyId)} : new String[]{from, to};
        Cursor c = helper.getReadableDatabase().rawQuery(sql, args);
        try {
            while (c.moveToNext()) map.put(c.getString(0), c.getLong(1));
        } finally {
            c.close();
        }
        return map;
    }

    /**
     * Hobby name -> seconds for every hobby (including 0), largest first.
     * from/to may be null for all-time.
     */
    public Map<String, Long> secondsPerHobby(String from, String to) {
        Map<String, Long> map = new LinkedHashMap<>();
        boolean ranged = from != null && to != null;
        String sql = "SELECT h." + C_HOBBY_NAME + ", IFNULL(SUM(s." + C_DURATION + "),0) AS secs FROM " + T_HOBBIES + " h "
                + "LEFT JOIN " + T_SESSIONS + " s ON s." + C_HOBBY_ID + " = h." + C_HOBBY_ID
                + (ranged ? " AND s." + C_SESSION_DATE + " BETWEEN ? AND ?" : "")
                + " GROUP BY h." + C_HOBBY_ID + " ORDER BY secs DESC, h." + C_HOBBY_NAME;
        Cursor c = helper.getReadableDatabase().rawQuery(sql, ranged ? new String[]{from, to} : null);
        try {
            while (c.moveToNext()) {
                String name = c.getString(0);
                // Disambiguate duplicate hobby names so no entry is lost.
                String key = name;
                int n = 2;
                while (map.containsKey(key)) key = name + " (" + n++ + ")";
                map.put(key, c.getLong(1));
            }
        } finally {
            c.close();
        }
        return map;
    }

    /** Distinct dates with at least one session, ascending. Used to (re)compute streaks. */
    public List<String> activeDates() {
        return activeDates(0);
    }

    /** Distinct active dates for one hobby (hobbyId <= 0 = all hobbies), ascending. */
    public List<String> activeDates(long hobbyId) {
        List<String> list = new ArrayList<>();
        Cursor c = helper.getReadableDatabase().rawQuery("SELECT DISTINCT " + C_SESSION_DATE + " FROM "
                        + T_SESSIONS + (hobbyId > 0 ? " WHERE " + C_HOBBY_ID + " = ?" : "")
                        + " ORDER BY " + C_SESSION_DATE,
                hobbyId > 0 ? new String[]{String.valueOf(hobbyId)} : null);
        try {
            while (c.moveToNext()) list.add(c.getString(0));
        } finally {
            c.close();
        }
        return list;
    }

    private long longQuery(String sql, String[] args) {
        Cursor c = helper.getReadableDatabase().rawQuery(sql, args);
        try {
            return c.moveToFirst() ? c.getLong(0) : 0L;
        } finally {
            c.close();
        }
    }
}
