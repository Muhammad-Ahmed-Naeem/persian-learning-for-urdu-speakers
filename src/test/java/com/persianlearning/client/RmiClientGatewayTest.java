package com.persianlearning.client;

import com.persianlearning.contract.RemoteAccessException;
import com.persianlearning.contract.RemoteBusinessFacade;
import java.lang.reflect.Proxy;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class RmiClientGatewayTest {
    @TempDir Path directory;

    private ClientConfig config(String text) throws Exception {
        Path file = directory.resolve("client.properties");
        Files.write(file, text.getBytes(StandardCharsets.UTF_8));
        return ClientConfig.load(file);
    }

    @Test void defaultsMatchTheServer() throws Exception {
        ClientConfig c = config("");
        assertEquals("localhost", c.host);
        assertEquals(1099, c.registryPort);
        assertEquals("PersianLearningFacade", c.serviceName);
    }

    @ParameterizedTest
    @ValueSource(strings = {"rmi.registry.port=abc", "rmi.registry.port=0", "rmi.registry.port=65536",
            "rmi.server.hostname= ", "rmi.service.name= "})
    void rejectsInvalidSettings(String text) {
        assertThrows(IllegalArgumentException.class, () -> config(text));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.0", "1.8", "2.0", "invalid", "failed-call"})
    void checksVersionThroughExportedService(String version) throws Exception {
        exerciseRegistry(version);
    }

    @Test void reportsMissingBinding() throws Exception {
        exerciseRegistry("missing");
    }

    @Test void reportsUnavailableRegistry() throws Exception {
        int port;
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
        RmiClientGateway gateway = new RmiClientGateway(config("rmi.registry.port=" + port));
        assertTrue(assertThrows(RemoteAccessException.class, gateway::connect).getMessage().contains("registry"));
    }

    private void exerciseRegistry(String version) throws Exception {
        int port;
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
        Registry registry = LocateRegistry.createRegistry(port);
        // Hand-written service double: only the handshake is allowed during lookup.
        Remote service = (Remote) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{RemoteBusinessFacade.class}, (proxy, method, args) -> {
                    if (!method.getName().equals("getContractVersion")) {
                        throw new AssertionError(method);
                    }
                    if (version.equals("failed-call")) {
                        throw new RemoteException("Test service unavailable");
                    }
                    return version;
                });
        try {
            Remote stub = UnicastRemoteObject.exportObject(service, 0);
            RmiClientGateway gateway = new RmiClientGateway(config("rmi.registry.port=" + port
                    + "\nrmi.server.hostname=127.0.0.1\nrmi.service.name=TestFacade"));
            if (!version.equals("missing")) {
                registry.rebind("TestFacade", stub);
            }
            if (version.startsWith("1.")) {
                assertEquals(version, gateway.connect().getContractVersion());
            } else {
                RemoteAccessException failure = assertThrows(RemoteAccessException.class, gateway::connect);
                String expected = version.equals("missing") ? "missing" :
                        version.equals("failed-call") ? "version check failed" : "Incompatible";
                assertTrue(failure.getMessage().contains(expected));
            }
        } finally {
            UnicastRemoteObject.unexportObject(service, true);
            UnicastRemoteObject.unexportObject(registry, true);
        }
    }
}
