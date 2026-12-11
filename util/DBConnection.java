package ggbackend.util;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DBConnection {

    private DBConnection() {
    }

    public static Connection getConnection() throws SQLException {

        String url = System.getenv("DB_URL");
        String user = System.getenv("DB_USER");
        String password = System.getenv("DB_PASSWORD");

        // ==========================================
        // PRODUCTION: ENVIRONMENT VARIABLES
        // ==========================================

        boolean environmentConfigured =
                url != null ||
                user != null ||
                password != null;

        if (environmentConfigured) {

            if (isBlank(url) ||
                isBlank(user) ||
                isBlank(password)) {

                throw new SQLException(
                    "Database environment variables are incomplete. "
                    + "Configure DB_URL, DB_USER and DB_PASSWORD."
                );
            }

            return DriverManager.getConnection(
                url,
                user,
                password
            );
        }

        // ==========================================
        // LOCAL DEVELOPMENT: PROPERTIES FILE
        // ==========================================

        Properties props = new Properties();

        try (FileInputStream fis =
                new FileInputStream("resources/db.properties")) {

            props.load(fis);

        } catch (IOException e) {

            throw new SQLException(
                "Could not load resources/db.properties. "
                + "Configure database environment variables "
                + "or create the local properties file.",
                e
            );
        }

        url = props.getProperty("db.url");
        user = props.getProperty("db.user");
        password = props.getProperty("db.password");

        if (isBlank(url) ||
            isBlank(user) ||
            password == null) {

            throw new SQLException(
                "Database configuration is incomplete "
                + "in resources/db.properties."
            );
        }

        return DriverManager.getConnection(
            url,
            user,
            password
        );
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}