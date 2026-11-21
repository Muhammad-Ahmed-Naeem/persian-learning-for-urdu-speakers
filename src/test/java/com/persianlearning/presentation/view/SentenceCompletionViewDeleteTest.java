package com.persianlearning.presentation.view;

import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.model.ExerciseType;
import com.persianlearning.model.SentenceCompletionQuestion;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.sql.SQLException;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

class SentenceCompletionViewDeleteTest {

    private static final String CHAPTER_ID = "chapter-1";
    private static final String QUESTION_ID = "question-1";
    private static final String SENTENCE = "من ___ می‌خورم.";
    private static final String MODEL = "نان";
    private static final String WARNING = "Model completion: نان\nSaved alternatives:\n- برنج\n- سیب";

    private final DeleteFacade facade = new DeleteFacade();
    private TestView view;

    @BeforeEach
    void openChapter() throws Exception {
        view = onEdt(() -> {
            TestView screen = new TestView();
            screen.setBusinessFacade(facade);
            screen.openForChapter(CHAPTER_ID, "کھانا");
            return screen;
        });
        await(() -> questionList().getModel().getSize() == 1);
    }

    @AfterEach
    void closeView() throws Exception {
        facade.releaseWarning.countDown();
        onEdt(() -> {
            view.setVisible(false);
            return null;
        });
    }

    @Test
    void cancelledConfirmationKeepsTheSelectedQuestionAndShowsItsSavedAnswers() throws Exception {
        assertFalse(onEdt(() -> component("delete", JButton.class).isEnabled()));
        selectQuestion();
        pressDelete();
        await(() -> status().equals("Deletion cancelled."));

        assertEquals(WARNING, view.shownWarning);
        assertTrue(view.confirmationOnEventThread);
        assertEquals(1, facade.warningCalls.get());
        assertEquals(0, facade.deleteCalls.get());
        assertEquals(1, facade.listReads.get());
        assertEquals(MODEL, onEdt(() -> component("modelAnswer", JTextArea.class).getText()));
        assertTrue(onEdt(() -> component("delete", JButton.class).isEnabled()));
    }

    @Test
    void confirmedDeletionUsesTheSelectedIdAndReloadsTheChapter() throws Exception {
        view.confirmDeletion = true;
        selectQuestion();
        pressDelete();
        await(() -> status().equals("Question deleted."));

        assertEquals(QUESTION_ID, facade.warningId);
        assertEquals(QUESTION_ID, facade.deletedId);
        assertTrue(facade.receivedConfirmation);
        assertFalse(facade.workOnEventThread);
        assertEquals(1, facade.deleteCalls.get());
        assertEquals(2, facade.listReads.get());
        assertEquals(0, onEdt(() -> questionList().getModel().getSize()).intValue());
        assertFalse(onEdt(() -> component("delete", JButton.class).isEnabled()));
    }

    @Test
    void aWarningReadFailureStopsBeforeConfirmationOrDeletion() throws Exception {
        facade.warningFailure = new DataAccessException("Could not load the question.", new SQLException("Test cause"));
        selectQuestion();
        pressDelete();
        await(() -> status().startsWith("Could not load deletion details."));

        assertEquals(0, view.confirmationCalls);
        assertEquals(0, facade.deleteCalls.get());
        assertEquals(1, onEdt(() -> questionList().getModel().getSize()).intValue());
    }

    @Test
    void aRejectedDeletionKeepsTheSelectionAndDisplaysTheBusinessError() throws Exception {
        view.confirmDeletion = true;
        facade.deleteResult = ValidationResult.error("general", "Could not confirm the deletion.");
        selectQuestion();
        pressDelete();
        await(() -> status().equals("Could not confirm the deletion."));

        assertEquals(1, facade.deleteCalls.get());
        assertEquals(1, facade.listReads.get());
        assertEquals(MODEL, onEdt(() -> component("modelAnswer", JTextArea.class).getText()));
        assertTrue(onEdt(() -> component("delete", JButton.class).isEnabled()));
    }

    @Test
    void aFailedReloadAfterDeletionStillReportsThatDeletionSucceeded() throws Exception {
        view.confirmDeletion = true;
        facade.failReloadAfterDelete = true;
        selectQuestion();
        pressDelete();
        await(() -> status().equals("Question deleted. Select Reload to refresh the list."));

        assertEquals(1, facade.deleteCalls.get());
        assertEquals(2, facade.listReads.get());
    }

    @Test
    void preventsMultipleConfirmationRequestsWhileTheWarningLoads() throws Exception {
        facade.blockWarning = true;
        selectQuestion();
        pressDelete();
        try {
            assertTrue(facade.warningStarted.await(5, TimeUnit.SECONDS));
            assertFalse(onEdt(() -> component("delete", JButton.class).isEnabled()));
            assertFalse(onEdt(() -> component("back", JButton.class).isEnabled()));
            pressDelete();
            assertEquals(1, facade.warningCalls.get());
        } finally {
            facade.releaseWarning.countDown();
        }

        await(() -> status().equals("Deletion cancelled."));
        assertEquals(1, view.confirmationCalls);
        assertEquals(0, facade.deleteCalls.get());
    }

    private void selectQuestion() throws Exception {
        onEdt(() -> {
            questionList().setSelectedIndex(0);
            return null;
        });
        await(() -> component("delete", JButton.class).isEnabled());
    }

    private void pressDelete() throws Exception {
        click(view.getContentPanel(), "sentenceCompletion.delete");
    }

    private JList<?> questionList() {
        return component("questions", JList.class);
    }

    private String status() {
        return component("status", JLabel.class).getText();
    }

    private <T extends Component> T component(String name, Class<T> type) {
        return named(view.getContentPanel(), "sentenceCompletion." + name, type);
    }

    private void await(Callable<Boolean> condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(6);
        while (!onEdt(condition)) {
            if (System.nanoTime() >= deadline) {
                throw new AssertionError("Timed out waiting for the view. Status: " + onEdt(this::status));
            }
            Thread.sleep(10);
        }
    }

    private static class TestView extends SentenceCompletionView {
        private volatile boolean confirmDeletion;
        private volatile boolean confirmationOnEventThread;
        private volatile String shownWarning;
        private volatile int confirmationCalls;

        @Override
        protected boolean confirmQuestionDeletion(String warning) {
            shownWarning = warning;
            confirmationOnEventThread = SwingUtilities.isEventDispatchThread();
            confirmationCalls++;
            return confirmDeletion;
        }
    }

    private static class DeleteFacade extends BusinessFacade {
        private final AtomicInteger listReads = new AtomicInteger();
        private final AtomicInteger warningCalls = new AtomicInteger();
        private final AtomicInteger deleteCalls = new AtomicInteger();
        private final CountDownLatch warningStarted = new CountDownLatch(1);
        private final CountDownLatch releaseWarning = new CountDownLatch(1);
        private volatile RuntimeException warningFailure;
        private volatile ValidationResult deleteResult = ValidationResult.ok();
        private volatile String warningId;
        private volatile String deletedId;
        private volatile boolean receivedConfirmation;
        private volatile boolean workOnEventThread;
        private volatile boolean deleted;
        private volatile boolean blockWarning;
        private volatile boolean failReloadAfterDelete;

        private DeleteFacade() {
            super(null, null, null, null);
        }

        @Override
        public List<QuestionDTO> getSentenceCompletionQuestions(String chapterId) {
            listReads.incrementAndGet();
            if (deleted) {
                if (failReloadAfterDelete) {
                    throw new DataAccessException("Could not reload questions.", new SQLException("Test cause"));
                }
                return Collections.emptyList();
            }
            QuestionDTO question = new QuestionDTO(QUESTION_ID, chapterId, ExerciseType.SENTENCE_COMPLETION,
                    "جملہ مکمل کریں", 1);
            question.setIncompleteSentence(SENTENCE);
            return Collections.singletonList(question);
        }

        @Override
        public SentenceCompletionQuestion getSentenceCompletionQuestion(String questionId) {
            return new SentenceCompletionQuestion(questionId, CHAPTER_ID, "جملہ مکمل کریں", 1, SENTENCE, MODEL);
        }

        @Override
        public String getSentenceCompletionDeleteWarning(String questionId) {
            recordWorkerThread();
            warningId = questionId;
            warningCalls.incrementAndGet();
            warningStarted.countDown();
            if (blockWarning) {
                try {
                    if (!releaseWarning.await(5, TimeUnit.SECONDS)) {
                        throw new AssertionError("The test did not release the warning.");
                    }
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError(interrupted);
                }
            }
            if (warningFailure != null) {
                throw warningFailure;
            }
            return WARNING;
        }

        @Override
        public ValidationResult deleteSentenceCompletion(String questionId, boolean confirmed) {
            recordWorkerThread();
            deleteCalls.incrementAndGet();
            deletedId = questionId;
            receivedConfirmation = confirmed;
            if (deleteResult.isValid()) {
                deleted = true;
            }
            return deleteResult;
        }

        private void recordWorkerThread() {
            if (SwingUtilities.isEventDispatchThread()) {
                workOnEventThread = true;
            }
        }
    }
}
