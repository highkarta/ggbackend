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
        String sql = "INSERT INTO routes (title, distance, elevation_gain, est_time, terrain, rating, best_season) VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, route.getTitle());
            pstmt.setDouble(2, route.getDistance());
            pstmt.setDouble(3, route.getElevationGain());
            pstmt.setString(4, route.getEstTime());
            pstmt.setString(5, route.getTerrain());
            pstmt.setDouble(6, route.getRating());
            pstmt.setString(7, route.getBestSeason());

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
                    rs.getInt("route_id"),
                    rs.getString("title"),
                    rs.getDouble("distance"),
                    rs.getDouble("elevation_gain"),
                    rs.getString("est_time"),
                    rs.getString("terrain"),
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