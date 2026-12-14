package ggbackend.api;

import ggbackend.util.AuthUtil;
import ggbackend.util.DBConnection;
import ggbackend.util.ServerConfig;
import io.javalin.Javalin;
import io.javalin.http.UploadedFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.*;

public final class CommunityRoutes {

    private CommunityRoutes() {
    }

    public static void register(Javalin app, Path communityUploadDir) {

        app.get("/api/community/posts", ctx -> {

            // IDENTIFY CURRENT USER
            String token = ctx.cookie("gg_session");

            Integer userId = token == null ? null : AuthUtil.getUserId("Bearer " + token);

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

            try (Connection conn = DBConnection.getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {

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
                        post.put("is_bookmarked", rs.getBoolean("is_bookmarked"));

                        posts.add(post);
                    }
                }

                ctx.json(Map.of("status", "success", "count", posts.size(), "posts", posts));

            } catch (SQLException e) {

                e.printStackTrace();

                ctx.status(500);

                ctx.json(Map.of("status", "error", "message", "Unable to fetch community posts."));
            }
        });

        app.post("/api/community/posts", ctx -> {

            // VERIFY REQUEST ORIGIN
            String origin = ctx.header("Origin");

            if (!ServerConfig.isAllowedOrigin(origin)) {
                ctx.status(403);
                ctx.json(Map.of("status", "error", "message", "Request origin not allowed."));
                return;
            }

            // VERIFY AUTHENTICATED SESSION
            String token = ctx.cookie("gg_session");

            Integer userId = token == null ? null : AuthUtil.getUserId("Bearer " + token);

            if (userId == null) {
                ctx.status(401);
                ctx.json(Map.of("status", "error", "message", "Please log in to create a post."));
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

                    title = java.util.Objects.toString(ctx.formParam("title"), "").trim();

                    content = java.util.Objects.toString(ctx.formParam("content"), "").trim();

                    routeId = java.util.Objects.toString(ctx.formParam("route_id"), "").trim();

                    String rawRating = ctx.formParam("rating");

                    if (rawRating != null && !rawRating.isBlank()) {

                        if (!rawRating.matches("[1-5]")) {
                            throw new IllegalArgumentException("Rating must be an integer between 1 and 5.");
                        }

                        rating = Integer.parseInt(rawRating);
                    }

                    if (ctx.uploadedFiles().size() > 1) {
                        throw new IllegalArgumentException("Only one photo is allowed per post.");
                    }

                    photo = ctx.uploadedFile("photo");

                    if (!ctx.uploadedFiles().isEmpty() && photo == null) {
                        throw new IllegalArgumentException("Invalid photo field.");
                    }

                } else {

                    // PRESERVE EXISTING JSON SUPPORT
                    Map<String, Object> body = ctx.bodyAsClass(Map.class);

                    if (body == null) {
                        throw new IllegalArgumentException("Invalid request body.");
                    }

                    title = getValue(body, "title");
                    content = getValue(body, "content");
                    routeId = getValue(body, "route_id");

                    Object rawRating = body.get("rating");

                    if (rawRating != null) {

                        if (!(rawRating instanceof Integer)) {
                            throw new IllegalArgumentException("Rating must be an integer between 1 and 5.");
                        }

                        rating = (Integer) rawRating;
                    }
                }

            } catch (IllegalArgumentException e) {

                ctx.status(400);
                ctx.json(Map.of("status", "error", "message", java.util.Objects.toString(e.getMessage(), "Invalid request body.")));
                return;

            } catch (Exception e) {

                ctx.status(400);
                ctx.json(Map.of("status", "error", "message", "Invalid request body."));
                return;
            }

            // ==========================================
            // VALIDATE POST DATA
            // ==========================================

            if (rating != null && (rating < 1 || rating > 5)) {

                ctx.status(400);
                ctx.json(Map.of("status", "error", "message", "Rating must be between 1 and 5."));
                return;
            }

            if (rating != null && routeId.isBlank()) {

                ctx.status(400);
                ctx.json(Map.of("status", "error", "message", "Please select a route before adding a rating."));
                return;
            }

            if (routeId.length() > 50) {

                ctx.status(400);
                ctx.json(Map.of("status", "error", "message", "Invalid route ID."));
                return;
            }

            if (content.isBlank()) {

                ctx.status(400);
                ctx.json(Map.of("status", "error", "message", "Post content cannot be empty."));
                return;
            }

            if (content.length() > 5000) {

                ctx.status(400);
                ctx.json(Map.of("status", "error", "message", "Post content cannot exceed 5000 characters."));
                return;
            }

            if (title.length() > 200) {

                ctx.status(400);
                ctx.json(Map.of("status", "error", "message", "Title cannot exceed 200 characters."));
                return;
            }

            // ==========================================
            // VALIDATE AND SAVE OPTIONAL PHOTO
            // ==========================================

            String imageUrl = null;
            Path savedPhoto = null;

            if (photo != null) {

                long maxPhotoSize = 5L * 1024 * 1024;

                if (photo.size() == 0 || photo.size() > maxPhotoSize) {

                    ctx.status(400);
                    ctx.json(Map.of("status", "error", "message", "Photo must be non-empty and no larger than 5 MB."));
                    return;
                }

                try (InputStream input = photo.content(); ImageInputStream imageInput = ImageIO.createImageInputStream(input)) {

                    if (imageInput == null) {
                        throw new IllegalArgumentException("Invalid image file.");
                    }

                    var readers = ImageIO.getImageReaders(imageInput);

                    if (!readers.hasNext()) {
                        throw new IllegalArgumentException("Invalid or unsupported image.");
                    }

                    ImageReader reader = readers.next();

                    try {

                        reader.setInput(imageInput, true, true);

                        String format = reader.getFormatName().toLowerCase(java.util.Locale.ROOT);

                        if (!format.equals("jpeg") && !format.equals("jpg") && !format.equals("png")) {

                            throw new IllegalArgumentException("Only JPEG and PNG photos are allowed.");
                        }

                        // PREVENT EXCESSIVELY LARGE IMAGES
                        int width = reader.getWidth(0);
                        int height = reader.getHeight(0);

                        if (width <= 0 || height <= 0 || width > 8000 || height > 8000 || (long) width * height > 25000000L) {

                            throw new IllegalArgumentException("Image dimensions are too large.");
                        }

                        // DECODE ACTUAL IMAGE CONTENT
                        var image = reader.read(0);

                        if (image == null) {
                            throw new IllegalArgumentException("Unable to decode image.");
                        }

                        String extension = format.equals("png") ? "png" : "jpg";

                        // GENERATE SAFE UNIQUE FILE NAME
                        String fileName = UUID.randomUUID() + "." + extension;

                        savedPhoto = communityUploadDir.resolve(fileName);

                        // RE-ENCODE IMAGE BEFORE STORING
                        boolean written = ImageIO.write(image, extension, savedPhoto.toFile());

                        if (!written) {
                            throw new IOException("Unable to encode image.");
                        }

                        imageUrl = ServerConfig.COMMUNITY_IMAGE_BASE_URL + fileName;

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
                    ctx.json(Map.of("status", "error", "message", e.getMessage()));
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
                    ctx.json(Map.of("status", "error", "message", "Unable to process or save photo."));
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

            try (Connection conn = DBConnection.getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

                String selectedRoute = routeId.isBlank() ? null : routeId;

                pstmt.setString(1, title.isBlank() ? null : title);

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
                    ctx.json(Map.of("status", "error", "message", "Account is inactive or the selected route is invalid."));
                    return;
                }

                postInserted = true;

                int postId;

                try (ResultSet keys = pstmt.getGeneratedKeys()) {

                    if (!keys.next()) {
                        throw new SQLException("Post ID could not be generated.");
                    }

                    postId = keys.getInt(1);
                }

                ctx.status(201);

                ctx.json(Map.of("status", "success", "message", "Post created successfully!", "post_id", postId));

            } catch (SQLException e) {

                e.printStackTrace();

                ctx.status(500);

                ctx.json(Map.of("status", "error", "message", "Unable to create community post."));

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

        app.get("/api/community/posts/top", ctx -> {

            String sql = "SELECT p.post_id, p.user_id, p.route_id, p.title, " + "p.content, p.image_url, p.rating, p.created_at, " + "u.name AS author_name, u.profile_image, " + "(SELECT COUNT(*) FROM post_likes l " + " WHERE l.post_id = p.post_id) AS likes_count, " + "(SELECT COUNT(*) FROM post_comments c " + " WHERE c.post_id = p.post_id) AS comments_count " + "FROM community_posts p " + "JOIN users u ON p.user_id = u.user_id " + "WHERE p.route_id IS NOT NULL " + "ORDER BY likes_count DESC, comments_count DESC, " + "p.rating DESC, p.created_at DESC " + "LIMIT 3";

            List<Map<String, Object>> posts = new ArrayList<>();

            try (Connection conn = DBConnection.getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql); ResultSet rs = pstmt.executeQuery()) {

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

                ctx.json(Map.of("status", "success", "count", posts.size(), "posts", posts));

            } catch (SQLException e) {

                e.printStackTrace();
                ctx.status(500);

                ctx.json(Map.of("status", "error", "message", "Unable to fetch top community posts."));
            }
        });

        app.get("/api/community/routes/{routeId}/posts", ctx -> {

            String routeId = ctx.pathParam("routeId");

            String sql = "SELECT p.post_id, p.user_id, p.route_id, p.title, " + "p.content, p.image_url, p.rating, p.created_at, " + "u.name AS author_name, u.profile_image, " + "(SELECT COUNT(*) FROM post_likes l " + " WHERE l.post_id = p.post_id) AS likes_count, " + "(SELECT COUNT(*) FROM post_comments c " + " WHERE c.post_id = p.post_id) AS comments_count " + "FROM community_posts p " + "JOIN users u ON p.user_id = u.user_id " + "WHERE p.route_id = ? " + "ORDER BY p.created_at DESC";

            List<Map<String, Object>> posts = new ArrayList<>();

            try (Connection conn = DBConnection.getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {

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

                ctx.json(Map.of("status", "success", "count", posts.size(), "posts", posts));

            } catch (SQLException e) {

                e.printStackTrace();
                ctx.status(500);

                ctx.json(Map.of("status", "error", "message", "Unable to fetch route community posts."));
            }
        });


        app.post("/api/community/posts/{postId}/like", ctx -> {

            // CSRF PROTECTION
            String origin = ctx.header("Origin");

            if (!ServerConfig.isAllowedOrigin(origin)) {

                ctx.status(403);

                ctx.json(Map.of("status", "error", "message", "Request origin not allowed."));

                return;
            }

            // VERIFY SESSION
            String token = ctx.cookie("gg_session");

            Integer userId = token == null ? null : AuthUtil.getUserId("Bearer " + token);

            if (userId == null) {

                ctx.status(401);

                ctx.json(Map.of("status", "error", "message", "Please log in to like posts."));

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

                ctx.json(Map.of("status", "error", "message", "Invalid post ID."));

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

                try (PreparedStatement pstmt = conn.prepareStatement(userSql)) {

                    pstmt.setInt(1, userId);

                    try (ResultSet rs = pstmt.executeQuery()) {

                        if (!rs.next()) {

                            ctx.status(403);

                            ctx.json(Map.of("status", "error", "message", "Account is inactive."));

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

                try (PreparedStatement pstmt = conn.prepareStatement(postSql)) {

                    pstmt.setInt(1, postId);

                    try (ResultSet rs = pstmt.executeQuery()) {

                        if (!rs.next()) {

                            ctx.status(404);

                            ctx.json(Map.of("status", "error", "message", "Post not found."));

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

                try (PreparedStatement pstmt = conn.prepareStatement(likeSql)) {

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

                try (PreparedStatement pstmt = conn.prepareStatement(countSql)) {

                    pstmt.setInt(1, postId);

                    try (ResultSet rs = pstmt.executeQuery()) {

                        if (rs.next()) {
                            likesCount = rs.getInt("likes_count");
                        }
                    }
                }

                ctx.status(200);

                ctx.json(Map.of("status", "success", "message", "Post liked successfully.", "post_id", postId, "is_liked", true, "likes_count", likesCount));

            } catch (SQLException e) {

                e.printStackTrace();

                ctx.status(500);

                ctx.json(Map.of("status", "error", "message", "Unable to like post."));
            }
        });

        app.delete("/api/community/posts/{postId}/like", ctx -> {

            // CSRF PROTECTION
            String origin = ctx.header("Origin");

            if (!ServerConfig.isAllowedOrigin(origin)) {

                ctx.status(403);

                ctx.json(Map.of("status", "error", "message", "Request origin not allowed."));

                return;
            }

            // VERIFY SESSION
            String token = ctx.cookie("gg_session");

            Integer userId = token == null ? null : AuthUtil.getUserId("Bearer " + token);

            if (userId == null) {

                ctx.status(401);

                ctx.json(Map.of("status", "error", "message", "Please log in to unlike posts."));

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

                ctx.json(Map.of("status", "error", "message", "Invalid post ID."));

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

                try (PreparedStatement pstmt = conn.prepareStatement(userSql)) {

                    pstmt.setInt(1, userId);

                    try (ResultSet rs = pstmt.executeQuery()) {

                        if (!rs.next()) {

                            ctx.status(403);

                            ctx.json(Map.of("status", "error", "message", "Account is inactive."));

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

                try (PreparedStatement pstmt = conn.prepareStatement(postSql)) {

                    pstmt.setInt(1, postId);

                    try (ResultSet rs = pstmt.executeQuery()) {

                        if (!rs.next()) {

                            ctx.status(404);

                            ctx.json(Map.of("status", "error", "message", "Post not found."));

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

                try (PreparedStatement pstmt = conn.prepareStatement(unlikeSql)) {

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

                try (PreparedStatement pstmt = conn.prepareStatement(countSql)) {

                    pstmt.setInt(1, postId);

                    try (ResultSet rs = pstmt.executeQuery()) {

                        if (rs.next()) {
                            likesCount = rs.getInt("likes_count");
                        }
                    }
                }

                ctx.status(200);

                ctx.json(Map.of("status", "success", "message", "Post unliked successfully.", "post_id", postId, "is_liked", false, "likes_count", likesCount));

            } catch (SQLException e) {

                e.printStackTrace();

                ctx.status(500);

                ctx.json(Map.of("status", "error", "message", "Unable to unlike post."));
            }
        });


        app.get("/api/community/posts/{postId}/comments", ctx -> {

            // IDENTIFY CURRENT USER
            String token = ctx.cookie("gg_session");

            Integer userId = token == null ? null : AuthUtil.getUserId("Bearer " + token);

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

                ctx.json(Map.of("status", "error", "message", "Invalid post ID."));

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

                try (PreparedStatement pstmt = conn.prepareStatement(postSql)) {

                    pstmt.setInt(1, postId);

                    try (ResultSet rs = pstmt.executeQuery()) {

                        if (!rs.next()) {

                            ctx.status(404);

                            ctx.json(Map.of("status", "error", "message", "Post not found."));

                            return;
                        }
                    }
                }

                // FETCH COMMENTS
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {

                    pstmt.setInt(1, postId);

                    try (ResultSet rs = pstmt.executeQuery()) {

                        while (rs.next()) {

                            Map<String, Object> comment = new HashMap<>();

                            int commentUserId = rs.getInt("user_id");

                            comment.put("comment_id", rs.getInt("comment_id"));

                            comment.put("post_id", rs.getInt("post_id"));

                            comment.put("user_id", commentUserId);

                            comment.put("comment_text", rs.getString("comment_text"));

                            comment.put("created_at", rs.getTimestamp("created_at"));

                            comment.put("author_name", rs.getString("author_name"));

                            comment.put("profile_image", rs.getString("profile_image"));

                            // IDENTIFY COMMENT OWNERSHIP
                            comment.put("is_owner", userId != null && userId == commentUserId);

                            comments.add(comment);
                        }
                    }
                }

                ctx.status(200);

                ctx.json(Map.of("status", "success", "count", comments.size(), "comments", comments));

            } catch (SQLException e) {

                e.printStackTrace();

                ctx.status(500);

                ctx.json(Map.of("status", "error", "message", "Unable to fetch comments."));
            }
        });

        app.post("/api/community/posts/{postId}/comments", ctx -> {

            ctx.header("Cache-Control", "no-store");

            // VERIFY REQUEST ORIGIN (CSRF PROTECTION)
            String origin = ctx.header("Origin");

            if (!ServerConfig.isAllowedOrigin(origin)) {
                ctx.status(403);

                ctx.json(Map.of("status", "error", "message", "Request origin not allowed."));

                return;
            }

            // VERIFY AUTHENTICATED SESSION
            String token = ctx.cookie("gg_session");

            Integer userId = token == null ? null : AuthUtil.getUserId("Bearer " + token);

            if (userId == null) {

                ctx.status(401);

                ctx.json(Map.of("status", "error", "message", "Please log in to comment."));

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

                ctx.json(Map.of("status", "error", "message", "Invalid post ID."));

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

                ctx.json(Map.of("status", "error", "message", "Invalid request body."));

                return;
            }

            // VALIDATE COMMENT TEXT
            Object rawComment = body.get("comment_text");

            if (!(rawComment instanceof String)) {

                ctx.status(400);

                ctx.json(Map.of("status", "error", "message", "Comment must be text."));

                return;
            }

            String commentText = ((String) rawComment).strip();

            if (commentText.isBlank()) {

                ctx.status(400);

                ctx.json(Map.of("status", "error", "message", "Comment cannot be empty."));

                return;
            }

            if (commentText.length() > 1000) {

                ctx.status(400);

                ctx.json(Map.of("status", "error", "message", "Comment cannot exceed 1000 characters."));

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
                try (PreparedStatement pstmt = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {

                    pstmt.setString(1, commentText);
                    pstmt.setInt(2, userId);
                    pstmt.setInt(3, postId);

                    int inserted = pstmt.executeUpdate();

                    if (inserted == 0) {

                        ctx.status(403);

                        ctx.json(Map.of("status", "error", "message", "Account is inactive or post does not exist."));

                        return;
                    }

                    // GET GENERATED COMMENT ID
                    try (ResultSet keys = pstmt.getGeneratedKeys()) {

                        if (!keys.next()) {

                            throw new SQLException("Comment ID could not be generated.");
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

                try (PreparedStatement pstmt = conn.prepareStatement(commentSql)) {

                    pstmt.setInt(1, commentId);

                    try (ResultSet rs = pstmt.executeQuery()) {

                        if (!rs.next()) {

                            throw new SQLException("Created comment could not be fetched.");
                        }

                        comment.put("comment_id", rs.getInt("comment_id"));

                        comment.put("post_id", rs.getInt("post_id"));

                        comment.put("user_id", rs.getInt("user_id"));

                        comment.put("comment_text", rs.getString("comment_text"));

                        comment.put("created_at", rs.getTimestamp("created_at"));

                        comment.put("author_name", rs.getString("author_name"));

                        comment.put("profile_image", rs.getString("profile_image"));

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

                try (PreparedStatement pstmt = conn.prepareStatement(countSql)) {

                    pstmt.setInt(1, postId);

                    try (ResultSet rs = pstmt.executeQuery()) {

                        if (rs.next()) {

                            commentsCount = rs.getInt("comments_count");
                        }
                    }
                }

                // RETURN SUCCESS RESPONSE
                ctx.status(201);

                ctx.json(Map.of("status", "success", "message", "Comment published successfully!", "comment", comment, "comments_count", commentsCount));

            } catch (SQLException e) {

                e.printStackTrace();

                ctx.status(500);

                ctx.json(Map.of("status", "error", "message", "Unable to complete comment request."));
            }
        });

        app.delete("/api/community/posts/{postId}/comments/{commentId}", ctx -> {

            ctx.header("Cache-Control", "no-store");

            // VERIFY REQUEST ORIGIN (CSRF PROTECTION)
            String origin = ctx.header("Origin");

            if (!ServerConfig.isAllowedOrigin(origin)) {

                ctx.status(403);

                ctx.json(Map.of("status", "error", "message", "Request origin not allowed."));

                return;
            }

            // VERIFY AUTHENTICATED SESSION
            String token = ctx.cookie("gg_session");

            Integer userId = token == null ? null : AuthUtil.getUserId("Bearer " + token);

            if (userId == null) {

                ctx.status(401);

                ctx.json(Map.of("status", "error", "message", "Please log in to delete a comment."));

                return;
            }

            // VALIDATE POST ID AND COMMENT ID
            int postId;
            int commentId;

            try {

                postId = Integer.parseInt(ctx.pathParam("postId"));

                commentId = Integer.parseInt(ctx.pathParam("commentId"));

                if (postId <= 0 || commentId <= 0) {
                    throw new NumberFormatException();
                }

            } catch (NumberFormatException e) {

                ctx.status(400);

                ctx.json(Map.of("status", "error", "message", "Invalid post or comment ID."));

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
                try (PreparedStatement pstmt = conn.prepareStatement(deleteSql)) {

                    pstmt.setInt(1, commentId);
                    pstmt.setInt(2, postId);
                    pstmt.setInt(3, userId);
                    pstmt.setInt(4, userId);

                    deleted = pstmt.executeUpdate();
                }

                // COMMENT NOT FOUND OR NOT OWNED BY USER
                if (deleted == 0) {

                    ctx.status(404);

                    ctx.json(Map.of("status", "error", "message", "Comment not found or you do not have permission to delete it."));

                    return;
                }

                // FETCH UPDATED COMMENT COUNT
                int commentsCount = 0;

                String countSql = """
                        SELECT COUNT(*) AS comments_count
                        FROM post_comments
                        WHERE post_id = ?
                        """;

                try (PreparedStatement pstmt = conn.prepareStatement(countSql)) {

                    pstmt.setInt(1, postId);

                    try (ResultSet rs = pstmt.executeQuery()) {

                        if (rs.next()) {

                            commentsCount = rs.getInt("comments_count");
                        }
                    }
                }

                // RETURN SUCCESS RESPONSE
                ctx.status(200);

                ctx.json(Map.of("status", "success", "message", "Comment deleted successfully!", "comment_id", commentId, "comments_count", commentsCount));

            } catch (SQLException e) {

                e.printStackTrace();

                ctx.status(500);

                ctx.json(Map.of("status", "error", "message", "Unable to complete comment deletion request."));
            }
        });


        app.post("/api/community/posts/{postId}/bookmark", ctx -> {

            ctx.header("Cache-Control", "no-store");

            // VERIFY REQUEST ORIGIN (CSRF PROTECTION)
            String origin = ctx.header("Origin");

            if (!ServerConfig.isAllowedOrigin(origin)) {

                ctx.status(403);

                ctx.json(Map.of("status", "error", "message", "Request origin not allowed."));

                return;
            }

            // VERIFY AUTHENTICATED SESSION
            String token = ctx.cookie("gg_session");

            Integer userId = token == null ? null : AuthUtil.getUserId("Bearer " + token);

            if (userId == null) {

                ctx.status(401);

                ctx.json(Map.of("status", "error", "message", "Please log in to save posts."));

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

                ctx.json(Map.of("status", "error", "message", "Invalid post ID."));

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

                try (PreparedStatement pstmt = conn.prepareStatement(userSql)) {

                    pstmt.setInt(1, userId);

                    try (ResultSet rs = pstmt.executeQuery()) {

                        if (!rs.next()) {

                            ctx.status(403);

                            ctx.json(Map.of("status", "error", "message", "Account is inactive or unavailable."));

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

                try (PreparedStatement pstmt = conn.prepareStatement(postSql)) {

                    pstmt.setInt(1, postId);

                    try (ResultSet rs = pstmt.executeQuery()) {

                        if (!rs.next()) {

                            ctx.status(404);

                            ctx.json(Map.of("status", "error", "message", "Post not found."));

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

                try (PreparedStatement pstmt = conn.prepareStatement(bookmarkSql)) {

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

                try (PreparedStatement pstmt = conn.prepareStatement(verifySql)) {

                    pstmt.setInt(1, postId);
                    pstmt.setInt(2, userId);

                    try (ResultSet rs = pstmt.executeQuery()) {

                        if (!rs.next()) {

                            ctx.status(409);

                            ctx.json(Map.of("status", "error", "message", "Unable to save post. Please try again."));

                            return;
                        }
                    }
                }

                // RETURN SUCCESS RESPONSE
                ctx.status(200);

                ctx.json(Map.of("status", "success", "message", "Post saved successfully!", "post_id", postId, "is_bookmarked", true));

            } catch (SQLException e) {

                e.printStackTrace();

                ctx.status(500);

                ctx.json(Map.of("status", "error", "message", "Unable to save post."));
            }
        });

        app.delete("/api/community/posts/{postId}/bookmark", ctx -> {

            ctx.header("Cache-Control", "no-store");

            // VERIFY REQUEST ORIGIN (CSRF PROTECTION)
            String origin = ctx.header("Origin");

            if (!ServerConfig.isAllowedOrigin(origin)) {

                ctx.status(403);

                ctx.json(Map.of("status", "error", "message", "Request origin not allowed."));

                return;
            }

            // VERIFY AUTHENTICATED SESSION
            String token = ctx.cookie("gg_session");

            Integer userId = token == null ? null : AuthUtil.getUserId("Bearer " + token);

            if (userId == null) {

                ctx.status(401);

                ctx.json(Map.of("status", "error", "message", "Please log in to remove saved posts."));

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

                ctx.json(Map.of("status", "error", "message", "Invalid post ID."));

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

                try (PreparedStatement pstmt = conn.prepareStatement(userSql)) {

                    pstmt.setInt(1, userId);

                    try (ResultSet rs = pstmt.executeQuery()) {

                        if (!rs.next()) {

                            ctx.status(403);

                            ctx.json(Map.of("status", "error", "message", "Account is inactive or unavailable."));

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

                try (PreparedStatement pstmt = conn.prepareStatement(postSql)) {

                    pstmt.setInt(1, postId);

                    try (ResultSet rs = pstmt.executeQuery()) {

                        if (!rs.next()) {

                            ctx.status(404);

                            ctx.json(Map.of("status", "error", "message", "Post not found."));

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

                try (PreparedStatement pstmt = conn.prepareStatement(deleteSql)) {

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

                try (PreparedStatement pstmt = conn.prepareStatement(verifySql)) {

                    pstmt.setInt(1, postId);
                    pstmt.setInt(2, userId);

                    try (ResultSet rs = pstmt.executeQuery()) {

                        if (rs.next()) {

                            ctx.status(409);

                            ctx.json(Map.of("status", "error", "message", "Unable to remove saved post. Please try again."));

                            return;
                        }
                    }
                }

                // RETURN SUCCESS RESPONSE
                ctx.status(200);

                ctx.json(Map.of("status", "success", "message", "Post removed from saved posts!", "post_id", postId, "is_bookmarked", false));

            } catch (SQLException e) {

                e.printStackTrace();

                ctx.status(500);

                ctx.json(Map.of("status", "error", "message", "Unable to remove saved post."));
            }
        });

        app.get("/api/community/bookmarks", ctx -> {

            // PREVENT CACHING OF PRIVATE USER DATA
            ctx.header("Cache-Control", "no-store");

            // VERIFY AUTHENTICATED SESSION
            String token = ctx.cookie("gg_session");

            Integer userId = token == null ? null : AuthUtil.getUserId("Bearer " + token);

            if (userId == null) {

                ctx.status(401);

                ctx.json(Map.of("status", "error", "message", "Please log in to view saved posts."));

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

                try (PreparedStatement pstmt = conn.prepareStatement(userSql)) {

                    pstmt.setInt(1, userId);

                    try (ResultSet rs = pstmt.executeQuery()) {

                        if (!rs.next()) {

                            ctx.status(403);

                            ctx.json(Map.of("status", "error", "message", "Account is inactive or unavailable."));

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

                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {

                    // ONLY FETCH CURRENT USER'S BOOKMARKS
                    pstmt.setInt(1, userId);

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

                            // BOOKMARK DETAILS
                            post.put("is_bookmarked", true);

                            post.put("bookmarked_at", rs.getTimestamp("bookmarked_at"));

                            posts.add(post);
                        }
                    }
                }

                // RETURN SAVED POSTS
                ctx.status(200);

                ctx.json(Map.of("status", "success", "count", posts.size(), "posts", posts));

            } catch (SQLException e) {

                e.printStackTrace();

                ctx.status(500);

                ctx.json(Map.of("status", "error", "message", "Unable to fetch saved posts."));
            }
        });

    }

    private static String getValue(Map<String, Object> body, String key) {

        Object value = body.get(key);
        return value == null ? "" : value.toString().trim();
    }
}
