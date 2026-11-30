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
            assertEquals("اردو وضاحت\n" + TRANSLATION + "\n\n",
                    readingPane.getText());
            assertEquals("فارسی متن\n" + READING + "\n\n", view.getFollowingSections().getText());
            java.awt.Container sections = readingPane.getParent();
            javax.swing.text.StyledDocument lesson = readingPane.getStyledDocument();
            assertEquals(AppTheme.FONT_URDU_READING, lesson.getFont(
                    lesson.getCharacterElement(readingPane.getText().indexOf(TRANSLATION)).getAttributes()));
            assertEquals(0, sections.getComponentZOrder(readingPane));
            assertTrue(javax.swing.SwingUtilities.isDescendingFrom(view.getGlossaryTable(),
                    sections.getComponent(1)));
            assertEquals(2, sections.getComponentZOrder(view.getFollowingSections()));
            assertFalse(readingPane.isEditable());
            assertFalse(readingPane.getComponentOrientation().isLeftToRight());
            assertEquals(StyleConstants.ALIGN_RIGHT, StyleConstants.getAlignment(
                    readingPane.getStyledDocument().getParagraphElement(0).getAttributes()));
            return null;
        });
        assertFalse(storage.readOnEventThread);
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(booleans = {true, false})
    void readerWaitsForBothReadingAndGlossary(boolean glossaryFinishesLast) throws Exception {
        storage.holdGlossary = true;
        String chapter = glossaryFinishesLast ? "reading" : "slow";
        try {
            onEdt(() -> {
                selectChapter(chapter);
                view.getOpenChapterButton().doClick(0);
                return null;
            });
            if (glossaryFinishesLast) {
                waitForReaderState(() -> READING_READY.equals(view.getReadingStatusLabel().getText()));
            } else {
                storage.releaseGlossary.countDown();
                waitForReaderState(() -> !view.getGlossaryStatusLabel().getText().equals("فرہنگ لوڈ ہو رہی ہے…"));
            }
            onEdt(() -> {
                JLabel loading = NavigationTestSupport.named((javax.swing.JPanel) SwingUtilities.getAncestorOfClass(javax.swing.JScrollPane.class, view.getReadingPane()).getParent(), "reader.loading", JLabel.class);
                assertEquals("سبق کے تمام حصے لوڈ ہو رہے ہیں…", loading.getText());
                assertTrue(loading.isVisible());
                assertFalse(((javax.swing.JScrollPane) SwingUtilities.getAncestorOfClass(
                        javax.swing.JScrollPane.class, view.getReadingPane())).isVisible());
                return null;
            });
        } finally {
            storage.releaseGlossary.countDown();
            storage.releaseSlowRead.countDown();
        }
        waitForReaderState(() -> !NavigationTestSupport.named((javax.swing.JPanel) SwingUtilities.getAncestorOfClass(javax.swing.JScrollPane.class, view.getReadingPane()).getParent(), "reader.loading", JLabel.class).isVisible());
        assertTrue(onEdt(() -> view.getReadingPane().getDocument().getLength() > 0));
    }

    private void waitForReaderState(java.util.function.BooleanSupplier ready) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            if (onEdt(ready::getAsBoolean)) return;
            Thread.sleep(10);
        }
        org.junit.jupiter.api.Assertions.fail("Reader did not reach the expected loading state");
    }

    @Test
    void backFromReaderKeepsChapterSelectedAndAllowsReopening() throws Exception {
        actAndAwaitStatus(() -> selectChapter("reading"), READING_READY);
        onEdt(() -> {
            java.util.concurrent.atomic.AtomicInteger exits = new java.util.concurrent.atomic.AtomicInteger();
            view.setOnBack(exits::incrementAndGet);
            view.getOpenChapterButton().doClick();
            assertTrue(view.getProceedButton().isVisible());
            view.getBackButton().doClick();
            assertEquals(0, exits.get());
            assertTrue(view.getOpenChapterButton().isVisible());
            assertEquals("reading", view.getChaptersList().getSelectedValue().getChapterId());
            view.getOpenChapterButton().doClick();
            assertTrue(view.getProceedButton().isVisible());
            view.getBackButton().doClick();
            view.getBackButton().doClick();
            assertEquals(1, exits.get());
            return null;
        });
    }

    @Test
    void explicitReturnDestinationsOpenTheReaderOrLibraryForTheSelectedChapter() throws Exception {
        actAndAwaitStatus(() -> selectChapter("reading"), READING_READY);
        onEdt(() -> {
            view.setVisible(false);
            view.showSelectedChapter();
            assertTrue(view.getProceedButton().isVisible());
            assertEquals("reading", view.getSelectedChapterId());
            view.setVisible(false);
            view.showAllChapters();
            assertTrue(view.getOpenChapterButton().isVisible());
            assertFalse(view.getProceedButton().isVisible());
            assertEquals("reading", view.getSelectedChapterId());
            return null;
        });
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
            assertTrue(view.getFollowingSections().getText().contains(READING));
            assertFalse(view.getFollowingSections().getText().contains(OLD_READING));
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
        private volatile boolean holdGlossary;
        private final CountDownLatch releaseGlossary = new CountDownLatch(1);

        @Override public List<com.persianlearning.dto.GlossaryEntry> getChapterGlossary(String chapterId) {
            if (holdGlossary) {
                try {
                    assertTrue(releaseGlossary.await(8, TimeUnit.SECONDS));
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                }
            }
            return super.getChapterGlossary(chapterId);
        }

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
