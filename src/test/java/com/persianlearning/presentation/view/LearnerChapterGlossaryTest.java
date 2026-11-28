package com.persianlearning.presentation.view;

import com.persianlearning.business.bo.LearnerChapterBO;
import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.GlossaryEntry;
import com.persianlearning.stubs.InMemoryDALFacade;

import java.beans.PropertyChangeListener;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.persianlearning.presentation.view.NavigationTestSupport.onEdt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LearnerChapterGlossaryTest {
    private static final String SELECT_CHAPTER = "براہ کرم مطالعہ کے لیے سبق منتخب کریں";
    private static final String GLOSSARY_LOADING = "فرہنگ لوڈ ہو رہی ہے…";
    private static final String GLOSSARY_EMPTY = "اس سبق کی فرہنگ میں ابھی کوئی لفظ دستیاب نہیں ہے۔";
    private static final String GLOSSARY_ERROR = "فرہنگ لوڈ نہیں ہو سکی۔ دوبارہ کوشش کریں۔";

    private final GlossaryStorage storage = new GlossaryStorage();
    private LearnerChapterView view;

    @BeforeEach
    void openPortal() throws Exception {
        storage.addChapter(new Chapter("first", "سبق اول"));
        storage.addChapter(new Chapter("second", "سبق دوم"));
        storage.addChapter(new Chapter("empty", "خالی سبق"));
        storage.addChapter(new Chapter("failed", "سبق دیگر"));
        storage.addChapter(new Chapter("slow", "سبق پنجم"));
        storage.addEntry(new GlossaryEntry("1", "first", "آموزگار", "استاد"));
        storage.addEntry(new GlossaryEntry("2", "second", "خداحافظ", "الوداع"));
        storage.addEntry(new GlossaryEntry("3", "slow", "دریا", "سمندر"));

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
    void glossaryShowsOnlyTheSelectedChaptersWordsAndPreservesBothScripts() throws Exception {
        selectAndAwaitGlossary("first", " ");
        assertRow("آموزگار", "استاد");
        selectAndAwaitGlossary("second", " ");
        assertRow("خداحافظ", "الوداع");

        onEdt(() -> {
            assertFalse(view.getGlossaryTable().isCellEditable(0, 0));
            assertFalse(view.getGlossaryTable().isCellEditable(0, 1));
            assertFalse(view.getGlossaryTable().getComponentOrientation().isLeftToRight());
            return null;
        });
        assertFalse(storage.readOnEventThread);
    }

    @Test
    void emptyGlossaryAndFailedGlossaryShowDifferentMessagesAndClearPreviousRows() throws Exception {
        selectAndAwaitGlossary("first", " ");
        selectAndAwaitGlossary("empty", GLOSSARY_EMPTY);
        assertEquals(0, onEdt(() -> view.getGlossaryModel().getRowCount()));

        selectAndAwaitGlossary("second", " ");
        selectAndAwaitGlossary("failed", GLOSSARY_ERROR);
        assertEquals(0, onEdt(() -> view.getGlossaryModel().getRowCount()));
    }

    @Test
    void switchingChaptersClearsOldRowsAndIgnoresTheCancelledGlossaryRead() throws Exception {
        selectAndAwaitGlossary("first", " ");
        selectAndAwaitGlossary("slow", GLOSSARY_LOADING);
        assertTrue(storage.slowReadStarted.await(5, TimeUnit.SECONDS), "The slow glossary read did not start.");
        assertEquals(0, onEdt(() -> view.getGlossaryModel().getRowCount()));

        selectAndAwaitGlossary("second", " ");
        assertTrue(storage.slowReadCancelled.await(5, TimeUnit.SECONDS), "The old glossary read was not cancelled.");
        assertRow("خداحافظ", "الوداع");
    }

    private void assertRow(String persian, String urdu) throws Exception {
        onEdt(() -> {
            assertEquals(1, view.getGlossaryModel().getRowCount());
            assertEquals(persian, view.getGlossaryModel().getValueAt(0, 0));
            assertEquals(urdu, view.getGlossaryModel().getValueAt(0, 1));
            return null;
        });
    }

    private void selectAndAwaitGlossary(String chapterId, String expectedStatus) throws Exception {
        actAndAwaitStatus(view.getGlossaryStatusLabel(), () -> {
            for (int index = 0; index < view.getChaptersModel().size(); index++) {
                if (chapterId.equals(view.getChaptersModel().getElementAt(index).getChapterId())) {
                    view.getChaptersList().setSelectedIndex(index);
                    return;
                }
            }
            throw new AssertionError("Chapter missing from list: " + chapterId);
        }, expectedStatus);
    }

    private void actAndAwaitStatus(JLabel label, Runnable action, String expectedStatus) throws Exception {
        CountDownLatch completed = new CountDownLatch(1);
        PropertyChangeListener listener = event -> {
            if (expectedStatus.equals(event.getNewValue())) {
                completed.countDown();
            }
        };
        try {
            onEdt(() -> {
                label.addPropertyChangeListener("text", listener);
                action.run();
                return null;
            });
            assertTrue(completed.await(5, TimeUnit.SECONDS), "Expected status: " + expectedStatus);
        } finally {
            onEdt(() -> {
                label.removePropertyChangeListener("text", listener);
                return null;
            });
        }
    }

    private static class GlossaryStorage extends InMemoryDALFacade {
        private final CountDownLatch slowReadStarted = new CountDownLatch(1);
        private final CountDownLatch slowReadCancelled = new CountDownLatch(1);
        private final CountDownLatch releaseSlowRead = new CountDownLatch(1);
        private volatile boolean readOnEventThread;

        @Override
        public List<GlossaryEntry> getChapterGlossary(String chapterId) {
            readOnEventThread = SwingUtilities.isEventDispatchThread();
            if ("failed".equals(chapterId)) {
                throw new DataAccessException("Test glossary read failed.", null);
            }
            if ("slow".equals(chapterId)) {
                slowReadStarted.countDown();
                try {
                    releaseSlowRead.await(10, TimeUnit.SECONDS);
                } catch (InterruptedException cancelled) {
                    slowReadCancelled.countDown();
                    Thread.currentThread().interrupt();
                }
            }
            return super.getChapterGlossary(chapterId);
        }
    }
}
