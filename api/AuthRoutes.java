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

public final class AuthRoutes {

    private AuthRoutes() {
    }

    public static void register(Javalin app) {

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

        


// ==========================================
// FETCH COMMUNITY POSTS
// GET /api/community/posts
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


    }

    private static String getValue(
            Map<String, Object> body,
            String key) {

        Object value = body.get(key);

        return value == null ? "" : value.toString().trim();
    }
}
