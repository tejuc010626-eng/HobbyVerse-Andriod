package com.example.hobbyverse.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

import com.example.hobbyverse.models.JournalEntry;

import java.util.ArrayList;
import java.util.List;

import static com.example.hobbyverse.database.DatabaseHelper.*;

/** CRUD for photo journal entries. */
public class JournalDao {

    private final DatabaseHelper helper;

    public JournalDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    private static ContentValues toValues(JournalEntry e) {
        ContentValues v = new ContentValues();
        v.put(C_HOBBY_ID, e.getHobbyId());
        v.put(C_TITLE, e.getTitle().trim());
        v.put(C_DESCRIPTION, e.getDescription());
        v.put(C_IMAGE_PATH, e.getImagePath());
        v.put(C_PROGRESS_STATUS, e.getProgressStatus());
        v.put(C_ENTRY_DATE, e.getEntryDate());
        return v;
    }

    public long insert(JournalEntry e) {
        ContentValues v = toValues(e);
        v.put(C_CREATED_AT, System.currentTimeMillis());
        return helper.getWritableDatabase().insert(T_JOURNAL, null, v);
    }

    public boolean update(JournalEntry e) {
        return helper.getWritableDatabase().update(T_JOURNAL, toValues(e),
                C_ENTRY_ID + " = ?", new String[]{String.valueOf(e.getId())}) > 0;
    }

    public boolean delete(long entryId) {
        return helper.getWritableDatabase().delete(T_JOURNAL,
                C_ENTRY_ID + " = ?", new String[]{String.valueOf(entryId)}) > 0;
    }

    public JournalEntry getById(long entryId) {
        List<JournalEntry> list = query("WHERE j." + C_ENTRY_ID + " = ?", new String[]{String.valueOf(entryId)});
        return list.isEmpty() ? null : list.get(0);
    }

    /** All entries, newest first. hobbyId <= 0 means all hobbies. */
    public List<JournalEntry> getAll(long hobbyId) {
        if (hobbyId > 0) {
            return query("WHERE j." + C_HOBBY_ID + " = ? ORDER BY j." + C_ENTRY_DATE + " DESC, j." + C_CREATED_AT + " DESC",
                    new String[]{String.valueOf(hobbyId)});
        }
        return query("ORDER BY j." + C_ENTRY_DATE + " DESC, j." + C_CREATED_AT + " DESC", null);
    }

    /** Most recent entries that have a photograph. */
    public List<JournalEntry> getRecentWithPhotos(int limit) {
        return query("WHERE j." + C_IMAGE_PATH + " IS NOT NULL AND j." + C_IMAGE_PATH + " != '' "
                + "ORDER BY j." + C_ENTRY_DATE + " DESC, j." + C_CREATED_AT + " DESC LIMIT " + Math.max(1, limit), null);
    }

    /** Image paths for a hobby's entries (used to delete files when a hobby is removed). */
    public List<String> imagePathsForHobby(long hobbyId) {
        List<String> paths = new ArrayList<>();
        Cursor c = helper.getReadableDatabase().rawQuery("SELECT " + C_IMAGE_PATH + " FROM " + T_JOURNAL
                        + " WHERE " + C_HOBBY_ID + " = ? AND " + C_IMAGE_PATH + " IS NOT NULL",
                new String[]{String.valueOf(hobbyId)});
        try {
            while (c.moveToNext()) paths.add(c.getString(0));
        } finally {
            c.close();
        }
        return paths;
    }

    public int count() {
        Cursor c = helper.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM " + T_JOURNAL, null);
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    /** Number of entries marked Completed (used for the "First Project Completed" badge). */
    public int countCompleted() {
        Cursor c = helper.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM " + T_JOURNAL
                + " WHERE " + C_PROGRESS_STATUS + " = 'Completed'", null);
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    private List<JournalEntry> query(String tail, String[] args) {
        List<JournalEntry> list = new ArrayList<>();
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT j.*, h." + C_HOBBY_NAME + ", h." + C_CATEGORY + " FROM " + T_JOURNAL + " j JOIN "
                        + T_HOBBIES + " h ON h." + C_HOBBY_ID + " = j." + C_HOBBY_ID + " " + tail, args);
        try {
            while (c.moveToNext()) {
                JournalEntry e = new JournalEntry();
                e.setId(c.getLong(c.getColumnIndexOrThrow(C_ENTRY_ID)));
                e.setHobbyId(c.getLong(c.getColumnIndexOrThrow(C_HOBBY_ID)));
                e.setTitle(c.getString(c.getColumnIndexOrThrow(C_TITLE)));
                e.setDescription(c.getString(c.getColumnIndexOrThrow(C_DESCRIPTION)));
                e.setImagePath(c.getString(c.getColumnIndexOrThrow(C_IMAGE_PATH)));
                e.setProgressStatus(c.getString(c.getColumnIndexOrThrow(C_PROGRESS_STATUS)));
                e.setEntryDate(c.getString(c.getColumnIndexOrThrow(C_ENTRY_DATE)));
                e.setCreatedAt(c.getLong(c.getColumnIndexOrThrow(C_CREATED_AT)));
                e.setHobbyName(c.getString(c.getColumnIndexOrThrow(C_HOBBY_NAME)));
                e.setHobbyCategory(c.getString(c.getColumnIndexOrThrow(C_CATEGORY)));
                list.add(e);
            }
        } finally {
            c.close();
        }
        return list;
    }
}
