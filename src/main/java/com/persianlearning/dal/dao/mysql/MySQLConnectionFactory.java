package com.persianlearning.dal.dao.mysql;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

// opens JDBC connections using app's existing config keys, external server.properties, or env vars
public final class MySQLConnectionFactory {

    private MySQLConnectionFactory() {
    }

    public static Connection getConnection() throws SQLException {
        Connection txProxy = TransactionManager.getActiveConnectionProxy();
        if (txProxy != null) {
            return txProxy;
        }
        return openNewConnection();
    }

    static Connection openNewConnection() throws SQLException {
        String url = System.getenv("PERSIAN_DB_URL");
        String username = System.getenv("PERSIAN_DB_USER");
        String password = System.getenv("PERSIAN_DB_PASSWORD");

        if (url == null || username == null || password == null) {
            Properties properties = loadProperties();
            if (url == null) {
                url = properties.getProperty("db.url");
            }
            if (username == null) {
                username = properties.getProperty("db.username");
            }
            if (password == null) {
                password = properties.getProperty("db.password");
            }
        }

        if (url == null || url.trim().isEmpty()
                || username == null || username.trim().isEmpty() || password == null) {
            throw new SQLException("Database configuration requires db.url, db.username and db.password "
                    + "or the corresponding PERSIAN_DB environment variables.");
        }

        return DriverManager.getConnection(url.trim(), username.trim(), password);
    }

    private static Properties loadProperties() throws SQLException {
        Properties properties = new Properties();
        // 1. Check classpath config.properties as baseline
        try (InputStream input = MySQLConnectionFactory.class.getClassLoader()
                .getResourceAsStream("config.properties")) {
            if (input != null) {
                properties.load(new InputStreamReader(input, StandardCharsets.UTF_8));
            }
        } catch (IOException | IllegalArgumentException e) {
            throw new SQLException("Unable to read database configuration.", e);
        }

        // 2. Override from external config file (for packaged server/desktop installers)
        String[] externalCandidates = new String[] {
                System.getProperty("persian.server.config"),
                System.getProperty("persian.config"),
                "server.properties",
                "config.properties"
        };
        for (String path : externalCandidates) {
            if (path == null || path.trim().isEmpty()) {
                continue;
            }
            File file = new File(path.trim());
            if (file.isFile() && file.canRead()) {
                try (InputStream extInput = new FileInputStream(file)) {
                    properties.load(new InputStreamReader(extInput, StandardCharsets.UTF_8));
                } catch (IOException | IllegalArgumentException e) {
                    throw new SQLException("Unable to read external database configuration.", e);
                }
                break;
            }
        }
        return properties;
    }
}
