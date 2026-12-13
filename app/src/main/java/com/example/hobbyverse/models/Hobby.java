package com.example.hobbyverse.models;

/**
 * A hobby plus statistics derived from its sessions and milestones.
 * Derived fields are filled by HobbyDao queries and are never written back.
 */
public class Hobby {

    private long id;
    private String name;
    private String description;
    private String category;
    private String coverImage;
    private int weeklyGoalMinutes;
    private String learningGoal;
    private String startDate;
    private long createdAt;

    // Derived (read-only) statistics
    private long totalSeconds;
    private long weekSeconds;
    private int sessionCount;
    private int milestonesTotal;
    private int milestonesCompleted;
    private String lastPracticedDate;

    public Hobby() {
    }

    /** Learning progress: share of completed milestones, 0-100. */
    public int getProgressPercent() {
        if (milestonesTotal == 0) return 0;
        return Math.round(milestonesCompleted * 100f / milestonesTotal);
    }

    /** Weekly goal progress, 0-100 (capped). */
    public int getWeeklyGoalPercent() {
        if (weeklyGoalMinutes <= 0) return 0;
        int pct = Math.round((weekSeconds / 60f) * 100f / weeklyGoalMinutes);
        return Math.min(100, pct);
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getCoverImage() { return coverImage; }
    public void setCoverImage(String coverImage) { this.coverImage = coverImage; }

    public int getWeeklyGoalMinutes() { return weeklyGoalMinutes; }
    public void setWeeklyGoalMinutes(int weeklyGoalMinutes) { this.weeklyGoalMinutes = weeklyGoalMinutes; }

    public String getLearningGoal() { return learningGoal; }
    public void setLearningGoal(String learningGoal) { this.learningGoal = learningGoal; }

    public String getStartDate() { return startDate; }
    public void setStartDate(String startDate) { this.startDate = startDate; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getTotalSeconds() { return totalSeconds; }
    public void setTotalSeconds(long totalSeconds) { this.totalSeconds = totalSeconds; }

    public long getWeekSeconds() { return weekSeconds; }
    public void setWeekSeconds(long weekSeconds) { this.weekSeconds = weekSeconds; }

    public int getSessionCount() { return sessionCount; }
    public void setSessionCount(int sessionCount) { this.sessionCount = sessionCount; }

    public int getMilestonesTotal() { return milestonesTotal; }
    public void setMilestonesTotal(int milestonesTotal) { this.milestonesTotal = milestonesTotal; }

    public int getMilestonesCompleted() { return milestonesCompleted; }
    public void setMilestonesCompleted(int milestonesCompleted) { this.milestonesCompleted = milestonesCompleted; }

    public String getLastPracticedDate() { return lastPracticedDate; }
    public void setLastPracticedDate(String lastPracticedDate) { this.lastPracticedDate = lastPracticedDate; }
}
