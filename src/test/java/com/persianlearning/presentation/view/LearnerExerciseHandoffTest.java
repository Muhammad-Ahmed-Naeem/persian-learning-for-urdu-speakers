package com.persianlearning.presentation.view;

import com.persianlearning.business.bo.ExerciseAttemptBO;
import com.persianlearning.business.bo.LearnerChapterBO;
import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.Question;
import com.persianlearning.stubs.InMemoryDALFacade;

import java.beans.PropertyChangeListener;
import java.util.Collections;
import java.util.List;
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
    private static final String EXERCISE_START_ERROR = "مشق شروع نہیں ہو سکی۔ دوبارہ کوشش کریں۔";
    private static final String ELIGIBLE_TITLE = "سبق اول";

    private final ExerciseStorage storage = new ExerciseStorage();
    private LearnerChapterView view;
    private boolean exerciseOpened;
    private final CountDownLatch opened = new CountDownLatch(1);
    private int handoffs;
    private String passedChapterId;
    private String passedChapterTitle;

    @BeforeEach
    void openPortal() throws Exception {
        storage.addChapter(new Chapter("eligible", ELIGIBLE_TITLE));
        storage.addChapter(new Chapter("unconfigured", "سبق دوم"));
        storage.addChapter(new Chapter("failed", "سبق سوم"));
        storage.addChapter(new Chapter("slow", "سبق چہارم"));
        storage.saveConfiguredTypes("eligible", Collections.singletonList(ExerciseType.TRANSLATION));
        storage.addQuestion(new Question("translation", "eligible", ExerciseType.TRANSLATION, "ترجمہ کریں", 1));
        view = onEdt(() -> {
            LearnerChapterView learner = new LearnerChapterView();
            BusinessFacade facade = new BusinessFacade(null, null, null, null, null, null, null,
                    null, null, null, new LearnerChapterBO(storage), new ExerciseAttemptBO(storage, null));
            learner.setBusinessFacade(facade);
            ExerciseAttemptView exercise = new ExerciseAttemptView() {
                @Override
                public void setVisible(boolean visible) {
                    super.setVisible(visible);
                    exerciseOpened = visible;
                    if (visible) {
                        assertTrue(SwingUtilities.isEventDispatchThread());
                        opened.countDown();
                    }
                }
            };
            exercise.setBusinessFacade(facade);
            learner.setOnProceedToExercise((id, title) -> {
                handoffs++;
                passedChapterId = id;
                passedChapterTitle = title;
                return exercise.prepareAttemptForChapter(id, title);
            });
            return learner;
        });
        actAndAwaitChange(view.getStatusLabel(), "text", SELECT_CHAPTER, view::showPortal);
    }

    @AfterEach
    void closePortal() throws Exception {
        storage.releaseSlowCheck.countDown();
        storage.releaseStart.countDown();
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

        storage.delayStart = true;
        onEdt(() -> {
            view.getProceedButton().doClick(0);
            return null;
        });
        assertTrue(storage.startEntered.await(5, TimeUnit.SECONDS));
        onEdt(() -> {
            assertEquals("مشق کے سوالات لوڈ ہو رہے ہیں…", view.getExerciseStatusLabel().getText());
            assertFalse(view.getProceedButton().isEnabled());
            view.getProceedButton().doClick(0);
            assertFalse(exerciseOpened);
            return null;
        });
        storage.releaseStart.countDown();
        assertTrue(opened.await(5, TimeUnit.SECONDS));
        onEdt(() -> {
            assertEquals(1, handoffs);
            assertEquals("eligible", passedChapterId);
            assertEquals(ELIGIBLE_TITLE, passedChapterTitle);
            assertTrue(exerciseOpened);
            assertFalse(view.getProceedButton().isEnabled());
            return null;
        });
        assertFalse(storage.checkedOnEventThread);

        actAndAwaitChange(view.getProceedButton(), "enabled", true, view::showPortal);
        assertEquals("eligible", onEdt(() -> view.getChaptersList().getSelectedValue().getChapterId()));
    }

    @Test
    void startupFailureKeepsTheSelectedChapterOpenAndLetsTheLearnerRetry() throws Exception {
        actAndAwaitChange(view.getProceedButton(), "enabled", true, () -> selectChapter("eligible"));

        actAndAwaitChange(view.getExerciseStatusLabel(), "text", EXERCISE_START_ERROR, () -> {
            storage.failAttemptLoad = true;
            view.getProceedButton().doClick(0);

        });
        onEdt(() -> {
            assertEquals("eligible", view.getSelectedChapterId());
            assertEquals(EXERCISE_START_ERROR, view.getExerciseStatusLabel().getText());
            assertTrue(view.getProceedButton().isEnabled());
            assertFalse(exerciseOpened);

            storage.failAttemptLoad = false;
            view.getProceedButton().doClick(0);

            return null;
        });
        assertTrue(opened.await(5, TimeUnit.SECONDS));
        onEdt(() -> {
            assertEquals(2, handoffs);
            assertTrue(exerciseOpened);
            assertFalse(view.getProceedButton().isEnabled());
            return null;
        });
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
        private volatile boolean failAttemptLoad;
        private volatile boolean delayStart;
        private final CountDownLatch startEntered = new CountDownLatch(1);
        private final CountDownLatch releaseStart = new CountDownLatch(1);

        @Override
        public List<Question> loadConfiguredQuestionsForAttempt(String chapterId) {
            assertFalse(SwingUtilities.isEventDispatchThread());
            if (delayStart) {
                startEntered.countDown();
                try {
                    assertTrue(releaseStart.await(5, TimeUnit.SECONDS));
                } catch (InterruptedException interrupted) {
                    throw new AssertionError(interrupted);
                }
            }
            if (failAttemptLoad) {
                throw new DataAccessException("Test exercise startup failed.", null);
            }
            return super.loadConfiguredQuestionsForAttempt(chapterId);
        }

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
