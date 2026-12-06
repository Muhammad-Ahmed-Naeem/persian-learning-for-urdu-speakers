package com.persianlearning.deploy;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import com.persianlearning.business.exception.ConfigurationException;

// Checks external client and server files before a process starts.
public final class DeploymentSettings {

    private DeploymentSettings() {
    }

    public static void checkClient(Path file) throws IOException {
        Properties settings = read(file, "client.properties.example");
        rejectDatabaseKeys(settings);
        requireText(settings, "rmi.server.hostname",
                "Set rmi.server.hostname to the server machine name, for example localhost.");
        requirePort(settings, "rmi.registry.port", false);
        requireText(settings, "rmi.service.name",
                "Set rmi.service.name to the name the server binds, usually PersianLearningFacade.");
    }

    public static void checkServer(Path file) throws IOException {
        Properties settings = read(file, "server.properties.example");
        requireText(settings, "rmi.server.hostname",
                "Set rmi.server.hostname to the name clients use to reach this machine.");
        requirePort(settings, "rmi.registry.port", false);
        requirePort(settings, "rmi.service.port", true);
        requireText(settings, "rmi.service.name",
                "Set rmi.service.name to the registry binding, usually PersianLearningFacade.");
        requireText(settings, "db.url",
                "Set db.url to the server database, for example jdbc:mysql://localhost:3306/persian_learning.");
        requireText(settings, "db.username", "Set db.username in the server file only.");
        String password = settings.getProperty("db.password");
        if (password == null || password.trim().isEmpty() || "YOUR_PASSWORD_HERE".equals(password.trim())) {
            throw new ConfigurationException("db.password",
                    "Set db.password in the server configuration file. Do not leave the placeholder, and do not put this value in the client file.");
        }
    }

    private static Properties read(Path file, String exampleName) throws IOException {
        if (file == null || !Files.isRegularFile(file)) {
            throw new ConfigurationException("file",
                    "Configuration file was not found. Copy " + exampleName + " and fill in the values for this machine.");
        }
        Properties settings = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            settings.load(reader);
        }
        return settings;
    }

    private static void rejectDatabaseKeys(Properties settings) {
        if (settings.containsKey("db.url") || settings.containsKey("db.username") || settings.containsKey("db.password")) {
            throw new ConfigurationException("db.password",
                    "The client file contains database settings. Remove db.url, db.username, and db.password. Those belong only in the server file.");
        }
    }

    private static void requireText(Properties settings, String key, String howToFix) {
        String value = settings.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            throw new ConfigurationException(key, key + " is missing or blank. " + howToFix);
        }
    }

    private static void requirePort(Properties settings, String key, boolean allowZero) {
        requireText(settings, key, "Use a whole number from 1 to 65535.");
        int port;
        try {
            port = Integer.parseInt(settings.getProperty(key).trim());
        } catch (NumberFormatException ex) {
            throw new ConfigurationException(key, key + " must be a whole number from 1 to 65535.");
        }
        int lowest = allowZero ? 0 : 1;
        if (port < lowest || port > 65535) {
            throw new ConfigurationException(key, key + " must be from " + lowest + " to 65535.");
        }
    }
}
