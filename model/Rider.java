package ggbackend.model;

public class Rider extends User {
    private int riderId;
    private String licenseNo;

    public Rider(int userId, String name, String email, String passwordHash,
                 boolean isActive, int level, int expPoints,
                 int riderId, String licenseNo) {
        super(userId, name, email, passwordHash, isActive, level, expPoints);
        this.riderId = riderId;
        this.licenseNo = licenseNo;
    }

    public int getRiderId() { return riderId; }
    public String getLicenseNo() { return licenseNo; }
}