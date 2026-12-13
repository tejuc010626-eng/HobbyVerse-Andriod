package com.example.hobbyverse.models;

/** A granted reward: points, a streak leaf or a badge. */
public class Reward {

    public static final String TYPE_POINTS = "POINTS";
    public static final String TYPE_LEAF = "LEAF";
    public static final String TYPE_BADGE = "BADGE";

    private long id;
    private String type;
    private String name;
    private int points;
    private String achievementDate;  // yyyy-MM-dd
    private String eventKey;

    public Reward() {
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getPoints() { return points; }
    public void setPoints(int points) { this.points = points; }

    public String getAchievementDate() { return achievementDate; }
    public void setAchievementDate(String achievementDate) { this.achievementDate = achievementDate; }

    public String getEventKey() { return eventKey; }
    public void setEventKey(String eventKey) { this.eventKey = eventKey; }
}
