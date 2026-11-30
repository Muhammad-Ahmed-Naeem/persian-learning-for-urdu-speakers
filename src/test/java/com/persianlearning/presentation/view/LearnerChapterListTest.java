package com.persianlearning.presentation.view;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import javax.swing.SwingUtilities;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.business.bo.LearnerChapterBO;
import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.Chapter;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.persianlearning.presentation.view.NavigationTestSupport.onEdt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LearnerChapterListTest {
    private static final String SELECT_CHAPTER = "براہ کرم مطالعہ کے لیے سبق منتخب کریں";
    private static final String NO_CHAPTERS = "ابھی کوئی سبق دستیاب نہیں ہے۔";
    private static final String LOAD_ERROR = "اسباق لوڈ نہیں ہو سکے۔ دوبارہ کوشش کریں۔";

    private final ChapterStorage storage = new ChapterStorage();
    private BusinessFacade facade;
    private LearnerChapterView view;

    @BeforeEach
    void setUp() throws Exception {
        view = onEdt(() -> {
            LearnerChapterView learner = new LearnerChapterView();
            facade = new BusinessFacade(new ChapterBO(storage), null, null, null, null, null, null,
                    null, null, null, new LearnerChapterBO(storage), null);
            learner.setBusinessFacade(facade);
            facade.addChapterObserver(learner);
            return learner;
        });
    }

    @AfterEach
    void closePortal() throws Exception {
        onEdt(() -> {
            view.setVisible(false);
            return null;
        });
    }

    @Test
    void openingPortalLoadsSavedChapterTitlesOffTheUiThread() throws Exception {
        storage.addChapter(new Chapter("chapter-1", "گفتگوی روزمره"));

        openAndAwaitStatus(SELECT_CHAPTER);

        onEdt(() -> {
            assertEquals(1, view.getChaptersModel().getSize());
            assertEquals("chapter-1", view.getChaptersModel().getElementAt(0).getChapterId());
            assertEquals("گفتگوی روزمره", view.getChaptersModel().getElementAt(0).getTitle());
            assertFalse(view.getProceedButton().isEnabled());
            return null;
        });
        assertFalse(storage.readOnEventThread);
    }

    @Test
    void emptyChapterListShowsAnUrduMessage() throws Exception {
        openAndAwaitStatus(NO_CHAPTERS);

        assertTrue(onEdt(() -> view.getChaptersModel().isEmpty()));
    }

    @Test
    void failedChapterReadShowsAnErrorInsteadOfTheEmptyMessage() throws Exception {
        storage.failReads = true;

        openAndAwaitStatus(LOAD_ERROR);

        assertTrue(onEdt(() -> view.getChaptersModel().isEmpty()));
    }

    @Test
    void creatingAChapterRefreshesTheOpenLearnerPortal() throws Exception {
        openAndAwaitStatus(NO_CHAPTERS);
        CountDownLatch refreshed = new CountDownLatch(1);
        onEdt(() -> {
            view.getStatusLabel().addPropertyChangeListener("text", event -> {
                if (SELECT_CHAPTER.equals(event.getNewValue())) {
                    refreshed.countDown();
                }
            });
            assertTrue(facade.createChapter("New chapter").isValid());
            return null;
        });
        assertTrue(refreshed.await(5, TimeUnit.SECONDS));
        assertEquals("New chapter", onEdt(() -> view.getChaptersModel().getElementAt(0).getTitle()));
    }

    @Test
    void hiddenPortalIgnoresObserverRefresh() throws Exception {
        view.update(null);

        assertEquals(SELECT_CHAPTER, onEdt(() -> view.getStatusLabel().getText()));
    }

    private void openAndAwaitStatus(String expectedStatus) throws Exception {
        CountDownLatch completed = new CountDownLatch(1);
        onEdt(() -> {
            view.getStatusLabel().addPropertyChangeListener("text", event -> {
                if (expectedStatus.equals(event.getNewValue())) {
                    completed.countDown();
                }
            });
            view.showPortal();
            return null;
        });
        assertTrue(completed.await(5, TimeUnit.SECONDS), "Learner chapter load did not reach the expected state.");
    }

    private static class ChapterStorage extends InMemoryDALFacade {
        private boolean failReads;
        private volatile boolean readOnEventThread;

        @Override
        public List<Chapter> getAvailableChapters() {
            readOnEventThread = SwingUtilities.isEventDispatchThread();
            if (failReads) {
                throw new DataAccessException("Test chapter read failed.", null);
            }
            return super.getAvailableChapters();
        }
    }
}
