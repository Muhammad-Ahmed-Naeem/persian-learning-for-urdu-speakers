package com.persianlearning.presentation.view;

import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.model.AlternativeCompletion;
import com.persianlearning.model.ExerciseType;
import com.persianlearning.model.SentenceCompletionQuestion;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static com.persianlearning.presentation.view.NavigationTestSupport.click;
import static com.persianlearning.presentation.view.NavigationTestSupport.named;
import static com.persianlearning.presentation.view.NavigationTestSupport.onEdt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SentenceCompletionViewSaveTest {

    private static final String CHAPTER = "chapter-1";
    private static final String QUESTION = "question-1";
    private static final String PROMPT = "جملہ مکمل کریں";
    private static final String SENTENCE = "من ___ می‌خورم.";
    private static final String MODEL = "نان";

    private final SaveFacade facade = new SaveFacade();
    private TestView view;

    @BeforeEach
    void openChapter() throws Exception {
        view = onEdt(() -> {
            TestView screen = new TestView();
            screen.setBusinessFacade(facade);
            screen.openForChapter(CHAPTER, "کھانا");
            return screen;
        });
        await(() -> questions().getModel().getSize() == 1);
    }

    @AfterEach
    void closeView() throws Exception {
        facade.allowSave.countDown();
        onEdt(() -> {
            view.setVisible(false);
            return null;
        });
    }

    @Test
    void createsAQuestionWithAlternativesInTheDisplayedOrder() throws Exception {
        press("new");
        enterQuestion();
        addAlternative("برنج");
        addAlternative("سیب");
        selectAlternative(1);
        press("editor.moveAlternativeUp");
        press("editor.save");
        await(() -> pageStatus().equals("Question created."));

        SavedForm saved = facade.lastSave;
        assertEquals(CHAPTER, saved.chapterId);
        assertNull(saved.questionId);
        assertEquals(PROMPT, saved.prompt);
        assertEquals(SENTENCE, saved.sentence);
        assertEquals(MODEL, saved.modelAnswer);
        assertEquals("سیب", saved.alternatives.get(0).getAlternativeText());
        assertEquals(1, saved.alternatives.get(0).getOrderIndex());
        assertEquals("برنج", saved.alternatives.get(1).getAlternativeText());
        assertEquals(2, saved.alternatives.get(1).getOrderIndex());
        assertFalse(saved.onEventThread);
        assertEquals(2, facade.listReads.get());
    }

    @Test
    void editsExistingAnswersAndConfirmsRemovalBeforeSubmitting() throws Exception {
        openExistingEditor();
        assertEquals(SENTENCE, onEdt(() -> area("editor.sentence").getText()));
        selectAlternative(0);
        setAlternative("برنج ایرانی");
        press("editor.updateAlternative");

        selectAlternative(1);
        press("editor.removeAlternative");
        assertEquals("سیب", view.removalRequested);
        assertEquals(2, onEdt(() -> alternatives().getModel().getSize()).intValue());

        view.allowRemoval = true;
        press("editor.removeAlternative");
        assertEquals(1, onEdt(() -> alternatives().getModel().getSize()).intValue());

        press("editor.save");
        await(() -> pageStatus().equals("Question updated."));

        SavedForm saved = facade.lastSave;
        assertEquals(QUESTION, saved.questionId);
        assertEquals(1, saved.alternatives.size());
        assertEquals("برنج ایرانی", saved.alternatives.get(0).getAlternativeText());
    }

    @Test
    void keepsDraftAndFieldMessageAfterValidationFails() throws Exception {
        facade.saveResult = ValidationResult.error("modelCompletion", "Enter the model completion.");
        press("new");
        enterQuestion();
        addAlternative("برنج");
        onEdt(() -> {
            area("editor.modelAnswer").setText("");
            return null;
        });

        press("editor.save");
        await(() -> editorStatus().equals("Model answer: Enter the model completion."));
        assertEquals(SENTENCE, onEdt(() -> area("editor.sentence").getText()));
        assertEquals("برنج", onEdt(() -> alternatives().getModel().getElementAt(0)));
        assertTrue(onEdt(() -> component("editor.save", JButton.class).isEnabled()));
        assertEquals(1, facade.listReads.get());
    }

    @Test
    void promptsToApplyTypedAlternativeBeforeSavingAndPreventsDuplicateSubmissions() throws Exception {
        facade.blockSave = true;
        press("new");
        enterQuestion();
        setAlternative("برنج");
        press("editor.save");

        assertTrue(onEdt(() -> editorStatus().startsWith("Select Add or Update")));
        assertEquals(0, facade.saveCalls.get());

        press("editor.addAlternative");
        press("editor.save");
        assertTrue(facade.saveEntered.await(5, TimeUnit.SECONDS));
        assertFalse(onEdt(() -> component("editor.save", JButton.class).isEnabled()));
        assertFalse(onEdt(() -> component("editor.cancel", JButton.class).isEnabled()));
        press("editor.save");
        assertEquals(1, facade.saveCalls.get());

        facade.allowSave.countDown();
        await(() -> pageStatus().equals("Question created."));
    }

    @Test
    void keepsDraftAfterThrownFailureAndReportsSaveEvenIfReloadFailsOnRetry() throws Exception {
        facade.failSave = true;
        press("new");
        enterQuestion();
        press("editor.save");
        await(() -> editorStatus().startsWith("Could not confirm the save."));
        assertEquals(MODEL, onEdt(() -> area("editor.modelAnswer").getText()));

        press("reload");
        await(() -> facade.listReads.get() == 2 && questions().getModel().getSize() == 1);
        assertEquals(MODEL, onEdt(() -> area("editor.modelAnswer").getText()));

        facade.failSave = false;
        facade.failReload = true;
        press("editor.save");

        await(() -> pageStatus().equals("Question created. Select Reload to refresh the list."));
        assertNotNull(facade.lastSave);
        assertTrue(facade.lastSave.alternatives.isEmpty());
    }

    @Test
    void cancellingTheEditorKeepsTheSavedDetailsAndDoesNotSubmitTheDraft() throws Exception {
        openExistingEditor();
        onEdt(() -> {
            area("editor.sentence").setText("A changed draft");
            return null;
        });
        press("editor.cancel");

        assertTrue(onEdt(() -> component("edit", JButton.class).isEnabled()));
        assertEquals(SENTENCE, onEdt(() -> area("sentence").getText()));
        assertEquals(0, facade.saveCalls.get());
    }

    private void openExistingEditor() throws Exception {
        onEdt(() -> {
            questions().setSelectedIndex(0);
            return null;
        });
        await(() -> component("edit", JButton.class).isEnabled());
        press("edit");
    }

    private void enterQuestion() throws Exception {
        onEdt(() -> {
            area("editor.prompt").setText(PROMPT);
            area("editor.sentence").setText(SENTENCE);
            area("editor.modelAnswer").setText(MODEL);
            return null;
        });
    }

    private void addAlternative(String text) throws Exception {
        setAlternative(text);
        press("editor.addAlternative");
    }

    private void selectAlternative(int index) throws Exception {
        onEdt(() -> {
            alternatives().setSelectedIndex(index);
            return null;
        });
    }

    private void setAlternative(String text) throws Exception {
        onEdt(() -> {
            component("editor.alternativeInput", JTextField.class).setText(text);
            return null;
        });
    }

    private void press(String name) throws Exception {
        click(view.getContentPanel(), "sentenceCompletion." + name);
    }

    private JTextArea area(String name) {
        return component(name, JTextArea.class);
    }

    private JList<?> questions() {
        return component("questions", JList.class);
    }

    private JList<?> alternatives() {
        return component("editor.alternatives", JList.class);
    }

    private String pageStatus() {
        return component("status", JLabel.class).getText();
    }

    private String editorStatus() {
        return area("editor.status").getText();
    }

    private <T extends Component> T component(String name, Class<T> type) {
        return named(view.getContentPanel(), "sentenceCompletion." + name, type);
    }

    private void await(Callable<Boolean> condition) throws Exception {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(6);
        while (!onEdt(condition)) {
            if (System.nanoTime() >= end) {
                throw new AssertionError("Timed out waiting for the view. Page: " + onEdt(this::pageStatus)
                        + ". Form: " + onEdt(this::editorStatus));
            }
            Thread.sleep(10);
        }
    }

    private static class TestView extends SentenceCompletionView {
        private volatile boolean allowRemoval;
        private volatile String removalRequested;

        @Override
        protected boolean confirmAlternativeRemoval(String answer) {
            removalRequested = answer;
            return allowRemoval;
        }
    }

    private static class SavedForm {
        private final String chapterId;
        private final String questionId;
        private final String prompt;
        private final String sentence;
        private final String modelAnswer;
        private final List<AlternativeCompletion> alternatives;
        private final boolean onEventThread;

        private SavedForm(String chapterId, String questionId, String prompt, String sentence, String modelAnswer,
                          List<AlternativeCompletion> alternatives) {
            this.chapterId = chapterId;
            this.questionId = questionId;
            this.prompt = prompt;
            this.sentence = sentence;
            this.modelAnswer = modelAnswer;
            this.alternatives = alternatives;
            this.onEventThread = SwingUtilities.isEventDispatchThread();
        }
    }

    private static class SaveFacade extends BusinessFacade {
        private final AtomicInteger listReads = new AtomicInteger();
        private final AtomicInteger saveCalls = new AtomicInteger();
        private final CountDownLatch saveEntered = new CountDownLatch(1);
        private final CountDownLatch allowSave = new CountDownLatch(1);
        private volatile ValidationResult saveResult = ValidationResult.ok();
        private volatile SavedForm lastSave;
        private volatile boolean blockSave;
        private volatile boolean failSave;
        private volatile boolean failReload;

        private SaveFacade() {
            super(null, null, null, null);
        }

        @Override
        public List<QuestionDTO> getSentenceCompletionQuestions(String chapterId) {
            listReads.incrementAndGet();
            if (failReload) {
                throw new DataAccessException("Could not load questions.", new SQLException("Test cause"));
            }
            QuestionDTO row = new QuestionDTO(QUESTION, chapterId, ExerciseType.SENTENCE_COMPLETION, PROMPT, 1);
            row.setIncompleteSentence(SENTENCE);
            return Collections.singletonList(row);
        }

        @Override
        public SentenceCompletionQuestion getSentenceCompletionQuestion(String questionId) {
            SentenceCompletionQuestion question =
                    new SentenceCompletionQuestion(questionId, CHAPTER, PROMPT, 1, SENTENCE, MODEL);
            question.setAlternatives(Arrays.asList(new AlternativeCompletion("alt-1", questionId, "برنج", 1),
                    new AlternativeCompletion("alt-2", questionId, "سیب", 2)));
            return question;
        }

        @Override
        public ValidationResult createSentenceCompletion(String chapterId, String prompt, String sentence,
                                                         String modelAnswer, List<AlternativeCompletion> alternatives) {
            return recordSave(new SavedForm(chapterId, null, prompt, sentence, modelAnswer, alternatives));
        }

        @Override
        public ValidationResult updateSentenceCompletion(String questionId, String prompt, String sentence,
                                                         String modelAnswer, List<AlternativeCompletion> alternatives) {
            return recordSave(new SavedForm(null, questionId, prompt, sentence, modelAnswer, alternatives));
        }

        private ValidationResult recordSave(SavedForm form) {
            saveCalls.incrementAndGet();
            lastSave = form;
            saveEntered.countDown();
            if (blockSave) {
                try {
                    if (!allowSave.await(5, TimeUnit.SECONDS)) {
                        throw new AssertionError("The test did not release the save.");
                    }
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError(interrupted);
                }
            }
            if (failSave) {
                throw new DataAccessException("Could not save.", new SQLException("Test cause"));
            }
            return saveResult;
        }
    }
}
