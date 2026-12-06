package com.persianlearning.deploy;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;

import com.persianlearning.client.ClientConfig;
import com.persianlearning.client.RmiClientGateway;
import com.persianlearning.contract.RemoteAccessException;
import com.persianlearning.contract.RemoteBusinessFacade;
import com.persianlearning.contract.RemoteServiceException;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.dto.ExerciseSubmissionDTO;
import com.persianlearning.dto.GlossaryEntryDTO;
import com.persianlearning.dto.Question;
import com.persianlearning.stubs.InMemoryDALFacade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("integration")
class RemoteDistributionTest {

    @Test
    void registryLookupRoundTripsPersianAndUrduText() throws Exception {
        // Arrange
        LearningServerHarness server = LearningServerHarness.start();
        try {
            RemoteBusinessFacade remote = server.lookup();

            // Act
            assertTrue(remote.createChapter("سلام").isValid());
            ChapterDTO created = findTitle(remote.getAllChapters(), "سلام");
            assertTrue(remote.addGlossaryEntry(created.getChapterId(), "کتاب", "کتاب").isValid());
            GlossaryEntryDTO entry = remote.getGlossaryEntryDTOs(created.getChapterId()).get(0);
            ChapterDTO copy = roundTrip(created);

            // Assert
            assertEquals("سلام", copy.getTitle());
            assertEquals("کتاب", entry.getPersianWord());
            assertEquals("کتاب", entry.getUrduMeaning());
            assertEquals(remote.getContractVersion(), server.lookup().getContractVersion());
        } finally {
            server.stop();
        }
    }

    @Test
    void restartKeepsCommittedChapterData() throws Exception {
        // Arrange
        InMemoryDALFacade store = new InMemoryDALFacade();
        LearningServerHarness first = LearningServerHarness.start(store);
        RemoteBusinessFacade remote = first.lookup();
        assertTrue(remote.createChapter("باقی ماند").isValid());
        first.stop();

        // Act
        LearningServerHarness second = LearningServerHarness.start(store);
        try {
            ChapterDTO kept = findTitle(second.lookup().getAllChapters(), "باقی ماند");

            // Assert
            assertEquals("باقی ماند", kept.getTitle());
        } finally {
            second.stop();
        }
    }

    @Test
    void invalidHostAbsentRegistryAndAbsentBindingAreReported() throws Exception {
        // Arrange
        Path badHost = Files.createTempFile("client-host", ".properties");
        Files.write(badHost, java.util.Arrays.asList(
                "rmi.server.hostname=no.such.host",
                "rmi.registry.port=1099",
                "rmi.service.name=PersianLearningFacade"), StandardCharsets.UTF_8);
        int closedPort = freeClosedPort();
        Path absentRegistry = Files.createTempFile("client-port", ".properties");
        Files.write(absentRegistry, java.util.Arrays.asList(
                "rmi.server.hostname=127.0.0.1",
                "rmi.registry.port=" + closedPort,
                "rmi.service.name=PersianLearningFacade"), StandardCharsets.UTF_8);
        int openPort = freeClosedPort();
        Registry empty = LocateRegistry.createRegistry(openPort);
        Path absentBinding = Files.createTempFile("client-name", ".properties");
        Files.write(absentBinding, java.util.Arrays.asList(
                "rmi.server.hostname=127.0.0.1",
                "rmi.registry.port=" + openPort,
                "rmi.service.name=MissingFacade"), StandardCharsets.UTF_8);

        try {
            // Act
            RemoteAccessException host = assertThrows(RemoteAccessException.class,
                    () -> new RmiClientGateway(ClientConfig.load(badHost)).connect());
            RemoteAccessException registry = assertThrows(RemoteAccessException.class,
                    () -> new RmiClientGateway(ClientConfig.load(absentRegistry)).connect());
            RemoteAccessException binding = assertThrows(RemoteAccessException.class,
                    () -> new RmiClientGateway(ClientConfig.load(absentBinding)).connect());

            // Assert
            assertTrue(host.getMessage().contains("no.such.host"));
            assertTrue(registry.getMessage().contains(String.valueOf(closedPort)));
            assertTrue(binding.getMessage().contains("MissingFacade"));
        } finally {
            UnicastRemoteObject.unexportObject(empty, true);
            Files.deleteIfExists(badHost);
            Files.deleteIfExists(absentRegistry);
            Files.deleteIfExists(absentBinding);
        }
    }

    @Test
    void connectivityLossAndSubmissionFailureStayUnderstandable() throws Exception {
        // Arrange
        FailingStore store = new FailingStore();
        LearningServerHarness server = LearningServerHarness.start(store);
        RemoteBusinessFacade remote = server.lookup();
        assertFalse(remote.getContractVersion().isEmpty());

        // Act
        server.stop();
        RemoteException lost = assertThrows(RemoteException.class, () -> remote.getAllChapters());

        LearningServerHarness restarted = LearningServerHarness.start(store);
        try {
            store.addChapter(new com.persianlearning.dto.Chapter("ch-1", "Chapter"));
            store.failNextSubmission();
            RemoteServiceException failed = assertThrows(RemoteServiceException.class,
                    () -> restarted.lookup().submitExercise(new ExerciseSubmissionDTO("ch-1")));

            // Assert
            assertTrue(lost.getMessage() != null);
            assertEquals("A server data error occurred. Please try again.", failed.getMessage());
            assertFalse(failed.getMessage().contains("password"));
        } finally {
            restarted.stop();
        }
    }

    private static ChapterDTO findTitle(List<ChapterDTO> chapters, String title) {
        for (ChapterDTO chapter : chapters) {
            if (title.equals(chapter.getTitle())) {
                return chapter;
            }
        }
        throw new AssertionError("Chapter was not returned by the remote server: " + title);
    }

    private static ChapterDTO roundTrip(ChapterDTO chapter) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ObjectOutputStream output = new ObjectOutputStream(bytes);
        output.writeObject(chapter);
        output.close();
        ObjectInputStream input = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()));
        return (ChapterDTO) input.readObject();
    }

    private static int freeClosedPort() throws Exception {
        java.net.ServerSocket socket = new java.net.ServerSocket(0);
        int port = socket.getLocalPort();
        socket.close();
        return port;
    }

    private static final class FailingStore extends InMemoryDALFacade {
        private boolean failSubmit;

        void failNextSubmission() {
            failSubmit = true;
        }

        @Override
        public List<Question> loadConfiguredQuestionsForAttempt(String chapterId) {
            if (failSubmit) {
                failSubmit = false;
                throw new DataAccessException("stored query failed", null);
            }
            return super.loadConfiguredQuestionsForAttempt(chapterId);
        }
    }
}
