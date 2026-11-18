package ggbackend.dao.impl;

import ggbackend.dao.RouteDAO;
import ggbackend.model.Route;
import ggbackend.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class RouteDAOImpl implements RouteDAO {

    @Override
    public void addRoute(Route route) {
        String sql = "INSERT INTO routes (route_id, title, image_url, riders_count, difficulty, terrain, distance_km, elevation_gain_m, est_time, rating, best_season) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, route.getRouteId());
            pstmt.setString(2, route.getTitle());
            pstmt.setString(3, route.getImageUrl());
            pstmt.setInt(4, route.getRidersCount());
            pstmt.setString(5, route.getDifficulty());
            pstmt.setString(6, route.getTerrain());
            pstmt.setDouble(7, route.getDistanceKm());
            pstmt.setDouble(8, route.getElevationGainM());
            pstmt.setString(9, route.getEstTime());
            pstmt.setDouble(10, route.getRating());
            pstmt.setString(11, route.getBestSeason());

            pstmt.executeUpdate();
            System.out.println("Route saved: " + route.getTitle());
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @Override
    public List<Route> getAllRoutes() {
        List<Route> routes = new ArrayList<>();
        String sql = "SELECT * FROM routes";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                Route route = new Route(
                    rs.getString("route_id"),
                    rs.getString("title"),
                    rs.getString("image_url"),
                    rs.getInt("riders_count"),
                    rs.getString("difficulty"),
                    rs.getString("terrain"),
                    rs.getDouble("distance_km"),
                    rs.getDouble("elevation_gain_m"),
                    rs.getString("est_time"),
                    rs.getDouble("rating"),
                    rs.getString("best_season")
                );
                routes.add(route);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return routes;
    }
}