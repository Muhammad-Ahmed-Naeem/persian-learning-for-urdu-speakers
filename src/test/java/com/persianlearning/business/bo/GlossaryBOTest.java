package com.persianlearning.business.bo;

import com.persianlearning.business.validation.ValidationResult; 
import com.persianlearning.model.Chapter;
import com.persianlearning.model.GlossaryEntry; 
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach; 
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach; 
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class GlossaryBOTest {

private static final String CH1 = "chapter-1";
private static final String CH2 = "chapter-2";

private static String persianWithZwnj;
private static String urduWithDigits;

private InMemoryDALFacade dalFacade;
private GlossaryBO glossaryBO;

// extending this class to test what happens when DAL returns null lists
private static class NullListDALFacade extends InMemoryDALFacade {
    @Override
    public List<Chapter> getAllChapters() {
        return null;
    }

    @Override
    public List<GlossaryEntry> getEntriesByChapterId(String chapterId) {
        return null;
    }
}

// yahan i am making delete fail on purpose to test error handling
private static class FailingDeleteDALFacade extends InMemoryDALFacade {
    @Override
    public boolean deleteEntry(String id) {
        return false;
    }
}

// runs once before all tests
@BeforeAll
public static void setUpAll() {
    persianWithZwnj = "می\u200Cروم";
    urduWithDigits = "میں جاتا ہوں ۱۲۳ (حال)";
}

@AfterAll
public static void tearDownAll() {
    persianWithZwnj = null;
    urduWithDigits = null;
}

// har test ke liye fresh data so they dont affect each other
@BeforeEach
public void setUp() {
    dalFacade = new InMemoryDALFacade();
    useFacade(dalFacade);
}

@AfterEach
public void tearDown() {
    dalFacade.reset();
    dalFacade = null;
    glossaryBO = null;
}

private void useFacade(InMemoryDALFacade facade) {
    dalFacade = facade;
    dalFacade.addChapter(new Chapter(CH1, "Chapter One"));
    dalFacade.addChapter(new Chapter(CH2, "Chapter Two"));
    glossaryBO = new GlossaryBO(dalFacade);
}

private String idOf(String chapterId, String persian) {
    for (GlossaryEntry e : dalFacade.getEntriesByChapterId(chapterId)) {
        if (persian.equals(e.getPersianWord())) {
            return e.getEntryId();
        }
    }
    return null;
}

@Test
public void testAddEntrySuccess() {
    ValidationResult result = glossaryBO.addEntry(CH1, "سلام", "ہیلو");
    assertTrue(result.isValid());

    List<GlossaryEntry> entries = dalFacade.getEntriesByChapterId(CH1);
    assertEquals(1, entries.size());
    assertEquals("سلام", entries.get(0).getPersianWord());
    assertEquals("ہیلو", entries.get(0).getUrduMeaning());
    assertEquals(CH1, entries.get(0).getChapterId());
    assertNotNull(entries.get(0).getEntryId());
}

@Test
public void testAddEntryGeneratesUniqueIds() {
    glossaryBO.addEntry(CH1, "سلام", "ہیلو");
    glossaryBO.addEntry(CH1, "کتاب", "کتاب");
    List<GlossaryEntry> entries = dalFacade.getEntriesByChapterId(CH1);
    assertEquals(2, entries.size());
    assertNotEquals(entries.get(0).getEntryId(), entries.get(1).getEntryId());
}

@Test
public void testAddEntryTrimsSurroundingSpaces() {
    glossaryBO.addEntry(CH1, "  سلام  ", "  ہیلو  ");
    GlossaryEntry e = dalFacade.getEntriesByChapterId(CH1).get(0);
    assertEquals("سلام", e.getPersianWord());
    assertEquals("ہیلو", e.getUrduMeaning());
}

@Test
public void testAddEntryPreservesPersianAndUrduCharacters() {
    glossaryBO.addEntry(CH1, persianWithZwnj, urduWithDigits);
    GlossaryEntry e = dalFacade.getEntriesByChapterId(CH1).get(0);
    assertEquals(persianWithZwnj, e.getPersianWord());
    assertEquals(urduWithDigits, e.getUrduMeaning());
}

@Test
public void testAddEntryNullChapterFails() {
    ValidationResult result = glossaryBO.addEntry(null, "سلام", "ہیلو");
    assertFalse(result.isValid());
    assertEquals("chapterId", result.getField());
}

@Test
public void testAddEntryBlankChapterFails() {
    ValidationResult result = glossaryBO.addEntry("   ", "سلام", "ہیلو");
    assertFalse(result.isValid());
    assertEquals("chapterId", result.getField());
}

@Test
public void testAddEntryUnknownChapterFails() {
    ValidationResult result = glossaryBO.addEntry("no-such-chapter", "سلام", "ہیلو");
    assertFalse(result.isValid());
    assertEquals("chapterId", result.getField());
    assertTrue(dalFacade.getEntriesByChapterId("no-such-chapter").isEmpty());
}

@Test
public void testAddEntryMissingPersianFailsAndSavesNothing() {
    ValidationResult result = glossaryBO.addEntry(CH1, "  ", "ہیلو");
    assertFalse(result.isValid());
    assertEquals("persian", result.getField());
    assertTrue(dalFacade.getEntriesByChapterId(CH1).isEmpty());
}

@Test
public void testAddEntryMissingUrduFailsAndSavesNothing() {
    ValidationResult result = glossaryBO.addEntry(CH1, "سلام", "");
    assertFalse(result.isValid());
    assertEquals("urdu", result.getField());
    assertTrue(dalFacade.getEntriesByChapterId(CH1).isEmpty());
}

@Test
public void testAddEntryNullValuesFail() {
    assertFalse(glossaryBO.addEntry(CH1, null, "ہیلو").isValid());
    assertFalse(glossaryBO.addEntry(CH1, "سلام", null).isValid());
    assertTrue(dalFacade.getEntriesByChapterId(CH1).isEmpty());
}

@Test
public void testAddDuplicatePersianWordSameChapterFails() {
    // same Persian word should not be added twice warna duplicate entries ban jayengi
    glossaryBO.addEntry(CH1, "سلام", "ہیلو");
    ValidationResult result = glossaryBO.addEntry(CH1, "سلام", "آداب");
    assertFalse(result.isValid());
    assertEquals("persian", result.getField());
    assertEquals(1, dalFacade.getEntriesByChapterId(CH1).size());
}

@Test
public void testAddDuplicatePersianWordOtherChapterFails() {
    glossaryBO.addEntry(CH1, "سلام", "ہیلو");
    ValidationResult result = glossaryBO.addEntry(CH2, "سلام", "ہیلو");
    assertFalse(result.isValid());
    assertTrue(dalFacade.getEntriesByChapterId(CH2).isEmpty());
}

@Test
public void testAddEntryDatabaseFailureReturnsErrorAndSavesNothing() {
    dalFacade.setFailNextWrite(true);
    ValidationResult result = glossaryBO.addEntry(CH1, "سلام", "ہیلو");
    assertFalse(result.isValid());
    assertEquals("general", result.getField());
    assertTrue(dalFacade.getEntriesByChapterId(CH1).isEmpty());
}

@Test
public void testGetEntriesReturnsOnlyThatChaptersEntries() {
    glossaryBO.addEntry(CH1, "سلام", "ہیلو");
    glossaryBO.addEntry(CH1, "کتاب", "کتاب");
    glossaryBO.addEntry(CH2, "خانه", "گھر");

    assertEquals(2, glossaryBO.getEntries(CH1).size());
    List<GlossaryEntry> second = glossaryBO.getEntries(CH2);
    assertEquals(1, second.size());
    assertEquals("خانه", second.get(0).getPersianWord());
    assertEquals(CH2, second.get(0).getChapterId());
}

@Test
public void testGetEntriesEmptyChapterReturnsEmptyList() {
    List<GlossaryEntry> entries = glossaryBO.getEntries(CH1);
    assertNotNull(entries);
    assertTrue(entries.isEmpty());
}

@Test
public void testGetEntriesNullChapterReturnsEmptyList() {
    assertTrue(glossaryBO.getEntries(null).isEmpty());
}

@Test
public void testGetEntriesBlankChapterReturnsEmptyList() {
    assertTrue(glossaryBO.getEntries("  ").isEmpty());
}

@Test
public void testGetEntriesWhenDalReturnsNullGivesEmptyList() {
    useFacade(new NullListDALFacade());
    List<GlossaryEntry> entries = glossaryBO.getEntries(CH1);
    assertNotNull(entries);
    assertTrue(entries.isEmpty());
}

@Test
public void testGetEntryFound() {
    glossaryBO.addEntry(CH1, "سلام", "ہیلو");
    GlossaryEntry found = glossaryBO.getEntry(idOf(CH1, "سلام"));
    assertNotNull(found);
    assertEquals("ہیلو", found.getUrduMeaning());
}

@Test
public void testGetEntryNotFound() {
    assertNull(glossaryBO.getEntry("missing"));
}

@Test
public void testGetEntryNullOrBlankIdReturnsNull() {
    assertNull(glossaryBO.getEntry(null));
    assertNull(glossaryBO.getEntry("  "));
}

@Test
public void testGetChaptersListsAllChapters() {
    assertEquals(2, glossaryBO.getChapters().size());
}

@Test
public void testGetChaptersWhenDalReturnsNullGivesEmptyList() {
    useFacade(new NullListDALFacade());
    List<Chapter> chapters = glossaryBO.getChapters();
    assertNotNull(chapters);
    assertTrue(chapters.isEmpty());
}

@Test
public void testUpdateEntrySuccess() {
    glossaryBO.addEntry(CH1, "سلام", "ہیلو");
    String id = idOf(CH1, "سلام");

    ValidationResult result = glossaryBO.updateEntry(id, "درود", "آداب");
    assertTrue(result.isValid());

    GlossaryEntry updated = dalFacade.getEntryById(id);
    assertEquals("درود", updated.getPersianWord());
    assertEquals("آداب", updated.getUrduMeaning());
}

@Test
public void testUpdateEntryKeepsChapterAndId() {
    glossaryBO.addEntry(CH2, "سلام", "ہیلو");
    String id = idOf(CH2, "سلام");

    glossaryBO.updateEntry(id, "درود", "آداب");

    GlossaryEntry updated = dalFacade.getEntryById(id);
    assertEquals(id, updated.getEntryId());
    assertEquals(CH2, updated.getChapterId());
    assertEquals(1, dalFacade.getEntriesByChapterId(CH2).size());
}

@Test
public void testUpdateOnlyMeaningKeepingSameWordSucceeds() {
    glossaryBO.addEntry(CH1, "سلام", "ہیلو");
    String id = idOf(CH1, "سلام");

    ValidationResult result = glossaryBO.updateEntry(id, "سلام", "السلام علیکم");
    assertTrue(result.isValid());
    assertEquals("السلام علیکم", dalFacade.getEntryById(id).getUrduMeaning());
}

@Test
public void testUpdateWithMissingPersianKeepsOriginal() {
    glossaryBO.addEntry(CH1, "سلام", "ہیلو");
    String id = idOf(CH1, "سلام");

    ValidationResult result = glossaryBO.updateEntry(id, " ", "نیا");

    assertFalse(result.isValid());
    assertEquals("persian", result.getField());
    assertEquals("سلام", dalFacade.getEntryById(id).getPersianWord());
    assertEquals("ہیلو", dalFacade.getEntryById(id).getUrduMeaning());
}

@Test
public void testUpdateWithMissingUrduKeepsOriginal() {
    glossaryBO.addEntry(CH1, "سلام", "ہیلو");
    String id = idOf(CH1, "سلام");

    ValidationResult result = glossaryBO.updateEntry(id, "نیا", " ");

    assertFalse(result.isValid());
    assertEquals("urdu", result.getField());
    assertEquals("سلام", dalFacade.getEntryById(id).getPersianWord());
    assertEquals("ہیلو", dalFacade.getEntryById(id).getUrduMeaning());
}

@Test
public void testUpdateToWordUsedByAnotherEntryFails() {
    glossaryBO.addEntry(CH1, "سلام", "ہیلو");
    glossaryBO.addEntry(CH1, "کتاب", "کتاب");
    String id = idOf(CH1, "کتاب");

    ValidationResult result = glossaryBO.updateEntry(id, "سلام", "کچھ");
    assertFalse(result.isValid());
    assertEquals("persian", result.getField());
    assertEquals("کتاب", dalFacade.getEntryById(id).getPersianWord());
}

@Test
public void testUpdateUnknownEntryFails() {
    ValidationResult result = glossaryBO.updateEntry("missing", "سلام", "ہیلو");
    assertFalse(result.isValid());
    assertEquals("id", result.getField());
}

@Test
public void testUpdateNullIdFails() {
    ValidationResult result = glossaryBO.updateEntry(null, "سلام", "ہیلو");
    assertFalse(result.isValid());
    assertEquals("id", result.getField());
}

@Test
public void testUpdateBlankIdFails() {
    ValidationResult result = glossaryBO.updateEntry("  ", "سلام", "ہیلو");
    assertFalse(result.isValid());
    assertEquals("id", result.getField());
}

@Test
public void testUpdateDatabaseFailureKeepsOriginal() {
    glossaryBO.addEntry(CH1, "سلام", "ہیلو");
    String id = idOf(CH1, "سلام");

    dalFacade.setFailNextWrite(true);
    ValidationResult result = glossaryBO.updateEntry(id, "درود", "آداب");

    assertFalse(result.isValid());
    assertEquals("general", result.getField());
    assertEquals("سلام", dalFacade.getEntryById(id).getPersianWord());
}

@Test
public void testDeleteWarningAsksForConfirmation() {
    String warning = glossaryBO.getDeleteWarning("any");
    assertNotNull(warning);
    assertTrue(warning.toLowerCase().contains("delete"));
}

@Test
public void testDeleteUnconfirmedDoesNotDelete() {
    glossaryBO.addEntry(CH1, "سلام", "ہیلو");
    String id = idOf(CH1, "سلام");

    ValidationResult result = glossaryBO.deleteEntry(id, false);

    assertFalse(result.isValid());
    assertEquals("confirmation", result.getField());
    assertNotNull(dalFacade.getEntryById(id));
}

@Test
public void testDeleteConfirmedRemovesOnlyThatEntry() {
    glossaryBO.addEntry(CH1, "سلام", "ہیلو");
    glossaryBO.addEntry(CH1, "کتاب", "کتاب");
    String id = idOf(CH1, "سلام");

    ValidationResult result = glossaryBO.deleteEntry(id, true);

    assertTrue(result.isValid());
    assertNull(dalFacade.getEntryById(id));
    assertEquals(1, dalFacade.getEntriesByChapterId(CH1).size());
}

@Test
public void testDeletedWordCanBeAddedAgain() {
    glossaryBO.addEntry(CH1, "سلام", "ہیلو");
    glossaryBO.deleteEntry(idOf(CH1, "سلام"), true);
    assertTrue(glossaryBO.addEntry(CH1, "سلام", "ہیلو").isValid());
}

@Test
public void testDeleteNullIdFails() {
    ValidationResult result = glossaryBO.deleteEntry(null, true);
    assertFalse(result.isValid());
    assertEquals("id", result.getField());
}

@Test
public void testDeleteBlankIdFails() {
    ValidationResult result = glossaryBO.deleteEntry("  ", true);
    assertFalse(result.isValid());
    assertEquals("id", result.getField());
}

@Test
public void testDeleteUnknownEntryFails() {
    ValidationResult result = glossaryBO.deleteEntry("missing", true);
    assertFalse(result.isValid());
    assertEquals("id", result.getField());
}

@Test
public void testDeleteDatabaseFailureKeepsEntry() {
    useFacade(new FailingDeleteDALFacade());
    glossaryBO.addEntry(CH1, "سلام", "ہیلو");
    String id = idOf(CH1, "سلام");

    ValidationResult result = glossaryBO.deleteEntry(id, true);

    assertFalse(result.isValid());
    assertEquals("general", result.getField());
    assertNotNull(dalFacade.getEntryById(id));
}

@Test
public void testDeletingChapterRemovesItsGlossaryEntriesOnly() {
    // deleting one chapter should remove only its words doosre chapter ka data stays safe
    glossaryBO.addEntry(CH1, "سلام", "ہیلو");
    glossaryBO.addEntry(CH2, "کتاب", "کتاب");

    dalFacade.deleteChapterCascade(CH1);

    assertTrue(glossaryBO.getEntries(CH1).isEmpty());
    assertEquals(1, glossaryBO.getEntries(CH2).size());
}


}