
package ggbackend.api;

import io.javalin.Javalin;
import ggbackend.util.DBConnection;
import ggbackend.util.PasswordUtil;
import ggbackend.util.AuthUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.util.HashMap;
import java.util.Map;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import io.javalin.http.UploadedFile;
import io.javalin.http.staticfiles.Location;

import java.io.IOException;
import java.io.InputStream;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import java.util.UUID;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

public class ApiServer {

    public static void main(String[] args) {

        
// COMMUNITY PHOTO STORAGE DIRECTORY
Path communityUploadDir = Paths.get(
    "uploads", "community"
).toAbsolutePath().normalize();

try {
    Files.createDirectories(communityUploadDir);
} catch (IOException e) {
    throw new RuntimeException(
        "Unable to create community uploads directory.",
        e
    );
}

// ROUTE COVER IMAGE STORAGE DIRECTORY (CREATOR SUBMISSIONS)
Path routeUploadDir = Paths.get(
    "uploads", "routes"
).toAbsolutePath().normalize();

try {
    Files.createDirectories(routeUploadDir);
} catch (IOException e) {
    throw new RuntimeException(
        "Unable to create route uploads directory.",
        e
    );
}

Javalin app = Javalin.create(config -> {

    // ALLOW REQUESTS UP TO 6 MB
    config.http.maxRequestSize = 6 * 1024 * 1024;

    // EXISTING CORS CONFIGURATION
    config.bundledPlugins.enableCors(cors -> {

        cors.addRule(it -> {

            it.allowHost("http://localhost:5173");

            it.allowCredentials = true;

        });

    });

    // SERVE UPLOADED COMMUNITY PHOTOS
    config.staticFiles.add(staticFiles -> {

        staticFiles.hostedPath = "/uploads/community";

        staticFiles.directory =
            communityUploadDir.toString();

        staticFiles.location = Location.EXTERNAL;

    });

    // SERVE ROUTE COVER IMAGES
    config.staticFiles.add(staticFiles -> {

        staticFiles.hostedPath = "/uploads/routes";

        staticFiles.directory =
            routeUploadDir.toString();

        staticFiles.location = Location.EXTERNAL;

    });

});


        // ==========================================
        // HEALTH CHECK
        // ==========================================

        app.get("/api/health", ctx -> {
            ctx.json(Map.of(
                "status", "success",
                "message", "Gear & Ghats API is running!"
            ));
        });

        // ==========================================
        // MYSQL CONNECTION TEST
        // ==========================================

        app.get("/api/db-test", ctx -> {

            try (Connection connection = DBConnection.getConnection()) {

                ctx.json(Map.of(
                    "status", "success",
                    "message", "MySQL connected successfully!",
                    "database", connection.getCatalog()
                ));

            } catch (SQLException e) {

                e.printStackTrace();

                ctx.status(500);

                ctx.json(Map.of(
                    "status", "error",
                    "message", "Database connection failed."
                ));
            }
        });

        // ==========================================
        // GET USER PROFILE
        // GET /api/users/{userId}/profile
        // ==========================================

        app.get("/api/users/{userId}/profile", ctx -> {

            int userId;

            try {
                userId = Integer.parseInt(ctx.pathParam("userId"));
            } catch (NumberFormatException e) {
                ctx.status(400);
                ctx.json(Map.of(
                    "status", "error",
                    "message", "Invalid user ID."
                ));
                return;
            }

            String sql =
    "SELECT user_id, name, email, role, location, bio, " +
    "profile_image, banner_image, level, exp_points " +
    "FROM users WHERE user_id = ?";

            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {

                pstmt.setInt(1, userId);

                try (ResultSet rs = pstmt.executeQuery()) {

                    if (!rs.next()) {
                        ctx.status(404);
                        ctx.json(Map.of(
                            "status", "error",
                            "message", "User not found."
                        ));
                        return;
                    }

                    Map<String, Object> user = new HashMap<>();
                    user.put("user_id", rs.getInt("user_id"));
                    user.put("name", rs.getString("name"));
                    user.put("email", rs.getString("email"));
                    user.put("role", rs.getString("role"));
                    user.put("location", rs.getString("location"));
                    user.put("level", rs.getInt("level"));
                    user.put("exp_points", rs.getInt("exp_points"));
                    user.put("bio", rs.getString("bio"));
user.put("profile_image", rs.getString("profile_image"));
user.put("banner_image", rs.getString("banner_image"));

                    ctx.json(Map.of(
                        "status", "success",
                        "user", user
                    ));
                }

            } catch (SQLException e) {
                e.printStackTrace();
                ctx.status(500);
                ctx.json(Map.of(
                    "status", "error",
                    "message", "Unable to fetch profile."
                ));
            }
        });


        // ==========================================
        // UPDATE USER PROFILE
        // PUT /api/users/{userId}/profile
        // ==========================================

       
app.put("/api/users/{userId}/profile", ctx -> {

    int userId;

    try {
        userId = Integer.parseInt(ctx.pathParam("userId"));
    } catch (NumberFormatException e) {
        ctx.status(400);
        ctx.json(Map.of("status", "error", "message", "Invalid user ID."));
        return;
    }

    Map<String, Object> body = ctx.bodyAsClass(Map.class);

    String name = getValue(body, "name");
    String location = getValue(body, "location");
    String bio = getValue(body, "bio");
    String profileImage = getValue(body, "profile_image");
    String bannerImage = getValue(body, "banner_image");

    if (name.length() < 2 || name.length() > 100) {
        ctx.status(400);
        ctx.json(Map.of("status", "error",
            "message", "Name must contain between 2 and 100 characters."));
        return;
    }

    if (location.length() > 100 || bio.length() > 300) {
        ctx.status(400);
        ctx.json(Map.of("status", "error",
            "message", "Location or bio is too long."));
        return;
    }

    String sql =
        "UPDATE users SET name=?, location=?, bio=?, " +
        "profile_image=?, banner_image=? WHERE user_id=?";

    try (Connection conn = DBConnection.getConnection();
         PreparedStatement pstmt = conn.prepareStatement(sql)) {

        pstmt.setString(1, name);
        pstmt.setString(2, location.isBlank() ? null : location);
        pstmt.setString(3, bio.isBlank() ? null : bio);
        pstmt.setString(4, profileImage.isBlank() ? null : profileImage);
        pstmt.setString(5, bannerImage.isBlank() ? null : bannerImage);
        pstmt.setInt(6, userId);

        int updated = pstmt.executeUpdate();

        if (updated == 0) {
            ctx.status(404);
            ctx.json(Map.of("status", "error", "message", "User not found."));
            return;
        }

        Map<String, Object> user = new HashMap<>();
        user.put("user_id", userId);
        user.put("name", name);
        user.put("location", location.isBlank() ? null : location);
        user.put("bio", bio.isBlank() ? null : bio);
        user.put("profile_image", profileImage.isBlank() ? null : profileImage);
        user.put("banner_image", bannerImage.isBlank() ? null : bannerImage);

        ctx.json(Map.of(
            "status", "success",
            "message", "Profile updated successfully!",
            "user", user
        ));

    } catch (SQLException e) {
        e.printStackTrace();
        ctx.status(500);
        ctx.json(Map.of("status", "error",
            "message", "Unable to update profile."));
    }
});



        // ==========================================
        // USER SIGNUP
        // POST /api/auth/signup
        // ==========================================

        app.post("/api/auth/signup", ctx -> {

            Map<String, Object> body =
                ctx.bodyAsClass(Map.class);

            String name = getValue(body, "name");
            String email = getValue(body, "email").toLowerCase();
            String password = getValue(body, "password");
            String role = getValue(body, "role").toUpperCase();

            // Validate fields
            if (name.isBlank() || email.isBlank()
                    || password.isBlank() || role.isBlank()) {

                ctx.status(400);

                ctx.json(Map.of(
                    "status", "error",
                    "message", "Please fill in all the fields."
                ));

                return;
            }

            if (name.length() < 2 || name.length() > 100) {
                ctx.status(400);
                ctx.json(Map.of(
                    "status", "error",
                    "message", "Name must contain between 2 and 100 characters."
                ));
                return;
            }

            if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                ctx.status(400);
                ctx.json(Map.of(
                    "status", "error",
                    "message", "Please enter a valid email address."
                ));
                return;
            }

            if (password.length() < 8
                    || !password.matches(".*\\d.*")) {

                ctx.status(400);

                ctx.json(Map.of(
                    "status", "error",
                    "message", "Password must be at least 8 characters and contain a number."
                ));

                return;
            }

            // Only Rider and Creator registration is allowed
            if (!role.equals("RIDER") && !role.equals("CREATOR")) {

                ctx.status(400);

                ctx.json(Map.of(
                    "status", "error",
                    "message", "Invalid registration role."
                ));

                return;
            }

            String userSql =
    "INSERT INTO users " +
    "(name, email, password_hash, role, is_active, level, exp_points) " +
    "VALUES (?, ?, ?, ?, TRUE, 0, 0)";

            String riderSql =
                "INSERT INTO riders (user_id, license_no) VALUES (?, ?)";

            String creatorSql =
                "INSERT INTO creators " +
                "(user_id, expertise, years_experience, creator_status) " +
                "VALUES (?, NULL, NULL, 'APPLIED')";

            try (Connection conn = DBConnection.getConnection()) {

                conn.setAutoCommit(false);

                try {

                    int userId;

                    // Insert into users table
                    try (PreparedStatement userStmt =
                            conn.prepareStatement(
                                userSql,
                                PreparedStatement.RETURN_GENERATED_KEYS
                            )) {

                        userStmt.setString(1, name);
                        userStmt.setString(2, email);

                        // Apply the project's +5 password transformation once
                        userStmt.setString(
                            3,
                            PasswordUtil.hashPassword(password)
                        );

                        userStmt.setString(4, role);

                        userStmt.executeUpdate();

                        try (ResultSet keys =
                                userStmt.getGeneratedKeys()) {

                            if (!keys.next()) {
                                throw new SQLException(
                                    "User ID could not be generated."
                                );
                            }

                            userId = keys.getInt(1);
                        }
                    }

                    // Insert into the role-specific table
                    if (role.equals("RIDER")) {

                        try (PreparedStatement riderStmt =
                                conn.prepareStatement(riderSql)) {

                            riderStmt.setInt(1, userId);
                            riderStmt.setNull(
                                2,
                                java.sql.Types.VARCHAR
                            );

                            riderStmt.executeUpdate();
                        }

                    } else {

                        try (PreparedStatement creatorStmt =
                                conn.prepareStatement(creatorSql)) {

                            creatorStmt.setInt(1, userId);
                            creatorStmt.executeUpdate();
                        }
                    }

                    // Commit both inserts together
                    conn.commit();

                    // Return safe user details
                    Map<String, Object> user = new HashMap<>();

                    user.put("user_id", userId);
                    user.put("name", name);
                    user.put("email", email);
                    user.put("role", role);
                    user.put("location", null);
                    user.put("level", 0);
user.put("exp_points", 0);

                    // Generate token after successful registration
                    String token = AuthUtil.createToken(userId);

                    ctx.status(201);
                    ctx.header("Cache-Control", "no-store");

                    ctx.json(Map.of(
                    "status", "success",
                    "message", "Account created successfully!",
                    "token", token,
                    "user", user
                    ));

                } catch (SQLException e) {

                    conn.rollback();

                    throw e;

                } finally {

                    conn.setAutoCommit(true);
                }

            } catch (SQLException e) {

                e.printStackTrace();

                if ("23000".equals(e.getSQLState())) {

                    ctx.status(409);

                    ctx.json(Map.of(
                        "status", "error",
                        "message", "An account with this email already exists."
                    ));

                } else {

                    ctx.status(500);

                    ctx.json(Map.of(
                        "status", "error",
                        "message", "Signup failed due to a database error."
                    ));
                }
            }
        });

        // ==========================================
        // USER LOGIN
        // POST /api/auth/login
        // ==========================================

        app.post("/api/auth/login", ctx -> {

            Map<String, Object> body =
                ctx.bodyAsClass(Map.class);

            String email = getValue(body, "email").toLowerCase();
            String password = getValue(body, "password");

            if (email.isBlank() || password.isBlank()) {

            ctx.status(400);
        
            ctx.json(Map.of(
                "status", "error",
                "message", "Email and password are required."
            ));
        
            return;
            
        }
            String sql =
            "SELECT user_id, name, email, password_hash, role, " +
            "is_active, level, exp_points, location, bio, " +
            "profile_image, banner_image " +
            "FROM users WHERE email = ?";

            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {

                pstmt.setString(1, email);

                try (ResultSet rs = pstmt.executeQuery()) {

                    if (!rs.next()) {

                        ctx.status(401);

                        ctx.json(Map.of(
                            "status", "error",
                            "message", "Invalid email or password."
                        ));

                        return;
                    }

                    String storedPassword =
                        rs.getString("password_hash");

                    boolean isActive =
                        rs.getBoolean("is_active");

                    // Verify password using the existing +5 utility
                    if (!isActive ||
                        !PasswordUtil.verifyPassword(
                            password,
                            storedPassword
                        )) {

                        ctx.status(401);

                        ctx.json(Map.of(
                            "status", "error",
                            "message", "Invalid email or password."
                        ));

                        return;
                    }

                    // Never return the stored password
                    Map<String, Object> user = new HashMap<>();

                    user.put("user_id", rs.getInt("user_id"));
                    user.put("name", rs.getString("name"));
                    user.put("email", rs.getString("email"));
                    user.put("role", rs.getString("role"));
                    user.put("location", rs.getString("location"));
                    user.put("level", rs.getInt("level"));
                    user.put("exp_points", rs.getInt("exp_points"));
                    user.put("location", rs.getString("location"));
                    user.put("bio", rs.getString("bio"));
                    user.put("profile_image", rs.getString("profile_image"));
                    user.put("banner_image", rs.getString("banner_image"));

                    // Invalidate any previous session
                    AuthUtil.invalidateCookie(ctx.cookie("gg_session"));

                    // Generate authentication token
                    String token = AuthUtil.createToken(
                        rs.getInt("user_id")
                    );

                    // Store token in an HttpOnly session cookie
                    ctx.header(
                        "Set-Cookie",
                        "gg_session=" + token +
                        "; HttpOnly" +
                        "; SameSite=Lax" +
                        "; Path=/api" +
                        "; Max-Age=86400"
                    );

                    ctx.header("Cache-Control", "no-store");

                    // Return authenticated user
                    ctx.json(Map.of(
                        "status", "success",
                        "message", "Login successful!",
                        "user", user
                    ));
                }

            } catch (SQLException e) {

                e.printStackTrace();

                ctx.status(500);

                ctx.json(Map.of(
                    "status", "error",
                    "message", "Login failed due to a database error."
                ));
            }
            
        });
        
        // ==========================================
        // GET ALL ROUTES
        // GET /api/routes
        // ==========================================

        app.get("/api/routes", ctx -> {

            String sql = "SELECT route_id, title, image_url, riders_count, " +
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

            String routeSql = "SELECT route_id, title, image_url, riders_count, " +
                "difficulty, terrain, distance_km, elevation_gain_m, " +
                "est_time, rating, best_season FROM routes WHERE route_id = ?";

            String waypointSql = "SELECT waypoint_id, route_id, name, type, " +
                "description, latitude, longitude FROM route_waypoints " +
                "WHERE route_id = ? ORDER BY waypoint_id";

            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement routeStmt = conn.prepareStatement(routeSql)) {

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



// ==========================================
// FETCH COMMUNITY POSTS
// GET /api/community/posts
// ==========================================

app.get("/api/community/posts", ctx -> {

    // IDENTIFY CURRENT USER
    String token = ctx.cookie("gg_session");

    Integer userId = token == null
        ? null
        : AuthUtil.getUserId("Bearer " + token);

    // PREVENT CACHING OF USER-SPECIFIC DATA
    ctx.header("Cache-Control", "no-store");

    String sql = """
        SELECT
            p.*,
            u.name AS author_name,
            u.profile_image,
            r.title AS route_title,

            (
                SELECT COUNT(*)
                FROM post_likes pl
                WHERE pl.post_id = p.post_id
            ) AS likes_count,

            (
                SELECT COUNT(*)
                FROM post_comments pc
                WHERE pc.post_id = p.post_id
            ) AS comments_count,

            EXISTS (
                SELECT 1
                FROM post_likes pl
                WHERE pl.post_id = p.post_id
                AND pl.user_id = ?
            ) AS is_liked,

            EXISTS (
                SELECT 1
                FROM post_bookmarks pb
                WHERE pb.post_id = p.post_id
                AND pb.user_id = ?
            ) AS is_bookmarked

        FROM community_posts p

        JOIN users u
            ON p.user_id = u.user_id

        LEFT JOIN routes r
            ON p.route_id = r.route_id

        ORDER BY p.created_at DESC, p.post_id DESC
        """;

    List<Map<String, Object>> posts = new ArrayList<>();

    try (Connection conn = DBConnection.getConnection();
         PreparedStatement pstmt = conn.prepareStatement(sql)) {

        // CURRENT USER FOR LIKE AND BOOKMARK STATUS
        if (userId == null) {

            pstmt.setNull(1, java.sql.Types.INTEGER);
            pstmt.setNull(2, java.sql.Types.INTEGER);

        } else {

            pstmt.setInt(1, userId);
            pstmt.setInt(2, userId);
        }

        try (ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {

                Map<String, Object> post = new HashMap<>();

                // POST DETAILS
                post.put("post_id", rs.getInt("post_id"));
                post.put("user_id", rs.getInt("user_id"));
                post.put("route_id", rs.getString("route_id"));
                post.put("title", rs.getString("title"));
                post.put("content", rs.getString("content"));
                post.put("image_url", rs.getString("image_url"));
                post.put("rating", rs.getObject("rating"));
                post.put("created_at", rs.getTimestamp("created_at"));

                // AUTHOR DETAILS
                post.put("author_name", rs.getString("author_name"));
                post.put("profile_image", rs.getString("profile_image"));

                // ROUTE DETAILS
                post.put("route_title", rs.getString("route_title"));

                // POST INTERACTIONS
                post.put("likes_count", rs.getInt("likes_count"));
                post.put("comments_count", rs.getInt("comments_count"));
                post.put("is_liked", rs.getBoolean("is_liked"));

                // CURRENT USER'S BOOKMARK STATUS
                post.put(
                    "is_bookmarked",
                    rs.getBoolean("is_bookmarked")
                );

                posts.add(post);
            }
        }

        ctx.json(Map.of(
            "status", "success",
            "count", posts.size(),
            "posts", posts
        ));

    } catch (SQLException e) {

        e.printStackTrace();

        ctx.status(500);

        ctx.json(Map.of(
            "status", "error",
            "message", "Unable to fetch community posts."
        ));
    }
});


// ==========================================
// GET TOP 3 REVIEWS FOR A SPECIFIC ROUTE
// ==========================================

app.get("/api/routes/{routeId}/reviews", ctx -> {

    ctx.header("Cache-Control", "no-store");

    String routeId = ctx.pathParam("routeId");

    // ==========================================
    // VALIDATE ROUTE ID
    // ==========================================

    if (routeId == null ||
        routeId.isBlank() ||
        routeId.length() > 50) {

        ctx.status(400);

        ctx.json(Map.of(
            "status", "error",
            "message", "Invalid route ID."
        ));

        return;
    }

    // ==========================================
    // OPTIONAL AUTHENTICATION
    // ==========================================

    String token = ctx.cookie("gg_session");

    Integer currentUserId = null;

    if (token != null && !token.isBlank()) {

        currentUserId =
            AuthUtil.getUserId("Bearer " + token);
    }

    // ==========================================
    // SQL QUERIES
    // ==========================================

    String routeSql =
        "SELECT route_id, title FROM routes " +
        "WHERE route_id = ?";

    String activeUserSql =
        "SELECT user_id FROM users " +
        "WHERE user_id = ? AND is_active = TRUE";

    String summarySql = """
        SELECT
            COUNT(*) AS total_experiences,

            COUNT(
                CASE
                    WHEN p.rating BETWEEN 1 AND 5
                    THEN 1
                END
            ) AS total_ratings,

            AVG(
                CASE
                    WHEN p.rating BETWEEN 1 AND 5
                    THEN p.rating
                END
            ) AS average_rating

        FROM community_posts p

        JOIN users u
            ON p.user_id = u.user_id

        WHERE p.route_id = ?
          AND u.is_active = TRUE
        """;

    String reviewsSql = """
        SELECT
            p.post_id,
            p.user_id,
            p.route_id,
            p.title,
            p.content,
            p.image_url,
            p.rating,
            p.created_at,
            p.updated_at,

            u.name AS author_name,
            u.profile_image,

            r.title AS route_title,

            (
                SELECT COUNT(*)
                FROM post_likes pl
                WHERE pl.post_id = p.post_id
            ) AS likes_count,

            (
                SELECT COUNT(*)
                FROM post_comments pc
                WHERE pc.post_id = p.post_id
            ) AS comments_count,

            EXISTS (
                SELECT 1
                FROM post_likes pl
                WHERE pl.post_id = p.post_id
                  AND pl.user_id = ?
            ) AS is_liked,

            EXISTS (
                SELECT 1
                FROM post_bookmarks pb
                WHERE pb.post_id = p.post_id
                  AND pb.user_id = ?
            ) AS is_bookmarked

        FROM community_posts p

        JOIN users u
            ON p.user_id = u.user_id

        JOIN routes r
            ON p.route_id = r.route_id

        WHERE p.route_id = ?
          AND p.rating BETWEEN 1 AND 5
          AND u.is_active = TRUE

        ORDER BY
            likes_count DESC,
            p.rating DESC,
            p.created_at DESC,
            p.post_id DESC

        LIMIT 3
        """;

    try (Connection conn =
             DBConnection.getConnection()) {

        // ==========================================
        // VERIFY ROUTE EXISTS
        // ==========================================

        String routeTitle;
        String actualRouteId;

        try (PreparedStatement routeStmt =
                 conn.prepareStatement(routeSql)) {

            routeStmt.setString(1, routeId);

            try (ResultSet rs =
                     routeStmt.executeQuery()) {

                if (!rs.next()) {

                    ctx.status(404);

                    ctx.json(Map.of(
                        "status", "error",
                        "message", "Route not found."
                    ));

                    return;
                }

                actualRouteId =
                    rs.getString("route_id");

                routeTitle =
                    rs.getString("title");
            }
        }

        // ==========================================
        // VERIFY OPTIONAL AUTHENTICATED USER
        // ==========================================

        if (currentUserId != null) {

            try (PreparedStatement userStmt =
                     conn.prepareStatement(activeUserSql)) {

                userStmt.setInt(1, currentUserId);

                try (ResultSet rs =
                         userStmt.executeQuery()) {

                    if (!rs.next()) {

                        currentUserId = null;
                    }
                }
            }
        }

        // ==========================================
        // CALCULATE COMPLETE RATING SUMMARY
        // ==========================================

        long totalExperiences = 0;
        long totalRatings = 0;
        Double averageRating = null;

        try (PreparedStatement summaryStmt =
                 conn.prepareStatement(summarySql)) {

            summaryStmt.setString(1, actualRouteId);

            try (ResultSet rs =
                     summaryStmt.executeQuery()) {

                if (rs.next()) {

                    totalExperiences =
                        rs.getLong("total_experiences");

                    totalRatings =
                        rs.getLong("total_ratings");

                    double rawAverage =
                        rs.getDouble("average_rating");

                    if (!rs.wasNull()) {

                        averageRating =
                            Math.round(rawAverage * 10.0)
                            / 10.0;
                    }
                }
            }
        }

        // ==========================================
        // FETCH TOP 3 REVIEWS
        // ==========================================

        List<Map<String, Object>> reviews =
            new ArrayList<>();

        try (PreparedStatement reviewsStmt =
                 conn.prepareStatement(reviewsSql)) {

            if (currentUserId != null) {

                reviewsStmt.setInt(1, currentUserId);
                reviewsStmt.setInt(2, currentUserId);

            } else {

                reviewsStmt.setNull(
                    1,
                    java.sql.Types.INTEGER
                );

                reviewsStmt.setNull(
                    2,
                    java.sql.Types.INTEGER
                );
            }

            reviewsStmt.setString(3, actualRouteId);

            try (ResultSet rs =
                     reviewsStmt.executeQuery()) {

                while (rs.next()) {

                    Map<String, Object> review =
                        new HashMap<>();

                    review.put(
                        "post_id",
                        rs.getInt("post_id")
                    );

                    review.put(
                        "user_id",
                        rs.getInt("user_id")
                    );

                    review.put(
                        "route_id",
                        rs.getString("route_id")
                    );

                    review.put(
                        "route_title",
                        rs.getString("route_title")
                    );

                    review.put(
                        "author_name",
                        rs.getString("author_name")
                    );

                    review.put(
                        "profile_image",
                        rs.getString("profile_image")
                    );

                    review.put(
                        "title",
                        rs.getString("title")
                    );

                    review.put(
                        "content",
                        rs.getString("content")
                    );

                    review.put(
                        "image_url",
                        rs.getString("image_url")
                    );

                    review.put(
                        "rating",
                        rs.getInt("rating")
                    );

                    review.put(
                        "likes_count",
                        rs.getLong("likes_count")
                    );

                    review.put(
                        "comments_count",
                        rs.getLong("comments_count")
                    );

                    review.put(
                        "is_liked",
                        rs.getBoolean("is_liked")
                    );

                    review.put(
                        "is_bookmarked",
                        rs.getBoolean("is_bookmarked")
                    );

                    review.put(
                        "created_at",
                        rs.getTimestamp("created_at")
                    );

                    review.put(
                        "updated_at",
                        rs.getTimestamp("updated_at")
                    );

                    reviews.add(review);
                }
            }
        }

        // ==========================================
        // BUILD RESPONSE
        // ==========================================

        Map<String, Object> summary =
            new HashMap<>();

        summary.put(
            "total_experiences",
            totalExperiences
        );

        summary.put(
            "total_ratings",
            totalRatings
        );

        summary.put(
            "average_rating",
            averageRating
        );

        Map<String, Object> response =
            new HashMap<>();

        response.put("status", "success");
        response.put("route_id", actualRouteId);
        response.put("route_title", routeTitle);
        response.put("summary", summary);
        response.put("count", reviews.size());
        response.put("reviews", reviews);

        ctx.status(200);
        ctx.json(response);

    } catch (SQLException e) {

        e.printStackTrace();

        ctx.status(500);

        ctx.json(Map.of(
            "status", "error",
            "message", "Unable to fetch route reviews."
        ));
    }
});



// ==========================================
// LIKE COMMUNITY POST
// POST /api/community/posts/{postId}/like
// ==========================================

app.post("/api/community/posts/{postId}/like", ctx -> {

    // CSRF PROTECTION
    String origin = ctx.header("Origin");

    if (!"http://localhost:5173".equals(origin)) {

        ctx.status(403);

        ctx.json(Map.of(
            "status", "error",
            "message", "Request origin not allowed."
        ));

        return;
    }

    // VERIFY SESSION
    String token = ctx.cookie("gg_session");

    Integer userId = token == null
        ? null
        : AuthUtil.getUserId("Bearer " + token);

    if (userId == null) {

        ctx.status(401);

        ctx.json(Map.of(
            "status", "error",
            "message", "Please log in to like posts."
        ));

        return;
    }

    // VALIDATE POST ID
    int postId;

    try {

        postId = Integer.parseInt(ctx.pathParam("postId"));

        if (postId <= 0) {
            throw new NumberFormatException();
        }

    } catch (NumberFormatException e) {

        ctx.status(400);

        ctx.json(Map.of(
            "status", "error",
            "message", "Invalid post ID."
        ));

        return;
    }

    try (Connection conn = DBConnection.getConnection()) {

        // VERIFY ACTIVE USER
        String userSql = """
            SELECT user_id
            FROM users
            WHERE user_id = ?
            AND is_active = TRUE
            """;

        try (PreparedStatement pstmt =
                 conn.prepareStatement(userSql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {

                if (!rs.next()) {

                    ctx.status(403);

                    ctx.json(Map.of(
                        "status", "error",
                        "message", "Account is inactive."
                    ));

                    return;
                }
            }
        }

        // VERIFY POST EXISTS
        String postSql = """
            SELECT post_id
            FROM community_posts
            WHERE post_id = ?
            """;

        try (PreparedStatement pstmt =
                 conn.prepareStatement(postSql)) {

            pstmt.setInt(1, postId);

            try (ResultSet rs = pstmt.executeQuery()) {

                if (!rs.next()) {

                    ctx.status(404);

                    ctx.json(Map.of(
                        "status", "error",
                        "message", "Post not found."
                    ));

                    return;
                }
            }
        }

        // INSERT LIKE WITHOUT CREATING DUPLICATES
        String likeSql = """
            INSERT INTO post_likes (post_id, user_id)
            VALUES (?, ?)
            ON DUPLICATE KEY UPDATE
                created_at = created_at
            """;

        try (PreparedStatement pstmt =
                 conn.prepareStatement(likeSql)) {

            pstmt.setInt(1, postId);
            pstmt.setInt(2, userId);

            pstmt.executeUpdate();
        }

        // FETCH UPDATED LIKE COUNT
        int likesCount = 0;

        String countSql = """
            SELECT COUNT(*) AS likes_count
            FROM post_likes
            WHERE post_id = ?
            """;

        try (PreparedStatement pstmt =
                 conn.prepareStatement(countSql)) {

            pstmt.setInt(1, postId);

            try (ResultSet rs = pstmt.executeQuery()) {

                if (rs.next()) {
                    likesCount = rs.getInt("likes_count");
                }
            }
        }

        ctx.status(200);

        ctx.json(Map.of(
            "status", "success",
            "message", "Post liked successfully.",
            "post_id", postId,
            "is_liked", true,
            "likes_count", likesCount
        ));

    } catch (SQLException e) {

        e.printStackTrace();

        ctx.status(500);

        ctx.json(Map.of(
            "status", "error",
            "message", "Unable to like post."
        ));
    }
});


// ==========================================
// UNLIKE COMMUNITY POST
// DELETE /api/community/posts/{postId}/like
// ==========================================

app.delete("/api/community/posts/{postId}/like", ctx -> {

    // CSRF PROTECTION
    String origin = ctx.header("Origin");

    if (!"http://localhost:5173".equals(origin)) {

        ctx.status(403);

        ctx.json(Map.of(
            "status", "error",
            "message", "Request origin not allowed."
        ));

        return;
    }

    // VERIFY SESSION
    String token = ctx.cookie("gg_session");

    Integer userId = token == null
        ? null
        : AuthUtil.getUserId("Bearer " + token);

    if (userId == null) {

        ctx.status(401);

        ctx.json(Map.of(
            "status", "error",
            "message", "Please log in to unlike posts."
        ));

        return;
    }

    // VALIDATE POST ID
    int postId;

    try {

        postId = Integer.parseInt(ctx.pathParam("postId"));

        if (postId <= 0) {
            throw new NumberFormatException();
        }

    } catch (NumberFormatException e) {

        ctx.status(400);

        ctx.json(Map.of(
            "status", "error",
            "message", "Invalid post ID."
        ));

        return;
    }

    try (Connection conn = DBConnection.getConnection()) {

        // VERIFY ACTIVE USER
        String userSql = """
            SELECT user_id
            FROM users
            WHERE user_id = ?
            AND is_active = TRUE
            """;

        try (PreparedStatement pstmt =
                 conn.prepareStatement(userSql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {

                if (!rs.next()) {

                    ctx.status(403);

                    ctx.json(Map.of(
                        "status", "error",
                        "message", "Account is inactive."
                    ));

                    return;
                }
            }
        }

        // VERIFY POST EXISTS
        String postSql = """
            SELECT post_id
            FROM community_posts
            WHERE post_id = ?
            """;

        try (PreparedStatement pstmt =
                 conn.prepareStatement(postSql)) {

            pstmt.setInt(1, postId);

            try (ResultSet rs = pstmt.executeQuery()) {

                if (!rs.next()) {

                    ctx.status(404);

                    ctx.json(Map.of(
                        "status", "error",
                        "message", "Post not found."
                    ));

                    return;
                }
            }
        }

        // REMOVE ONLY THE CURRENT USER'S LIKE
        String unlikeSql = """
            DELETE FROM post_likes
            WHERE post_id = ?
            AND user_id = ?
            """;

        try (PreparedStatement pstmt =
                 conn.prepareStatement(unlikeSql)) {

            pstmt.setInt(1, postId);
            pstmt.setInt(2, userId);

            pstmt.executeUpdate();
        }

        // FETCH UPDATED LIKE COUNT
        int likesCount = 0;

        String countSql = """
            SELECT COUNT(*) AS likes_count
            FROM post_likes
            WHERE post_id = ?
            """;

        try (PreparedStatement pstmt =
                 conn.prepareStatement(countSql)) {

            pstmt.setInt(1, postId);

            try (ResultSet rs = pstmt.executeQuery()) {

                if (rs.next()) {
                    likesCount = rs.getInt("likes_count");
                }
            }
        }

        ctx.status(200);

        ctx.json(Map.of(
            "status", "success",
            "message", "Post unliked successfully.",
            "post_id", postId,
            "is_liked", false,
            "likes_count", likesCount
        ));

    } catch (SQLException e) {

        e.printStackTrace();

        ctx.status(500);

        ctx.json(Map.of(
            "status", "error",
            "message", "Unable to unlike post."
        ));
    }
});




// ==========================================
// CREATE COMMUNITY POST WITH OPTIONAL PHOTO
// POST /api/community/posts
// ==========================================

app.post("/api/community/posts", ctx -> {

    // VERIFY REQUEST ORIGIN
    String origin = ctx.header("Origin");

    if (!"http://localhost:5173".equals(origin)) {
        ctx.status(403);
        ctx.json(Map.of(
            "status", "error",
            "message", "Request origin not allowed."
        ));
        return;
    }

    // VERIFY AUTHENTICATED SESSION
    String token = ctx.cookie("gg_session");

    Integer userId = token == null
        ? null
        : AuthUtil.getUserId("Bearer " + token);

    if (userId == null) {
        ctx.status(401);
        ctx.json(Map.of(
            "status", "error",
            "message", "Please log in to create a post."
        ));
        return;
    }

    String title;
    String content;
    String routeId;

    Integer rating = null;
    UploadedFile photo = null;

    // ==========================================
    // READ JSON OR MULTIPART REQUEST
    // ==========================================

    try {

        if (ctx.isMultipartFormData()) {

            title = java.util.Objects.toString(
                ctx.formParam("title"), ""
            ).trim();

            content = java.util.Objects.toString(
                ctx.formParam("content"), ""
            ).trim();

            routeId = java.util.Objects.toString(
                ctx.formParam("route_id"), ""
            ).trim();

            String rawRating = ctx.formParam("rating");

            if (rawRating != null
                && !rawRating.isBlank()) {

                if (!rawRating.matches("[1-5]")) {
                    throw new IllegalArgumentException(
                        "Rating must be an integer between 1 and 5."
                    );
                }

                rating = Integer.parseInt(rawRating);
            }

            if (ctx.uploadedFiles().size() > 1) {
                throw new IllegalArgumentException(
                    "Only one photo is allowed per post."
                );
            }

            photo = ctx.uploadedFile("photo");

            if (!ctx.uploadedFiles().isEmpty()
                && photo == null) {
                throw new IllegalArgumentException(
                    "Invalid photo field."
                );
            }

        } else {

            // PRESERVE EXISTING JSON SUPPORT
            Map<String, Object> body =
                ctx.bodyAsClass(Map.class);

            if (body == null) {
                throw new IllegalArgumentException(
                    "Invalid request body."
                );
            }

            title = getValue(body, "title");
            content = getValue(body, "content");
            routeId = getValue(body, "route_id");

            Object rawRating = body.get("rating");

            if (rawRating != null) {

                if (!(rawRating instanceof Integer)) {
                    throw new IllegalArgumentException(
                        "Rating must be an integer between 1 and 5."
                    );
                }

                rating = (Integer) rawRating;
            }
        }

    } catch (IllegalArgumentException e) {

        ctx.status(400);
        ctx.json(Map.of(
            "status", "error",
            "message", java.util.Objects.toString(
                e.getMessage(), "Invalid request body."
            )
        ));
        return;

    } catch (Exception e) {

        ctx.status(400);
        ctx.json(Map.of(
            "status", "error",
            "message", "Invalid request body."
        ));
        return;
    }

    // ==========================================
    // VALIDATE POST DATA
    // ==========================================

    if (rating != null
        && (rating < 1 || rating > 5)) {

        ctx.status(400);
        ctx.json(Map.of(
            "status", "error",
            "message", "Rating must be between 1 and 5."
        ));
        return;
    }

    if (rating != null && routeId.isBlank()) {

        ctx.status(400);
        ctx.json(Map.of(
            "status", "error",
            "message", "Please select a route before adding a rating."
        ));
        return;
    }

    if (routeId.length() > 50) {

        ctx.status(400);
        ctx.json(Map.of(
            "status", "error",
            "message", "Invalid route ID."
        ));
        return;
    }

    if (content.isBlank()) {

        ctx.status(400);
        ctx.json(Map.of(
            "status", "error",
            "message", "Post content cannot be empty."
        ));
        return;
    }

    if (content.length() > 5000) {

        ctx.status(400);
        ctx.json(Map.of(
            "status", "error",
            "message", "Post content cannot exceed 5000 characters."
        ));
        return;
    }

    if (title.length() > 200) {

        ctx.status(400);
        ctx.json(Map.of(
            "status", "error",
            "message", "Title cannot exceed 200 characters."
        ));
        return;
    }

    // ==========================================
    // VALIDATE AND SAVE OPTIONAL PHOTO
    // ==========================================

    String imageUrl = null;
    Path savedPhoto = null;

    if (photo != null) {

        long maxPhotoSize = 5L * 1024 * 1024;

        if (photo.size() == 0
            || photo.size() > maxPhotoSize) {

            ctx.status(400);
            ctx.json(Map.of(
                "status", "error",
                "message", "Photo must be non-empty and no larger than 5 MB."
            ));
            return;
        }

        try (InputStream input = photo.content();
             ImageInputStream imageInput =
                 ImageIO.createImageInputStream(input)) {

            if (imageInput == null) {
                throw new IllegalArgumentException(
                    "Invalid image file."
                );
            }

            var readers = ImageIO.getImageReaders(
                imageInput
            );

            if (!readers.hasNext()) {
                throw new IllegalArgumentException(
                    "Invalid or unsupported image."
                );
            }

            ImageReader reader = readers.next();

            try {

                reader.setInput(imageInput, true, true);

                String format = reader.getFormatName()
                    .toLowerCase(java.util.Locale.ROOT);

                if (!format.equals("jpeg")
                    && !format.equals("jpg")
                    && !format.equals("png")) {

                    throw new IllegalArgumentException(
                        "Only JPEG and PNG photos are allowed."
                    );
                }

                // PREVENT EXCESSIVELY LARGE IMAGES
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                if (width <= 0 || height <= 0
                    || width > 8000 || height > 8000
                    || (long) width * height > 25000000L) {

                    throw new IllegalArgumentException(
                        "Image dimensions are too large."
                    );
                }

                // DECODE ACTUAL IMAGE CONTENT
                var image = reader.read(0);

                if (image == null) {
                    throw new IllegalArgumentException(
                        "Unable to decode image."
                    );
                }

                String extension = format.equals("png")
                    ? "png"
                    : "jpg";

                // GENERATE SAFE UNIQUE FILE NAME
                String fileName = UUID.randomUUID()
                    + "." + extension;

                savedPhoto = communityUploadDir.resolve(
                    fileName
                );

                // RE-ENCODE IMAGE BEFORE STORING
                boolean written = ImageIO.write(
                    image,
                    extension,
                    savedPhoto.toFile()
                );

                if (!written) {
                    throw new IOException(
                        "Unable to encode image."
                    );
                }

                imageUrl =
                    "http://localhost:7070/uploads/community/"
                    + fileName;

            } finally {
                reader.dispose();
            }

        } catch (IllegalArgumentException e) {

            if (savedPhoto != null) {
                try {
                    Files.deleteIfExists(savedPhoto);
                } catch (IOException cleanupError) {
                    cleanupError.printStackTrace();
                }
            }

            ctx.status(400);
            ctx.json(Map.of(
                "status", "error",
                "message", e.getMessage()
            ));
            return;

        } catch (IOException e) {

            if (savedPhoto != null) {
                try {
                    Files.deleteIfExists(savedPhoto);
                } catch (IOException cleanupError) {
                    cleanupError.printStackTrace();
                }
            }

            e.printStackTrace();

            ctx.status(500);
            ctx.json(Map.of(
                "status", "error",
                "message", "Unable to process or save photo."
            ));
            return;
        }
    }

    // ==========================================
    // SAVE POST IN MYSQL
    // ==========================================

    String sql = """
        INSERT INTO community_posts
        (user_id, title, content, route_id, rating, image_url)
        SELECT user_id, ?, ?, ?, ?, ?
        FROM users
        WHERE user_id = ?
        AND is_active = TRUE
        AND (
            ? IS NULL
            OR EXISTS (
                SELECT 1
                FROM routes
                WHERE route_id = ?
            )
        )
        """;

    boolean postInserted = false;

    try (Connection conn = DBConnection.getConnection();
         PreparedStatement pstmt = conn.prepareStatement(
             sql,
             Statement.RETURN_GENERATED_KEYS
         )) {

        String selectedRoute =
            routeId.isBlank() ? null : routeId;

        pstmt.setString(
            1,
            title.isBlank() ? null : title
        );

        pstmt.setString(2, content);
        pstmt.setString(3, selectedRoute);

        // OPTIONAL RATING
        if (rating == null) {
            pstmt.setNull(4, java.sql.Types.TINYINT);
        } else {
            pstmt.setInt(4, rating);
        }

        // OPTIONAL PHOTO URL
        pstmt.setString(5, imageUrl);

        pstmt.setInt(6, userId);
        pstmt.setString(7, selectedRoute);
        pstmt.setString(8, selectedRoute);

        int inserted = pstmt.executeUpdate();

        if (inserted == 0) {

            ctx.status(403);
            ctx.json(Map.of(
                "status", "error",
                "message", "Account is inactive or the selected route is invalid."
            ));
            return;
        }

        postInserted = true;

        int postId;

        try (ResultSet keys = pstmt.getGeneratedKeys()) {

            if (!keys.next()) {
                throw new SQLException(
                    "Post ID could not be generated."
                );
            }

            postId = keys.getInt(1);
        }

        ctx.status(201);

        ctx.json(Map.of(
            "status", "success",
            "message", "Post created successfully!",
            "post_id", postId
        ));

    } catch (SQLException e) {

        e.printStackTrace();

        ctx.status(500);

        ctx.json(Map.of(
            "status", "error",
            "message", "Unable to create community post."
        ));

    } finally {

        // REMOVE PHOTO IF DATABASE INSERT FAILED
        if (!postInserted && savedPhoto != null) {

            try {
                Files.deleteIfExists(savedPhoto);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }
});




// ==========================================
// GET TOP 3 COMMUNITY POSTS
// GET /api/community/posts/top
// ==========================================

app.get("/api/community/posts/top", ctx -> {

    String sql =
        "SELECT p.post_id, p.user_id, p.route_id, p.title, " +
        "p.content, p.image_url, p.rating, p.created_at, " +
        "u.name AS author_name, u.profile_image, " +
        "(SELECT COUNT(*) FROM post_likes l " +
        " WHERE l.post_id = p.post_id) AS likes_count, " +
        "(SELECT COUNT(*) FROM post_comments c " +
        " WHERE c.post_id = p.post_id) AS comments_count " +
        "FROM community_posts p " +
        "JOIN users u ON p.user_id = u.user_id " +
        "WHERE p.route_id IS NOT NULL " +
        "ORDER BY likes_count DESC, comments_count DESC, " +
        "p.rating DESC, p.created_at DESC " +
        "LIMIT 3";

    List<Map<String, Object>> posts = new ArrayList<>();

    try (Connection conn = DBConnection.getConnection();
         PreparedStatement pstmt = conn.prepareStatement(sql);
         ResultSet rs = pstmt.executeQuery()) {

        while (rs.next()) {

            Map<String, Object> post = new HashMap<>();

            post.put("post_id", rs.getInt("post_id"));
            post.put("user_id", rs.getInt("user_id"));
            post.put("route_id", rs.getString("route_id"));
            post.put("title", rs.getString("title"));
            post.put("content", rs.getString("content"));
            post.put("image_url", rs.getString("image_url"));
            post.put("rating", rs.getObject("rating"));
            post.put("created_at", rs.getTimestamp("created_at"));
            post.put("author_name", rs.getString("author_name"));
            post.put("profile_image", rs.getString("profile_image"));
            post.put("likes_count", rs.getInt("likes_count"));
            post.put("comments_count", rs.getInt("comments_count"));

            posts.add(post);
        }

        ctx.json(Map.of(
            "status", "success",
            "count", posts.size(),
            "posts", posts
        ));

    } catch (SQLException e) {

        e.printStackTrace();
        ctx.status(500);

        ctx.json(Map.of(
            "status", "error",
            "message", "Unable to fetch top community posts."
        ));
    }
});


// ==========================================
// GET COMMUNITY POSTS FOR A ROUTE
// GET /api/community/routes/{routeId}/posts
// ==========================================

app.get("/api/community/routes/{routeId}/posts", ctx -> {

    String routeId = ctx.pathParam("routeId");

    String sql =
        "SELECT p.post_id, p.user_id, p.route_id, p.title, " +
        "p.content, p.image_url, p.rating, p.created_at, " +
        "u.name AS author_name, u.profile_image, " +
        "(SELECT COUNT(*) FROM post_likes l " +
        " WHERE l.post_id = p.post_id) AS likes_count, " +
        "(SELECT COUNT(*) FROM post_comments c " +
        " WHERE c.post_id = p.post_id) AS comments_count " +
        "FROM community_posts p " +
        "JOIN users u ON p.user_id = u.user_id " +
        "WHERE p.route_id = ? " +
        "ORDER BY p.created_at DESC";

    List<Map<String, Object>> posts = new ArrayList<>();

    try (Connection conn = DBConnection.getConnection();
         PreparedStatement pstmt = conn.prepareStatement(sql)) {

        pstmt.setString(1, routeId);

        try (ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {

                Map<String, Object> post = new HashMap<>();

                post.put("post_id", rs.getInt("post_id"));
                post.put("user_id", rs.getInt("user_id"));
                post.put("route_id", rs.getString("route_id"));
                post.put("title", rs.getString("title"));
                post.put("content", rs.getString("content"));
                post.put("image_url", rs.getString("image_url"));
                post.put("rating", rs.getObject("rating"));
                post.put("created_at", rs.getTimestamp("created_at"));
                post.put("author_name", rs.getString("author_name"));
                post.put("profile_image", rs.getString("profile_image"));
                post.put("likes_count", rs.getInt("likes_count"));
                post.put("comments_count", rs.getInt("comments_count"));

                posts.add(post);
            }
        }

        ctx.json(Map.of(
            "status", "success",
            "count", posts.size(),
            "posts", posts
        ));

    } catch (SQLException e) {

        e.printStackTrace();
        ctx.status(500);

        ctx.json(Map.of(
            "status", "error",
            "message", "Unable to fetch route community posts."
        ));
    }
});


// ==========================================
// GET COMMENTS FOR A COMMUNITY POST
// GET /api/community/posts/{postId}/comments
// ==========================================

app.get("/api/community/posts/{postId}/comments", ctx -> {

    // IDENTIFY CURRENT USER
    String token = ctx.cookie("gg_session");

    Integer userId = token == null
        ? null
        : AuthUtil.getUserId("Bearer " + token);

    // PREVENT CACHING OF USER-SPECIFIC DATA
    ctx.header("Cache-Control", "no-store");

    // VALIDATE POST ID
    int postId;

    try {
        postId = Integer.parseInt(ctx.pathParam("postId"));

        if (postId <= 0) {
            throw new NumberFormatException();
        }

    } catch (NumberFormatException e) {

        ctx.status(400);

        ctx.json(Map.of(
            "status", "error",
            "message", "Invalid post ID."
        ));

        return;
    }

    String sql = """
        SELECT
            c.comment_id,
            c.post_id,
            c.user_id,
            c.comment_text,
            c.created_at,
            u.name AS author_name,
            u.profile_image
        FROM post_comments c
        JOIN users u
            ON c.user_id = u.user_id
        WHERE c.post_id = ?
        ORDER BY c.created_at ASC, c.comment_id ASC
        """;

    List<Map<String, Object>> comments = new ArrayList<>();

    try (Connection conn = DBConnection.getConnection()) {

        // VERIFY POST EXISTS
        String postSql = """
            SELECT post_id
            FROM community_posts
            WHERE post_id = ?
            """;

        try (PreparedStatement pstmt =
                 conn.prepareStatement(postSql)) {

            pstmt.setInt(1, postId);

            try (ResultSet rs = pstmt.executeQuery()) {

                if (!rs.next()) {

                    ctx.status(404);

                    ctx.json(Map.of(
                        "status", "error",
                        "message", "Post not found."
                    ));

                    return;
                }
            }
        }

        // FETCH COMMENTS
        try (PreparedStatement pstmt =
                 conn.prepareStatement(sql)) {

            pstmt.setInt(1, postId);

            try (ResultSet rs = pstmt.executeQuery()) {

                while (rs.next()) {

                    Map<String, Object> comment =
                        new HashMap<>();

                    int commentUserId =
                        rs.getInt("user_id");

                    comment.put(
                        "comment_id",
                        rs.getInt("comment_id")
                    );

                    comment.put(
                        "post_id",
                        rs.getInt("post_id")
                    );

                    comment.put("user_id", commentUserId);

                    comment.put(
                        "comment_text",
                        rs.getString("comment_text")
                    );

                    comment.put(
                        "created_at",
                        rs.getTimestamp("created_at")
                    );

                    comment.put(
                        "author_name",
                        rs.getString("author_name")
                    );

                    comment.put(
                        "profile_image",
                        rs.getString("profile_image")
                    );

                    // IDENTIFY COMMENT OWNERSHIP
                    comment.put(
                        "is_owner",
                        userId != null
                            && userId == commentUserId
                    );

                    comments.add(comment);
                }
            }
        }

        ctx.status(200);

        ctx.json(Map.of(
            "status", "success",
            "count", comments.size(),
            "comments", comments
        ));

    } catch (SQLException e) {

        e.printStackTrace();

        ctx.status(500);

        ctx.json(Map.of(
            "status", "error",
            "message", "Unable to fetch comments."
        ));
    }
});


// ==========================================
// CREATE COMMENT ON A COMMUNITY POST
// POST /api/community/posts/{postId}/comments
// ==========================================

app.post("/api/community/posts/{postId}/comments", ctx -> {

    ctx.header("Cache-Control", "no-store");

    // VERIFY REQUEST ORIGIN (CSRF PROTECTION)
    String origin = ctx.header("Origin");

    if (!"http://localhost:5173".equals(origin)) {

        ctx.status(403);

        ctx.json(Map.of(
            "status", "error",
            "message", "Request origin not allowed."
        ));

        return;
    }

    // VERIFY AUTHENTICATED SESSION
    String token = ctx.cookie("gg_session");

    Integer userId = token == null
        ? null
        : AuthUtil.getUserId("Bearer " + token);

    if (userId == null) {

        ctx.status(401);

        ctx.json(Map.of(
            "status", "error",
            "message", "Please log in to comment."
        ));

        return;
    }

    // VALIDATE POST ID
    int postId;

    try {

        postId = Integer.parseInt(
            ctx.pathParam("postId")
        );

        if (postId <= 0) {
            throw new NumberFormatException();
        }

    } catch (NumberFormatException e) {

        ctx.status(400);

        ctx.json(Map.of(
            "status", "error",
            "message", "Invalid post ID."
        ));

        return;
    }

    // READ REQUEST BODY
    Map<String, Object> body;

    try {

        body = ctx.bodyAsClass(Map.class);

        if (body == null) {
            throw new IllegalArgumentException();
        }

    } catch (Exception e) {

        ctx.status(400);

        ctx.json(Map.of(
            "status", "error",
            "message", "Invalid request body."
        ));

        return;
    }

    // VALIDATE COMMENT TEXT
    Object rawComment = body.get("comment_text");

    if (!(rawComment instanceof String)) {

        ctx.status(400);

        ctx.json(Map.of(
            "status", "error",
            "message", "Comment must be text."
        ));

        return;
    }

    String commentText = ((String) rawComment).strip();

    if (commentText.isBlank()) {

        ctx.status(400);

        ctx.json(Map.of(
            "status", "error",
            "message", "Comment cannot be empty."
        ));

        return;
    }

    if (commentText.length() > 1000) {

        ctx.status(400);

        ctx.json(Map.of(
            "status", "error",
            "message", "Comment cannot exceed 1000 characters."
        ));

        return;
    }

    // VERIFY USER IS ACTIVE AND POST EXISTS
    String insertSql = """
        INSERT INTO post_comments
            (post_id, user_id, comment_text)
        SELECT p.post_id, u.user_id, ?
        FROM community_posts p
        JOIN users u ON u.user_id = ?
        WHERE p.post_id = ?
        AND u.is_active = TRUE
        """;

    try (Connection conn = DBConnection.getConnection()) {

        int commentId;

        // INSERT COMMENT
        try (PreparedStatement pstmt =
                 conn.prepareStatement(
                     insertSql,
                     Statement.RETURN_GENERATED_KEYS
                 )) {

            pstmt.setString(1, commentText);
            pstmt.setInt(2, userId);
            pstmt.setInt(3, postId);

            int inserted = pstmt.executeUpdate();

            if (inserted == 0) {

                ctx.status(403);

                ctx.json(Map.of(
                    "status", "error",
                    "message",
                    "Account is inactive or post does not exist."
                ));

                return;
            }

            // GET GENERATED COMMENT ID
            try (ResultSet keys = pstmt.getGeneratedKeys()) {

                if (!keys.next()) {

                    throw new SQLException(
                        "Comment ID could not be generated."
                    );
                }

                commentId = keys.getInt(1);
            }
        }

        // FETCH NEWLY CREATED COMMENT
        String commentSql = """
            SELECT
                c.comment_id,
                c.post_id,
                c.user_id,
                c.comment_text,
                c.created_at,
                u.name AS author_name,
                u.profile_image
            FROM post_comments c
            JOIN users u
                ON c.user_id = u.user_id
            WHERE c.comment_id = ?
            """;

        Map<String, Object> comment = new HashMap<>();

        try (PreparedStatement pstmt =
                 conn.prepareStatement(commentSql)) {

            pstmt.setInt(1, commentId);

            try (ResultSet rs = pstmt.executeQuery()) {

                if (!rs.next()) {

                    throw new SQLException(
                        "Created comment could not be fetched."
                    );
                }

                comment.put(
                    "comment_id",
                    rs.getInt("comment_id")
                );

                comment.put(
                    "post_id",
                    rs.getInt("post_id")
                );

                comment.put(
                    "user_id",
                    rs.getInt("user_id")
                );

                comment.put(
                    "comment_text",
                    rs.getString("comment_text")
                );

                comment.put(
                    "created_at",
                    rs.getTimestamp("created_at")
                );

                comment.put(
                    "author_name",
                    rs.getString("author_name")
                );

                comment.put(
                    "profile_image",
                    rs.getString("profile_image")
                );

                comment.put("is_owner", true);
            }
        }

        // FETCH UPDATED COMMENT COUNT
        int commentsCount = 0;

        String countSql = """
            SELECT COUNT(*) AS comments_count
            FROM post_comments
            WHERE post_id = ?
            """;

        try (PreparedStatement pstmt =
                 conn.prepareStatement(countSql)) {

            pstmt.setInt(1, postId);

            try (ResultSet rs = pstmt.executeQuery()) {

                if (rs.next()) {

                    commentsCount =
                        rs.getInt("comments_count");
                }
            }
        }

        // RETURN SUCCESS RESPONSE
        ctx.status(201);

        ctx.json(Map.of(
            "status", "success",
            "message", "Comment published successfully!",
            "comment", comment,
            "comments_count", commentsCount
        ));

    } catch (SQLException e) {

        e.printStackTrace();

        ctx.status(500);

        ctx.json(Map.of(
            "status", "error",
            "message", "Unable to complete comment request."
        ));
    }
});


// ==========================================
// DELETE OWN COMMUNITY COMMENT
// DELETE /api/community/posts/{postId}/comments/{commentId}
// ==========================================

app.delete("/api/community/posts/{postId}/comments/{commentId}", ctx -> {

    ctx.header("Cache-Control", "no-store");

    // VERIFY REQUEST ORIGIN (CSRF PROTECTION)
    String origin = ctx.header("Origin");

    if (!"http://localhost:5173".equals(origin)) {

        ctx.status(403);

        ctx.json(Map.of(
            "status", "error",
            "message", "Request origin not allowed."
        ));

        return;
    }

    // VERIFY AUTHENTICATED SESSION
    String token = ctx.cookie("gg_session");

    Integer userId = token == null
        ? null
        : AuthUtil.getUserId("Bearer " + token);

    if (userId == null) {

        ctx.status(401);

        ctx.json(Map.of(
            "status", "error",
            "message", "Please log in to delete a comment."
        ));

        return;
    }

    // VALIDATE POST ID AND COMMENT ID
    int postId;
    int commentId;

    try {

        postId = Integer.parseInt(
            ctx.pathParam("postId")
        );

        commentId = Integer.parseInt(
            ctx.pathParam("commentId")
        );

        if (postId <= 0 || commentId <= 0) {
            throw new NumberFormatException();
        }

    } catch (NumberFormatException e) {

        ctx.status(400);

        ctx.json(Map.of(
            "status", "error",
            "message", "Invalid post or comment ID."
        ));

        return;
    }

    // DELETE ONLY IF THE COMMENT BELONGS TO
    // THE AUTHENTICATED AND ACTIVE USER

    String deleteSql = """
        DELETE FROM post_comments
        WHERE comment_id = ?
        AND post_id = ?
        AND user_id = ?
        AND EXISTS (
            SELECT 1
            FROM users
            WHERE user_id = ?
            AND is_active = TRUE
        )
        """;

    try (Connection conn = DBConnection.getConnection()) {

        int deleted;

        // DELETE COMMENT
        try (PreparedStatement pstmt =
                 conn.prepareStatement(deleteSql)) {

            pstmt.setInt(1, commentId);
            pstmt.setInt(2, postId);
            pstmt.setInt(3, userId);
            pstmt.setInt(4, userId);

            deleted = pstmt.executeUpdate();
        }

        // COMMENT NOT FOUND OR NOT OWNED BY USER
        if (deleted == 0) {

            ctx.status(404);

            ctx.json(Map.of(
                "status", "error",
                "message",
                "Comment not found or you do not have permission to delete it."
            ));

            return;
        }

        // FETCH UPDATED COMMENT COUNT
        int commentsCount = 0;

        String countSql = """
            SELECT COUNT(*) AS comments_count
            FROM post_comments
            WHERE post_id = ?
            """;

        try (PreparedStatement pstmt =
                 conn.prepareStatement(countSql)) {

            pstmt.setInt(1, postId);

            try (ResultSet rs = pstmt.executeQuery()) {

                if (rs.next()) {

                    commentsCount =
                        rs.getInt("comments_count");
                }
            }
        }

        // RETURN SUCCESS RESPONSE
        ctx.status(200);

        ctx.json(Map.of(
            "status", "success",
            "message", "Comment deleted successfully!",
            "comment_id", commentId,
            "comments_count", commentsCount
        ));

    } catch (SQLException e) {

        e.printStackTrace();

        ctx.status(500);

        ctx.json(Map.of(
            "status", "error",
            "message", "Unable to complete comment deletion request."
        ));
    }
});


// ==========================================
// BOOKMARK COMMUNITY POST
// POST /api/community/posts/{postId}/bookmark
// ==========================================

app.post("/api/community/posts/{postId}/bookmark", ctx -> {

    ctx.header("Cache-Control", "no-store");

    // VERIFY REQUEST ORIGIN (CSRF PROTECTION)
    String origin = ctx.header("Origin");

    if (!"http://localhost:5173".equals(origin)) {

        ctx.status(403);

        ctx.json(Map.of(
            "status", "error",
            "message", "Request origin not allowed."
        ));

        return;
    }

    // VERIFY AUTHENTICATED SESSION
    String token = ctx.cookie("gg_session");

    Integer userId = token == null
        ? null
        : AuthUtil.getUserId("Bearer " + token);

    if (userId == null) {

        ctx.status(401);

        ctx.json(Map.of(
            "status", "error",
            "message", "Please log in to save posts."
        ));

        return;
    }

    // VALIDATE POST ID
    int postId;

    try {

        postId = Integer.parseInt(
            ctx.pathParam("postId")
        );

        if (postId <= 0) {
            throw new NumberFormatException();
        }

    } catch (NumberFormatException e) {

        ctx.status(400);

        ctx.json(Map.of(
            "status", "error",
            "message", "Invalid post ID."
        ));

        return;
    }

    try (Connection conn = DBConnection.getConnection()) {

        // VERIFY ACTIVE USER
        String userSql = """
            SELECT user_id
            FROM users
            WHERE user_id = ?
            AND is_active = TRUE
            """;

        try (PreparedStatement pstmt =
                 conn.prepareStatement(userSql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {

                if (!rs.next()) {

                    ctx.status(403);

                    ctx.json(Map.of(
                        "status", "error",
                        "message", "Account is inactive or unavailable."
                    ));

                    return;
                }
            }
        }

        // VERIFY POST EXISTS
        String postSql = """
            SELECT post_id
            FROM community_posts
            WHERE post_id = ?
            """;

        try (PreparedStatement pstmt =
                 conn.prepareStatement(postSql)) {

            pstmt.setInt(1, postId);

            try (ResultSet rs = pstmt.executeQuery()) {

                if (!rs.next()) {

                    ctx.status(404);

                    ctx.json(Map.of(
                        "status", "error",
                        "message", "Post not found."
                    ));

                    return;
                }
            }
        }

        // SAVE BOOKMARK
        String bookmarkSql = """
            INSERT INTO post_bookmarks
                (post_id, user_id)
            SELECT p.post_id, u.user_id
            FROM community_posts p
            JOIN users u ON u.user_id = ?
            WHERE p.post_id = ?
            AND u.is_active = TRUE
            ON DUPLICATE KEY UPDATE
                created_at = post_bookmarks.created_at
            """;

        try (PreparedStatement pstmt =
                 conn.prepareStatement(bookmarkSql)) {

            pstmt.setInt(1, userId);
            pstmt.setInt(2, postId);

            pstmt.executeUpdate();
        }

        // VERIFY BOOKMARK EXISTS
        String verifySql = """
            SELECT b.post_id
            FROM post_bookmarks b
            JOIN users u ON b.user_id = u.user_id
            WHERE b.post_id = ?
            AND b.user_id = ?
            AND u.is_active = TRUE
            """;

        try (PreparedStatement pstmt =
                 conn.prepareStatement(verifySql)) {

            pstmt.setInt(1, postId);
            pstmt.setInt(2, userId);

            try (ResultSet rs = pstmt.executeQuery()) {

                if (!rs.next()) {

                    ctx.status(409);

                    ctx.json(Map.of(
                        "status", "error",
                        "message", "Unable to save post. Please try again."
                    ));

                    return;
                }
            }
        }

        // RETURN SUCCESS RESPONSE
        ctx.status(200);

        ctx.json(Map.of(
            "status", "success",
            "message", "Post saved successfully!",
            "post_id", postId,
            "is_bookmarked", true
        ));

    } catch (SQLException e) {

        e.printStackTrace();

        ctx.status(500);

        ctx.json(Map.of(
            "status", "error",
            "message", "Unable to save post."
        ));
    }
});


// ==========================================
// REMOVE COMMUNITY POST BOOKMARK
// DELETE /api/community/posts/{postId}/bookmark
// ==========================================

app.delete("/api/community/posts/{postId}/bookmark", ctx -> {

    ctx.header("Cache-Control", "no-store");

    // VERIFY REQUEST ORIGIN (CSRF PROTECTION)
    String origin = ctx.header("Origin");

    if (!"http://localhost:5173".equals(origin)) {

        ctx.status(403);

        ctx.json(Map.of(
            "status", "error",
            "message", "Request origin not allowed."
        ));

        return;
    }

    // VERIFY AUTHENTICATED SESSION
    String token = ctx.cookie("gg_session");

    Integer userId = token == null
        ? null
        : AuthUtil.getUserId("Bearer " + token);

    if (userId == null) {

        ctx.status(401);

        ctx.json(Map.of(
            "status", "error",
            "message", "Please log in to remove saved posts."
        ));

        return;
    }

    // VALIDATE POST ID
    int postId;

    try {

        postId = Integer.parseInt(
            ctx.pathParam("postId")
        );

        if (postId <= 0) {
            throw new NumberFormatException();
        }

    } catch (NumberFormatException e) {

        ctx.status(400);

        ctx.json(Map.of(
            "status", "error",
            "message", "Invalid post ID."
        ));

        return;
    }

    try (Connection conn = DBConnection.getConnection()) {

        // VERIFY ACTIVE USER
        String userSql = """
            SELECT user_id
            FROM users
            WHERE user_id = ?
            AND is_active = TRUE
            """;

        try (PreparedStatement pstmt =
                 conn.prepareStatement(userSql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {

                if (!rs.next()) {

                    ctx.status(403);

                    ctx.json(Map.of(
                        "status", "error",
                        "message", "Account is inactive or unavailable."
                    ));

                    return;
                }
            }
        }

        // VERIFY POST EXISTS
        String postSql = """
            SELECT post_id
            FROM community_posts
            WHERE post_id = ?
            """;

        try (PreparedStatement pstmt =
                 conn.prepareStatement(postSql)) {

            pstmt.setInt(1, postId);

            try (ResultSet rs = pstmt.executeQuery()) {

                if (!rs.next()) {

                    ctx.status(404);

                    ctx.json(Map.of(
                        "status", "error",
                        "message", "Post not found."
                    ));

                    return;
                }
            }
        }

        // REMOVE ONLY THE CURRENT USER'S BOOKMARK
        String deleteSql = """
            DELETE FROM post_bookmarks
            WHERE post_id = ?
            AND user_id = ?
            AND EXISTS (
                SELECT 1
                FROM users
                WHERE user_id = ?
                AND is_active = TRUE
            )
            """;

        try (PreparedStatement pstmt =
                 conn.prepareStatement(deleteSql)) {

            pstmt.setInt(1, postId);
            pstmt.setInt(2, userId);
            pstmt.setInt(3, userId);

            pstmt.executeUpdate();
        }

        // VERIFY BOOKMARK HAS BEEN REMOVED
        String verifySql = """
            SELECT post_id
            FROM post_bookmarks
            WHERE post_id = ?
            AND user_id = ?
            """;

        try (PreparedStatement pstmt =
                 conn.prepareStatement(verifySql)) {

            pstmt.setInt(1, postId);
            pstmt.setInt(2, userId);

            try (ResultSet rs = pstmt.executeQuery()) {

                if (rs.next()) {

                    ctx.status(409);

                    ctx.json(Map.of(
                        "status", "error",
                        "message", "Unable to remove saved post. Please try again."
                    ));

                    return;
                }
            }
        }

        // RETURN SUCCESS RESPONSE
        ctx.status(200);

        ctx.json(Map.of(
            "status", "success",
            "message", "Post removed from saved posts!",
            "post_id", postId,
            "is_bookmarked", false
        ));

    } catch (SQLException e) {

        e.printStackTrace();

        ctx.status(500);

        ctx.json(Map.of(
            "status", "error",
            "message", "Unable to remove saved post."
        ));
    }
});


// ==========================================
// FETCH CURRENT USER'S SAVED COMMUNITY POSTS
// GET /api/community/bookmarks
// ==========================================

app.get("/api/community/bookmarks", ctx -> {

    // PREVENT CACHING OF PRIVATE USER DATA
    ctx.header("Cache-Control", "no-store");

    // VERIFY AUTHENTICATED SESSION
    String token = ctx.cookie("gg_session");

    Integer userId = token == null
        ? null
        : AuthUtil.getUserId("Bearer " + token);

    if (userId == null) {

        ctx.status(401);

        ctx.json(Map.of(
            "status", "error",
            "message", "Please log in to view saved posts."
        ));

        return;
    }

    List<Map<String, Object>> posts = new ArrayList<>();

    try (Connection conn = DBConnection.getConnection()) {

        // VERIFY ACTIVE USER
        String userSql = """
            SELECT user_id
            FROM users
            WHERE user_id = ?
            AND is_active = TRUE
            """;

        try (PreparedStatement pstmt =
                 conn.prepareStatement(userSql)) {

            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {

                if (!rs.next()) {

                    ctx.status(403);

                    ctx.json(Map.of(
                        "status", "error",
                        "message", "Account is inactive or unavailable."
                    ));

                    return;
                }
            }
        }

        // FETCH SAVED POSTS WITH COMPLETE DETAILS
        String sql = """
            SELECT
                p.*,
                u.name AS author_name,
                u.profile_image,
                r.title AS route_title,
                b.created_at AS bookmarked_at,

                (
                    SELECT COUNT(*)
                    FROM post_likes pl
                    WHERE pl.post_id = p.post_id
                ) AS likes_count,

                (
                    SELECT COUNT(*)
                    FROM post_comments pc
                    WHERE pc.post_id = p.post_id
                ) AS comments_count,

                EXISTS (
                    SELECT 1
                    FROM post_likes pl
                    WHERE pl.post_id = p.post_id
                    AND pl.user_id = b.user_id
                ) AS is_liked

            FROM post_bookmarks b

            JOIN community_posts p
                ON b.post_id = p.post_id

            JOIN users u
                ON p.user_id = u.user_id

            LEFT JOIN routes r
                ON p.route_id = r.route_id

            JOIN users bookmark_owner
                ON b.user_id = bookmark_owner.user_id

            WHERE b.user_id = ?
            AND bookmark_owner.is_active = TRUE

            ORDER BY
                b.created_at DESC,
                b.post_id DESC
            """;

        try (PreparedStatement pstmt =
                 conn.prepareStatement(sql)) {

            // ONLY FETCH CURRENT USER'S BOOKMARKS
            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {

                while (rs.next()) {

                    Map<String, Object> post =
                        new HashMap<>();

                    // POST DETAILS
                    post.put(
                        "post_id",
                        rs.getInt("post_id")
                    );

                    post.put(
                        "user_id",
                        rs.getInt("user_id")
                    );

                    post.put(
                        "route_id",
                        rs.getString("route_id")
                    );

                    post.put(
                        "title",
                        rs.getString("title")
                    );

                    post.put(
                        "content",
                        rs.getString("content")
                    );

                    post.put(
                        "image_url",
                        rs.getString("image_url")
                    );

                    post.put(
                        "rating",
                        rs.getObject("rating")
                    );

                    post.put(
                        "created_at",
                        rs.getTimestamp("created_at")
                    );

                    // AUTHOR DETAILS
                    post.put(
                        "author_name",
                        rs.getString("author_name")
                    );

                    post.put(
                        "profile_image",
                        rs.getString("profile_image")
                    );

                    // ROUTE DETAILS
                    post.put(
                        "route_title",
                        rs.getString("route_title")
                    );

                    // POST INTERACTIONS
                    post.put(
                        "likes_count",
                        rs.getInt("likes_count")
                    );

                    post.put(
                        "comments_count",
                        rs.getInt("comments_count")
                    );

                    post.put(
                        "is_liked",
                        rs.getBoolean("is_liked")
                    );

                    // BOOKMARK DETAILS
                    post.put("is_bookmarked", true);

                    post.put(
                        "bookmarked_at",
                        rs.getTimestamp("bookmarked_at")
                    );

                    posts.add(post);
                }
            }
        }

        // RETURN SAVED POSTS
        ctx.status(200);

        ctx.json(Map.of(
            "status", "success",
            "count", posts.size(),
            "posts", posts
        ));

    } catch (SQLException e) {

        e.printStackTrace();

        ctx.status(500);

        ctx.json(Map.of(
            "status", "error",
            "message", "Unable to fetch saved posts."
        ));
    }
});


                // ==========================================
        // USER LOGOUT
        // POST /api/auth/logout
        // ==========================================



        // ==========================================
        // RESTORE AUTHENTICATED USER SESSION
        // GET /api/auth/me
        // ==========================================

        app.get("/api/auth/me", ctx -> {
        
            ctx.header("Cache-Control", "no-store");
        
            Integer userId = AuthUtil.getUserIdFromCookie(
                ctx.cookie("gg_session")
            );
        
            if (userId == null) {
            
                ctx.status(401);
            
                ctx.json(Map.of(
                    "status", "error",
                    "message", "Session expired or not authenticated."
                ));
            
                return;
            }
        
            String sql = """
                SELECT user_id, name, email, role,
                       location, bio, profile_image,
                       banner_image, level, exp_points
                FROM users
                WHERE user_id = ? AND is_active = TRUE
                """;
        
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                pstmt.setInt(1, userId);
                
                try (ResultSet rs = pstmt.executeQuery()) {
                
                    if (!rs.next()) {
                    
                        ctx.status(401);
                    
                        ctx.json(Map.of(
                            "status", "error",
                            "message", "User session is no longer valid."
                        ));
                    
                        return;
                    }
                
                    Map<String, Object> user = new HashMap<>();
                
                    user.put("user_id", rs.getInt("user_id"));
                    user.put("name", rs.getString("name"));
                    user.put("email", rs.getString("email"));
                    user.put("role", rs.getString("role"));
                    user.put("location", rs.getString("location"));
                    user.put("bio", rs.getString("bio"));
                    user.put("profile_image", rs.getString("profile_image"));
                    user.put("banner_image", rs.getString("banner_image"));
                    user.put("level", rs.getInt("level"));
                    user.put("exp_points", rs.getInt("exp_points"));
                
                    ctx.json(Map.of(
                        "status", "success",
                        "user", user
                    ));
                }
            
            } catch (SQLException e) {
            
                e.printStackTrace();
            
                ctx.status(500);
            
                ctx.json(Map.of(
                    "status", "error",
                    "message", "Unable to restore user session."
                ));
            }
        });


        // ==========================================
        // SECURE USER LOGOUT
        // POST /api/auth/logout
        // ==========================================

        app.post("/api/auth/logout", ctx -> {
        
            String token = ctx.cookie("gg_session");
        
            if (token != null) {
                AuthUtil.invalidateToken("Bearer " + token);
            }
        
            ctx.removeCookie("gg_session", "/");
        
            ctx.header("Cache-Control", "no-store");
        
            ctx.json(Map.of(
                "status", "success",
                "message", "Logged out successfully."
            ));
        });

        // ==========================================
        // CREATOR SUBMISSIONS + ADMIN APPROVAL
        // ==========================================

        CreatorRoutes.register(app, routeUploadDir);

        // ==========================================
        // START SERVER
        // ==========================================

        app.start(7070);

        System.out.println(
            "Gear & Ghats API running on port 7070"
        );
    }

    // ==========================================
    // HELPER METHOD
    // ==========================================

    private static String getValue(
            Map<String, Object> body,
            String key) {

        Object value = body.get(key);

        return value == null ? "" : value.toString().trim();
    }
}
