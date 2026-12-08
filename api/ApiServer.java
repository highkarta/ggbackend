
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

public class ApiServer {

    public static void main(String[] args) {

        Javalin app = Javalin.create(config -> {
            config.bundledPlugins.enableCors(cors -> {
                cors.addRule(it -> {
                    it.allowHost("http://localhost:5173");
                });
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

                    // Generate authentication token
                    String token = AuthUtil.createToken(
                        rs.getInt("user_id")
                    );
                    
                    // Return authenticated user and token
                    ctx.header("Cache-Control", "no-store");
                    
                    ctx.json(Map.of(
                        "status", "success",
                        "message", "Login successful!",
                        "token", token,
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
// GET ALL COMMUNITY POSTS
// GET /api/community/posts
// ==========================================


app.get("/api/community/posts", ctx -> {

    String sql = """
    SELECT
        p.*,
        u.name AS author_name,
        u.profile_image,
        r.title AS route_title
    FROM community_posts p
    JOIN users u ON p.user_id = u.user_id
    LEFT JOIN routes r ON p.route_id = r.route_id
    ORDER BY p.created_at DESC
    """;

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
            post.put("route_title", rs.getString("route_title"));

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
            "message", "Unable to fetch community posts."
        ));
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

            String sql =
                "SELECT c.comment_id, c.post_id, c.user_id, " +
                "c.comment_text, c.created_at, " +
                "u.name AS author_name, u.profile_image " +
                "FROM post_comments c " +
                "JOIN users u ON c.user_id = u.user_id " +
                "WHERE c.post_id = ? " +
                "ORDER BY c.created_at ASC";

            List<Map<String, Object>> comments = new ArrayList<>();

            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {

                pstmt.setInt(1, postId);

                try (ResultSet rs = pstmt.executeQuery()) {

                    while (rs.next()) {

                        Map<String, Object> comment = new HashMap<>();

                        comment.put("comment_id", rs.getInt("comment_id"));
                        comment.put("post_id", rs.getInt("post_id"));
                        comment.put("user_id", rs.getInt("user_id"));
                        comment.put("comment_text", rs.getString("comment_text"));
                        comment.put("created_at", rs.getTimestamp("created_at"));
                        comment.put("author_name", rs.getString("author_name"));
                        comment.put("profile_image", rs.getString("profile_image"));

                        comments.add(comment);
                    }
                }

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
        // USER LOGOUT
        // POST /api/auth/logout
        // ==========================================

        app.post("/api/auth/logout", ctx -> {
        
            String authorization =
                ctx.header("Authorization");
        
            AuthUtil.invalidateToken(authorization);
        
            ctx.json(Map.of(
                "status", "success",
                "message", "Logged out successfully!"
            ));
        });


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
