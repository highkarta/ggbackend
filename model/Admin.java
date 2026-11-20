package ggbackend.model;

import ggbackend.dao.CustomBikeDAO;
import ggbackend.dao.RiderDAO;
import ggbackend.dao.RouteDAO;
import ggbackend.dao.impl.CustomBikeDAOImpl;
import ggbackend.dao.impl.RiderDAOImpl;
import ggbackend.dao.impl.RouteDAOImpl;
import ggbackend.util.DBConnection;

import ggbackend.enums.ApplicationStatus;
import ggbackend.enums.UserRole;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class Admin extends User {
    private int adminId;

    public Admin() {}

    public Admin(int userId, String name, String email, String passwordHash,
                 UserRole role, boolean isActive, int level, int expPoints, int adminId) {
        super(userId, name, email, passwordHash, role, isActive, level, expPoints);
        this.adminId = adminId;
    }

    // Review and approve a creator's application
    public void reviewAccessRequests(Creator creator, boolean approve) {
        if (creator == null) return;
        ApplicationStatus newStatus = approve ? ApplicationStatus.APPROVED : ApplicationStatus.REJECTED;
        creator.setCreatorStatus(newStatus);
        System.out.println("[Admin #" + adminId + "] Creator " + creator.getName() + " status updated to: " + newStatus);
    }

    public void reviewAccessRequests() {
        System.out.println("[Admin #" + adminId + "] Checking pending creator access requests...");
    }

    // Approve a community post
    public void approveCreatorPost(CommunityPost post) {
        if (post == null) return;
        System.out.println("[Admin #" + adminId + "] Approved Post #" + post.getPostId() + ": \"" + post.getContent() + "\"");
    }

    // Configure merch store status
    public void configureMerchStore(boolean isLive) {
        System.out.println("[Admin #" + adminId + "] Merch Store is now " + (isLive ? "OPEN" : "CLOSED"));
    }

    public void configureMerchStore() {
        configureMerchStore(true);
    }

    // Pull live system analytics directly from MySQL
    public void viewSystemAnalytics() {
        RouteDAO routeDAO = new RouteDAOImpl();
        RiderDAO riderDAO = new RiderDAOImpl();
        CustomBikeDAO bikeDAO = new CustomBikeDAOImpl();

        System.out.println("=== Gear & Ghats System Analytics ===");
        System.out.println("Total Routes : " + routeDAO.getAllRoutes().size());
        System.out.println("Total Riders : " + riderDAO.getAllRiders().size());
        System.out.println("Total Bikes  : " + bikeDAO.getAllBikes().size());
    }

    // Fetch an Admin from MySQL by email using a JOIN on users and admins
    public static Admin getAdminByEmail(String email) {
        String sql = "SELECT u.user_id, u.name, u.email, u.password_hash, u.role, u.is_active, u.level, u.exp_points, " +
                     "a.admin_id " +
                     "FROM users u INNER JOIN admins a ON u.user_id = a.user_id " +
                     "WHERE u.email = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, email);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    UserRole userRole = UserRole.valueOf(rs.getString("role"));
                    return new Admin(
                        rs.getInt("user_id"),
                        rs.getString("name"),
                        rs.getString("email"),
                        rs.getString("password_hash"),
                        userRole,
                        rs.getBoolean("is_active"),
                        rs.getInt("level"),
                        rs.getInt("exp_points"),
                        rs.getInt("admin_id")
                    );
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public int getAdminId() { return adminId; }
    public void setAdminId(int adminId) { this.adminId = adminId; }
}