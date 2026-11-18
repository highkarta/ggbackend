package ggbackend.model;
import java.util.List;
import java.util.ArrayList;

public class Rider extends User {
    private int riderId; //[cite: 1]
    private String licenseNo; //[cite: 1]

    public Rider() {}

    public Rider(int userId, String name, String email, String passwordHash, UserRole role, boolean isActive, int level, int expPoints, int riderId, String licenseNo) {
        super(userId, name, email, passwordHash, role, isActive, level, expPoints);
        this.riderId = riderId;
        this.licenseNo = licenseNo;
    }

    public List<Route> searchRoutes(String query) {
        return new ArrayList<>(); //[cite: 1]
    }

    public void followUser(User user) {
        // Implementation[cite: 1]
    }

    public void updateProgress() {
        // Implementation[cite: 1]
    }
    public int getRiderId() { return riderId; }
    public void setRiderId(int riderId) { this.riderId = riderId; }
    public String getLicenseNo() { return licenseNo; }
    public void setLicenseNo(String licenseNo) { this.licenseNo = licenseNo; }
}