
package ggbackend.api;

import io.javalin.Javalin;
import ggbackend.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.util.HashMap;
import java.util.Map;

public final class ProfileRoutes {

    private ProfileRoutes() {
    }

    public static void register(Javalin app) {

        // ==========================================
        // GET USER PROFILE
        // ==========================================

        app.get("/api/users/{userId}/profile", ctx -> {

            int userId;

            try {
                userId = Integer.parseInt(
                    ctx.pathParam("userId")
                );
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
        // ==========================================

        app.put("/api/users/{userId}/profile", ctx -> {

            int userId;

            try {
                userId = Integer.parseInt(
                    ctx.pathParam("userId")
                );
            } catch (NumberFormatException e) {
                ctx.status(400);
                ctx.json(Map.of(
                    "status", "error",
                    "message", "Invalid user ID."
                ));
                return;
            }

            Map<String, Object> body =
                ctx.bodyAsClass(Map.class);

            String name = getValue(body, "name");
            String location = getValue(body, "location");
            String bio = getValue(body, "bio");
            String profileImage = getValue(body, "profile_image");
            String bannerImage = getValue(body, "banner_image");

            if (name.length() < 2 || name.length() > 100) {
                ctx.status(400);

                ctx.json(Map.of(
                    "status", "error",
                    "message",
                    "Name must contain between 2 and 100 characters."
                ));
                return;
            }

            if (location.length() > 100 || bio.length() > 300) {
                ctx.status(400);

                ctx.json(Map.of(
                    "status", "error",
                    "message", "Location or bio is too long."
                ));
                return;
            }

            String sql =
                "UPDATE users SET name=?, location=?, bio=?, " +
                "profile_image=?, banner_image=? WHERE user_id=?";

            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {

                pstmt.setString(1, name);
                pstmt.setString(
                    2, location.isBlank() ? null : location
                );
                pstmt.setString(
                    3, bio.isBlank() ? null : bio
                );
                pstmt.setString(
                    4, profileImage.isBlank() ? null : profileImage
                );
                pstmt.setString(
                    5, bannerImage.isBlank() ? null : bannerImage
                );
                pstmt.setInt(6, userId);

                int updated = pstmt.executeUpdate();

                if (updated == 0) {
                    ctx.status(404);

                    ctx.json(Map.of(
                        "status", "error",
                        "message", "User not found."
                    ));
                    return;
                }

                Map<String, Object> user = new HashMap<>();

                user.put("user_id", userId);
                user.put("name", name);
                user.put(
                    "location",
                    location.isBlank() ? null : location
                );
                user.put(
                    "bio",
                    bio.isBlank() ? null : bio
                );
                user.put(
                    "profile_image",
                    profileImage.isBlank() ? null : profileImage
                );
                user.put(
                    "banner_image",
                    bannerImage.isBlank() ? null : bannerImage
                );

                ctx.json(Map.of(
                    "status", "success",
                    "message", "Profile updated successfully!",
                    "user", user
                ));

            } catch (SQLException e) {
                e.printStackTrace();

                ctx.status(500);

                ctx.json(Map.of(
                    "status", "error",
                    "message", "Unable to update profile."
                ));
            }
        });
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
