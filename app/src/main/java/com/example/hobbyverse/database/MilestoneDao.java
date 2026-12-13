package com.example.hobbyverse.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

import com.example.hobbyverse.models.Milestone;

import java.util.ArrayList;
import java.util.List;

import static com.example.hobbyverse.database.DatabaseHelper.*;

/** CRUD for milestones. */
public class MilestoneDao {

    private final DatabaseHelper helper;

    public MilestoneDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    public long insert(Milestone m) {
        ContentValues v = new ContentValues();
        v.put(C_HOBBY_ID, m.getHobbyId());
        v.put(C_TITLE, m.getTitle().trim());
        v.put(C_DESCRIPTION, m.getDescription());
        v.put(C_IS_COMPLETED, m.isCompleted() ? 1 : 0);
        v.put(C_COMPLETION_DATE, m.isCompleted() ? m.getCompletionDate() : null);
        v.put(C_CREATED_AT, System.currentTimeMillis());
        return helper.getWritableDatabase().insert(T_MILESTONES, null, v);
    }

    /** Updates title, description and hobby (completion is changed via {@link #setCompleted}). */
    public boolean update(Milestone m) {
        ContentValues v = new ContentValues();
        v.put(C_HOBBY_ID, m.getHobbyId());
        v.put(C_TITLE, m.getTitle().trim());
        v.put(C_DESCRIPTION, m.getDescription());
        return helper.getWritableDatabase().update(T_MILESTONES, v,
                C_MILESTONE_ID + " = ?", new String[]{String.valueOf(m.getId())}) > 0;
    }

    public boolean setCompleted(long milestoneId, boolean completed, String date) {
        ContentValues v = new ContentValues();
        v.put(C_IS_COMPLETED, completed ? 1 : 0);
        v.put(C_COMPLETION_DATE, completed ? date : null);
        return helper.getWritableDatabase().update(T_MILESTONES, v,
                C_MILESTONE_ID + " = ?", new String[]{String.valueOf(milestoneId)}) > 0;
    }

    public boolean delete(long milestoneId) {
        return helper.getWritableDatabase().delete(T_MILESTONES,
                C_MILESTONE_ID + " = ?", new String[]{String.valueOf(milestoneId)}) > 0;
    }

    public Milestone getById(long milestoneId) {
        List<Milestone> list = query("WHERE m." + C_MILESTONE_ID + " = ?", new String[]{String.valueOf(milestoneId)});
        return list.isEmpty() ? null : list.get(0);
    }

    /** Milestones for one hobby (hobbyId <= 0 = all): pending first, then completed. */
    public List<Milestone> getAll(long hobbyId) {
        String order = " ORDER BY m." + C_IS_COMPLETED + " ASC, m." + C_CREATED_AT + " DESC";
        if (hobbyId > 0) {
            return query("WHERE m." + C_HOBBY_ID + " = ?" + order, new String[]{String.valueOf(hobbyId)});
        }
        return query(order, null);
    }

    public int count() {
        return intQuery("SELECT COUNT(*) FROM " + T_MILESTONES);
    }

    public int countCompleted() {
        return intQuery("SELECT COUNT(*) FROM " + T_MILESTONES + " WHERE " + C_IS_COMPLETED + " = 1");
    }

    private int intQuery(String sql) {
        Cursor c = helper.getReadableDatabase().rawQuery(sql, null);
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    private List<Milestone> query(String tail, String[] args) {
        List<Milestone> list = new ArrayList<>();
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT m.*, h." + C_HOBBY_NAME + " FROM " + T_MILESTONES + " m JOIN " + T_HOBBIES
                        + " h ON h." + C_HOBBY_ID + " = m." + C_HOBBY_ID + " " + tail, args);
        try {
            while (c.moveToNext()) {
                Milestone m = new Milestone();
                m.setId(c.getLong(c.getColumnIndexOrThrow(C_MILESTONE_ID)));
                m.setHobbyId(c.getLong(c.getColumnIndexOrThrow(C_HOBBY_ID)));
                m.setTitle(c.getString(c.getColumnIndexOrThrow(C_TITLE)));
                m.setDescription(c.getString(c.getColumnIndexOrThrow(C_DESCRIPTION)));
                m.setCompleted(c.getInt(c.getColumnIndexOrThrow(C_IS_COMPLETED)) == 1);
                m.setCompletionDate(c.getString(c.getColumnIndexOrThrow(C_COMPLETION_DATE)));
                m.setCreatedAt(c.getLong(c.getColumnIndexOrThrow(C_CREATED_AT)));
                m.setHobbyName(c.getString(c.getColumnIndexOrThrow(C_HOBBY_NAME)));
                list.add(m);
            }
        } finally {
            c.close();
        }
        return list;
    }
}
