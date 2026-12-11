package com.persianlearning.packaging;

import com.persianlearning.client.ClientConfig;
import com.persianlearning.client.ClientMain;
import java.awt.GridLayout;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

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
        JTextField hostname = new JTextField(settings.getProperty("rmi.server.hostname", "localhost"), 19);
        JTextField registry = new JTextField(settings.getProperty("rmi.registry.port", "1099"), 19);
        JPanel form = new JPanel(new GridLayout(2, 2, 8, 8));
        JLabel hostnameLabel = new JLabel("Server name or IP address");
        hostnameLabel.setLabelFor(hostname);
        JLabel portLabel = new JLabel("Registry port");
        portLabel.setLabelFor(registry);
        form.add(hostnameLabel);
        form.add(hostname);
        form.add(portLabel);
        form.add(registry);
        while (JOptionPane.showConfirmDialog(null, form, "Student connection", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            String host = hostname.getText().trim();
            String port = registry.getText().trim();
            if (host.isEmpty() || host.chars().anyMatch(Character::isWhitespace)) {
                JOptionPane.showMessageDialog(null, "Enter a server name or IP address.", "Student connection",
                        JOptionPane.ERROR_MESSAGE);
                continue;
            }
            try {
                int number = Integer.parseInt(port);
                if (number < 1 || number > 65535) throw new NumberFormatException(port);
            } catch (NumberFormatException failure) {
                JOptionPane.showMessageDialog(null, "Enter a registry port from 1 to 65535.", "Student connection",
                        JOptionPane.ERROR_MESSAGE);
                continue;
            }
            settings.setProperty("rmi.server.hostname", host);
            settings.setProperty("rmi.registry.port", port);
            settings.putIfAbsent("rmi.service.name", "PersianLearningFacade");
            Files.createDirectories(path.getParent());
            try (var writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                settings.store(writer, "Persian Learning Student connection");
            }
            ClientConfig.load(path);
            return true;
        }
        return false;
    }
}
