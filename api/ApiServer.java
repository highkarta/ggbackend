package ggbackend.api;

import ggbackend.util.ServerConfig;

import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class ApiServer {

    public static void main(String[] args) {

        // ==========================================
        // UPLOAD DIRECTORIES
        // ==========================================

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

        // ==========================================
        // SERVER CONFIGURATION
        // ==========================================

        Javalin app = Javalin.create(config -> {

            // Allow requests up to 6 MB
            config.http.maxRequestSize = 6 * 1024 * 1024;

            // CORS configuration
            config.bundledPlugins.enableCors(cors -> {

                cors.addRule(it -> {

                    it.allowHost(
                        ServerConfig.FRONTEND_ORIGIN
                    );

                    it.allowCredentials = true;
                });

            });

            // Serve community photos
            config.staticFiles.add(staticFiles -> {

                staticFiles.hostedPath = "/uploads/community";
                staticFiles.directory =
                        communityUploadDir.toString();

                staticFiles.location = Location.EXTERNAL;

            });

            // Serve route cover images
            config.staticFiles.add(staticFiles -> {

                staticFiles.hostedPath = "/uploads/routes";
                staticFiles.directory =
                        routeUploadDir.toString();

                staticFiles.location = Location.EXTERNAL;

            });

        });

        // ==========================================
        // REGISTER API MODULES
        // ==========================================

        SystemRoutes.register(app);
        ProfileRoutes.register(app);
        AuthRoutes.register(app);
        RouteRoutes.register(app);
        CommunityRoutes.register(app, communityUploadDir);
        ReviewRoutes.register(app);
        CreatorRoutes.register(app, routeUploadDir);

        // ==========================================
        // START SERVER
        // ==========================================

        app.start("0.0.0.0", ServerConfig.PORT);

        System.out.println(
            "Gear & Ghats API running on port "
            + ServerConfig.PORT
        );

        System.out.println(
            "Allowed frontend origin: "
            + ServerConfig.FRONTEND_ORIGIN
        );

        System.out.println(
            "Backend base URL: "
            + ServerConfig.BACKEND_BASE_URL
        );
    }
}