package com.persianlearning.presentation.view;

import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.client.ClientConfig;
import com.persianlearning.client.RmiClientGateway;
import java.util.concurrent.atomic.AtomicInteger;
import com.persianlearning.dto.*;
import com.persianlearning.server.BusinessFacadeRmiService;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static com.persianlearning.presentation.view.NavigationTestSupport.onEdt;
import static org.junit.jupiter.api.Assertions.*;

class RemoteLearnerAttemptTest {
    @TempDir Path directory;

    @Test void nextAndPreviousKeepAllFiveAnswerTypesAfterServerDisconnects() throws Exception {
        AtomicInteger loads = new AtomicInteger();
        BusinessFacade delegate = new BusinessFacade(null, null, null, null) {
            @Override public List<Chapter> getLearnerChapters() {
                return Collections.singletonList(new Chapter("a", "Chapter A"));
            }
            @Override public List<ChapterComponent> getLearnerChapterComponents(String id) { return Collections.emptyList(); }
            @Override public List<GlossaryEntry> getLearnerChapterGlossary(String id) { return Collections.emptyList(); }
            @Override public boolean canAttemptExercise(String id) { return true; }
            @Override public ExercisePresentationDTO getExercisePresentation(String id) {
                int request = loads.incrementAndGet();
                List<ExerciseQuestionDTO> questions = new ArrayList<>();
                for (ExerciseType type : ExerciseType.values()) {
                    questions.add(new ExerciseQuestionDTO(type.name(), id, type, type.name(), questions.size() + 1));
                }
                questions.get(0).setMcqChoices(Arrays.asList(new McqChoiceDTO("x","First",1), new McqChoiceDTO("y","Second",2)));
                questions.get(1).setMatchingLeftItems(Arrays.asList("Left A", "Left B"));
                questions.get(1).setMatchingRightChoices(Arrays.asList("Right B", "Right A"));
                questions.get(2).setIncompleteSentence("Incomplete sentence");
                if (request > 1) questions.get(3).setSourceText("Source");
                return new ExercisePresentationDTO(id, "Chapter A", questions);
            }
        };
        int port;
        try (ServerSocket socket = new ServerSocket(0)) { port = socket.getLocalPort(); }
        Registry registry = LocateRegistry.createRegistry(port);
        BusinessFacadeRmiService service = new BusinessFacadeRmiService(delegate, 0, false);
        LearnerChapterView reader = onEdt(LearnerChapterView::new);
        ExerciseAttemptView exercise = onEdt(ExerciseAttemptView::new);
        try {
            registry.rebind("Reader", service);
            Path config = directory.resolve("client.properties");
            Files.write(config, Arrays.asList("rmi.registry.port=" + port, "rmi.service.name=Reader"), StandardCharsets.UTF_8);
            RmiClientGateway gateway = new RmiClientGateway(ClientConfig.load(config));
            onEdt(() -> { reader.openRemoteLibrary(gateway, exercise); return null; });
            await(() -> reader.getChaptersModel().size() == 1);
            onEdt(() -> { reader.getChaptersList().setSelectedIndex(0); return null; });
            await(() -> reader.getProceedButton().isEnabled());
            onEdt(() -> { reader.getProceedButton().doClick(0); return null; });
            await(() -> reader.getProceedButton().isEnabled() && reader.getExerciseStatusLabel().getText().contains("دوبارہ"));
            assertNull(onEdt(exercise::getCurrentQuestions));
            assertEquals(0, (int) onEdt(() -> reader.getChaptersList().getSelectedIndex()));
            assertEquals(1, loads.get());
            onEdt(() -> { reader.getProceedButton().doClick(0); return null; });
            await(() -> exercise.getCurrentQuestions() != null && exercise.getCurrentQuestions().size() == 5);
            assertEquals(2, loads.get());
            UnicastRemoteObject.unexportObject(service, true);
            onEdt(() -> {
                exercise.getMcqOption(1).doClick(0);
                exercise.getNextButton().doClick(0);
                exercise.getMatchingCombo(0).setSelectedItem("Right A");
                exercise.getNextButton().doClick(0);
                assertEquals("Incomplete sentence", exercise.getIncompleteSentenceArea().getText());
                exercise.getCompletionTextField().setText("سلام");
                exercise.getNextButton().doClick(0);
                assertEquals("Source", exercise.getTranslationSourceArea().getText());
                exercise.getTranslationTextField().setText("ترجمہ");
                exercise.getNextButton().doClick(0);
                exercise.getTypingTextField().setText("فارسی");

                exercise.getPrevButton().doClick(0);
                assertEquals("ترجمہ", exercise.getTranslationTextField().getText());
                exercise.getTranslationTextField().setText("");
                exercise.getPrevButton().doClick(0);
                assertEquals("سلام", exercise.getCompletionTextField().getText());
                exercise.getPrevButton().doClick(0);
                assertEquals("Right A", exercise.getMatchingCombo(0).getSelectedItem());
                assertEquals("", exercise.getMatchingCombo(1).getSelectedItem());
                exercise.getPrevButton().doClick(0);
                assertTrue(exercise.getMcqOption(1).isSelected());
                assertFalse(exercise.getPrevButton().isEnabled());
                for (int i = 0; i < 3; i++) exercise.getNextButton().doClick(0);
                assertEquals("", exercise.getTranslationTextField().getText());
                exercise.getNextButton().doClick(0);
                assertEquals("فارسی", exercise.getTypingTextField().getText());
                assertFalse(exercise.getNextButton().isEnabled());
                return null;
            });
        } finally {
            onEdt(() -> { reader.setVisible(false); exercise.setVisible(false); return null; });
            try { UnicastRemoteObject.unexportObject(service, true); } catch (java.rmi.NoSuchObjectException ignored) {}
            UnicastRemoteObject.unexportObject(registry, true);
        }
    }

    @Test void uncertainSubmissionKeepsDraftAndReconnectRequiresFreshConfirmation() throws Exception {
        AtomicInteger submissions = new AtomicInteger();
        AtomicInteger confirmations = new AtomicInteger();
        BusinessFacade delegate = new BusinessFacade(null, null, null, null) {
            @Override public List<Chapter> getLearnerChapters() {
                return Collections.singletonList(new Chapter("a", "Chapter A"));
            }
            @Override public List<ChapterComponent> getLearnerChapterComponents(String id) { return Collections.emptyList(); }
            @Override public List<GlossaryEntry> getLearnerChapterGlossary(String id) { return Collections.emptyList(); }
            @Override public boolean canAttemptExercise(String id) { return true; }
            @Override public ExercisePresentationDTO getExercisePresentation(String id) {
                ExerciseQuestionDTO translation = new ExerciseQuestionDTO("q1", id, ExerciseType.TRANSLATION, "Translate", 1);
                translation.setSourceText("Source");
                return new ExercisePresentationDTO(id, "Chapter A", Arrays.asList(translation,
                        new ExerciseQuestionDTO("q2", id, ExerciseType.PERSIAN_TYPING, "Type", 2)));
            }
        };
        int port;
        try (ServerSocket socket = new ServerSocket(0)) { port = socket.getLocalPort(); }
        Registry registry = LocateRegistry.createRegistry(port);
        BusinessFacadeRmiService service = new BusinessFacadeRmiService(delegate, 0, false) {
            @Override public ExerciseResultDTO submitExercise(ExerciseSubmissionDTO submission) throws java.rmi.RemoteException {
                int call = submissions.incrementAndGet();
                if (call == 1) throw new java.rmi.RemoteException("Simulated lost reply");
                String text = submission.getResponse("q1").getTypedAnswer();
                return new ExerciseResultDTO(submission.getChapterId(), "Server result", call == 3 ? Double.NaN : 50.0, 2, 1, 1, Arrays.asList(
                        new QuestionResultDTO("q1", ExerciseType.TRANSLATION, "Translate", 1, text, text, 100, QuestionStatus.CORRECT, null),
                        new QuestionResultDTO(call == 2 ? "another-question" : "q2", ExerciseType.PERSIAN_TYPING, "Type", 2, "", "word", 0, QuestionStatus.UNANSWERED, null)));
            }
        };
        LearnerChapterView reader = onEdt(LearnerChapterView::new);
        ExerciseResultView results = onEdt(ExerciseResultView::new);
        ExerciseAttemptView exercise = onEdt(() -> new ExerciseAttemptView() {
            @Override int showSubmissionConfirmation(String message, int type) {
                assertEquals(javax.swing.JOptionPane.WARNING_MESSAGE, type);
                return confirmations.incrementAndGet() == 1 ? javax.swing.JOptionPane.NO_OPTION : javax.swing.JOptionPane.YES_OPTION;
            }
        });
        try {
            registry.rebind("Submit", service);
            Path config = directory.resolve("client.properties");
            Files.write(config, Arrays.asList("rmi.registry.port=" + port, "rmi.service.name=Submit"), StandardCharsets.UTF_8);
            RmiClientGateway gateway = new RmiClientGateway(ClientConfig.load(config));
            onEdt(() -> { reader.openRemoteLibrary(gateway, exercise, results); return null; });
            await(() -> reader.getChaptersModel().size() == 1);
            onEdt(() -> { reader.getChaptersList().setSelectedIndex(0); return null; });
            await(() -> reader.getProceedButton().isEnabled());
            onEdt(() -> { reader.getProceedButton().doClick(0); return null; });
            await(() -> exercise.getCurrentQuestions() != null);
            onEdt(() -> {
                exercise.getTranslationTextField().setText("My answer");
                exercise.getSubmitButton().doClick(0);
                assertEquals(0, submissions.get());
                exercise.getSubmitButton().doClick(0);
                assertFalse(exercise.getSubmitButton().isEnabled());
                return null;
            });
            await(() -> exercise.getSubmitButton().isEnabled() && submissions.get() == 1);
            onEdt(() -> {
                String unknown = exercise.getStatusLabel().getText();
                assertTrue(unknown.contains("تصدیق"));
                exercise.getNextButton().doClick(0);
                exercise.getPrevButton().doClick(0);
                exercise.getSubmitButton().doClick(0);
                assertEquals(unknown, exercise.getStatusLabel().getText());
                assertEquals(1, submissions.get());
                return null;
            });
            javax.swing.JButton reconnect = onEdt(() -> NavigationTestSupport.named(
                    exercise.getSubmitButton().getParent().getParent(), "connection.reconnect", javax.swing.JButton.class));
            onEdt(() -> { assertEquals("My answer", exercise.getTranslationTextField().getText()); reconnect.doClick(0); return null; });
            // The connection panel reports Connected only after its version handshake.
            await(() -> "Connected".equals(((javax.swing.JLabel) reconnect.getParent().getComponent(0)).getText()));
            assertEquals(1, submissions.get());
            onEdt(() -> { exercise.getSubmitButton().doClick(0); return null; });
            await(() -> exercise.getSubmitButton().isEnabled() && submissions.get() == 2);
            assertEquals(0, (int) onEdt(() -> results.getResultsModel().getRowCount()));
            assertEquals("My answer", onEdt(() -> exercise.getTranslationTextField().getText()));
            onEdt(() -> { exercise.getSubmitButton().doClick(0); return null; });
            await(() -> exercise.getSubmitButton().isEnabled() && submissions.get() == 3);
            assertEquals(0, (int) onEdt(() -> results.getResultsModel().getRowCount()));
            assertEquals("My answer", onEdt(() -> exercise.getTranslationTextField().getText()));
            onEdt(() -> { exercise.getSubmitButton().doClick(0); return null; });
            await(() -> results.getResultsModel().getRowCount() == 2);
            assertEquals("Server result", onEdt(results::getChapterTitle));
            assertEquals("My answer", onEdt(() -> results.getLearnerAnswerArea().getText()));
            assertEquals(4, submissions.get());
        } finally {
            onEdt(() -> { reader.setVisible(false); exercise.setVisible(false); results.setVisible(false); return null; });
            UnicastRemoteObject.unexportObject(service, true);
            UnicastRemoteObject.unexportObject(registry, true);
        }
    }

    private void await(BooleanSupplier condition) throws Exception {
        long deadline = System.nanoTime()+TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime()<deadline) {
            if (onEdt(condition::getAsBoolean)) return;
            Thread.sleep(20);
        }
        fail("Reader did not reach the expected state");
    }
}
