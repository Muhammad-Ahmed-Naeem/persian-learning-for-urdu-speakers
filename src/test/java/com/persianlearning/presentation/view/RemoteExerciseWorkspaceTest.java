package com.persianlearning.presentation.view;

import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.client.ClientConfig;
import com.persianlearning.client.RmiClientGateway;
import com.persianlearning.dto.*;
import com.persianlearning.server.BusinessFacadeRmiService;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.rmi.registry.*;
import java.rmi.server.UnicastRemoteObject;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import javax.swing.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static com.persianlearning.presentation.view.NavigationTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

class RemoteExerciseWorkspaceTest {
    @TempDir Path directory;
    private final AtomicInteger reads = new AtomicInteger();
    private final AtomicInteger writes = new AtomicInteger();
    private JPanel panel;


    @org.junit.jupiter.api.Test
    void failedMcqReadKeepsOnlyTheCurrentChaptersCachedQuestions() throws Exception {
        AtomicInteger listReads = new AtomicInteger();
        AtomicInteger optionReads = new AtomicInteger();
        List<McqOptionDTO> choices = Arrays.asList(new McqOptionDTO("1", "First", true, 1),
                new McqOptionDTO("2", "Second", false, 2));
        BusinessFacade facade = new BusinessFacade(null, null, null, null) {
            @Override public List<QuestionDTO> getMcqQuestions(String chapterId) {
                int read = listReads.incrementAndGet();
                if (read == 2 || read == 3) {
                    throw new com.persianlearning.dal.exception.DataAccessException("Temporary read failure", null);
                }
                QuestionDTO first = new QuestionDTO("q-" + chapterId, chapterId,
                        ExerciseType.MULTIPLE_CHOICE, "Prompt " + chapterId, 1);
                first.setOptions(choices);
                return Arrays.asList(first, new QuestionDTO("q-extra", chapterId,
                        ExerciseType.MULTIPLE_CHOICE, "Other prompt", 2));
            }
            @Override public List<McqOptionDTO> getMcqOptions(String id) {
                assertEquals("q-extra", id);
                if (optionReads.incrementAndGet() == 1) {
                    throw new com.persianlearning.dal.exception.DataAccessException("Options unavailable", null);
                }
                return choices;
            }
        };
        int port;
        try (ServerSocket socket = new ServerSocket(0)) { port = socket.getLocalPort(); }
        Registry registry = LocateRegistry.createRegistry(port);
        BusinessFacadeRmiService service = new BusinessFacadeRmiService(facade, 0, false);
        McqView view = onEdt(McqView::new);
        try {
            registry.rebind("McqRead", service);
            Path config = directory.resolve("client.properties");
            Files.write(config, Arrays.asList("rmi.registry.port=" + port, "rmi.service.name=McqRead"));
            RmiClientGateway gateway = new RmiClientGateway(ClientConfig.load(config));
            java.util.concurrent.CountDownLatch connected = new java.util.concurrent.CountDownLatch(1);
            onEdt(() -> {
                com.persianlearning.client.ConnectionStatusPanel connection =
                        new com.persianlearning.client.ConnectionStatusPanel(gateway, connected::countDown);
                view.setBusinessFacade(new com.persianlearning.client.RmiExerciseAuthoringFacade(
                        connection.getTasks(), busy -> {}, message -> {}));
                connection.connect();
                return null;
            });
            assertTrue(connected.await(5, TimeUnit.SECONDS));
            onEdt(() -> {
                view.openForChapter("a", "Chapter A");
                JPanel editor = view.getContentPanel();
                JTable table = named(editor, "mcq.questions", JTable.class);
                JLabel notice = named(editor, "mcq.listStatus", JLabel.class);
                JTextArea draft = named(editor, "mcq.prompt", JTextArea.class);
                assertEquals("Prompt a", table.getValueAt(0, 1));
                draft.setText("Unsaved prompt");
                view.loadQuestions();
                assertTrue(notice.isVisible());
                assertTrue(notice.getText().contains("out of date"));
                assertEquals("Prompt a", table.getValueAt(0, 1));
                assertEquals("Unsaved prompt", draft.getText());
                view.openForChapter("b", "Chapter B");
                assertEquals(0, table.getRowCount());
                assertTrue(notice.isVisible());
                assertTrue(notice.getText().contains("Could not load"));
                view.loadQuestions();
                assertFalse(notice.isVisible());
                assertEquals("Prompt b", table.getValueAt(0, 1));
                table.setRowSelectionInterval(0, 0);
                assertEquals(0, optionReads.get());
                JTextField option = named(editor, "mcq.option.1", JTextField.class);
                assertEquals("First", option.getText());
                draft.setText("Edited prompt");
                option.setText("Edited option");
                table.setRowSelectionInterval(1, 1);
                assertEquals(0, table.getSelectedRow());
                assertEquals("Edited prompt", draft.getText());
                assertEquals("Edited option", option.getText());
                assertTrue(view.hasUnsavedChanges());
                table.setRowSelectionInterval(1, 1);
                assertEquals(1, table.getSelectedRow());
                assertEquals("Other prompt", draft.getText());
                assertEquals("First", option.getText());
                assertEquals(2, optionReads.get());
                return null;
            });
        } finally {
            onEdt(() -> { view.setVisible(false); return null; });
            UnicastRemoteObject.unexportObject(service, true);
            UnicastRemoteObject.unexportObject(registry, true);
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5})
    void questionDraftSurvivesRejectionAndSuccessReloadsListOnce(int tab) throws Exception {
        AtomicInteger settingsReads = new AtomicInteger();
        AtomicInteger settingsWrites = new AtomicInteger();
        BusinessFacade facade = new BusinessFacade(null, null, null, null) {
            public List<ChapterDTO> getAllChapters() {
                return Collections.singletonList(new ChapterDTO("a", "Chapter A"));
            }
            public List<ExerciseType> getConfiguredExerciseTypes(String id) {
                if (settingsReads.incrementAndGet() == 1) {
                    throw new com.persianlearning.dal.exception.DataAccessException("Settings read failed", null);
                }
                return Arrays.asList(ExerciseType.values());
            }
            public ValidationResult saveConfiguredExerciseTypes(String id, List<ExerciseType> types) {
                settingsWrites.incrementAndGet();
                return ValidationResult.ok();
            }
            public List<GlossaryEntryDTO> getGlossaryEntryDTOs(String id) { return Collections.emptyList(); }

            ValidationResult save(String chapter, String prompt) {
                assertEquals("a", chapter);
                assertEquals("Draft prompt", prompt);
                int call = writes.incrementAndGet();
                if (call == 1) return ValidationResult.error("prompt", "Rejected");
                if (call == 2) throw new com.persianlearning.contract.ConcurrencyConflictException("Newer revision");
                return ValidationResult.ok();
            }
            List<QuestionDTO> questions() {
                reads.incrementAndGet();
                return Collections.emptyList();
            }
            @Override public List<QuestionDTO> getMcqQuestions(String id) { return questions(); }
            @Override public ValidationResult createMcq(String id, String prompt, List<McqOption> options) {
                assertEquals("Choice", options.get(0).getOptionText());
                return save(id, prompt);
            }
            @Override public List<QuestionDTO> getMatchingQuestions(String id) { return questions(); }
            @Override public ValidationResult createMatchingQuestion(String id, String prompt, List<MatchingPair> pairs) {
                assertEquals("Word", pairs.get(0).getLeftItem());
                assertEquals("Meaning", pairs.get(0).getRightItem());
                return save(id, prompt);
            }
            @Override public List<QuestionDTO> getSentenceCompletionQuestions(String id) { return questions(); }
            @Override public ValidationResult createSentenceCompletion(String id, String prompt, String sentence, String model, List<AlternativeCompletion> alternatives) {
                assertEquals("Sentence", sentence);
                assertEquals("Answer", model);
                assertEquals("Other", alternatives.get(0).getAlternativeText());
                return save(id, prompt);
            }
            @Override public List<QuestionDTO> getTranslationQuestions(String id) { return questions(); }
            @Override public ValidationResult createTranslationQuestion(String id, String prompt, String source, String model, List<AlternativeTranslation> alternatives) {
                assertEquals("Source", source);
                assertEquals("Answer", model);
                assertEquals("Other", alternatives.get(0).getAlternativeText());
                return save(id, prompt);
            }
            @Override public List<QuestionDTO> getPersianTypingQuestions(String id) { return questions(); }
            @Override public ValidationResult createPersianTypingQuestion(String id, String prompt, String model, List<AlternativePersianTyping> alternatives) {
                assertEquals("Answer", model);
                assertEquals("Other", alternatives.get(0).getAlternativeText());
                return save(id, prompt);
            }
        };
        int port;
        try (ServerSocket socket = new ServerSocket(0)) { port = socket.getLocalPort(); }
        Registry registry = LocateRegistry.createRegistry(port);
        BusinessFacadeRmiService service = new BusinessFacadeRmiService(facade, 0, false);
        ChapterView view = onEdt(ChapterView::new);
        try {
            registry.rebind("AdminTest", service);
            Path config = directory.resolve("client.properties");
            Files.write(config, Arrays.asList("rmi.registry.port=" + port, "rmi.service.name=AdminTest"));
            RmiClientGateway gateway = new RmiClientGateway(ClientConfig.load(config));
            onEdt(() -> {
                panel = view.getChapterPanel();
                view.openRemoteWorkspace(gateway);
                return null;
            });
            await(() -> list("chapter.list").getModel().getSize() == 1);

            onEdt(() -> {
                list("chapter.list").setSelectedIndex(0);
                named(panel, "chapter.tabs", JTabbedPane.class).setSelectedIndex(4);
                JTabbedPane exerciseTabs = named(panel, "exercises.tabs", JTabbedPane.class);
                assertFalse(exerciseTabs.isEnabledAt(tab));
                assertTrue(button("exercises.retryConfiguration").isVisible());
                assertFalse(button("exercises.saveConfiguration").isEnabled());
                button("exercises.saveConfiguration").doClick(0);
                button("exercises.retryConfiguration").doClick(0);
                assertEquals(2, settingsReads.get());
                assertEquals(0, settingsWrites.get());
                assertTrue(button("exercises.saveConfiguration").isEnabled());
                assertTrue(exerciseTabs.isEnabledAt(tab));
                exerciseTabs.setSelectedIndex(tab);
                return null;
            });
            await(() -> reads.get() == 1);
            String prefix = new String[]{"mcq", "matching", "sentenceCompletion.editor", "translation", "typing"}[tab - 1];
            if (tab == 3) click(panel, "sentenceCompletion.new");
            javax.swing.text.JTextComponent prompt = onEdt(() -> named(panel, prefix + ".prompt", javax.swing.text.JTextComponent.class));
            onEdt(() -> {
                prompt.setText("Draft prompt");
                switch (tab) {
                    case 1: fill("mcq.option.1", "Choice"); break;
                    case 2:
                        fill("matching.left", "Word");
                        fill("matching.right", "Meaning");
                        button("matching.addPair").doClick(0);
                        break;
                    case 3:
                        fill(prefix + ".sentence", "Sentence");
                        fill(prefix + ".modelAnswer", "Answer");
                        fill(prefix + ".alternativeInput", "Other");
                        button(prefix + ".addAlternative").doClick(0);
                        break;
                    case 4:
                        fill("translation.source", "Source");
                        // Translation and typing share the same model-answer and alternative controls.
                    case 5:
                        fill(prefix + ".model", "Answer");
                        fill(prefix + ".alternative", "Other");
                        button(prefix + ".addAlternative").doClick(0);
                        break;
                }
                return null;
            });
            click(panel, prefix + ".save");
            await(() -> writes.get() == 1 && button(prefix + ".save").isEnabled());
            assertEquals("Draft prompt", onEdt(prompt::getText));
            assertEquals(1, reads.get(), "Failed save must leave the question list alone");
            click(panel, prefix + ".save");
            await(() -> reads.get() == 2);
            assertEquals(2, writes.get());
            assertEquals("Draft prompt", onEdt(prompt::getText));
            click(panel, prefix + ".save");
            await(() -> reads.get() == 3);
            assertEquals(3, writes.get());
            assertEquals(3, reads.get(), "Initial load, conflict refresh and successful save refresh");
        } finally {
            onEdt(() -> { view.setVisible(false); return null; });
            UnicastRemoteObject.unexportObject(service, true);
            UnicastRemoteObject.unexportObject(registry, true);
        }
    }

    private void fill(String name, String value) {
        named(panel, name, javax.swing.text.JTextComponent.class).setText(value);
    }

    private JList<?> list(String name) { return named(panel, name, JList.class); }
    private JButton button(String name) { return named(panel, name, JButton.class); }
    private String status() { return named(panel, "admin.remoteStatus", JLabel.class).getText(); }

    private void await(BooleanSupplier ready) throws Exception {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < end) {
            if (onEdt(ready::getAsBoolean)) return;
            Thread.sleep(15);
        }
        fail("Timed out waiting for admin workspace. Status: " + onEdt(this::status));
    }
}
