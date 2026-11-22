package ggbackend.service;

import ggbackend.util.DBConnection;
import ggbackend.util.GPXParser;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import ggbackend.util.ConcurrencyManager;
import java.util.concurrent.CompletableFuture;

public class MapIntegrationService {

    // Allow any user/creator to add a new waypoint to an existing route
    public void addWaypoint(String routeId, String name, String type, String description, double lat, double lon) {
        String sql = "INSERT INTO route_waypoints (route_id, name, type, description, latitude, longitude) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, routeId);
            pstmt.setString(2, name);
            pstmt.setString(3, type);
            pstmt.setString(4, description);
            pstmt.setDouble(5, lat);
            pstmt.setDouble(6, lon);

            pstmt.executeUpdate();
            System.out.println("Waypoint added to " + routeId + ": " + name);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Fetch all waypoints for a route directly from MySQL
    public List<String[]> getWaypoints(String routeId) {
        List<String[]> waypoints = new ArrayList<>();
        String sql = "SELECT name, type, latitude, longitude FROM route_waypoints WHERE route_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, routeId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    waypoints.add(new String[]{
                        rs.getString("name"),
                        rs.getString("type"),
                        String.valueOf(rs.getDouble("latitude")),
                        String.valueOf(rs.getDouble("longitude"))
                    });
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return waypoints;
    }

    // Export live MySQL waypoints to a .gpx file
    public String exportRouteToGPX(String routeId, String routeTitle) {
        List<String[]> waypoints = getWaypoints(routeId);
        if (waypoints.isEmpty()) {
            System.out.println("No waypoints found in database for: " + routeId);
            return null;
        }
        return GPXParser.exportToGPX(routeId, routeTitle, waypoints, "ggbackend/resources/gpx");
    }

    // Calculate straight-line GPS distance in km between two coordinates (Haversine)
    public double calculateDistanceKm(double lat1, double lon1, double lat2, double lon2) {
        final int EARTH_RADIUS_KM = 6371;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                 + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                 * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return EARTH_RADIUS_KM * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
    public CompletableFuture<String> exportRouteToGPXAsync(String routeId, String routeTitle) {
        return CompletableFuture.supplyAsync(() -> {
            String threadName = Thread.currentThread().getName();
            System.out.println("[" + threadName + "] Exporting GPX XML for " + routeTitle + "...");
            String filePath = exportRouteToGPX(routeId, routeTitle);
            System.out.println("[" + threadName + "] GPX export complete: " + filePath);
            return filePath;
        }, ConcurrencyManager.getExecutor());
    }
}