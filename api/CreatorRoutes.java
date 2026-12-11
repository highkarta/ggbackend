package ggbackend.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ggbackend.util.AuthUtil;
import ggbackend.util.DBConnection;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.Handler;
import io.javalin.http.UploadedFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import ggbackend.util.ServerConfig;

/**
 * Creator route submissions + admin approval endpoints.
 * Auth is the existing gg_session cookie resolved through AuthUtil.
 */
public final class CreatorRoutes {

    private static final String ALLOWED_ORIGIN =
        ServerConfig.FRONTEND_ORIGIN;

private static final String IMAGE_BASE_URL =
        ServerConfig.ROUTE_IMAGE_BASE_URL;
    private static final Pattern IMAGE_NAME =
        Pattern.compile("[0-9a-f\\-]{36}\\.(png|jpg)");
    private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Object PUBLISH_LOCK = new Object();

    // Same values as the existing routes table / Explore filters
    private static final Set<String> DIFFICULTIES =
        Set.of("Easy", "Intermediate", "Advanced", "Expert");
    private static final Set<String> TERRAINS =
        Set.of("Mountain", "Gravel", "Off-Road", "Paved", "Coastal");
    private static final Set<String> WAYPOINT_TYPES =
        Set.of("Stop", "Viewpoint", "Mountain Pass",
               "Cafe / Food Break", "Scenic Photo Spot");

    private CreatorRoutes() {
    }

    private static class ApiError extends Exception {
        final int status;

        ApiError(int status, String message) {
            super(message);
            this.status = status;
        }
    }

    private record Waypoint(String name, double lat, double lng,
                            String description, String type, String time) {}

    private record RouteInput(String title, String description,
                              String difficulty, String terrain,
                              double distanceKm, double elevationM,
                              String estTime, String bestSeason,
                              String imageUrl, List<Waypoint> waypoints) {}

    private record ParsedRequest(RouteInput input, UploadedFile cover) {}

    // ==========================================
    // REGISTER ENDPOINTS
    // ==========================================

    public static void register(Javalin app, Path uploadDir) {

        // ---------- CREATOR ----------

        app.get("/api/creator/routes", safe(ctx -> {
            Integer userId = requireRole(ctx, "CREATOR");
            if (userId == null) return;

            try (Connection conn = DBConnection.getConnection()) {
                List<Map<String, Object>> list = querySubmissions(
                    conn, "s.creator_user_id = ?",
                    "s.created_at DESC, s.submission_id DESC",
                    false, userId);

                ctx.json(Map.of("status", "success", "submissions", list));
            }
        }));

        app.get("/api/creator/routes/{submissionId}", safe(ctx -> {
            Integer userId = requireRole(ctx, "CREATOR");
            if (userId == null) return;

            int id = parseId(ctx);

            try (Connection conn = DBConnection.getConnection()) {
                Map<String, Object> sub = findOne(
                    conn, "s.submission_id = ? AND s.creator_user_id = ?",
                    false, id, userId);

                if (sub == null) throw new ApiError(404, "Submission not found.");

                ctx.json(Map.of("status", "success", "submission", sub));
            }
        }));

        app.post("/api/creator/routes", safe(ctx -> {
            if (!originAllowed(ctx)) return;
            Integer userId = requireRole(ctx, "CREATOR");
            if (userId == null) return;

            ParsedRequest req = parseRequest(ctx);

            if (req.cover() == null) {
                throw new ApiError(400, "A cover image is required.");
            }

            String fileName = saveImage(req.cover(), uploadDir);
            boolean committed = false;

            try (Connection conn = DBConnection.getConnection()) {
                conn.setAutoCommit(false);
                int id;

                try {
                    RouteInput r = req.input();

                    try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO route_submissions (creator_user_id, title, "
                        + "description, difficulty, terrain, distance_km, "
                        + "elevation_gain_m, est_time, best_season, image_url, "
                        + "approval_status) VALUES (?,?,?,?,?,?,?,?,?,?,'pending')",
                        Statement.RETURN_GENERATED_KEYS)) {

                        ps.setInt(1, userId);
                        ps.setString(2, r.title());
                        ps.setString(3, r.description());
                        ps.setString(4, r.difficulty());
                        ps.setString(5, r.terrain());
                        ps.setDouble(6, r.distanceKm());
                        ps.setDouble(7, r.elevationM());
                        ps.setString(8, r.estTime());
                        ps.setString(9, r.bestSeason());
                        ps.setString(10, IMAGE_BASE_URL + fileName);
                        ps.executeUpdate();

                        try (ResultSet keys = ps.getGeneratedKeys()) {
                            if (!keys.next()) throw new SQLException("No key.");
                            id = keys.getInt(1);
                        }
                    }

                    insertWaypoints(conn, id, r.waypoints());
                    conn.commit();
                    committed = true;
                } catch (Exception e) {
                    conn.rollback();
                    throw e;
                }

                conn.setAutoCommit(true);
                Map<String, Object> sub = findOne(
                    conn, "s.submission_id = ?", false, id);

                ctx.status(201);
                ctx.json(Map.of("status", "success", "submission", sub));
            } finally {
                if (!committed) deleteFile(uploadDir, IMAGE_BASE_URL + fileName);
            }
        }));

        app.put("/api/creator/routes/{submissionId}", safe(ctx -> {
            if (!originAllowed(ctx)) return;
            Integer userId = requireRole(ctx, "CREATOR");
            if (userId == null) return;

            int id = parseId(ctx);
            ParsedRequest req = parseRequest(ctx);
            RouteInput r = req.input();

            String newFile = req.cover() == null
                ? null : saveImage(req.cover(), uploadDir);
            boolean committed = false;
            String oldUrl = null;

            try (Connection conn = DBConnection.getConnection()) {
                conn.setAutoCommit(false);

                try {
                    String status;
                    String storedUrl;

                    // Lock the row so only one change can win
                    try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT approval_status, image_url FROM route_submissions "
                        + "WHERE submission_id = ? AND creator_user_id = ? FOR UPDATE")) {

                        ps.setInt(1, id);
                        ps.setInt(2, userId);

                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                throw new ApiError(404, "Submission not found.");
                            }
                            status = rs.getString("approval_status");
                            storedUrl = rs.getString("image_url");
                        }
                    }

                    if (!"rejected".equals(status)) {
                        throw new ApiError(409,
                            "Only rejected submissions can be edited.");
                    }

                    String imageUrl;
                    if (newFile != null) {
                        imageUrl = IMAGE_BASE_URL + newFile;
                        oldUrl = storedUrl;
                    } else if (storedUrl != null && storedUrl.equals(r.imageUrl())) {
                        imageUrl = storedUrl;
                    } else {
                        throw new ApiError(400, "A cover image is required.");
                    }

                    try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE route_submissions SET title=?, description=?, "
                        + "difficulty=?, terrain=?, distance_km=?, elevation_gain_m=?, "
                        + "est_time=?, best_season=?, image_url=?, "
                        + "approval_status='pending', admin_feedback=NULL, "
                        + "reviewed_by=NULL, reviewed_at=NULL "
                        + "WHERE submission_id = ?")) {

                        ps.setString(1, r.title());
                        ps.setString(2, r.description());
                        ps.setString(3, r.difficulty());
                        ps.setString(4, r.terrain());
                        ps.setDouble(5, r.distanceKm());
                        ps.setDouble(6, r.elevationM());
                        ps.setString(7, r.estTime());
                        ps.setString(8, r.bestSeason());
                        ps.setString(9, imageUrl);
                        ps.setInt(10, id);
                        ps.executeUpdate();
                    }

                    try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM route_submission_waypoints WHERE submission_id = ?")) {
                        ps.setInt(1, id);
                        ps.executeUpdate();
                    }

                    insertWaypoints(conn, id, r.waypoints());
                    conn.commit();
                    committed = true;
                } catch (Exception e) {
                    conn.rollback();
                    throw e;
                }

                conn.setAutoCommit(true);

                // Old cover is no longer needed (if nothing else uses it)
                if (committed && oldUrl != null) {
                    deleteIfUnused(conn, uploadDir, oldUrl);
                }

                Map<String, Object> sub = findOne(
                    conn, "s.submission_id = ?", false, id);

                ctx.json(Map.of("status", "success", "submission", sub));
            } finally {
                if (!committed && newFile != null) {
                    deleteFile(uploadDir, IMAGE_BASE_URL + newFile);
                }
            }
        }));

        // ---------- ADMIN ----------

        // Admin dashboard statistics.
        app.get("/api/admin/stats", safe(ctx -> {
            if (requireRole(ctx, "ADMIN") == null) return;

            String sql = "SELECT (SELECT COUNT(*) FROM routes) AS published_routes, "
                + "COUNT(*) AS total_submissions, "
                + "COUNT(CASE WHEN approval_status = 'pending' THEN 1 END) AS pending, "
                + "COUNT(CASE WHEN approval_status = 'approved' THEN 1 END) AS approved, "
                + "COUNT(CASE WHEN approval_status = 'rejected' THEN 1 END) AS rejected "
                + "FROM route_submissions";

            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                ctx.json(Map.of("status", "success", "stats", Map.of(
                    "published_routes", rs.getLong("published_routes"),
                    "total_submissions", rs.getLong("total_submissions"),
                    "pending", rs.getLong("pending"),
                    "approved", rs.getLong("approved"),
                    "rejected", rs.getLong("rejected")
                )));
            }
        }));

        // List Creator submissions, optionally filtered by approval status.
        app.get("/api/admin/submissions", safe(ctx -> {
            if (requireRole(ctx, "ADMIN") == null) return;

            String status = ctx.queryParam("status");
            if (status == null || status.isBlank()) status = "all";
            status = status.trim().toLowerCase(java.util.Locale.ROOT);

            if (!java.util.Set.of("all", "pending", "approved", "rejected").contains(status)) {
                throw new ApiError(400, "Invalid submission status.");
            }

            try (Connection conn = DBConnection.getConnection()) {
                List<Map<String, Object>> list;
                String order = "s.created_at DESC, s.submission_id DESC";
                if ("all".equals(status)) {
                    list = querySubmissions(conn, "1 = 1", order, true);
                } else {
                    list = querySubmissions(conn, "s.approval_status = ?", order, true, status);
                }
                ctx.json(Map.of("status", "success", "submissions", list));
            }
        }));

        app.get("/api/admin/routes/pending", safe(ctx -> {
            if (requireRole(ctx, "ADMIN") == null) return;

            try (Connection conn = DBConnection.getConnection()) {
                List<Map<String, Object>> list = querySubmissions(
                    conn, "s.approval_status = 'pending'",
                    "s.created_at ASC, s.submission_id ASC", true);

                ctx.json(Map.of("status", "success", "submissions", list));
            }
        }));

        app.get("/api/admin/routes/{submissionId}", safe(ctx -> {
            if (requireRole(ctx, "ADMIN") == null) return;

            int id = parseId(ctx);

            try (Connection conn = DBConnection.getConnection()) {
                Map<String, Object> sub = findOne(
                    conn, "s.submission_id = ?", true, id);

                if (sub == null) throw new ApiError(404, "Submission not found.");

                ctx.json(Map.of("status", "success", "submission", sub));
            }
        }));

        // Admin direct publishing (no Creator submission required).
        app.post("/api/admin/routes", safe(ctx -> {
            if (!originAllowed(ctx)) return;
            Integer adminId = requireRole(ctx, "ADMIN");
            if (adminId == null) return;

            ParsedRequest req = parseRequest(ctx);
            RouteInput r = req.input();
            if (req.cover() == null) {
                throw new ApiError(400, "A cover image is required.");
            }

            String fileName = saveImage(req.cover(), uploadDir);
            String imageUrl = IMAGE_BASE_URL + fileName;
            boolean committed = false;
            String routeId;

            try {
                synchronized (PUBLISH_LOCK) {
                    try (Connection conn = DBConnection.getConnection()) {
                        conn.setAutoCommit(false);
                        try {
                            int next;
                            try (PreparedStatement ps = conn.prepareStatement(
                                "SELECT COALESCE(MAX(CAST(SUBSTRING(route_id, 7) "
                                + "AS UNSIGNED)), 0) + 1 FROM routes "
                                + "WHERE route_id REGEXP '^route-[0-9]+$'");
                                 ResultSet rs = ps.executeQuery()) {
                                rs.next();
                                next = rs.getInt(1);
                            }
                            routeId = "route-" + next;

                            try (PreparedStatement ps = conn.prepareStatement(
                                "INSERT INTO routes (route_id, title, description, image_url, "
                                + "difficulty, terrain, distance_km, elevation_gain_m, "
                                + "est_time, best_season, published_by_admin) "
                                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                                ps.setString(1, routeId);
                                ps.setString(2, r.title());
                                ps.setString(3, r.description());
                                ps.setString(4, imageUrl);
                                ps.setString(5, r.difficulty());
                                ps.setString(6, r.terrain());
                                ps.setDouble(7, r.distanceKm());
                                ps.setDouble(8, r.elevationM());
                                ps.setString(9, r.estTime());
                                ps.setString(10, r.bestSeason());
                                ps.setInt(11, adminId);
                                if (ps.executeUpdate() != 1) {
                                    throw new SQLException("Unable to publish route.");
                                }
                            }

                            try (PreparedStatement ps = conn.prepareStatement(
                                "INSERT INTO route_waypoints (route_id, name, type, "
                                + "description, latitude, longitude, visit_time) "
                                + "VALUES (?, ?, ?, ?, ?, ?, ?)")) {
                                for (Waypoint w : r.waypoints()) {
                                    ps.setString(1, routeId);
                                    ps.setString(2, w.name());
                                    ps.setString(3, w.type());
                                    ps.setString(4, w.description());
                                    ps.setDouble(5, w.lat());
                                    ps.setDouble(6, w.lng());
                                    ps.setString(7, w.time());
                                    ps.addBatch();
                                }
                                ps.executeBatch();
                            }
                            conn.commit();
                            committed = true;
                        } catch (Exception e) {
                            conn.rollback();
                            throw e;
                        }
                    }
                }

                ctx.status(201);
                ctx.json(Map.of(
                    "status", "success",
                    "message", "Route published successfully.",
                    "route_id", routeId,
                    "published_route_id", routeId,
                    "title", r.title(),
                    "image_url", imageUrl,
                    "waypoint_count", r.waypoints().size()));
            } finally {
                if (!committed) deleteFile(uploadDir, imageUrl);
            }
        }));

        app.post("/api/admin/routes/{submissionId}/approve", safe(ctx -> {
            if (!originAllowed(ctx)) return;
            Integer adminId = requireRole(ctx, "ADMIN");
            if (adminId == null) return;

            int id = parseId(ctx);
            String routeId;

            // Lock keeps two approvals from picking the same new route ID
            synchronized (PUBLISH_LOCK) {
                try (Connection conn = DBConnection.getConnection()) {
                    conn.setAutoCommit(false);

                    try {
                        String status;

                        try (PreparedStatement ps = conn.prepareStatement(
                            "SELECT approval_status FROM route_submissions "
                            + "WHERE submission_id = ? FOR UPDATE")) {

                            ps.setInt(1, id);

                            try (ResultSet rs = ps.executeQuery()) {
                                if (!rs.next()) {
                                    throw new ApiError(404, "Submission not found.");
                                }
                                status = rs.getString(1);
                            }
                        }

                        if (!"pending".equals(status)) {
                            throw new ApiError(409,
                                "Only pending submissions can be approved.");
                        }

                        int next;
                        try (PreparedStatement ps = conn.prepareStatement(
                            "SELECT COALESCE(MAX(CAST(SUBSTRING(route_id, 7) "
                            + "AS UNSIGNED)), 0) + 1 FROM routes "
                            + "WHERE route_id REGEXP '^route-[0-9]+$'");
                             ResultSet rs = ps.executeQuery()) {
                            rs.next();
                            next = rs.getInt(1);
                        }
                        routeId = "route-" + next;

                        // Preserve the description and reviewing Admin.
                        try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO routes (route_id, title, description, image_url, "
                            + "difficulty, terrain, distance_km, elevation_gain_m, "
                            + "est_time, best_season, published_by_admin) "
                            + "SELECT ?, title, description, image_url, difficulty, terrain, "
                            + "distance_km, elevation_gain_m, est_time, best_season, ? "
                            + "FROM route_submissions WHERE submission_id = ?")) {
                            ps.setString(1, routeId);
                            ps.setInt(2, adminId);
                            ps.setInt(3, id);
                            if (ps.executeUpdate() != 1) {
                                throw new ApiError(409, "Unable to publish route submission.");
                            }
                        }

                        // Public API orders waypoints by waypoint_id, so insert in order
                        try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO route_waypoints (route_id, name, type, "
                            + "description, latitude, longitude, visit_time) "
                            + "SELECT ?, name, type, description, latitude, "
                            + "longitude, visit_time FROM route_submission_waypoints "
                            + "WHERE submission_id = ? ORDER BY sort_order")) {
                            ps.setString(1, routeId);
                            ps.setInt(2, id);
                            ps.executeUpdate();
                        }

                        try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE route_submissions SET approval_status='approved', "
                            + "published_route_id=?, reviewed_by=?, reviewed_at=NOW(), "
                            + "admin_feedback=NULL "
                            + "WHERE submission_id = ? AND approval_status='pending'")) {
                            ps.setString(1, routeId);
                            ps.setInt(2, adminId);
                            ps.setInt(3, id);

                            if (ps.executeUpdate() != 1) {
                                throw new ApiError(409,
                                    "Submission is no longer pending.");
                            }
                        }

                        conn.commit();
                    } catch (Exception e) {
                        conn.rollback();
                        throw e;
                    }

                    conn.setAutoCommit(true);
                    Map<String, Object> sub = findOne(
                        conn, "s.submission_id = ?", true, id);

                    ctx.json(Map.of(
                        "status", "success",
                        "message", "Route approved and published.",
                        "published_route_id", routeId,
                        "submission", sub));
                }
            }
        }));

        app.post("/api/admin/routes/{submissionId}/reject", safe(ctx -> {
            if (!originAllowed(ctx)) return;
            Integer adminId = requireRole(ctx, "ADMIN");
            if (adminId == null) return;

            int id = parseId(ctx);

            String feedback;
            try {
                Map<?, ?> body = ctx.bodyAsClass(Map.class);
                Object raw = body.get("feedback");
                if (raw == null) raw = body.get("admin_feedback");
                feedback = raw == null ? "" : raw.toString().trim();
            } catch (Exception e) {
                throw new ApiError(400, "Invalid request body.");
            }

            if (feedback.isEmpty()) {
                throw new ApiError(400, "Rejection feedback is required.");
            }
            if (feedback.length() > 1000) {
                throw new ApiError(400,
                    "Feedback cannot exceed 1000 characters.");
            }

            try (Connection conn = DBConnection.getConnection()) {
                int updated;

                // Conditional update: loses cleanly against a concurrent approval
                try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE route_submissions SET approval_status='rejected', "
                    + "admin_feedback=?, reviewed_by=?, reviewed_at=NOW() "
                    + "WHERE submission_id = ? AND approval_status='pending'")) {
                    ps.setString(1, feedback);
                    ps.setInt(2, adminId);
                    ps.setInt(3, id);
                    updated = ps.executeUpdate();
                }

                if (updated == 0) {
                    Map<String, Object> existing = findOne(
                        conn, "s.submission_id = ?", true, id);

                    if (existing == null) {
                        throw new ApiError(404, "Submission not found.");
                    }
                    throw new ApiError(409,
                        "Only pending submissions can be rejected.");
                }

                ctx.json(Map.of(
                    "status", "success",
                    "message", "Route rejected.",
                    "submission", findOne(conn, "s.submission_id = ?", true, id)));
            }
        }));
    }

    // ==========================================
    // AUTH / REQUEST HELPERS
    // ==========================================

    private static Handler safe(Handler inner) {
        return ctx -> {
            ctx.header("Cache-Control", "no-store");
            try {
                inner.handle(ctx);
            } catch (ApiError e) {
                fail(ctx, e.status, e.getMessage());
            } catch (SQLException e) {
                e.printStackTrace();
                fail(ctx, 500, "Database error.");
            } catch (Exception e) {
                e.printStackTrace();
                fail(ctx, 500, "Unexpected server error.");
            }
        };
    }

    private static void fail(Context ctx, int status, String message) {
        ctx.status(status);
        ctx.json(Map.of("status", "error", "message", message));
    }

    private static boolean originAllowed(Context ctx) {
        if (!ALLOWED_ORIGIN.equals(ctx.header("Origin"))) {
            fail(ctx, 403, "Request origin not allowed.");
            return false;
        }
        return true;
    }

    /** Returns the user id, or null after writing a 401/403/500 response. */
    private static Integer requireRole(Context ctx, String role) {
        ctx.header("Cache-Control", "no-store");

        String token = ctx.cookie("gg_session");
        Integer userId = token == null
            ? null
            : AuthUtil.getUserId("Bearer " + token);

        if (userId == null) {
            fail(ctx, 401, "Please log in.");
            return null;
        }

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT role, is_active FROM users WHERE user_id = ?")) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || !rs.getBoolean("is_active")) {
                    fail(ctx, 403, "Account is inactive.");
                    return null;
                }
                if (!role.equals(rs.getString("role"))) {
                    fail(ctx, 403, "You do not have permission to do this.");
                    return null;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            fail(ctx, 500, "Database error.");
            return null;
        }

        return userId;
    }

    private static int parseId(Context ctx) throws ApiError {
        try {
            int id = Integer.parseInt(ctx.pathParam("submissionId"));
            if (id <= 0) throw new NumberFormatException();
            return id;
        } catch (NumberFormatException e) {
            throw new ApiError(400, "Invalid submission ID.");
        }
    }

    // ==========================================
    // MULTIPART PARSING + VALIDATION
    // ==========================================

    private static ParsedRequest parseRequest(Context ctx) throws Exception {
        if (!ctx.isMultipartFormData()) {
            throw new ApiError(415, "Expected multipart/form-data.");
        }

        // Browsers send a JSON Blob as a "file" part, so check both places
        String payload = ctx.formParam("payload");

        if (payload == null) {
            UploadedFile part = ctx.uploadedFile("payload");
            if (part != null) {
                if (part.size() > 200_000) {
                    throw new ApiError(400, "Route details are too large.");
                }
                try (InputStream in = part.content()) {
                    payload = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
        }

        if (payload == null || payload.isBlank()) {
            throw new ApiError(400, "Route details are required.");
        }

        JsonNode root;
        try {
            root = MAPPER.readTree(payload);
        } catch (IOException e) {
            throw new ApiError(400, "Route details are not valid JSON.");
        }

        if (root == null || !root.isObject()) {
            throw new ApiError(400, "Route details are not valid.");
        }

        String difficulty = text(root, "difficulty", 1, 20, "Difficulty");
        if (!DIFFICULTIES.contains(difficulty)) {
            throw new ApiError(400, "Difficulty must be one of: "
                + String.join(", ", List.of("Easy", "Intermediate", "Advanced", "Expert")) + ".");
        }

        String terrain = text(root, "terrain", 1, 50, "Terrain");
        if (!TERRAINS.contains(terrain)) {
            throw new ApiError(400, "Invalid terrain.");
        }

        double distance = number(root, "distance_km", "Distance");
        if (distance <= 0 || distance > 20000) {
            throw new ApiError(400, "Distance must be between 0 and 20000 km.");
        }

        double elevation = number(root, "elevation_gain_m", "Elevation gain");
        if (elevation < 0 || elevation > 20000) {
            throw new ApiError(400, "Elevation gain must be between 0 and 20000 m.");
        }

        String season = optionalText(root, "best_season", 50, "Best season");
        if (season.isEmpty()) season = null;

        String imageUrl = optionalText(root, "image_url", 500, "Image URL");

        JsonNode wps = root.get("waypoints");
        if (wps == null || !wps.isArray()
            || wps.size() < 2 || wps.size() > 25) {
            throw new ApiError(400, "Add between 2 and 25 waypoints.");
        }

        List<Waypoint> waypoints = new ArrayList<>();
        for (JsonNode w : wps) {
            if (!w.isObject()) throw new ApiError(400, "Invalid waypoint.");

            String type = optionalText(w, "type", 50, "Waypoint type");
            if (type.isEmpty()) type = "Stop";
            if (!WAYPOINT_TYPES.contains(type)) {
                throw new ApiError(400, "Invalid waypoint type.");
            }

            double lat = number(w, "latitude", "Latitude");
            double lng = number(w, "longitude", "Longitude");
            if (lat < -90 || lat > 90) {
                throw new ApiError(400, "Latitude must be between -90 and 90.");
            }
            if (lng < -180 || lng > 180) {
                throw new ApiError(400, "Longitude must be between -180 and 180.");
            }

            String time = optionalText(w, "time", 60, "Waypoint time");

            waypoints.add(new Waypoint(
                text(w, "name", 1, 100, "Waypoint name"),
                lat, lng,
                optionalText(w, "description", 500, "Waypoint description"),
                type,
                time.isEmpty() ? null : time));
        }

        RouteInput input = new RouteInput(
            // Limits follow the existing routes table columns (title 100, est_time 50)
            text(root, "title", 3, 100, "Title"),
            text(root, "description", 20, 2000, "Description"),
            difficulty, terrain, distance, elevation,
            text(root, "est_time", 1, 50, "Estimated time"),
            season,
            imageUrl.isEmpty() ? null : imageUrl,
            waypoints);

        return new ParsedRequest(input, ctx.uploadedFile("cover_image"));
    }

    private static String text(JsonNode n, String field, int min, int max,
                               String label) throws ApiError {
        JsonNode v = n.get(field);

        if (v == null || !v.isTextual()) {
            throw new ApiError(400, label + " is required.");
        }

        String s = v.asText().trim();

        if (s.length() < min || s.length() > max) {
            throw new ApiError(400, label + " must be " + min + "-" + max
                + " characters.");
        }
        return s;
    }

    private static String optionalText(JsonNode n, String field, int max,
                                       String label) throws ApiError {
        JsonNode v = n.get(field);

        if (v == null || v.isNull()) return "";
        if (!v.isTextual()) throw new ApiError(400, label + " is invalid.");

        String s = v.asText().trim();

        if (s.length() > max) {
            throw new ApiError(400, label + " cannot exceed " + max
                + " characters.");
        }
        return s;
    }

    private static double number(JsonNode n, String field, String label)
            throws ApiError {
        JsonNode v = n.get(field);

        if (v == null || !v.isNumber() || !Double.isFinite(v.asDouble())) {
            throw new ApiError(400, label + " must be a valid number.");
        }
        return v.asDouble();
    }

    // ==========================================
    // IMAGE STORAGE (same checks as community photos)
    // ==========================================

    /** Validates, re-encodes and stores the image; returns the new file name. */
    private static String saveImage(UploadedFile file, Path dir)
            throws ApiError {

        if (file.size() == 0) {
            throw new ApiError(400, "Cover image cannot be empty.");
        }
        if (file.size() > MAX_IMAGE_BYTES) {
            throw new ApiError(413, "Cover image must be 5 MB or smaller.");
        }

        Path saved = null;

        try (InputStream in = file.content();
             ImageInputStream imageIn = ImageIO.createImageInputStream(in)) {

            if (imageIn == null) {
                throw new ApiError(415, "Invalid image file.");
            }

            var readers = ImageIO.getImageReaders(imageIn);
            if (!readers.hasNext()) {
                throw new ApiError(415, "Only JPEG and PNG images are allowed.");
            }

            ImageReader reader = readers.next();

            try {
                reader.setInput(imageIn, true, true);

                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!format.equals("jpeg") && !format.equals("jpg")
                    && !format.equals("png")) {
                    throw new ApiError(415, "Only JPEG and PNG images are allowed.");
                }

                int w = reader.getWidth(0);
                int h = reader.getHeight(0);
                if (w <= 0 || h <= 0 || w > 8000 || h > 8000
                    || (long) w * h > 25000000L) {
                    throw new ApiError(400, "Image dimensions are too large.");
                }

                var image = reader.read(0);
                if (image == null) {
                    throw new ApiError(415, "Unable to decode image.");
                }

                String ext = format.equals("png") ? "png" : "jpg";
                String name = UUID.randomUUID() + "." + ext;
                saved = dir.resolve(name);

                if (!ImageIO.write(image, ext, saved.toFile())) {
                    throw new IOException("Unable to encode image.");
                }

                return name;
            } finally {
                reader.dispose();
            }
        } catch (ApiError e) {
            deleteQuietly(saved);
            throw e;
        } catch (IOException | RuntimeException e) {
            deleteQuietly(saved);
            e.printStackTrace();
            throw new ApiError(500, "Unable to process cover image.");
        }
    }

    private static void deleteQuietly(Path p) {
        if (p == null) return;
        try {
            Files.deleteIfExists(p);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /** Deletes a stored cover by URL; only accepts our own generated names. */
    private static void deleteFile(Path dir, String url) {
        if (url == null || !url.startsWith(IMAGE_BASE_URL)) return;

        String name = url.substring(IMAGE_BASE_URL.length());
        if (!IMAGE_NAME.matcher(name).matches()) return;

        Path target = dir.resolve(name).normalize();
        if (target.getParent() != null && target.getParent().equals(dir)) {
            deleteQuietly(target);
        }
    }

    private static void deleteIfUnused(Connection conn, Path dir, String url) {
        String[] sqls = {
            "SELECT COUNT(*) FROM route_submissions WHERE image_url = ?",
            "SELECT COUNT(*) FROM routes WHERE image_url = ?"
        };

        try {
            for (String sql : sqls) {
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, url);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        if (rs.getInt(1) > 0) return;
                    }
                }
            }
            deleteFile(dir, url);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ==========================================
    // DATABASE HELPERS
    // ==========================================

    private static void insertWaypoints(Connection conn, int submissionId,
                                        List<Waypoint> waypoints)
            throws SQLException {

        try (PreparedStatement ps = conn.prepareStatement(
            "INSERT INTO route_submission_waypoints (submission_id, sort_order, "
            + "name, latitude, longitude, description, type, visit_time) "
            + "VALUES (?,?,?,?,?,?,?,?)")) {

            int order = 0;
            for (Waypoint w : waypoints) {
                ps.setInt(1, submissionId);
                ps.setInt(2, order++);
                ps.setString(3, w.name());
                ps.setDouble(4, w.lat());
                ps.setDouble(5, w.lng());
                ps.setString(6, w.description());
                ps.setString(7, w.type());
                ps.setString(8, w.time());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static Map<String, Object> findOne(Connection conn, String where,
                                               boolean admin, Object... params)
            throws SQLException {

        List<Map<String, Object>> rows =
            querySubmissions(conn, where, "s.submission_id", admin, params);

        return rows.isEmpty() ? null : rows.get(0);
    }

    private static List<Map<String, Object>> querySubmissions(
            Connection conn, String where, String orderBy,
            boolean admin, Object... params) throws SQLException {

        String sql = "SELECT s.*, u.name AS creator_name "
            + "FROM route_submissions s "
            + "JOIN users u ON u.user_id = s.creator_user_id "
            + "WHERE " + where + " ORDER BY " + orderBy;

        List<Map<String, Object>> list = new ArrayList<>();

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new HashMap<>();
                    int id = rs.getInt("submission_id");

                    m.put("submission_id", id);
                    m.put("title", rs.getString("title"));
                    m.put("description", rs.getString("description"));
                    m.put("difficulty", rs.getString("difficulty"));
                    m.put("terrain", rs.getString("terrain"));
                    m.put("distance_km", rs.getDouble("distance_km"));
                    m.put("elevation_gain_m", rs.getDouble("elevation_gain_m"));
                    m.put("est_time", rs.getString("est_time"));
                    m.put("best_season", rs.getString("best_season"));
                    m.put("image_url", rs.getString("image_url"));
                    m.put("approval_status", rs.getString("approval_status"));
                    m.put("admin_feedback", rs.getString("admin_feedback"));
                    m.put("created_at", iso(rs, "created_at"));
                    m.put("updated_at", iso(rs, "updated_at"));
                    m.put("reviewed_at", iso(rs, "reviewed_at"));
                    m.put("published_route_id", rs.getString("published_route_id"));

                    if (admin) {
                        m.put("creator_id", rs.getInt("creator_user_id"));
                        m.put("creator_name", rs.getString("creator_name"));
                    }

                    list.add(m);
                }
            }
        }

        for (Map<String, Object> m : list) {
            m.put("waypoints", loadWaypoints(conn, (Integer) m.get("submission_id")));
        }

        return list;
    }

    private static String iso(ResultSet rs, String col) throws SQLException {
        var ts = rs.getTimestamp(col);
        return ts == null ? null : ts.toLocalDateTime().toString();
    }

    private static List<Map<String, Object>> loadWaypoints(Connection conn, int id)
            throws SQLException {

        List<Map<String, Object>> list = new ArrayList<>();

        try (PreparedStatement ps = conn.prepareStatement(
            "SELECT name, latitude, longitude, description, type, visit_time "
            + "FROM route_submission_waypoints WHERE submission_id = ? "
            + "ORDER BY sort_order")) {

            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> w = new HashMap<>();
                    w.put("name", rs.getString("name"));
                    w.put("latitude", rs.getDouble("latitude"));
                    w.put("longitude", rs.getDouble("longitude"));
                    w.put("description", rs.getString("description"));
                    w.put("type", rs.getString("type"));
                    w.put("time", rs.getString("visit_time"));
                    list.add(w);
                }
            }
        }
        return list;
    }
}
