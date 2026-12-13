package com.example.hobbyverse.utils;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Persistent, timestamp-based session timer.
 *
 * Nothing ticks in the background: the store keeps the time accumulated in finished run
 * segments plus the wall-clock start of the current segment. Elapsed time is always
 * {@code accumulated + (now - runningSince)}, so the timer stays correct when the app is
 * backgrounded, killed or the device restarts. Writes use commit() so state survives a sudden kill.
 */
public class TimerStore {

    public enum State { IDLE, RUNNING, PAUSED, STOPPED }

    private static final String PREFS = "hobbyverse_timer";
    private static final String K_HOBBY = "hobby_id";
    private static final String K_FIRST_START = "first_start";
    private static final String K_ACCUMULATED = "accumulated";
    private static final String K_RUNNING_SINCE = "running_since";
    private static final String K_STOPPED_AT = "stopped_at";
    private static final String K_NOTES = "notes";

    private final SharedPreferences prefs;

    public TimerStore(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public long getHobbyId() {
        return prefs.getLong(K_HOBBY, -1L);
    }

    public boolean isActive() {
        return getHobbyId() > 0;
    }

    public State getState() {
        if (!isActive()) return State.IDLE;
        if (prefs.getLong(K_STOPPED_AT, 0L) > 0) return State.STOPPED;
        if (prefs.getLong(K_RUNNING_SINCE, 0L) > 0) return State.RUNNING;
        return State.PAUSED;
    }

    /** Active (non-paused) time in milliseconds. */
    public long getElapsedMs(long now) {
        long accumulated = prefs.getLong(K_ACCUMULATED, 0L);
        long runningSince = prefs.getLong(K_RUNNING_SINCE, 0L);
        if (runningSince > 0) accumulated += Math.max(0L, now - runningSince);
        return Math.max(0L, accumulated);
    }

    public long getFirstStart() {
        return prefs.getLong(K_FIRST_START, 0L);
    }

    public long getStoppedAt() {
        return prefs.getLong(K_STOPPED_AT, 0L);
    }

    public String getNotes() {
        return prefs.getString(K_NOTES, "");
    }

    public void setNotes(String notes) {
        if (isActive()) prefs.edit().putString(K_NOTES, notes).apply();
    }

    public void start(long hobbyId, long now) {
        prefs.edit()
                .putLong(K_HOBBY, hobbyId)
                .putLong(K_FIRST_START, now)
                .putLong(K_ACCUMULATED, 0L)
                .putLong(K_RUNNING_SINCE, now)
                .putLong(K_STOPPED_AT, 0L)
                .commit();
    }

    public void pause(long now) {
        if (getState() != State.RUNNING) return;
        prefs.edit()
                .putLong(K_ACCUMULATED, getElapsedMs(now))
                .putLong(K_RUNNING_SINCE, 0L)
                .commit();
    }

    public void resume(long now) {
        if (getState() != State.PAUSED) return;
        prefs.edit().putLong(K_RUNNING_SINCE, now).commit();
    }

    /** Freezes the elapsed time; the session can then be saved or discarded. */
    public void stop(long now) {
        State state = getState();
        if (state == State.IDLE || state == State.STOPPED) return;
        prefs.edit()
                .putLong(K_ACCUMULATED, getElapsedMs(now))
                .putLong(K_RUNNING_SINCE, 0L)
                .putLong(K_STOPPED_AT, now)
                .commit();
    }

    /** Continues a stopped (not yet saved) session, e.g. if Stop was pressed by mistake. */
    public void resumeAfterStop(long now) {
        if (getState() != State.STOPPED) return;
        prefs.edit()
                .putLong(K_STOPPED_AT, 0L)
                .putLong(K_RUNNING_SINCE, now)
                .commit();
    }

    public void clear() {
        prefs.edit().clear().commit();
    }
}
