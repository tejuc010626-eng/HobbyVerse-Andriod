package com.example.hobbyverse.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.hobbyverse.models.Reward;

import java.util.ArrayList;
import java.util.List;

import static com.example.hobbyverse.database.DatabaseHelper.*;

/**
 * Rewards ledger. Each qualifying event has a unique event_key (e.g. "session:42",
 * "weekly_goal:2026-12-07", "badge:first_session"), so the same reward can never be granted twice.
 */
public class RewardDao {

    private final DatabaseHelper helper;

    public RewardDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    /**
     * Grants a reward once.
     * @return true if newly granted, false if this event was already rewarded.
     */
    public boolean award(String type, String name, int points, String date, String eventKey) {
        ContentValues v = new ContentValues();
        v.put(C_REWARD_TYPE, type);
        v.put(C_REWARD_NAME, name);
        v.put(C_POINTS, Math.max(0, points));
        v.put(C_ACHIEVEMENT_DATE, date);
        v.put(C_EVENT_KEY, eventKey);
        long id = helper.getWritableDatabase().insertWithOnConflict(T_REWARDS, null, v,
                SQLiteDatabase.CONFLICT_IGNORE);
        return id != -1;
    }

    public boolean hasEvent(String eventKey) {
        Cursor c = helper.getReadableDatabase().rawQuery("SELECT 1 FROM " + T_REWARDS
                + " WHERE " + C_EVENT_KEY + " = ? LIMIT 1", new String[]{eventKey});
        try {
            return c.moveToFirst();
        } finally {
            c.close();
        }
    }

    public int totalPoints() {
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT IFNULL(SUM(" + C_POINTS + "),0) FROM " + T_REWARDS, null);
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    /** Rewards of one type (null = all), newest first. */
    public List<Reward> getAll(String type) {
        List<Reward> list = new ArrayList<>();
        String sql = "SELECT * FROM " + T_REWARDS
                + (type != null ? " WHERE " + C_REWARD_TYPE + " = ?" : "")
                + " ORDER BY " + C_REWARD_ID + " DESC";
        Cursor c = helper.getReadableDatabase().rawQuery(sql, type != null ? new String[]{type} : null);
        try {
            while (c.moveToNext()) {
                Reward r = new Reward();
                r.setId(c.getLong(c.getColumnIndexOrThrow(C_REWARD_ID)));
                r.setType(c.getString(c.getColumnIndexOrThrow(C_REWARD_TYPE)));
                r.setName(c.getString(c.getColumnIndexOrThrow(C_REWARD_NAME)));
                r.setPoints(c.getInt(c.getColumnIndexOrThrow(C_POINTS)));
                r.setAchievementDate(c.getString(c.getColumnIndexOrThrow(C_ACHIEVEMENT_DATE)));
                r.setEventKey(c.getString(c.getColumnIndexOrThrow(C_EVENT_KEY)));
                list.add(r);
            }
        } finally {
            c.close();
        }
        return list;
    }

    /** Number of unlocked badges and leaves (achievements, not plain points). */
    public int achievementCount() {
        Cursor c = helper.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM " + T_REWARDS
                        + " WHERE " + C_REWARD_TYPE + " IN (?, ?)",
                new String[]{Reward.TYPE_BADGE, Reward.TYPE_LEAF});
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }
}
