package ggbackend.model;

public class Creator extends User { //[cite: 1]
    private int creatorId; //[cite: 1]
    private String expertise; //[cite: 1]
    private int YearsExperience; //[cite: 1]
    private ApplicationStatus creatorStatus; //[cite: 1]

    public Creator() {}

    public Creator(int userId, String name, String email, String passwordHash, UserRole role, boolean isActive, int level, int expPoints, int creatorId, String expertise, int yearsExperience, ApplicationStatus creatorStatus) {
        super(userId, name, email, passwordHash, role, isActive, level, expPoints);
        this.creatorId = creatorId;
        this.expertise = expertise;
        this.YearsExperience = yearsExperience;
        this.creatorStatus = creatorStatus;
    }

    public void postOnCommunity() {
        // Implementation[cite: 1]
    }

    public void writeBlog() {
        // Implementation[cite: 1]
    }

    public void applyForCreator() {
        // Implementation[cite: 1]
    }

    // Getters and Setters
    public int getCreatorId() { return creatorId; }
    public void setCreatorId(int creatorId) { this.creatorId = creatorId; }
    public String getExpertise() { return expertise; }
    public void setExpertise(String expertise) { this.expertise = expertise; }
    public int getYearsExperience() { return YearsExperience; }
    public void setYearsExperience(int yearsExperience) { YearsExperience = yearsExperience; }
    public ApplicationStatus getCreatorStatus() { return creatorStatus; }
    public void setCreatorStatus(ApplicationStatus creatorStatus) { this.creatorStatus = creatorStatus; }
}