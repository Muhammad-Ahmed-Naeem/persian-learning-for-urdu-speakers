package com.persianlearning.server;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

// WP-02: Configurable RMI server settings (AR-SV-01, AR-SV-02, AR-SV-11, AR-DP-01)
public final class ServerConfig {

    public static final int DEFAULT_REGISTRY_PORT = 1099;
    public static final int DEFAULT_SERVICE_PORT = 1100;
    public static final String DEFAULT_SERVICE_NAME = "PersianLearningFacade";
    public static final String DEFAULT_HOSTNAME = "localhost";

    private final String serverHostname;
    private final int registryPort;
    private final int servicePort;
    private final String serviceName;

    public ServerConfig(String serverHostname, int registryPort, int servicePort, String serviceName) {
        if (serverHostname == null || serverHostname.trim().isEmpty()) {
            throw new IllegalArgumentException("Server hostname cannot be blank.");
        }
        if (registryPort < 1 || registryPort > 65535) {
            throw new IllegalArgumentException("Registry port must be between 1 and 65535: " + registryPort);
        }
        if (servicePort < 0 || servicePort > 65535) {
            throw new IllegalArgumentException("Service port must be between 0 and 65535: " + servicePort);
        }
        if (serviceName == null || serviceName.trim().isEmpty()) {
            throw new IllegalArgumentException("Service name cannot be blank.");
        }
        this.serverHostname = serverHostname.trim();
        this.registryPort = registryPort;
        this.servicePort = servicePort;
        this.serviceName = serviceName.trim();
    }

    public static ServerConfig load() {
        Properties props = new Properties();

        // 1. Optional classpath defaults
        try (InputStream cp = ServerConfig.class.getClassLoader().getResourceAsStream("server.properties")) {
            if (cp != null) {
                props.load(new InputStreamReader(cp, StandardCharsets.UTF_8));
            }
        } catch (IOException ignored) {
        }

        // 2. External file override (-Dpersian.server.config=... or ./server.properties)
        String customPath = System.getProperty("persian.server.config");
        String[] candidates = (customPath != null && !customPath.trim().isEmpty())
                ? new String[] { customPath.trim() }
                : new String[] { "server.properties" };

        for (String path : candidates) {
            File file = new File(path);
            if (file.isFile() && file.canRead()) {
                try (InputStream fs = new FileInputStream(file)) {
                    props.load(new InputStreamReader(fs, StandardCharsets.UTF_8));
                } catch (IOException e) {
                    throw new IllegalStateException("Failed to read server configuration file: " + path, e);
                }
                break;
            }
        }

        String host = firstNonBlank(
                System.getProperty("rmi.server.hostname"),
                System.getenv("PERSIAN_RMI_HOST"),
                props.getProperty("rmi.server.hostname"),
                DEFAULT_HOSTNAME
        );
        int regPort = parsePort(
                firstNonBlank(
                        System.getProperty("rmi.registry.port"),
                        System.getenv("PERSIAN_RMI_PORT"),
                        props.getProperty("rmi.registry.port"),
                        String.valueOf(DEFAULT_REGISTRY_PORT)
                ),
                "rmi.registry.port"
        );
        int svcPort = parsePort(
                firstNonBlank(
                        System.getProperty("rmi.service.port"),
                        System.getenv("PERSIAN_RMI_SERVICE_PORT"),
                        props.getProperty("rmi.service.port"),
                        String.valueOf(DEFAULT_SERVICE_PORT)
                ),
                "rmi.service.port"
        );
        String name = firstNonBlank(
                System.getProperty("rmi.service.name"),
                System.getenv("PERSIAN_RMI_SERVICE_NAME"),
                props.getProperty("rmi.service.name"),
                DEFAULT_SERVICE_NAME
        );

        return new ServerConfig(host, regPort, svcPort, name);
    }

    private static int parsePort(String raw, String key) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid port for " + key + ": " + raw, e);
        }
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.trim().isEmpty()) {
                return v.trim();
            }
        }
        return "";
    }

    public String getServerHostname() {
        return serverHostname;
    }

    public int getRegistryPort() {
        return registryPort;
    }

    public int getServicePort() {
        return servicePort;
    }

    public String getServiceName() {
        return serviceName;
    }
}
