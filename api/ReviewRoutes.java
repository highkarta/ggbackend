package ggbackend.api;

import io.javalin.Javalin;

import ggbackend.util.DBConnection;
import ggbackend.util.AuthUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ReviewRoutes {

    private ReviewRoutes() {
    }

    public static void register(Javalin app) {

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

    }
}
