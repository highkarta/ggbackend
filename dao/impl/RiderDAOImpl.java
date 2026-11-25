package ggbackend.dao.impl;

import ggbackend.dao.RiderDAO;
import ggbackend.model.Rider;
import ggbackend.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class RiderDAOImpl implements RiderDAO {

    @Override
    public void addRider(Rider rider) {
        String userSql = "INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points) " +
                         "VALUES (?, ?, ?, 'RIDER', ?, ?, ?)";
        String riderSql = "INSERT INTO riders (user_id, license_no) VALUES (?, ?)";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);

            try (PreparedStatement userStmt = conn.prepareStatement(userSql, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement riderStmt = conn.prepareStatement(riderSql)) {

                userStmt.setString(1, rider.getName());
                userStmt.setString(2, rider.getEmail());
                userStmt.setString(3, rider.getPasswordHash());
                userStmt.setBoolean(4, rider.isActive());
                userStmt.setInt(5, rider.getLevel());
                userStmt.setInt(6, rider.getExpPoints());
                userStmt.executeUpdate();

                try (ResultSet generatedKeys = userStmt.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        int userId = generatedKeys.getInt(1);

                        riderStmt.setInt(1, userId);
                        riderStmt.setString(2, rider.getLicenseNo());
                        riderStmt.executeUpdate();
                    } else {
                        throw new SQLException("Creating user failed, no ID obtained.");
                    }
                }

                conn.commit();
                System.out.println("Rider saved: " + rider.getName());
            } catch (SQLException e) {
                conn.rollback();
                e.printStackTrace();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @Override
    public Rider getRiderById(int riderId) {
        String sql = "SELECT u.user_id, u.name, u.email, u.password_hash, u.is_active, u.level, u.exp_points, " +
                     "r.rider_id, r.license_no " +
                     "FROM users u INNER JOIN riders r ON u.user_id = r.user_id " +
                     "WHERE r.rider_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, riderId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToRider(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public List<Rider> getAllRiders() {
        List<Rider> riders = new ArrayList<>();
        String sql = "SELECT u.user_id, u.name, u.email, u.password_hash, u.is_active, u.level, u.exp_points, " +
                     "r.rider_id, r.license_no " +
                     "FROM users u INNER JOIN riders r ON u.user_id = r.user_id";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                riders.add(mapResultSetToRider(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return riders;
    }

    @Override
    public boolean updateLicense(int riderId, String newLicenseNo) {
        String sql = "UPDATE riders SET license_no = ? WHERE rider_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, newLicenseNo);
            pstmt.setInt(2, riderId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean deleteRider(int riderId) {
        String findUserSql = "SELECT user_id FROM riders WHERE rider_id = ?";
        String deleteRiderSql = "DELETE FROM riders WHERE rider_id = ?";
        String deleteUserSql = "DELETE FROM users WHERE user_id = ? AND role = 'RIDER'";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);

            try (PreparedStatement findStmt = conn.prepareStatement(findUserSql);
                 PreparedStatement deleteRiderStmt = conn.prepareStatement(deleteRiderSql);
                 PreparedStatement deleteUserStmt = conn.prepareStatement(deleteUserSql)) {

                findStmt.setInt(1, riderId);
                int userId = -1;
                try (ResultSet rs = findStmt.executeQuery()) {
                    if (rs.next()) {
                        userId = rs.getInt("user_id");
                    } else {
                        conn.rollback();
                        return false;
                    }
                }

                deleteRiderStmt.setInt(1, riderId);
                deleteRiderStmt.executeUpdate();

                deleteUserStmt.setInt(1, userId);
                int rowsAffected = deleteUserStmt.executeUpdate();

                conn.commit();
                return rowsAffected > 0;
            } catch (SQLException e) {
                conn.rollback();
                e.printStackTrace();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private Rider mapResultSetToRider(ResultSet rs) throws SQLException {
        return new Rider(
            rs.getInt("user_id"),
            rs.getString("name"),
            rs.getString("email"),
            rs.getString("password_hash"),
            rs.getBoolean("is_active"),
            rs.getInt("level"),
            rs.getInt("exp_points"),
            rs.getInt("rider_id"),
            rs.getString("license_no")
        );
    }
}