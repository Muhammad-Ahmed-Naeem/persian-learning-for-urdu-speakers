package com.persianlearning.deploy;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.persianlearning.business.exception.ConfigurationException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeploymentSettingsTest {

    @TempDir
    Path folder;

    @Test
    void clientFileRejectsAMissingFileAndDatabaseKeys() throws Exception {
        // Arrange
        Path missing = folder.resolve("missing-client.properties");
        Path client = folder.resolve("client.properties");
        Files.write(client, Arrays.asList(
                "rmi.server.hostname=localhost",
                "rmi.registry.port=1099",
                "rmi.service.name=PersianLearningFacade",
                "db.password=placeholder"), StandardCharsets.UTF_8);

        // Act
        ConfigurationException missingFile = assertThrows(ConfigurationException.class,
                () -> DeploymentSettings.checkClient(missing));
        ConfigurationException databaseKey = assertThrows(ConfigurationException.class,
                () -> DeploymentSettings.checkClient(client));

        // Assert
        assertTrue(missingFile.getMessage().contains("client.properties.example"));
        assertTrue(databaseKey.getMessage().contains("server file"));
        assertFalse(databaseKey.getMessage().contains("placeholder"));
    }

    @Test
    void serverFileRejectsABadPortAndThePasswordPlaceholder() throws Exception {
        // Arrange
        Path server = folder.resolve("server.properties");
        Files.write(server, Arrays.asList(
                "rmi.server.hostname=localhost",
                "rmi.registry.port=1099",
                "rmi.service.port=1100",
                "rmi.service.name=PersianLearningFacade",
                "db.url=jdbc:mysql://localhost:3306/persian_learning",
                "db.username=root",
                "db.password=YOUR_PASSWORD_HERE"), StandardCharsets.UTF_8);

        // Act
        ConfigurationException placeholder = assertThrows(ConfigurationException.class,
                () -> DeploymentSettings.checkServer(server));
        Files.write(server, Arrays.asList(
                "rmi.server.hostname=localhost",
                "rmi.registry.port=nope",
                "rmi.service.port=1100",
                "rmi.service.name=PersianLearningFacade",
                "db.url=jdbc:mysql://localhost:3306/persian_learning",
                "db.username=root",
                "db.password=classroom-secret"), StandardCharsets.UTF_8);
        ConfigurationException badPort = assertThrows(ConfigurationException.class,
                () -> DeploymentSettings.checkServer(server));

        // Assert
        assertTrue(placeholder.getMessage().contains("db.password"));
        assertFalse(placeholder.getMessage().contains("YOUR_PASSWORD_HERE"));
        assertTrue(badPort.getMessage().contains("rmi.registry.port"));
    }

    @Test
    void exampleFilesKeepDatabaseSettingsOnTheServerOnly() throws Exception {
        // Arrange
        String clientExample = new String(Files.readAllBytes(
                java.nio.file.Paths.get("src/main/resources/client.properties.example")), StandardCharsets.UTF_8);
        String serverExample = new String(Files.readAllBytes(
                java.nio.file.Paths.get("src/main/resources/server.properties.example")), StandardCharsets.UTF_8);

        // Act
        boolean clientHasDatabase = clientExample.contains("db.password") || clientExample.contains("db.url");
        boolean serverHasPlaceholder = serverExample.contains("db.password=YOUR_PASSWORD_HERE");

        // Assert
        assertFalse(clientHasDatabase);
        assertTrue(serverHasPlaceholder);
        assertTrue(clientExample.contains("rmi.server.hostname"));
        assertTrue(serverExample.contains("rmi.service.port"));
    }
}
