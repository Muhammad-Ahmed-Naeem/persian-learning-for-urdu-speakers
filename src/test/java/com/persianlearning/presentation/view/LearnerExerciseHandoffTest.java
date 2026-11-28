package com.persianlearning.presentation.view;

import com.persianlearning.business.bo.LearnerChapterBO;
import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.Chapter;
import com.persianlearning.stubs.InMemoryDALFacade;

import java.beans.PropertyChangeListener;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.persianlearning.presentation.view.NavigationTestSupport.onEdt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LearnerExerciseHandoffTest {
    private static final String SELECT_CHAPTER = "براہ کرم مطالعہ کے لیے سبق منتخب کریں";
    private static final String EXERCISE_UNAVAILABLE = "اس سبق کی مشق ابھی دستیاب نہیں ہے۔";
    private static final String EXERCISE_ERROR = "مشق کی دستیابی معلوم نہیں ہو سکی۔ دوبارہ کوشش کریں۔";
    private static final String ELIGIBLE_TITLE = "سبق اول";

    private final ExerciseStorage storage = new ExerciseStorage();
    private LearnerChapterView view;
    private int handoffs;
    private String passedChapterId;
    private String passedChapterTitle;

    @BeforeEach
    void openPortal() throws Exception {
        storage.addChapter(new Chapter("eligible", ELIGIBLE_TITLE));
        storage.addChapter(new Chapter("unconfigured", "سبق دوم"));
        storage.addChapter(new Chapter("failed", "سبق سوم"));
        storage.addChapter(new Chapter("slow", "سبق چہارم"));
        view = onEdt(() -> {
            LearnerChapterView learner = new LearnerChapterView();
            learner.setBusinessFacade(new BusinessFacade(null, null, null, null, null, null, null,
                    null, null, null, new LearnerChapterBO(storage), null));
            learner.setOnProceedToExercise(() -> {
                handoffs++;
                passedChapterId = learner.getSelectedChapterId();
                passedChapterTitle = learner.getSelectedChapterTitle();
                learner.setVisible(false);
            });
            return learner;
        });
        actAndAwaitChange(view.getStatusLabel(), "text", SELECT_CHAPTER, view::showPortal);
    }

    @AfterEach
    void closePortal() throws Exception {
        storage.releaseSlowCheck.countDown();
        if (view != null) {
            onEdt(() -> {
                view.setVisible(false);
                return null;
            });
        }
    }

    @Test
    void eligibleChapterHandsOffItsIdAndTitleAndRemainsSelectedOnReturn() throws Exception {
        assertFalse(onEdt(() -> view.getProceedButton().isEnabled()));
        actAndAwaitChange(view.getProceedButton(), "enabled", true, () -> selectChapter("eligible"));

        onEdt(() -> {
            view.getProceedButton().doClick(0);
            assertEquals(1, handoffs);
            assertEquals("eligible", passedChapterId);
            assertEquals(ELIGIBLE_TITLE, passedChapterTitle);
            assertFalse(view.getProceedButton().isEnabled());
            return null;
        });
        assertFalse(storage.checkedOnEventThread);

        actAndAwaitChange(view.getProceedButton(), "enabled", true, view::showPortal);
        assertEquals("eligible", onEdt(() -> view.getChaptersList().getSelectedValue().getChapterId()));
    }

    @Test
    void missingQuestionsAndReadFailureKeepTheButtonDisabledWithDifferentMessages() throws Exception {
        actAndAwaitChange(view.getProceedButton(), "enabled", true, () -> selectChapter("eligible"));
        selectAndAwaitStatus("unconfigured", EXERCISE_UNAVAILABLE);
        assertHandoffBlocked();

        selectAndAwaitStatus("failed", EXERCISE_ERROR);
        assertHandoffBlocked();
    }

    @Test
    void aSlowCheckForAnEarlierSelectionCannotEnableTheCurrentChapter() throws Exception {
        onEdt(() -> {
            selectChapter("slow");
            return null;
        });
        assertTrue(storage.slowCheckStarted.await(5, TimeUnit.SECONDS), "The first check did not start.");
        assertHandoffBlocked();

        selectAndAwaitStatus("unconfigured", EXERCISE_UNAVAILABLE);
        assertTrue(storage.slowCheckCancelled.await(5, TimeUnit.SECONDS), "The previous check was not cancelled.");
        assertHandoffBlocked();
    }

    private void assertHandoffBlocked() throws Exception {
        onEdt(() -> {
            assertFalse(view.getProceedButton().isEnabled());
            view.proceedToExercises();
            assertEquals(0, handoffs);
            return null;
        });
    }

    private void selectAndAwaitStatus(String id, String status) throws Exception {
        actAndAwaitChange(view.getExerciseStatusLabel(), "text", status, () -> selectChapter(id));
    }

    private void selectChapter(String chapterId) {
        for (int index = 0; index < view.getChaptersModel().size(); index++) {
            if (chapterId.equals(view.getChaptersModel().getElementAt(index).getChapterId())) {
                view.getChaptersList().setSelectedIndex(index);
                return;
            }
        }
        throw new AssertionError("Chapter missing from list: " + chapterId);
    }

    private void actAndAwaitChange(JComponent component, String property, Object expected, Runnable action)
            throws Exception {
        CountDownLatch reached = new CountDownLatch(1);
        PropertyChangeListener listener = event -> {
            if (expected.equals(event.getNewValue())) {
                reached.countDown();
            }
        };
        try {
            onEdt(() -> {
                component.addPropertyChangeListener(property, listener);
                action.run();
                return null;
            });
            assertTrue(reached.await(5, TimeUnit.SECONDS), "Expected " + property + ": " + expected);
        } finally {
            onEdt(() -> {
                component.removePropertyChangeListener(property, listener);
                return null;
            });
        }
    }

    private static class ExerciseStorage extends InMemoryDALFacade {
        private final CountDownLatch slowCheckStarted = new CountDownLatch(1);
        private final CountDownLatch slowCheckCancelled = new CountDownLatch(1);
        private final CountDownLatch releaseSlowCheck = new CountDownLatch(1);
        private volatile boolean checkedOnEventThread;

        @Override
        public boolean hasConfiguredQuestions(String chapterId) {
            checkedOnEventThread = SwingUtilities.isEventDispatchThread();
            if ("failed".equals(chapterId)) {
                throw new DataAccessException("Test question check failed.", null);
            }
            if ("slow".equals(chapterId)) {
                slowCheckStarted.countDown();
                try {
                    releaseSlowCheck.await(10, TimeUnit.SECONDS);
                } catch (InterruptedException cancelled) {
                    slowCheckCancelled.countDown();
                    Thread.currentThread().interrupt();
                }
                return true;
            }
            return "eligible".equals(chapterId);
        }
    }
}
