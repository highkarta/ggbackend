package ggbackend.api;

import io.javalin.Javalin;
import ggbackend.util.DBConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;

public final class SystemRoutes {

    private SystemRoutes() {
    }

    public static void register(Javalin app) {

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

            try (Connection connection =
                     DBConnection.getConnection()) {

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
    }
}
