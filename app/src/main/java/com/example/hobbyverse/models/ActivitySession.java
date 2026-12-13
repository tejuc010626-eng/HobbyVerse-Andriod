package com.example.hobbyverse.models;

/** One recorded hobby session. Sessions are only ever inserted, never overwritten. */
public class ActivitySession {

    private long id;
    private long hobbyId;
    private long startTime;      // epoch millis
    private long endTime;        // epoch millis
    private long durationSeconds;
    private String notes;
    private String sessionDate;  // yyyy-MM-dd (local)

    // Joined, read-only
    private String hobbyName;

    public ActivitySession() {
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getHobbyId() { return hobbyId; }
    public void setHobbyId(long hobbyId) { this.hobbyId = hobbyId; }

    public long getStartTime() { return startTime; }
    public void setStartTime(long startTime) { this.startTime = startTime; }

    public long getEndTime() { return endTime; }
    public void setEndTime(long endTime) { this.endTime = endTime; }

    public long getDurationSeconds() { return durationSeconds; }
    public void setDurationSeconds(long durationSeconds) { this.durationSeconds = durationSeconds; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getSessionDate() { return sessionDate; }
    public void setSessionDate(String sessionDate) { this.sessionDate = sessionDate; }

    public String getHobbyName() { return hobbyName; }
    public void setHobbyName(String hobbyName) { this.hobbyName = hobbyName; }
}
