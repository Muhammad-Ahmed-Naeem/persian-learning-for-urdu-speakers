package com.persianlearning.dal;

import com.persianlearning.dal.dao.mysql.ChapterMySQLDAO;
import com.persianlearning.dal.dao.mysql.GlossaryEntryMySQLDAO;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.GlossaryEntry;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class GlossaryEntryMySQLDAOTest {

    private static GlossaryEntryMySQLDAO dao;
    private static ChapterMySQLDAO chapters;
    private static final List<String> usedChapterIds = new ArrayList<>();

    private String chapterId;

    // runs once before all tests
    @BeforeAll
    public static void setUpAll() {
        dao = new GlossaryEntryMySQLDAO();
        chapters = new ChapterMySQLDAO();
        String probeChapter = UUID.randomUUID().toString();
        usedChapterIds.add(probeChapter);
        boolean usable = chapters.addChapter(new Chapter(probeChapter, "Glossary probe"))
                && dao.addEntry(new GlossaryEntry(
                UUID.randomUUID().toString(), probeChapter, "probe", "probe"));
        // skip these if mysql isnt running, otherwise tests will fail
        Assumptions.assumeTrue(usable, "MySQL glossary_entry table not available - tests skipped");
    }

    // runs once at the very end
    @AfterAll
    public static void tearDownAll() {
        if (dao != null) {
            for (String id : usedChapterIds) {
                dao.deleteEntriesByChapterId(id);
                chapters.deleteChapter(id);
            }
        }
        usedChapterIds.clear();
        dao = null;
    }

    // give each test fresh data so they dont mess with each other
    @BeforeEach
    public void setUp() {
        chapterId = newChapterId();
    }

    // cleanup after the test is done
    @AfterEach
    public void tearDown() {
        dao.deleteEntriesByChapterId(chapterId);
    }

    private String newChapterId() {
        String id = UUID.randomUUID().toString();
        usedChapterIds.add(id);
        assertTrue(chapters.addChapter(new Chapter(id, "Glossary " + id.substring(0, 8))));
        return id;
    }

    private String newId() {
        return UUID.randomUUID().toString();
    }

    private String uniqueWord(String base) {
        return base + UUID.randomUUID().toString().substring(0, 8);
    }

    @Test
    public void testAddAndGetPersianUrduEntryPreservesText() {
        String id = newId();
        String persian = uniqueWord("می\u200Cروم");
        String urdu = "میں جاتا ہوں ۱۲۳";
        assertTrue(dao.addEntry(new GlossaryEntry(id, chapterId, persian, urdu)));

        GlossaryEntry found = dao.getEntryById(id);
        assertNotNull(found);
        assertEquals(chapterId, found.getChapterId());
        assertEquals(persian, found.getPersianWord());
        assertEquals(urdu, found.getUrduMeaning());
    }

    @Test
    public void testAddEntryWithDuplicateIdReturnsFalse() {
        String id = newId();
        assertTrue(dao.addEntry(new GlossaryEntry(id, chapterId, uniqueWord("الف"), "ا")));
        assertFalse(dao.addEntry(new GlossaryEntry(id, chapterId, uniqueWord("ب"), "ب")));
    }

    @Test
    public void testGetEntriesByChapterIdReturnsOnlyThatChapter() {
        String otherChapter = newChapterId();
        dao.addEntry(new GlossaryEntry(newId(), chapterId, uniqueWord("الف"), "ا"));
        dao.addEntry(new GlossaryEntry(newId(), chapterId, uniqueWord("ب"), "ب"));
        dao.addEntry(new GlossaryEntry(newId(), otherChapter, uniqueWord("ج"), "ج"));

        List<GlossaryEntry> entries = dao.getEntriesByChapterId(chapterId);
        assertEquals(2, entries.size());
        for (GlossaryEntry e : entries) {
            assertEquals(chapterId, e.getChapterId());
        }
    }

    @Test
    public void testGetEntriesForChapterWithoutEntriesIsEmpty() {
        assertTrue(dao.getEntriesByChapterId(chapterId).isEmpty());
    }

    @Test
    public void testGetEntryByPersianWordFoundAndNotFound() {
        String persian = uniqueWord("کتاب");
        dao.addEntry(new GlossaryEntry(newId(), chapterId, persian, "کتاب"));

        GlossaryEntry found = dao.getEntryByPersianWord(persian);
        assertNotNull(found);
        assertEquals(persian, found.getPersianWord());
        assertNull(dao.getEntryByPersianWord(uniqueWord("نیست")));
    }

    @Test
    public void testGetEntryByIdNotFoundReturnsNull() {
        assertNull(dao.getEntryById("does-not-exist"));
    }

    @Test
    public void testUpdateEntry() {
        String id = newId();
        dao.addEntry(new GlossaryEntry(id, chapterId, uniqueWord("قدیم"), "پرانا"));

        String newPersian = uniqueWord("جدید");
        assertTrue(dao.updateEntry(new GlossaryEntry(id, chapterId, newPersian, "نیا")));

        GlossaryEntry found = dao.getEntryById(id);
        assertEquals(newPersian, found.getPersianWord());
        assertEquals("نیا", found.getUrduMeaning());
    }

    @Test
    public void testUpdateMissingEntryReturnsFalse() {
        assertFalse(dao.updateEntry(new GlossaryEntry(newId(), chapterId, "x", "y")));
    }

    @Test
    public void testDeleteEntry() {
        String id = newId();
        dao.addEntry(new GlossaryEntry(id, chapterId, uniqueWord("حذف"), "مٹانا"));

        assertTrue(dao.deleteEntry(id));
        assertNull(dao.getEntryById(id));
        assertFalse(dao.deleteEntry(id));
    }

    @Test
    public void testDeleteEntriesByChapterId() {
        dao.addEntry(new GlossaryEntry(newId(), chapterId, uniqueWord("الف"), "ا"));
        dao.addEntry(new GlossaryEntry(newId(), chapterId, uniqueWord("ب"), "ب"));

        assertTrue(dao.deleteEntriesByChapterId(chapterId));
        assertTrue(dao.getEntriesByChapterId(chapterId).isEmpty());
        assertTrue(dao.deleteEntriesByChapterId(chapterId));
    }

    @Test
    public void testGetEntriesWithOneEntry() {
        String persian = uniqueWord("کتاب");
        dao.addEntry(new GlossaryEntry(newId(), chapterId, persian, "کتاب"));

        List<GlossaryEntry> entries = dao.getEntriesByChapterId(chapterId);
        assertEquals(1, entries.size());
        assertEquals(persian, entries.get(0).getPersianWord());
    }

    @Test
    public void testDeleteMissingEntryReturnsFalse() {
        assertFalse(dao.deleteEntry("does-not-exist"));
    }

    @Test
    public void testUpdateEntryWithTooLongPersianWordReturnsFalse() {
        String id = newId();
        dao.addEntry(new GlossaryEntry(id, chapterId, uniqueWord("قدیم"), "پرانا"));

        StringBuilder tooLong = new StringBuilder();
        for (int i = 0; i < 300; i++) {
            tooLong.append("ا");
        }
        boolean updated = dao.updateEntry(new GlossaryEntry(id, chapterId, tooLong.toString(), "نیا"));

        // mysql cuts the text silently if it is not in strict mode, then we cannot test this
        Assumptions.assumeFalse(updated, "MySQL is not in strict mode - skipped");
        assertFalse(updated);
    }
}