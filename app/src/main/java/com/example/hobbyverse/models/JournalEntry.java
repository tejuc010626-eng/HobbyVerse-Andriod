package com.example.hobbyverse.models;

/** A photo journal entry documenting progress on a hobby. */
public class JournalEntry {

    public static final String STATUS_STARTED = "Started";
    public static final String STATUS_IN_PROGRESS = "In Progress";
    public static final String STATUS_MILESTONE = "Milestone Reached";
    public static final String STATUS_COMPLETED = "Completed";

    public static final String[] STATUSES = {
            STATUS_STARTED, STATUS_IN_PROGRESS, STATUS_MILESTONE, STATUS_COMPLETED
    };

    private long id;
    private long hobbyId;
    private String title;
    private String description;
    private String imagePath;
    private String progressStatus;
    private String entryDate;   // yyyy-MM-dd
    private long createdAt;

    // Joined, read-only
    private String hobbyName;
    private String hobbyCategory;

    public JournalEntry() {
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getHobbyId() { return hobbyId; }
    public void setHobbyId(long hobbyId) { this.hobbyId = hobbyId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

    public String getProgressStatus() { return progressStatus; }
    public void setProgressStatus(String progressStatus) { this.progressStatus = progressStatus; }

    public String getEntryDate() { return entryDate; }
    public void setEntryDate(String entryDate) { this.entryDate = entryDate; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public String getHobbyName() { return hobbyName; }
    public void setHobbyName(String hobbyName) { this.hobbyName = hobbyName; }

    public String getHobbyCategory() { return hobbyCategory; }
    public void setHobbyCategory(String hobbyCategory) { this.hobbyCategory = hobbyCategory; }
}
