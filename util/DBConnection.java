package ggbackend.util;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DBConnection {

    public static Connection getConnection() throws SQLException {
        Properties props = new Properties();
        
        // 1. Read the credentials from db.properties
        try (FileInputStream fis = new FileInputStream("ggbackend/resources/db.properties")) {
            props.load(fis);
        } catch (IOException e) {
            throw new SQLException("Could not load db.properties file", e);
        }

        String url = props.getProperty("db.url");
        String user = props.getProperty("db.user");
        String password = props.getProperty("db.password");

        // 2. Open and return the connection to MySQL
        return DriverManager.getConnection(url, user, password);
    }
}