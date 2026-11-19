package ggbackend.model;

public class Admin extends User { //[cite: 1]
    private int adminId; //[cite: 1]

    public Admin() {}

    public Admin(int userId, String name, String email, String passwordHash, UserRole role, boolean isActive, int level, int expPoints, int adminId) {
        super(userId, name, email, passwordHash, role, isActive, level, expPoints);
        this.adminId = adminId;
    }

    public void reviewAccessRequests() {
        // Implementation[cite: 1]
    }

    public void approveCreatorPost(CommunityPost post) {
        // Implementation[cite: 1]
    }

    public void configureMerchStore() {
        // Implementation[cite: 1]
    }

    public void viewSystemAnalytics() {
        // Implementation[cite: 1]
    }

    // Getters and Setters
    public int getAdminId() { return adminId; }
    public void setAdminId(int adminId) { this.adminId = adminId; }
}
