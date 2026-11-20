package ggbackend.model;

import ggbackend.util.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class Creator extends User {
    private int creatorId;
    private String expertise;
    private int yearsExperience;
public class Creator extends User {

    private int creatorId;
    private String expertise;
    private int YearsExperience;
    private ApplicationStatus creatorStatus;

    public Creator() {}

    public Creator(int userId, String name, String email, String passwordHash,
                   UserRole role, boolean isActive, int level, int expPoints,
                   int creatorId, String expertise, int yearsExperience,
                   ApplicationStatus creatorStatus) {
        super(userId, name, email, passwordHash, role, isActive, level, expPoints);
    public Creator(
        int userId,
        String name,
        String email,
        String passwordHash,
        UserRole role,
        boolean isActive,
        int level,
        int expPoints,
        int creatorId,
        String expertise,
        int yearsExperience,
        ApplicationStatus creatorStatus
    ) {
        super(
            userId,
            name,
            email,
            passwordHash,
            role,
            isActive,
            level,
            expPoints
        );
        this.creatorId = creatorId;
        this.expertise = expertise;
        this.yearsExperience = yearsExperience;
        this.creatorStatus = creatorStatus;
    }

    // Fetch a Creator from MySQL by email using a JOIN on users and creators
    public static Creator getCreatorByEmail(String email) {
        String sql = "SELECT u.user_id, u.name, u.email, u.password_hash, u.role, u.is_active, u.level, u.exp_points, " +
                     "c.creator_id, c.expertise, c.years_experience, c.creator_status " +
                     "FROM users u INNER JOIN creators c ON u.user_id = c.user_id " +
                     "WHERE u.email = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, email);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    ApplicationStatus status = ApplicationStatus.valueOf(rs.getString("creator_status"));
                    UserRole userRole = UserRole.valueOf(rs.getString("role"));
                    return new Creator(
                        rs.getInt("user_id"),
                        rs.getString("name"),
                        rs.getString("email"),
                        rs.getString("password_hash"),
                        userRole,
                        rs.getBoolean("is_active"),
                        rs.getInt("level"),
                        rs.getInt("exp_points"),
                        rs.getInt("creator_id"),
                        rs.getString("expertise"),
                        rs.getInt("years_experience"),
                        status
                    );
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public void applyForCreator() {
        this.creatorStatus = ApplicationStatus.APPLIED;
        System.out.println("[Creator] " + getName() + " applied for Creator access. Status: " + creatorStatus);
    }

    public CommunityPost postOnCommunity(int postId, String content, String mediaUrl) {
        if (creatorStatus != ApplicationStatus.APPROVED) {
            System.out.println("[Creator] Access denied: " + getName() + " must be APPROVED before posting.");
            return null;
        }
        CommunityPost post = new CommunityPost(postId, content, mediaUrl);
        System.out.println("[Creator #" + creatorId + "] Published Community Post #" + postId + ": " + content);
        return post;
    }

    public void writeBlog(String title, String markdownContent) {
        if (creatorStatus != ApplicationStatus.APPROVED) {
            System.out.println("[Creator] Access denied: " + getName() + " must be APPROVED before writing blogs.");
            return;
        }
        System.out.println("[Creator #" + creatorId + "] Published Blog: \"" + title + "\" (" + markdownContent.length() + " chars)");
    }

    public int getCreatorId() { return creatorId; }
    public void setCreatorId(int creatorId) { this.creatorId = creatorId; }

    public String getExpertise() { return expertise; }
    public void setExpertise(String expertise) { this.expertise = expertise; }

    public int getYearsExperience() { return yearsExperience; }
    public void setYearsExperience(int yearsExperience) { this.yearsExperience = yearsExperience; }

    public ApplicationStatus getCreatorStatus() { return creatorStatus; }
    public void setCreatorStatus(ApplicationStatus creatorStatus) { this.creatorStatus = creatorStatus; }
}
    public void postOnCommunity() {}

    public void writeBlog() {}

    public void applyForCreator() {}

    // Getters and Setters
    public int getCreatorId() {
        return creatorId;
    }

    public void setCreatorId(int creatorId) {
        this.creatorId = creatorId;
    }

    public String getExpertise() {
        return expertise;
    }

    public void setExpertise(String expertise) {
        this.expertise = expertise;
    }

    public int getYearsExperience() {
        return YearsExperience;
    }

    public void setYearsExperience(int yearsExperience) {
        YearsExperience = yearsExperience;
    }

    public ApplicationStatus getCreatorStatus() {
        return creatorStatus;
    }

    public void setCreatorStatus(ApplicationStatus creatorStatus) {
        this.creatorStatus = creatorStatus;
    }
}
