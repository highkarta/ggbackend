package ggbackend.model;

public class Rider extends User {
    private int riderId;
    private String licenseNo;

    public Rider(int userId, String name, String email, String passwordHash,
                 boolean isActive, int level, int expPoints,
                 int riderId, String licenseNo) {
        super(userId, name, email, passwordHash, isActive, level, expPoints);

import java.util.ArrayList;
import java.util.List;

public class Rider extends User {

    private int riderId;
    private String licenseNo;

    public Rider() {}

    public Rider(
        int userId,
        String name,
        String email,
        String passwordHash,
        UserRole role,
        boolean isActive,
        int level,
        int expPoints,
        int riderId,
        String licenseNo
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
        this.riderId = riderId;
        this.licenseNo = licenseNo;
    }

    public int getRiderId() { return riderId; }
    public String getLicenseNo() { return licenseNo; }
}
    public List<Route> searchRoutes(String query) {
        return new ArrayList<>();
    }

    public void followUser(User user) {}

    public void updateProgress() {}

    public int getRiderId() {
        return riderId;
    }

    public void setRiderId(int riderId) {
        this.riderId = riderId;
    }

    public String getLicenseNo() {
        return licenseNo;
    }

    public void setLicenseNo(String licenseNo) {
        this.licenseNo = licenseNo;
    }
}
