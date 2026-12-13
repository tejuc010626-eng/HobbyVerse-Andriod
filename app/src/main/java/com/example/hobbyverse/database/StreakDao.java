package com.example.hobbyverse.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

import com.example.hobbyverse.models.Streak;
import com.example.hobbyverse.utils.DateUtils;

import static com.example.hobbyverse.database.DatabaseHelper.*;

/** Reads and writes the single streak row. */
public class StreakDao {

    private final DatabaseHelper helper;

    public StreakDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    public Streak get() {
        Cursor c = helper.getReadableDatabase().rawQuery("SELECT * FROM " + T_STREAKS
                + " WHERE " + C_STREAK_ID + " = ?", new String[]{String.valueOf(DEFAULT_STREAK_ID)});
        try {
            if (c.moveToFirst()) {
                return new Streak(
                        c.getInt(c.getColumnIndexOrThrow(C_CURRENT_STREAK)),
                        c.getInt(c.getColumnIndexOrThrow(C_LONGEST_STREAK)),
                        c.getString(c.getColumnIndexOrThrow(C_LAST_ACTIVE_DATE)));
            }
            return new Streak(0, 0, null);
        } finally {
            c.close();
        }
    }

    public void save(Streak s) {
        ContentValues v = new ContentValues();
        v.put(C_STREAK_ID, DEFAULT_STREAK_ID);
        v.put(C_CURRENT_STREAK, s.getCurrentStreak());
        v.put(C_LONGEST_STREAK, s.getLongestStreak());
        v.put(C_LAST_ACTIVE_DATE, s.getLastActiveDate());
        helper.getWritableDatabase().replace(T_STREAKS, null, v);
    }

    /**
     * Streak to display today. A streak stays alive if the last active day was today or
     * yesterday (the user still has today to keep it going); it is only shown as broken
     * once a full calendar day has been missed.
     */
    public int getEffectiveCurrentStreak() {
        Streak s = get();
        if (s.getLastActiveDate() == null) return 0;
        int gap = DateUtils.daysBetween(s.getLastActiveDate(), DateUtils.today());
        return (gap == 0 || gap == 1) ? s.getCurrentStreak() : 0;
    }
}
