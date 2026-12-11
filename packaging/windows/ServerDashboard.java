package com.persianlearning.packaging;

import com.persianlearning.deploy.AppIcon;
import com.persianlearning.server.ServerConfig;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Properties;
import java.util.concurrent.CountDownLatch;
import javax.swing.*;

final class ServerDashboard {
    private static final Color NAVY = new Color(0x203954);
    private static final Color INK = new Color(0x1C3042);
    private static final Color MUTED = new Color(0x485768);
    private static final Color PAPER = new Color(0xF3EFE7);
    private static final Color CREAM = new Color(0xFFFCF5);
    private static final Color BORDER = new Color(0xD2CBBD);
    private static final Color GOLD = new Color(0xF3D9AB);
    private static final Color RED = new Color(0xA12632);
    private static final Color GREEN = new Color(0x246644);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final ServerLauncher launcher;
    private final Path config;
    private final JFrame frame = new JFrame("Persian Learning Server");
    private final JLabel state = label("Starting", 28, true, Color.WHITE);
    private final JLabel connection = label("Reading settings…", 19, true, INK);
    private final JLabel ports = label("Waiting for server configuration", 13, false, MUTED);
    private final JLabel mysql = label("Preparing database", 19, true, INK);
    private final JLabel database = label("Bundled MySQL Community Server", 13, false, MUTED);
    private final JTextArea activity = new JTextArea();
    private final JTextArea notice = new JTextArea();
    private final JButton settings = button("Connection settings", false);
    private final JButton control = button("Stop server", true);
    private CountDownLatch stopRequest;
    private boolean closeWhenStopped;

    ServerDashboard(ServerLauncher launcher, Path config) {
        this.launcher = launcher;
        this.config = config;
    }

    void open() {
        AppIcon.apply(frame);
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                if (stopRequest == null) {
                    frame.dispose();
                } else {
                    closeWhenStopped = true;
                    requestStop();
                }
            }
        });

        JPanel header = new JPanel(new BorderLayout(16, 10));
        header.setBackground(NAVY);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, GOLD),
                BorderFactory.createEmptyBorder(17, 24, 18, 24)));
        header.add(label("Persian Learning", 15, true, GOLD), BorderLayout.NORTH);
        header.add(state, BorderLayout.CENTER);
        header.add(label("RMI server", 14, true, Color.WHITE), BorderLayout.EAST);

        JPanel overview = new JPanel(new GridLayout(1, 2, 12, 0));
        overview.setOpaque(false);
        overview.add(card("Student connection", connection, ports));
        overview.add(card("Database", mysql, database));

        JPanel events = new JPanel(new BorderLayout(0, 10));
        events.setOpaque(false);
        events.add(label("Server activity", 16, true, INK), BorderLayout.NORTH);
        activity.setEditable(false);
        activity.setLineWrap(true);
        activity.setWrapStyleWord(true);
        activity.setBackground(CREAM);
        activity.setForeground(INK);
        activity.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        activity.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JScrollPane scroll = new JScrollPane(activity);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));
        events.add(scroll, BorderLayout.CENTER);

        notice.setEditable(false);
        notice.setFocusable(false);
        notice.setOpaque(false);
        notice.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        notice.setLineWrap(true);
        notice.setWrapStyleWord(true);
        notice.setRows(2);
        notice.setForeground(MUTED);
        events.add(notice, BorderLayout.SOUTH);

        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        JPanel tools = new JPanel(new GridLayout(1, 2, 8, 0));
        tools.setOpaque(false);
        JButton logs = button("Open log folder", false);
        logs.addActionListener(event -> openLogs());
        settings.addActionListener(event -> editSettings(frame, config));
        tools.add(settings);
        tools.add(logs);
        actions.add(tools, BorderLayout.WEST);
        actions.add(control, BorderLayout.EAST);
        control.addActionListener(event -> {
            if (stopRequest == null) start();
            else requestStop();
        });

        JPanel body = new JPanel(new BorderLayout(0, 17));
        body.setBackground(PAPER);
        body.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        body.add(overview, BorderLayout.NORTH);
        body.add(events, BorderLayout.CENTER);
        body.add(actions, BorderLayout.SOUTH);
        frame.add(header, BorderLayout.NORTH);
        frame.add(body, BorderLayout.CENTER);
        frame.setMinimumSize(new Dimension(645, 475));
        frame.setSize(790, 560);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        start();
    }

    private void start() {
        state.setText("Starting");
        state.setForeground(GOLD);
        settings.setEnabled(false);
        control.setText("Stop server");
        control.setEnabled(true);
        connection.setText("Reading settings…");
        ports.setText("Waiting for server configuration");
        mysql.setText("Preparing database");
        mysql.setForeground(INK);
        database.setText("Bundled MySQL Community Server");
        notice.setForeground(MUTED);
        notice.setText("You can open the student and teacher apps once the server is online.");
        CountDownLatch request = new CountDownLatch(1);
        stopRequest = request;
        Thread.ofPlatform().name("persian-server-lifecycle").start(() -> {
            String message = null;
            try {
                launcher.run(request, this);
            } catch (Exception failure) {
                message = explanation(failure);
                StringWriter details = new StringWriter();
                failure.printStackTrace(new PrintWriter(details));
                appendLog(details.toString());
            }
            String error = message;
            SwingUtilities.invokeLater(() -> stopped(error));
        });
    }

    private void requestStop() {
        if (stopRequest.getCount() == 0) return;
        state.setText("Stopping");
        state.setForeground(GOLD);
        notice.setText("Closing the RMI endpoints and shutting down MySQL…");
        control.setEnabled(false);
        stopRequest.countDown();
    }

    private void stopped(String error) {
        stopRequest = null;
        if (closeWhenStopped) {
            frame.dispose();
            return;
        }
        state.setText(error == null ? "Offline" : "Startup or service error");
        state.setForeground(error == null ? Color.WHITE : new Color(0xFFC4BF));
        mysql.setText("Offline");
        mysql.setForeground(INK);
        database.setText("Bundled MySQL Community Server");
        settings.setEnabled(true);
        control.setEnabled(true);
        control.setText("Start server");
        notice.setForeground(error == null ? MUTED : RED);
        notice.setText(error == null ? "Start the server when you are ready to accept connections." : error);
        activity(error == null ? "Server stopped. MySQL is offline." : error);
    }

    void endpoint(ServerConfig rmi) {
        SwingUtilities.invokeLater(() -> {
            connection.setText(rmi.getServerHostname() + ":" + rmi.getRegistryPort());
            ports.setText("RMI registry " + rmi.getRegistryPort() + " · service " + rmi.getServicePort());
        });
    }

    void database(int port) {
        SwingUtilities.invokeLater(() -> {
            mysql.setText("Connected");
            mysql.setForeground(GREEN);
            database.setText("MySQL · 127.0.0.1:" + port);
        });
        activity("Bundled MySQL is ready.");
    }

    void ready(CountDownLatch request) {
        SwingUtilities.invokeLater(() -> {
            if (request.getCount() == 0) return;
            state.setText("Online");
            state.setForeground(new Color(0xBAE5CC));
            notice.setText("Keep this window open while students are connected.");
            activity("RMI is accepting student connections. The teacher endpoint is local.");
        });
    }

    void activity(String message) {
        String line = LocalTime.now().format(TIME) + "   " + message + System.lineSeparator();
        appendLog(line);
        SwingUtilities.invokeLater(() -> {
            activity.append(line);
            activity.setCaretPosition(activity.getDocument().getLength());
        });
    }

    private void appendLog(String line) {
        try {
            Files.writeString(config.resolveSibling("server.log"), line,
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
        } catch (IOException failure) {
            System.err.println("Could not write server.log: " + failure.getMessage());
        }
    }

    private void openLogs() {
        try {
            Desktop.getDesktop().open(config.getParent().toFile());
        } catch (IOException | UnsupportedOperationException failure) {
            JOptionPane.showMessageDialog(frame, config.getParent().toString(), "Log folder", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private static String explanation(Exception failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof java.rmi.server.ExportException && cause.getMessage().contains("Port already in use")) {
                String firstLine = cause.getMessage().split(";", 2)[0];
                return firstLine + ". Stop the other server or change the ports in Connection settings, then try again.";
            }
        }
        return failure.getMessage() == null ? failure.toString() : failure.getMessage();
    }

    static void editSettings(Component parent, Path path) {
        Properties properties = new Properties();
        try {
            if (Files.exists(path)) {
                try (var reader = Files.newBufferedReader(path)) {
                    properties.load(reader);
                }
            }
            JTextField hostname = new JTextField(properties.getProperty("rmi.server.hostname", ServerConfig.DEFAULT_HOSTNAME), 22);
            JTextField registry = new JTextField(properties.getProperty("rmi.registry.port", "1099"), 22);
            JTextField service = new JTextField(properties.getProperty("rmi.service.port", "1100"), 22);
            JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
            field(form, "Student-facing host", hostname);
            field(form, "RMI registry port", registry);
            field(form, "RMI service port", service);
            JLabel instructions = new JLabel("Use localhost for this PC, or the classroom server address for other PCs.");
            Object[] contents = {instructions, form};
            while (JOptionPane.showConfirmDialog(parent, contents, "Server connection settings",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
                try {
                    String binding = properties.getProperty("rmi.service.name", ServerConfig.DEFAULT_SERVICE_NAME);
                    ServerConfig validated = new ServerConfig(hostname.getText(), Integer.parseInt(registry.getText().trim()),
                            Integer.parseInt(service.getText().trim()), binding);
                    properties.setProperty("rmi.server.hostname", validated.getServerHostname());
                    properties.setProperty("rmi.registry.port", Integer.toString(validated.getRegistryPort()));
                    properties.setProperty("rmi.service.port", Integer.toString(validated.getServicePort()));
                    try (var writer = Files.newBufferedWriter(path)) {
                        properties.store(writer, "Persian Learning Server connection");
                    }
                    return;
                } catch (NumberFormatException failure) {
                    JOptionPane.showMessageDialog(parent, "Enter whole numbers for both ports.", "Invalid port", JOptionPane.ERROR_MESSAGE);
                } catch (IllegalArgumentException failure) {
                    JOptionPane.showMessageDialog(parent, failure.getMessage(), "Connection settings", JOptionPane.ERROR_MESSAGE);
                }
            }
        } catch (IOException failure) {
            JOptionPane.showMessageDialog(parent, failure.getMessage(), "Connection settings", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static void field(JPanel panel, String title, JTextField input) {
        JLabel label = new JLabel(title);
        label.setLabelFor(input);
        panel.add(label);
        panel.add(input);
    }

    private static JPanel card(String title, JLabel value, JLabel detail) {
        JPanel panel = new JPanel(new GridLayout(3, 1, 0, 3));
        panel.setBackground(CREAM);
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(11, 14, 11, 14)));
        panel.add(label(title, 13, true, MUTED));
        panel.add(value);
        panel.add(detail);
        return panel;
    }

    private static JLabel label(String text, int size, boolean bold, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, size));
        label.setForeground(color);
        return label;
    }

    private static JButton button(String text, boolean primary) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 13));
        button.setBackground(primary ? NAVY : CREAM);
        button.setForeground(primary ? Color.WHITE : INK);
        button.setMargin(new java.awt.Insets(9, 12, 9, 12));
        return button;
    }
}
