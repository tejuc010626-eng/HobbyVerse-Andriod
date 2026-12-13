package com.example.hobbyverse.models;

/** A personal learning milestone attached to a hobby. */
public class Milestone {

    private long id;
    private long hobbyId;
    private String title;
    private String description;
    private boolean completed;
    private String completionDate;  // yyyy-MM-dd or null
    private long createdAt;

    // Joined, read-only
    private String hobbyName;

    public Milestone() {
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getHobbyId() { return hobbyId; }
    public void setHobbyId(long hobbyId) { this.hobbyId = hobbyId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }

    public String getCompletionDate() { return completionDate; }
    public void setCompletionDate(String completionDate) { this.completionDate = completionDate; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public String getHobbyName() { return hobbyName; }
    public void setHobbyName(String hobbyName) { this.hobbyName = hobbyName; }
}
