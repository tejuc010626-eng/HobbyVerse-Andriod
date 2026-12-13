package com.example.hobbyverse.models;

/** Activity streak state (single row). */
public class Streak {

    private int currentStreak;
    private int longestStreak;
    private String lastActiveDate;  // yyyy-MM-dd or null

    public Streak() {
    }

    public Streak(int currentStreak, int longestStreak, String lastActiveDate) {
        this.currentStreak = currentStreak;
        this.longestStreak = longestStreak;
        this.lastActiveDate = lastActiveDate;
    }

    public int getCurrentStreak() { return currentStreak; }
    public void setCurrentStreak(int currentStreak) { this.currentStreak = currentStreak; }

    public int getLongestStreak() { return longestStreak; }
    public void setLongestStreak(int longestStreak) { this.longestStreak = longestStreak; }

    public String getLastActiveDate() { return lastActiveDate; }
    public void setLastActiveDate(String lastActiveDate) { this.lastActiveDate = lastActiveDate; }
}
