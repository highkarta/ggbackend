package ggbackend.model;

public class User {
public abstract class User {

    protected int userId;
    protected String name;
    protected String email;
    protected String passwordHash;
    protected UserRole role;
    protected boolean isActive;
    protected int level;
    protected int expPoints;

    // 1. Default constructor (fixes Creator() and Admin())
    public User() {}

    // 2. Full 8-parameter constructor (used by Admin)
    public User(int userId, String name, String email, String passwordHash,
                UserRole role, boolean isActive, int level, int expPoints) {
    public User(
        int userId,
        String name,
        String email,
        String passwordHash,
        UserRole role,
        boolean isActive,
        int level,
        int expPoints
    ) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.isActive = isActive;
        this.level = level;
        this.expPoints = expPoints;
    }

    // 3. 7-parameter constructor (used by Rider & Creator)
    public User(int userId, String name, String email, String passwordHash,
                boolean isActive, int level, int expPoints) {
        this(userId, name, email, passwordHash, UserRole.RIDERS, isActive, level, expPoints);
    }

    public int getUserId() { return userId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public UserRole getRole() { return role; }
    public boolean isActive() { return isActive; }
    public int getLevel() { return level; }
    public int getExpPoints() { return expPoints; }
}
    public String getProfile() {
        return "Profile Info";
    }

    public void updateProfileInfo(String photoUrl, String bio) {}

    public void incrementProgress(int points) {
        this.expPoints += points;
    }

    // Getters and Setters
    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public UserRole getRole() {
        return role;
    }

    public void setRole(UserRole role) {
        this.role = role;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public int getExpPoints() {
        return expPoints;
    }

    public void setExpPoints(int expPoints) {
        this.expPoints = expPoints;
    }
}
