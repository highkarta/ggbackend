
package ggbackend.api;

import io.javalin.Javalin;
import ggbackend.util.DBConnection;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;

public class ApiServer {

    public static void main(String[] args) {

        Javalin app = Javalin.create(config -> {
            config.bundledPlugins.enableCors(cors -> {
                cors.addRule(it -> {
                    it.allowHost("http://localhost:5173");
                });
            });
        });

        // Test API
        app.get("/api/health", ctx -> {
            ctx.json(Map.of(
                "status", "success",
                "message", "Gear & Ghats API is running!"
            ));
        });

        // Test MySQL connection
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
        "message", e.getMessage()
    ));
            }
        });

        app.start(7070);

        System.out.println("Gear & Ghats API running on port 7070");
    }
}
