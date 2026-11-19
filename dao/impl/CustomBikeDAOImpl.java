package ggbackend.dao.impl;

import ggbackend.dao.CustomBikeDAO;
import ggbackend.model.Bike;
import ggbackend.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CustomBikeDAOImpl implements CustomBikeDAO {

    @Override
    public void addBike(Bike bike) {
        String sql = "INSERT INTO bikes (brand, model, displacement, custom_details) VALUES (?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, bike.getBrand());
            pstmt.setString(2, bike.getModel());
            pstmt.setInt(3, bike.getDisplacement());
            pstmt.setString(4, bike.getCustomDetails());

            pstmt.executeUpdate();
            System.out.println("Bike saved: " + bike.getSpecSheet());
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @Override
    public Bike getBikeById(int bikeId) {
        String sql = "SELECT * FROM bikes WHERE bike_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, bikeId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToBike(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public List<Bike> getAllBikes() {
        List<Bike> bikes = new ArrayList<>();
        String sql = "SELECT * FROM bikes";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                bikes.add(mapResultSetToBike(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return bikes;
    }

    @Override
    public boolean updateCustomDetails(int bikeId, String newDetails) {
        String sql = "UPDATE bikes SET custom_details = ? WHERE bike_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, newDetails);
            pstmt.setInt(2, bikeId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean deleteBike(int bikeId) {
        String sql = "DELETE FROM bikes WHERE bike_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, bikeId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private Bike mapResultSetToBike(ResultSet rs) throws SQLException {
        return new Bike(
            rs.getInt("bike_id"),
            rs.getString("brand"),
            rs.getString("model"),
            rs.getInt("displacement"),
            rs.getString("custom_details")
        );
    }
}