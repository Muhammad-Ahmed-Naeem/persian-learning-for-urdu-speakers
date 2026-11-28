package com.persianlearning.presentation.view;

import com.persianlearning.business.bo.LearnerChapterBO;
import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterComponent;
import com.persianlearning.dto.ComponentType;
import com.persianlearning.stubs.InMemoryDALFacade;

import java.beans.PropertyChangeListener;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.swing.JLabel;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import javax.swing.text.StyleConstants;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.persianlearning.presentation.view.NavigationTestSupport.onEdt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LearnerChapterReadingTest {
    private static final String SELECT_CHAPTER = "براہ کرم مطالعہ کے لیے سبق منتخب کریں";
    private static final String LIST_ERROR = "اسباق لوڈ نہیں ہو سکے۔ دوبارہ کوشش کریں۔";
    private static final String READING_READY = "سبق کا مواد دستیاب ہے۔";
    private static final String NO_READING = "اس سبق کا مطالعہ مواد ابھی دستیاب نہیں ہے۔";
    private static final String READING_ERROR = "سبق کا مواد لوڈ نہیں ہو سکا۔ دوبارہ کوشش کریں۔";
    private static final String TRANSLATION = "یہ اردو وضاحت ہے۔";
    private static final String READING = "این متن فارسی است.\n<نمونه> & فارسی";
    private static final String OLD_READING = "متن سبق قبلی";

    private final ReadingStorage storage = new ReadingStorage();
    private LearnerChapterView view;

    @BeforeEach
    void setUp() throws Exception {
        storage.addChapter(new Chapter("reading", "مطالعہ"));
        storage.addChapter(new Chapter("empty", "خالی سبق"));
        storage.addChapter(new Chapter("failed", "سبق دیگر"));
        storage.addChapter(new Chapter("slow", "سبق قبلی"));
        view = onEdt(() -> {
            LearnerChapterView learner = new LearnerChapterView();
            learner.setBusinessFacade(new BusinessFacade(null, null, null, null, null, null, null,
                    null, null, null, new LearnerChapterBO(storage), null));
            return learner;
        });
        actAndAwaitStatus(view.getStatusLabel(), view::showPortal, SELECT_CHAPTER);
    }

    @AfterEach
    void closePortal() throws Exception {
        storage.releaseSlowRead.countDown();
        if (view != null) {
            onEdt(() -> {
                view.setVisible(false);
                return null;
            });
        }
    }

    @Test
    void selectionShowsOrderedReadOnlySectionsInRightToLeftText() throws Exception {
        actAndAwaitStatus(() -> selectChapter("reading"), READING_READY);

        onEdt(() -> {
            JTextPane readingPane = view.getReadingPane();
            assertEquals("reading", view.getSelectedChapterId());
            assertEquals("مطالعہ", view.getSelectedChapterTitle());
            assertEquals("اردو وضاحت\n" + TRANSLATION + "\n\nفارسی متن\n" + READING + "\n\n",
                    readingPane.getText());
            assertFalse(readingPane.isEditable());
            assertFalse(readingPane.getComponentOrientation().isLeftToRight());
            assertEquals(StyleConstants.ALIGN_RIGHT, StyleConstants.getAlignment(
                    readingPane.getStyledDocument().getParagraphElement(0).getAttributes()));
            return null;
        });
        assertFalse(storage.readOnEventThread);
    }

    @Test
    void glossaryOnlyChapterShowsEmptyReadingState() throws Exception {
        actAndAwaitStatus(() -> selectChapter("reading"), READING_READY);
        actAndAwaitStatus(() -> selectChapter("empty"), NO_READING);

        assertEquals(NO_READING, onEdt(() -> view.getReadingPane().getText()));
    }

    @Test
    void failedContentReadReplacesPreviousReadingWithAnError() throws Exception {
        actAndAwaitStatus(() -> selectChapter("reading"), READING_READY);
        actAndAwaitStatus(() -> selectChapter("failed"), READING_ERROR);

        assertEquals(READING_ERROR, onEdt(() -> view.getReadingPane().getText()));
    }

    @Test
    void switchingChaptersKeepsTheNewSelectionWhileThePreviousReadIsBlocked() throws Exception {
        onEdt(() -> {
            selectChapter("slow");
            return null;
        });
        assertTrue(storage.slowReadStarted.await(5, TimeUnit.SECONDS), "The first read did not start.");

        actAndAwaitStatus(() -> selectChapter("reading"), READING_READY);
        assertTrue(storage.slowReadCancelled.await(5, TimeUnit.SECONDS), "The previous read was not cancelled.");
        storage.releaseSlowRead.countDown();

        onEdt(() -> {
            assertEquals("reading", view.getSelectedChapterId());
            assertTrue(view.getReadingPane().getText().contains(READING));
            assertFalse(view.getReadingPane().getText().contains(OLD_READING));
            return null;
        });
    }

    @Test
    void readingCompletionKeepsTheChapterListErrorVisibleUntilTheNextSuccessfulRefresh() throws Exception {
        onEdt(() -> {
            selectChapter("slow");
            return null;
        });
        assertTrue(storage.slowReadStarted.await(5, TimeUnit.SECONDS), "The reading load did not start.");

        storage.failChapterReads = true;
        actAndAwaitStatus(view.getStatusLabel(), () -> view.update(null), LIST_ERROR);
        actAndAwaitStatus(storage.releaseSlowRead::countDown, READING_READY);

        onEdt(() -> {
            assertEquals(LIST_ERROR, view.getStatusLabel().getText());
            assertTrue(view.getReadingPane().getText().contains(OLD_READING));
            return null;
        });

        storage.failChapterReads = false;
        actAndAwaitStatus(view.getStatusLabel(), () -> view.update(null), SELECT_CHAPTER);
        assertEquals("slow", onEdt(view::getSelectedChapterId));
    }

    private void selectChapter(String id) {
        for (int index = 0; index < view.getChaptersModel().size(); index++) {
            if (id.equals(view.getChaptersModel().get(index).getChapterId())) {
                view.getChaptersList().setSelectedIndex(index);
                return;
            }
        }
        throw new AssertionError("Chapter missing from list: " + id);
    }

    private void actAndAwaitStatus(Runnable action, String expectedStatus) throws Exception {
        actAndAwaitStatus(view.getReadingStatusLabel(), action, expectedStatus);
    }

    private void actAndAwaitStatus(JLabel label, Runnable action, String expectedStatus) throws Exception {
        CountDownLatch completed = new CountDownLatch(1);
        PropertyChangeListener listener = event -> {
            if (expectedStatus.equals(event.getNewValue())) {
                completed.countDown();
            }
        };
        onEdt(() -> {
            label.addPropertyChangeListener("text", listener);
            action.run();
            return null;
        });
        try {
            assertTrue(completed.await(5, TimeUnit.SECONDS), "Expected status: " + expectedStatus);
        } finally {
            onEdt(() -> {
                label.removePropertyChangeListener("text", listener);
                return null;
            });
        }
    }

    private static class ReadingStorage extends InMemoryDALFacade {
        private final CountDownLatch slowReadStarted = new CountDownLatch(1);
        private final CountDownLatch slowReadCancelled = new CountDownLatch(1);
        private final CountDownLatch releaseSlowRead = new CountDownLatch(1);
        private volatile boolean readOnEventThread;
        private volatile boolean failChapterReads;

        @Override
        public List<Chapter> getAvailableChapters() {
            if (failChapterReads) {
                throw new DataAccessException("Test chapter list read failed.", null);
            }
            return super.getAvailableChapters();
        }

        @Override
        public List<ChapterComponent> getOrderedChapterComponents(String chapterId) {
            readOnEventThread = SwingUtilities.isEventDispatchThread();
            switch (chapterId) {
                case "reading":
                    return Arrays.asList(
                            new ChapterComponent("1", chapterId, ComponentType.URDU_EXPLANATION, 1, TRANSLATION),
                            new ChapterComponent("2", chapterId, ComponentType.GLOSSARY, 2, ""),
                            new ChapterComponent("3", chapterId, ComponentType.PERSIAN_READING, 3, READING));
                case "empty":
                    return Collections.singletonList(
                            new ChapterComponent("4", chapterId, ComponentType.GLOSSARY, 1, ""));
                case "failed":
                    throw new DataAccessException("Test content read failed.", null);
                case "slow":
                    slowReadStarted.countDown();
                    try {
                        releaseSlowRead.await(10, TimeUnit.SECONDS);
                    } catch (InterruptedException cancelled) {
                        slowReadCancelled.countDown();
                        Thread.currentThread().interrupt();
                    }
                    return Collections.singletonList(
                            new ChapterComponent("5", chapterId, ComponentType.PERSIAN_READING, 1, OLD_READING));
                default:
                    throw new AssertionError("Unexpected chapter: " + chapterId);
            }
        }
    }
}
