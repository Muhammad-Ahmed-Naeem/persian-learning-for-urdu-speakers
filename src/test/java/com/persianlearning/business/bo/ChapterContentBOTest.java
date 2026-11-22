package com.persianlearning.business.bo;

import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.model.Chapter;
import com.persianlearning.model.ChapterComponent;
import com.persianlearning.model.ComponentType;
import com.persianlearning.model.GlossaryEntry;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test suite for ChapterContentBO (UC-03 - Iteration 1).
 * Tests Node Coverage, Edge Coverage, Edge-Pair Coverage, and exception handling using custom stubs.
 */
public class ChapterContentBOTest {

    private InMemoryDALFacade dalFacade;
    private ChapterContentBO contentBO;

    private static final String CH_ID = "ch-content-1";
    private static final String COMP_ID_1 = "comp-1";
    private static final String COMP_ID_2 = "comp-2";
    private static final String GLOSSARY_COMP_ID = "comp-glossary";

    @BeforeEach
    public void setUp() {
        dalFacade = new InMemoryDALFacade();
        dalFacade.addChapter(new Chapter(CH_ID, "فصل اول"));

        ChapterComponent comp1 = new ChapterComponent(COMP_ID_1, CH_ID, ComponentType.LEARNING_OBJECTIVES, 1, "");
        ChapterComponent comp2 = new ChapterComponent(COMP_ID_2, CH_ID, ComponentType.PERSIAN_DIALOGUE, 2, "");
        dalFacade.saveStructure(CH_ID, Arrays.asList(comp1, comp2));

        contentBO = new ChapterContentBO(dalFacade);
    }

    @AfterEach
    public void tearDown() {
        dalFacade.reset();
        dalFacade = null;
        contentBO = null;
    }

    // ==========================================
    // 1. Constructor & Boundary Checks
    // ==========================================

    @Test
    @DisplayName("Constructor with null DAL facade throws IllegalArgumentException")
    public void testConstructorNullDalFails() {
        assertThrows(IllegalArgumentException.class, () -> new ChapterContentBO(null));
    }

    // ==========================================
    // 2. getConfiguredComponents
    // ==========================================

    @Test
    @DisplayName("getConfiguredComponents returns ordered list for valid chapter")
    public void testGetConfiguredComponentsSuccess() {
        List<ChapterComponent> list = contentBO.getConfiguredComponents(CH_ID);
        assertEquals(2, list.size());
        assertEquals(ComponentType.LEARNING_OBJECTIVES, list.get(0).getType());
    }

    @Test
    @DisplayName("getConfiguredComponents returns empty list for null or blank chapter ID")
    public void testGetConfiguredComponentsBlankId() {
        assertTrue(contentBO.getConfiguredComponents(null).isEmpty());
        assertTrue(contentBO.getConfiguredComponents("   ").isEmpty());
    }

    @Test
    @DisplayName("getConfiguredComponents returns empty list when DAL throws exception")
    public void testGetConfiguredComponentsExceptionHandling() {
        InMemoryDALFacade throwingStub = new InMemoryDALFacade() {
            @Override
            public List<ChapterComponent> getComponentsByChapterId(String id) {
                throw new RuntimeException("Database connection timeout");
            }
        };
        ChapterContentBO bo = new ChapterContentBO(throwingStub);
        List<ChapterComponent> list = bo.getConfiguredComponents(CH_ID);
        assertNotNull(list);
        assertTrue(list.isEmpty());
    }

    // ==========================================
    // 3. saveContent
    // ==========================================

    @Test
    @DisplayName("saveContent with valid Persian text succeeds")
    public void testSaveContentSuccess() {
        String persianText = "هدف این درس آشنایی با مکالمه روزمره فارسی است.";
        ValidationResult result = contentBO.saveContent(COMP_ID_1, persianText);
        assertTrue(result.isValid());

        ChapterComponent updated = dalFacade.getComponentById(COMP_ID_1);
        assertEquals(persianText, updated.getContent());
    }

    @Test
    @DisplayName("saveContent with null or blank component ID fails")
    public void testSaveContentBlankComponentIdFails() {
        ValidationResult r1 = contentBO.saveContent(null, "متن معتبر");
        assertFalse(r1.isValid());
        assertEquals("componentId", r1.getField());

        ValidationResult r2 = contentBO.saveContent("   ", "متن معتبر");
        assertFalse(r2.isValid());
        assertEquals("componentId", r2.getField());
    }

    @Test
    @DisplayName("saveContent with blank content fails via validator")
    public void testSaveContentBlankContentFails() {
        ValidationResult result = contentBO.saveContent(COMP_ID_1, "   ");
        assertFalse(result.isValid());
        assertEquals("content", result.getField());
    }

    @Test
    @DisplayName("saveContent returns error when DAL write fails")
    public void testSaveContentDalWriteFailure() {
        dalFacade.setFailNextWrite(true);
        ValidationResult result = contentBO.saveContent(COMP_ID_1, "متن تستی");
        assertFalse(result.isValid());
        assertEquals("content", result.getField());
    }

    @Test
    @DisplayName("saveContent catches unexpected DAL exception gracefully")
    public void testSaveContentExceptionHandling() {
        InMemoryDALFacade throwingStub = new InMemoryDALFacade() {
            @Override
            public boolean updateComponentContent(String componentId, String content) {
                throw new RuntimeException("Deadlock detected");
            }
        };
        ChapterContentBO bo = new ChapterContentBO(throwingStub);
        ValidationResult result = bo.saveContent(COMP_ID_1, "متن تستی");
        assertFalse(result.isValid());
        assertEquals("general", result.getField());
        assertTrue(result.getMessage().contains("Deadlock detected"));
    }

    // ==========================================
    // 4. removeContent
    // ==========================================

    @Test
    @DisplayName("removeContent empties content while preserving component structure")
    public void testRemoveContentSuccess() {
        contentBO.saveContent(COMP_ID_1, "متن موقت");
        ValidationResult result = contentBO.removeContent(COMP_ID_1);
        assertTrue(result.isValid());

        ChapterComponent comp = dalFacade.getComponentById(COMP_ID_1);
        assertNotNull(comp);
        assertEquals("", comp.getContent());
    }

    @Test
    @DisplayName("removeContent with null or blank component ID fails")
    public void testRemoveContentBlankComponentIdFails() {
        ValidationResult result = contentBO.removeContent(null);
        assertFalse(result.isValid());
        assertEquals("componentId", result.getField());
    }

    @Test
    @DisplayName("removeContent catches unexpected DAL exception gracefully")
    public void testRemoveContentExceptionHandling() {
        InMemoryDALFacade throwingStub = new InMemoryDALFacade() {
            @Override
            public boolean updateComponentContent(String componentId, String content) {
                throw new RuntimeException("Disk full");
            }
        };
        ChapterContentBO bo = new ChapterContentBO(throwingStub);
        ValidationResult result = bo.removeContent(COMP_ID_1);
        assertFalse(result.isValid());
        assertEquals("general", result.getField());
    }

    // ==========================================
    // 5. isChapterComplete
    // ==========================================

    @Test
    @DisplayName("isChapterComplete returns false when components have empty content")
    public void testIsChapterCompleteIncomplete() {
        contentBO.saveContent(COMP_ID_1, "متن بخش اول");
        // comp2 content is still empty
        assertFalse(contentBO.isChapterComplete(CH_ID));
    }

    @Test
    @DisplayName("isChapterComplete returns true when all regular components are filled")
    public void testIsChapterCompleteSuccess() {
        contentBO.saveContent(COMP_ID_1, "اهداف درس اول");
        contentBO.saveContent(COMP_ID_2, "سلام! حال شما چطور است؟");
        assertTrue(contentBO.isChapterComplete(CH_ID));
    }

    @Test
    @DisplayName("isChapterComplete with GLOSSARY component checks glossary entries")
    public void testIsChapterCompleteWithGlossaryComponent() {
        ChapterComponent comp1 = new ChapterComponent(COMP_ID_1, CH_ID, ComponentType.LEARNING_OBJECTIVES, 1, "");
        ChapterComponent comp2 = new ChapterComponent(COMP_ID_2, CH_ID, ComponentType.PERSIAN_DIALOGUE, 2, "");
        ChapterComponent glossaryComp = new ChapterComponent(GLOSSARY_COMP_ID, CH_ID, ComponentType.GLOSSARY, 3, "");
        dalFacade.saveStructure(CH_ID, Arrays.asList(comp1, comp2, glossaryComp));

        contentBO.saveContent(COMP_ID_1, "اهداف");
        contentBO.saveContent(COMP_ID_2, "مکالمه");

        // Glossary has 0 entries
        assertFalse(contentBO.isChapterComplete(CH_ID));

        // Add glossary entry
        dalFacade.addEntry(new GlossaryEntry("entry-1", CH_ID, "سلام", "ہیلو"));
        assertTrue(contentBO.isChapterComplete(CH_ID));
    }

    @Test
    @DisplayName("isChapterComplete returns false for null/empty chapter ID or empty components")
    public void testIsChapterCompleteEmptyChapter() {
        assertFalse(contentBO.isChapterComplete(null));
        assertFalse(contentBO.isChapterComplete("   "));
        assertFalse(contentBO.isChapterComplete("non-existent-ch"));
    }

    @Test
    @DisplayName("isChapterComplete handles DAL exception gracefully")
    public void testIsChapterCompleteExceptionHandling() {
        InMemoryDALFacade throwingStub = new InMemoryDALFacade() {
            @Override
            public List<ChapterComponent> getComponentsByChapterId(String id) {
                throw new RuntimeException("SQL query error");
            }
        };
        ChapterContentBO bo = new ChapterContentBO(throwingStub);
        assertFalse(bo.isChapterComplete(CH_ID));
    }
}
