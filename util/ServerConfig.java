package ggbackend.util;

public final class ServerConfig {

    private ServerConfig() {
    }

    // ==========================================
    // SERVER PORT
    // ==========================================

    public static final int PORT = resolvePort();

    // ==========================================
    // FRONTEND CONFIGURATION
    // ==========================================

    public static final String FRONTEND_ORIGIN =
            getEnv(
                "FRONTEND_ORIGIN",
                "http://localhost:5173"
            );

    // ==========================================
    // BACKEND CONFIGURATION
    // ==========================================

    public static final String BACKEND_BASE_URL =
            getEnv(
                "BACKEND_BASE_URL",
                "http://localhost:" + PORT
            ).replaceAll("/+$", "");

    // ==========================================
    // IMAGE URL CONFIGURATION
    // ==========================================

    public static final String COMMUNITY_IMAGE_BASE_URL =
            BACKEND_BASE_URL + "/uploads/community/";

    public static final String ROUTE_IMAGE_BASE_URL =
            BACKEND_BASE_URL + "/uploads/routes/";

    // ==========================================
    // ORIGIN VALIDATION
    // ==========================================

    public static boolean isAllowedOrigin(String origin) {

        return origin != null &&
                FRONTEND_ORIGIN.equals(origin);
    }

    // ==========================================
    // ENVIRONMENT VARIABLE HELPER
    // ==========================================

    private static String getEnv(
            String name,
            String defaultValue
    ) {

        String value = System.getenv(name);

        if (value == null || value.isBlank()) {
            return defaultValue;
        }

        return value.trim();
    }

    // ==========================================
    // PORT VALIDATION
    // ==========================================

    private static int resolvePort() {

        String value = getEnv("PORT", "7070");

        try {

            int port = Integer.parseInt(value);

            if (port < 1 || port > 65535) {
                throw new IllegalArgumentException(
                    "PORT must be between 1 and 65535."
                );
            }

            return port;

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException(
                "PORT must be a valid integer.",
                e
            );
        }
    }
}