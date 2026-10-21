package com.persianlearning.dal;

import com.persianlearning.dal.dao.mysql.GlossaryEntryMySQLDAO;
import com.persianlearning.model.GlossaryEntry;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class GlossaryEntryMySQLDAOGuardTest {

    private static GlossaryEntryMySQLDAO dao;

    
    @BeforeAll
    public static void setUpAll() {
        dao = new GlossaryEntryMySQLDAO();
    }

    
    @AfterAll
    public static void tearDownAll() {
        dao = null;
    }

    @Test
    public void testAddNullEntryReturnsFalse() {
        assertFalse(dao.addEntry(null));
    }

    @Test
    public void testAddEntryWithNullIdReturnsFalse() {
        assertFalse(dao.addEntry(new GlossaryEntry(null, "c", "p", "u")));
    }

    @Test
    public void testAddEntryWithNullChapterReturnsFalse() {
        assertFalse(dao.addEntry(new GlossaryEntry("e", null, "p", "u")));
    }

    @Test
    public void testAddEntryWithNullPersianReturnsFalse() {
        assertFalse(dao.addEntry(new GlossaryEntry("e", "c", null, "u")));
    }

    @Test
    public void testAddEntryWithNullUrduReturnsFalse() {
        assertFalse(dao.addEntry(new GlossaryEntry("e", "c", "p", null)));
    }

    @Test
    public void testUpdateNullEntryReturnsFalse() {
        assertFalse(dao.updateEntry(null));
    }

    @Test
    public void testUpdateEntryWithNullIdReturnsFalse() {
        assertFalse(dao.updateEntry(new GlossaryEntry(null, "c", "p", "u")));
    }

    @Test
    public void testUpdateEntryWithNullPersianReturnsFalse() {
        assertFalse(dao.updateEntry(new GlossaryEntry("e", "c", null, "u")));
    }

    @Test
    public void testUpdateEntryWithNullUrduReturnsFalse() {
        assertFalse(dao.updateEntry(new GlossaryEntry("e", "c", "p", null)));
    }

    @Test
    public void testGetEntriesWithNullChapterReturnsEmptyList() {
        assertNotNull(dao.getEntriesByChapterId(null));
        assertTrue(dao.getEntriesByChapterId(null).isEmpty());
    }

    @Test
    public void testGetEntryByNullIdReturnsNull() {
        assertNull(dao.getEntryById(null));
    }

    @Test
    public void testGetEntryByNullPersianWordReturnsNull() {
        assertNull(dao.getEntryByPersianWord(null));
    }

    @Test
    public void testDeleteNullIdReturnsFalse() {
        assertFalse(dao.deleteEntry(null));
    }

    @Test
    public void testDeleteEntriesByNullChapterReturnsFalse() {
        assertFalse(dao.deleteEntriesByChapterId(null));
    }
}