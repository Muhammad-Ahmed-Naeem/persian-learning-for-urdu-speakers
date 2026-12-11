package com.persianlearning.packaging;

import com.persianlearning.client.ClientConfig;
import com.persianlearning.client.ClientMain;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import javax.swing.JOptionPane;

public final class StudentLauncher {
    public static void main(String[] args) {
        try {
            Path config = Path.of(System.getenv("LOCALAPPDATA"), "Persian Learning", "Student", "client.properties");
            if (args.length > 0 && "--configure".equals(args[0])) {
                configure(config);
                return;
            }
            if (Files.notExists(config) && !configure(config)) return;
            System.setProperty("persian.client.config", config.toString());
            ClientMain.main(args);
        } catch (IOException | IllegalArgumentException failure) {
            JOptionPane.showMessageDialog(null, failure.getMessage(), "Student connection", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static boolean configure(Path path) throws IOException {
        Properties settings = new Properties();
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                settings.load(reader);
            }
        }
        String host = JOptionPane.showInputDialog(null, "Server name or IP address",
                settings.getProperty("rmi.server.hostname", "localhost"));
        if (host == null) return false;
        host = host.trim();
        if (host.isEmpty() || host.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("Enter a server name or IP address.");
        }
        settings.setProperty("rmi.server.hostname", host);
        settings.putIfAbsent("rmi.registry.port", "1099");
        settings.putIfAbsent("rmi.service.name", "PersianLearningFacade");
        Files.createDirectories(path.getParent());
        try (var writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            settings.store(writer, "Persian Learning Student connection");
        }
        ClientConfig.load(path);
        return true;
    }
}
