package ggbackend.model;

public class Admin extends User {
    private int adminId;

    public Admin() {}

    public Admin(int userId, String name, String email, String passwordHash, UserRole role, boolean isActive, int level, int expPoints, int adminId) {
        super(userId, name, email, passwordHash, role, isActive, level, expPoints);
        this.adminId = adminId;
    }

    public void reviewAccessRequests() {
    }

    public void approveCreatorPost(CommunityPost post) {
    }

    public void configureMerchStore() {
    }

    public void viewSystemAnalytics() {
    }

    // Getters and Setters
    public int getAdminId() { return adminId; }
    public void setAdminId(int adminId) { this.adminId = adminId; }
}
