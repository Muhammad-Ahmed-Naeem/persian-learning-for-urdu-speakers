package com.persianlearning.client;

import java.net.InetAddress;
import com.persianlearning.contract.TeacherEndpoint;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

public final class ClientConfig {
    public final String host;
    public final int registryPort;
    public final String serviceName;

    private ClientConfig(Properties settings) {
        host = setting(settings, "rmi.server.hostname", "localhost");
        serviceName = setting(settings, "rmi.service.name", "PersianLearningFacade");
        String port = setting(settings, "rmi.registry.port", "1099");
        try {
            registryPort = Integer.parseInt(port);
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException("rmi.registry.port must be a number from 1 to 65535.", error);
        }
        if (registryPort < 1 || registryPort > 65535) {
            throw new IllegalArgumentException("rmi.registry.port must be between 1 and 65535.");
        }
    }

    private static String setting(Properties settings, String key, String fallback) {
        String value = settings.getProperty(key, fallback).trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException(key + " cannot be blank.");
        }
        return value;
    }

    static ClientConfig teacher() {
        Properties settings = new Properties();
        settings.setProperty("rmi.server.hostname", InetAddress.getLoopbackAddress().getHostAddress());
        settings.setProperty("rmi.registry.port", String.valueOf(TeacherEndpoint.registryPort()));
        settings.setProperty("rmi.service.name", TeacherEndpoint.NAME);
        return new ClientConfig(settings);
    }

    public static ClientConfig load() throws IOException {
        String custom = System.getProperty("persian.client.config");
        if (custom != null) {
            return load(Paths.get(custom));
        }
        Path file = Paths.get("client.properties");
        return Files.notExists(file) ? new ClientConfig(new Properties()) : load(file);
    }

    public static ClientConfig load(Path file) throws IOException {
        Properties settings = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            settings.load(reader);
        }
        return new ClientConfig(settings);
    }
}
