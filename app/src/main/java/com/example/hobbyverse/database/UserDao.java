package com.example.hobbyverse.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

import com.example.hobbyverse.models.User;

import static com.example.hobbyverse.database.DatabaseHelper.*;

/** Reads and updates the single local user profile. */
public class UserDao {

    private final DatabaseHelper helper;

    public UserDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    public User get() {
        Cursor c = helper.getReadableDatabase().rawQuery("SELECT * FROM " + T_USERS
                + " WHERE " + C_USER_ID + " = ?", new String[]{String.valueOf(DEFAULT_USER_ID)});
        try {
            if (c.moveToFirst()) {
                return new User(
                        c.getLong(c.getColumnIndexOrThrow(C_USER_ID)),
                        c.getString(c.getColumnIndexOrThrow(C_USER_NAME)),
                        c.getString(c.getColumnIndexOrThrow(C_PROFILE_IMAGE)));
            }
            return new User(DEFAULT_USER_ID, "Friend", null);
        } finally {
            c.close();
        }
    }

    public void update(String name, String profileImage) {
        ContentValues v = new ContentValues();
        v.put(C_USER_ID, DEFAULT_USER_ID);
        v.put(C_USER_NAME, (name == null || name.trim().isEmpty()) ? "Friend" : name.trim());
        v.put(C_PROFILE_IMAGE, profileImage);
        helper.getWritableDatabase().replace(T_USERS, null, v);
    }
}
