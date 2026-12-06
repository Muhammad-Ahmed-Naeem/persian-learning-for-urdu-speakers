package com.persianlearning.deploy;

import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.Collections;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.persianlearning.client.ClientAttemptSession;
import com.persianlearning.client.ClientConfig;
import com.persianlearning.client.RemoteTaskRunner;
import com.persianlearning.client.RmiClientGateway;
import com.persianlearning.contract.ContractVersion;
import com.persianlearning.contract.RemoteAccessException;
import com.persianlearning.contract.RemoteBusinessFacade;
import com.persianlearning.dto.ExercisePresentationDTO;
import com.persianlearning.dto.ExerciseQuestionDTO;
import com.persianlearning.dto.ExerciseSubmissionDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.LearnerResponseDTO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("integration")
class ClientGatewayIntegrationTest {

    @Test
    void lookupFailureIsReportedByTheClientGateway() throws Exception {
        // Arrange
        int port = closedPort();
        Path file = Files.createTempFile("client-missing", ".properties");
        Files.write(file, java.util.Arrays.asList(
                "rmi.server.hostname=127.0.0.1",
                "rmi.registry.port=" + port,
                "rmi.service.name=PersianLearningFacade"), StandardCharsets.UTF_8);

        // Act
        RemoteAccessException error = org.junit.jupiter.api.Assertions.assertThrows(RemoteAccessException.class,
                () -> new RmiClientGateway(ClientConfig.load(file)).connect());

        // Assert
        assertTrue(error.getMessage().contains(String.valueOf(port)));
        assertFalse(error.isOutcomeUnknown());
        Files.deleteIfExists(file);
    }

    @Test
    void unknownSubmissionIsNotRetriedAndLocalInputRemains() throws Exception {
        // Arrange
        AtomicInteger submits = new AtomicInteger();
        RemoteBusinessFacade proxy = (RemoteBusinessFacade) Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] { RemoteBusinessFacade.class },
                (unused, method, args) -> {
                    if ("getContractVersion".equals(method.getName())) {
                        return ContractVersion.CURRENT;
                    }
                    if ("submitExercise".equals(method.getName())) {
                        submits.incrementAndGet();
                        throw new RemoteException("The connection dropped after the request was sent.");
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
        UnicastRemoteObject.exportObject(proxy, 0);
        int port = closedPort();
        Registry registry = LocateRegistry.createRegistry(port);
        registry.rebind("PersianLearningFacade", proxy);
        Path file = Files.createTempFile("client-live", ".properties");
        Files.write(file, java.util.Arrays.asList(
                "rmi.server.hostname=localhost",
                "rmi.registry.port=" + port,
                "rmi.service.name=PersianLearningFacade"), StandardCharsets.UTF_8);

        ExerciseQuestionDTO question = new ExerciseQuestionDTO("q-1", "chapter", ExerciseType.PERSIAN_TYPING, "بنویسید", 1);
        ExercisePresentationDTO presentation = new ExercisePresentationDTO("chapter", "سلام", Collections.singletonList(question));
        ClientAttemptSession session = new ClientAttemptSession("chapter", presentation);
        LearnerResponseDTO response = new LearnerResponseDTO("q-1", ExerciseType.PERSIAN_TYPING);
        response.setTypedAnswer("سلام");
        session.record(response);
        String adminDraft = "عنوان مدیر";
        BlockingQueue<Exception> failures = new LinkedBlockingQueue<Exception>();
        RemoteTaskRunner runner = new RemoteTaskRunner(new RmiClientGateway(ClientConfig.load(file)), status -> { });

        try {
            // Act
            SwingUtilities.invokeAndWait(() -> runner.connect(failures::add));
            assertTrue(waitUntilConnected(runner));
            SwingUtilities.invokeAndWait(() -> runner.write(
                    service -> service.submitExercise(new ExerciseSubmissionDTO("chapter")),
                    value -> {
                        throw new IllegalStateException("Submission should not succeed");
                    },
                    failures::add));
            Exception failure = failures.poll(5, TimeUnit.SECONDS);
            SwingUtilities.invokeAndWait(() -> runner.connect(failures::add));
            assertTrue(waitUntilConnected(runner));

            // Assert
            assertTrue(failure instanceof RemoteAccessException);
            assertTrue(((RemoteAccessException) failure).isOutcomeUnknown());
            assertEquals("Connection lost. The outcome of this change is unknown.", failure.getMessage());
            assertEquals(1, submits.get());
            assertSame(response, session.getResponse("q-1"));
            assertEquals("سلام", session.getResponse("q-1").getTypedAnswer());
            assertEquals("عنوان مدیر", adminDraft);
        } finally {
            registry.unbind("PersianLearningFacade");
            UnicastRemoteObject.unexportObject(proxy, true);
            UnicastRemoteObject.unexportObject(registry, true);
            Files.deleteIfExists(file);
        }
    }

    @Test
    void remoteReadFailureDisconnectsWithoutAFabricatedResult() throws Exception {
        // Arrange
        LearningServerHarness server = LearningServerHarness.start();
        Path file = Files.createTempFile("client-read", ".properties");
        Files.write(file, java.util.Arrays.asList(
                "rmi.server.hostname=localhost",
                "rmi.registry.port=" + server.registryPort(),
                "rmi.service.name=" + LearningServerHarness.SERVICE_NAME), StandardCharsets.UTF_8);
        BlockingQueue<Exception> failures = new LinkedBlockingQueue<Exception>();
        BlockingQueue<Object> results = new LinkedBlockingQueue<Object>();
        RemoteTaskRunner runner = new RemoteTaskRunner(new RmiClientGateway(ClientConfig.load(file)), status -> { });

        try {
            // Act
            SwingUtilities.invokeAndWait(() -> runner.connect(failures::add));
            assertTrue(waitUntilConnected(runner));
            server.stop();
            SwingUtilities.invokeAndWait(() -> runner.read(
                    service -> service.getAllChapters(),
                    results::add,
                    failures::add));
            Exception failure = failures.poll(5, TimeUnit.SECONDS);

            // Assert
            assertTrue(results.isEmpty());
            assertTrue(failure instanceof RemoteAccessException);
            assertFalse(((RemoteAccessException) failure).isOutcomeUnknown());
            assertEquals("Connection lost while reading from the server.", failure.getMessage());
            SwingUtilities.invokeAndWait(() -> runner.read(
                    service -> service.getAllChapters(),
                    results::add,
                    failures::add));
            Exception disconnected = failures.poll(5, TimeUnit.SECONDS);
            assertEquals("Connect to the server before trying this operation.", disconnected.getMessage());
        } finally {
            server.stop();
            Files.deleteIfExists(file);
        }
    }

    private static boolean waitUntilConnected(RemoteTaskRunner runner) throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        for (int attempt = 0; attempt < 20; attempt++) {
            SwingUtilities.invokeAndWait(() -> {
                if (runner.isConnected()) {
                    done.countDown();
                }
            });
            if (done.getCount() == 0) {
                return true;
            }
            Thread.sleep(100);
        }
        return false;
    }

    private static int closedPort() throws Exception {
        java.net.ServerSocket socket = new java.net.ServerSocket(0);
        int port = socket.getLocalPort();
        socket.close();
        return port;
    }
}
