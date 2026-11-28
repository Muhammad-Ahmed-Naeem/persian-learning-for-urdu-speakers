package com.persianlearning.presentation.controller;

import com.persianlearning.business.bo.GlossaryBO;
import com.persianlearning.model.Chapter; 
import com.persianlearning.model.GlossaryEntry;
import com.persianlearning.presentation.view.GlossaryView;
import com.persianlearning.stubs.InMemoryDALFacade; 
import org.junit.jupiter.api.AfterAll; 
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach; 
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class GlossaryControllerTest {

private static final String CH1 = "chapter-1";

private static String sampleWord;

// fake view banaya hai taake check kar sakun screen par kya show hua
private static class TestGlossaryView extends GlossaryView {
    List<Chapter> displayedChapters;
    List<GlossaryEntry> displayedEntries;
    GlossaryEntry displayedEntry;
    String displayedMessage;

    @Override
    public void displayChapters(List<Chapter> chapters) {
        this.displayedChapters = chapters;
    }

    @Override
    public void displayGlossary(List<GlossaryEntry> entries) {
        this.displayedEntries = entries;
    }

    @Override
    public void displayEntry(GlossaryEntry entry) {
        this.displayedEntry = entry;
    }

    @Override
    public void displayMessage(String message) {
        this.displayedMessage = message;
    }
}

private InMemoryDALFacade dalFacade;
private GlossaryBO glossaryBO;
private TestGlossaryView testView;
private GlossaryController controller;

// test word ek dafa set kar rahe hain taake har test mein use ho sake
@BeforeAll
public static void setUpAll() {
    sampleWord = "سلام";
}

// saare tests khatam hone par static value clear kar do
@AfterAll
public static void tearDownAll() {
    sampleWord = null;
}

// har test ko fresh setup milta hai taake purana data interfere na kare
@BeforeEach
public void setUp() {
    dalFacade = new InMemoryDALFacade();
    dalFacade.addChapter(new Chapter(CH1, "Chapter One"));
    glossaryBO = new GlossaryBO(dalFacade);
    testView = new TestGlossaryView();
    controller = new GlossaryController(glossaryBO, testView);
}

// test ke baad objects aur stored test data clean kar do
@AfterEach
public void tearDown() {
    dalFacade.reset();
    controller = null;
    testView = null;
    glossaryBO = null;
    dalFacade = null;
}

private String firstEntryId() {
    return dalFacade.getEntriesByChapterId(CH1).get(0).getEntryId();
}

@Test
public void testShowChaptersDisplaysChapterList() {
    controller.showChapters();
    assertNotNull(testView.displayedChapters);
    assertEquals(1, testView.displayedChapters.size());
}

@Test
public void testShowGlossaryDisplaysEntries() {
    // do words add karke check kar rahe hain ke dono view mein show hon
    glossaryBO.addEntry(CH1, sampleWord, "ہیلو");
    glossaryBO.addEntry(CH1, "کتاب", "کتاب");

    controller.showGlossary(CH1);

    assertNotNull(testView.displayedEntries);
    assertEquals(2, testView.displayedEntries.size());
}

@Test
public void testShowGlossaryEmptyChapter() {
    controller.showGlossary(CH1);
    assertNotNull(testView.displayedEntries);
    assertTrue(testView.displayedEntries.isEmpty());
}

@Test
public void testViewEntryDisplaysIt() {
    glossaryBO.addEntry(CH1, sampleWord, "ہیلو");

    controller.viewEntry(firstEntryId());

    assertNotNull(testView.displayedEntry);
    assertEquals(sampleWord, testView.displayedEntry.getPersianWord());
}

@Test
public void testViewMissingEntryShowsMessage() {
    // entry nahi milti toh view ko error message milna chahiye
    controller.viewEntry("missing");
    assertNull(testView.displayedEntry);
    assertTrue(testView.displayedMessage.toLowerCase().contains("not found"));
}

@Test
public void testAddEntrySuccessShowsMessageAndRefreshesList() {
    controller.addEntry(CH1, sampleWord, "ہیلو");

    assertTrue(testView.displayedMessage.toLowerCase().contains("success"));
    assertNotNull(testView.displayedEntries);
    assertEquals(1, testView.displayedEntries.size());
    assertEquals(1, dalFacade.getEntriesByChapterId(CH1).size());
}

@Test
public void testAddEntryMissingPersianShowsErrorAndSavesNothing() {
    controller.addEntry(CH1, "  ", "ہیلو");

    assertTrue(testView.displayedMessage.toLowerCase().contains("persian"));
    assertTrue(testView.displayedMessage.toLowerCase().contains("empty"));
    assertTrue(dalFacade.getEntriesByChapterId(CH1).isEmpty());
    assertNull(testView.displayedEntries);
}

@Test
public void testAddEntryMissingUrduShowsErrorAndSavesNothing() {
    controller.addEntry(CH1, sampleWord, "");

    assertTrue(testView.displayedMessage.toLowerCase().contains("urdu"));
    assertTrue(dalFacade.getEntriesByChapterId(CH1).isEmpty());
}

@Test
public void testAddDuplicateWordShowsError() {
    // same Persian word dobara add nahi hona chahiye
    controller.addEntry(CH1, sampleWord, "ہیلو");
    controller.addEntry(CH1, sampleWord, "آداب");

    assertTrue(testView.displayedMessage.toLowerCase().contains("already exists"));
    assertEquals(1, dalFacade.getEntriesByChapterId(CH1).size());
}

@Test
public void testEditEntrySuccessRefreshesCurrentChapter() {
    glossaryBO.addEntry(CH1, sampleWord, "ہیلو");
    String id = firstEntryId();
    controller.showGlossary(CH1);

    controller.editEntry(id, "درود", "آداب");

    assertTrue(testView.displayedMessage.toLowerCase().contains("success"));
    assertEquals("درود", dalFacade.getEntryById(id).getPersianWord());
    assertEquals("درود", testView.displayedEntries.get(0).getPersianWord());
}

@Test
public void testEditEntrySuccessWithoutShownChapterDoesNotRefresh() {
    glossaryBO.addEntry(CH1, sampleWord, "ہیلو");
    String id = firstEntryId();

    controller.editEntry(id, "درود", "آداب");

    assertTrue(testView.displayedMessage.toLowerCase().contains("success"));
    assertEquals("درود", dalFacade.getEntryById(id).getPersianWord());
    assertNull(testView.displayedEntries);
}

@Test
public void testEditEntryInvalidShowsErrorAndKeepsOriginal() {
    glossaryBO.addEntry(CH1, sampleWord, "ہیلو");
    String id = firstEntryId();

    controller.editEntry(id, "", "آداب");

    assertTrue(testView.displayedMessage.toLowerCase().contains("empty"));
    assertEquals(sampleWord, dalFacade.getEntryById(id).getPersianWord());
}

@Test
public void testDeleteEntryConfirmedRefreshesList() {
    glossaryBO.addEntry(CH1, sampleWord, "ہیلو");
    String id = firstEntryId();
    controller.showGlossary(CH1);

    controller.deleteEntry(id, true);

    assertTrue(testView.displayedMessage.toLowerCase().contains("success"));
    assertNull(dalFacade.getEntryById(id));
    assertTrue(testView.displayedEntries.isEmpty());
}

@Test
public void testDeleteEntryConfirmedWithoutShownChapter() {
    glossaryBO.addEntry(CH1, sampleWord, "ہیلو");
    String id = firstEntryId();

    controller.deleteEntry(id, true);

    assertTrue(testView.displayedMessage.toLowerCase().contains("success"));
    assertNull(dalFacade.getEntryById(id));
    assertNull(testView.displayedEntries);
}

@Test
public void testDeleteEntryCancelledLeavesEntry() {
    glossaryBO.addEntry(CH1, sampleWord, "ہیلو");
    String id = firstEntryId();

    controller.deleteEntry(id, false);

    assertNotNull(testView.displayedMessage);
    assertTrue(testView.displayedMessage.toLowerCase().contains("not"));
    assertNotNull(dalFacade.getEntryById(id));
}

@Test
public void testDeleteWarningComesFromBusinessLayer() {
    String warning = controller.getDeleteWarning("any");
    assertNotNull(warning);
    assertTrue(warning.toLowerCase().contains("delete"));
}


}