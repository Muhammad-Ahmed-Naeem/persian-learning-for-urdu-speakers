package com.persianlearning.business.facade;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.business.bo.ChapterContentBO;
import com.persianlearning.business.bo.ChapterStructureBO;
import com.persianlearning.business.bo.GlossaryBO;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class BusinessFacadeTest {

    private InMemoryDALFacade dalFacade;
    private ChapterBO chapterBO;
    private ChapterStructureBO structureBO;
    private ChapterContentBO contentBO;
    private GlossaryBO glossaryBO;
    private IBusinessFacade businessFacade;

    private static class TestChapterObserver implements Observer {
        int updateCount = 0;
        Observable lastSubject;

        @Override
        public void update(Observable subject) {
            updateCount++;
            lastSubject = subject;
        }
    }

    @BeforeEach
    public void setUp() {
        dalFacade = new InMemoryDALFacade();
        chapterBO = new ChapterBO(dalFacade);
        structureBO = new ChapterStructureBO(dalFacade);
        contentBO = new ChapterContentBO(dalFacade);
        glossaryBO = new GlossaryBO(dalFacade);
        businessFacade = new BusinessFacade(chapterBO, structureBO, contentBO, glossaryBO);
    }

    @Test
    public void testCreateChapterReturnsDTOAndNotifiesObserver() {
        TestChapterObserver observer = new TestChapterObserver();
        businessFacade.addChapterObserver(observer);

        ValidationResult result = businessFacade.createChapter("Introduction to Persian");

        assertTrue(result.isValid());
        assertEquals(1, observer.updateCount);
        assertSame(chapterBO, observer.lastSubject);

        List<ChapterDTO> chapters = businessFacade.getAllChapters();
        assertEquals(1, chapters.size());
        assertEquals("Introduction to Persian", chapters.get(0).getTitle());
    }

    @Test
    public void testRenameChapterNotifiesObserver() {
        businessFacade.createChapter("Old Title");
        List<ChapterDTO> list = businessFacade.getAllChapters();
        String id = list.get(0).getChapterId();

        TestChapterObserver observer = new TestChapterObserver();
        businessFacade.addChapterObserver(observer);

        ValidationResult result = businessFacade.renameChapter(id, "New Title");

        assertTrue(result.isValid());
        assertEquals(1, observer.updateCount);

        ChapterDTO updated = businessFacade.getChapter(id);
        assertNotNull(updated);
        assertEquals("New Title", updated.getTitle());
    }

    @Test
    public void testDeleteChapterNotifiesObserver() {
        businessFacade.createChapter("To Delete");
        List<ChapterDTO> list = businessFacade.getAllChapters();
        String id = list.get(0).getChapterId();

        TestChapterObserver observer = new TestChapterObserver();
        businessFacade.addChapterObserver(observer);

        ValidationResult result = businessFacade.deleteChapter(id, true);

        assertTrue(result.isValid());
        assertEquals(1, observer.updateCount);
        assertEquals(0, businessFacade.getAllChapters().size());
    }

    @Test
    public void testObserverUnregistrationDoesNotReceiveUpdates() {
        TestChapterObserver observer = new TestChapterObserver();
        businessFacade.addChapterObserver(observer);
        businessFacade.removeChapterObserver(observer);

        businessFacade.createChapter("New Chapter");

        assertEquals(0, observer.updateCount);
    }
}
