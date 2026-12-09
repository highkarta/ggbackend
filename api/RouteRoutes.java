package ggbackend.api;

import io.javalin.Javalin;
import ggbackend.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class RouteRoutes {

    private RouteRoutes() {
    }

    public static void register(Javalin app) {

        // ==========================================
        // GET ALL ROUTES
        // GET /api/routes
        // ==========================================

        app.get("/api/routes", ctx -> {

            String sql =
                "SELECT route_id, title, image_url, riders_count, " +
                "difficulty, terrain, distance_km, elevation_gain_m, " +
                "est_time, rating, best_season FROM routes ORDER BY title";

            List<Map<String, Object>> routes = new ArrayList<>();

            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery()) {

                while (rs.next()) {

                    Map<String, Object> route = new HashMap<>();

                    route.put("route_id", rs.getString("route_id"));
                    route.put("title", rs.getString("title"));
                    route.put("image_url", rs.getString("image_url"));
                    route.put("riders_count", rs.getInt("riders_count"));
                    route.put("difficulty", rs.getString("difficulty"));
                    route.put("terrain", rs.getString("terrain"));
                    route.put("distance_km", rs.getDouble("distance_km"));
                    route.put("elevation_gain_m", rs.getDouble("elevation_gain_m"));
                    route.put("est_time", rs.getString("est_time"));
                    route.put("rating", rs.getDouble("rating"));
                    route.put("best_season", rs.getString("best_season"));

                    routes.add(route);
                }

                ctx.json(Map.of(
                    "status", "success",
                    "count", routes.size(),
                    "routes", routes
                ));

            } catch (SQLException e) {

                e.printStackTrace();
                ctx.status(500);

                ctx.json(Map.of(
                    "status", "error",
                    "message", "Unable to fetch routes."
                ));
            }
        });

        // ==========================================
        // GET ROUTE DETAILS WITH WAYPOINTS
        // GET /api/routes/{routeId}
        // ==========================================

        app.get("/api/routes/{routeId}", ctx -> {

            String routeId = ctx.pathParam("routeId");

            String routeSql =
                "SELECT route_id, title, image_url, riders_count, " +
                "difficulty, terrain, distance_km, elevation_gain_m, " +
                "est_time, rating, best_season FROM routes WHERE route_id = ?";

            String waypointSql =
                "SELECT waypoint_id, route_id, name, type, " +
                "description, latitude, longitude FROM route_waypoints " +
                "WHERE route_id = ? ORDER BY waypoint_id";

            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement routeStmt =
                     conn.prepareStatement(routeSql)) {

                routeStmt.setString(1, routeId);

                Map<String, Object> route = new HashMap<>();

                try (ResultSet rs = routeStmt.executeQuery()) {

                    if (!rs.next()) {
                        ctx.status(404);

                        ctx.json(Map.of(
                            "status", "error",
                            "message", "Route not found."
                        ));
                        return;
                    }

                    route.put("route_id", rs.getString("route_id"));
                    route.put("title", rs.getString("title"));
                    route.put("image_url", rs.getString("image_url"));
                    route.put("riders_count", rs.getInt("riders_count"));
                    route.put("difficulty", rs.getString("difficulty"));
                    route.put("terrain", rs.getString("terrain"));
                    route.put("distance_km", rs.getDouble("distance_km"));
                    route.put("elevation_gain_m", rs.getDouble("elevation_gain_m"));
                    route.put("est_time", rs.getString("est_time"));
                    route.put("rating", rs.getDouble("rating"));
                    route.put("best_season", rs.getString("best_season"));
                }

                List<Map<String, Object>> waypoints = new ArrayList<>();

                try (PreparedStatement waypointStmt =
                         conn.prepareStatement(waypointSql)) {

                    waypointStmt.setString(1, routeId);

                    try (ResultSet rs = waypointStmt.executeQuery()) {

                        while (rs.next()) {

                            Map<String, Object> waypoint = new HashMap<>();

                            waypoint.put("waypoint_id", rs.getInt("waypoint_id"));
                            waypoint.put("route_id", rs.getString("route_id"));
                            waypoint.put("name", rs.getString("name"));
                            waypoint.put("type", rs.getString("type"));
                            waypoint.put("description", rs.getString("description"));
                            waypoint.put("latitude", rs.getDouble("latitude"));
                            waypoint.put("longitude", rs.getDouble("longitude"));

                            waypoints.add(waypoint);
                        }
                    }
                }

                route.put("waypoints", waypoints);

                ctx.json(Map.of(
                    "status", "success",
                    "route", route
                ));

            } catch (SQLException e) {

                e.printStackTrace();
                ctx.status(500);

                ctx.json(Map.of(
                    "status", "error",
                    "message", "Unable to fetch route details."
                ));
            }
        });
    }
}
