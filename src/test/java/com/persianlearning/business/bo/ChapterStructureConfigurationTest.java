package com.persianlearning.business.bo;

import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.model.Chapter;
import com.persianlearning.model.ChapterComponent;
import com.persianlearning.model.ComponentType;
import com.persianlearning.model.GlossaryEntry;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class ChapterStructureConfigurationTest {

    private RecordingDALFacade facade;
    private ChapterStructureBO structureBO;

    @BeforeEach
    public void setUp() {
        facade = new RecordingDALFacade();
        facade.addChapter(new Chapter("chapter-1", "فصل اول"));
        structureBO = new ChapterStructureBO(facade);
    }

    @Test
    public void nullChapterIdIsRejectedWithoutDataAccess() {
        assertRejectedWithoutDataAccess(null, Collections.singletonList(ComponentType.GLOSSARY), "id");
    }

    @Test
    public void blankChapterIdIsRejectedWithoutDataAccess() {
        assertRejectedWithoutDataAccess(" \t ", Collections.singletonList(ComponentType.GLOSSARY), "id");
    }

    @Test
    public void nullSelectionIsRejectedWithoutDataAccess() {
        assertRejectedWithoutDataAccess("chapter-1", null, "structure");
    }

    @Test
    public void emptySelectionIsRejectedWithoutDataAccess() {
        assertRejectedWithoutDataAccess("chapter-1", Collections.<ComponentType>emptyList(), "structure");
    }

    @Test
    public void missingGlossaryIsRejectedWithoutDataAccess() {
        assertRejectedWithoutDataAccess("chapter-1", Collections.singletonList(ComponentType.EXAMPLES), "structure");
    }

    @Test
    public void duplicateTypesAreRejectedWithoutDataAccess() {
        assertRejectedWithoutDataAccess("chapter-1", Arrays.asList(
                ComponentType.GLOSSARY, ComponentType.EXAMPLES, ComponentType.EXAMPLES), "structure");
    }

    @Test
    public void nullTypeIsRejectedWithoutDataAccess() {
        assertRejectedWithoutDataAccess("chapter-1", Arrays.asList(ComponentType.GLOSSARY, null), "structure");
    }

    @Test
    public void unknownChapterIsRejectedBeforeReadingOrSavingComponents() {
        ValidationResult result = structureBO.configureStructure(
                "missing-chapter", Collections.singletonList(ComponentType.GLOSSARY));

        assertError(result, "id");
        assertEquals(1, facade.chapterReads);
        assertEquals(0, facade.structureReads);
        assertEquals(0, facade.saveCalls);
    }

    @Test
    public void initialStructureUsesUniqueUuidsBlankContentAndZeroBasedOrder() {
        List<ComponentType> requested = Collections.unmodifiableList(Arrays.asList(
                ComponentType.EXAMPLES, ComponentType.GLOSSARY, ComponentType.PERSIAN_DIALOGUE));

        ValidationResult result = structureBO.configureStructure("chapter-1", requested);

        assertTrue(result.isValid());
        assertNull(result.getField());
        assertNull(result.getMessage());
        List<ChapterComponent> saved = facade.savedStructure("chapter-1");
        assertTypesAndOrder(saved, requested);
        Set<String> ids = new HashSet<>();
        for (ChapterComponent component : saved) {
            assertEquals("chapter-1", component.getChapterId());
            assertEquals("", component.getContent());
            assertEquals(component.getComponentId(), UUID.fromString(component.getComponentId()).toString());
            assertTrue(ids.add(component.getComponentId()));
        }
        assertEquals(Arrays.asList(ComponentType.EXAMPLES, ComponentType.GLOSSARY,
                ComponentType.PERSIAN_DIALOGUE), requested);
        assertEquals(1, facade.saveCalls);
    }

    @Test
    public void glossaryOnlyStructureCanBeSavedWithoutContent() {
        assertTrue(structureBO.configureStructure("chapter-1",
                Collections.singletonList(ComponentType.GLOSSARY)).isValid());

        assertTypesAndOrder(facade.savedStructure("chapter-1"),
                Collections.singletonList(ComponentType.GLOSSARY));
        assertEquals("", facade.savedStructure("chapter-1").get(0).getContent());
    }

    @Test
    public void reorderingRetainsIdsAndContentWithoutMutatingLoadedObjects() {
        List<ChapterComponent> original = seedExistingStructure();
        List<ComponentType> requested = Arrays.asList(ComponentType.GLOSSARY, ComponentType.EXAMPLES);

        assertTrue(structureBO.configureStructure("chapter-1", requested).isValid());

        List<ChapterComponent> saved = facade.savedStructure("chapter-1");
        assertTypesAndOrder(saved, requested);
        assertEquals("glossary-id", saved.get(0).getComponentId());
        assertEquals("واژه — لفظ", saved.get(0).getContent());
        assertEquals("examples-id", saved.get(1).getComponentId());
        assertEquals("سلام — اردو مثال", saved.get(1).getContent());
        assertNotSame(original.get(1), saved.get(0));
        assertNotSame(original.get(0), saved.get(1));
        assertOriginalValues(original);
    }

    @Test
    public void addingTypeCreatesOnlyTheNewComponentWithBlankContent() {
        seedExistingStructure();
        List<ComponentType> requested = Arrays.asList(
                ComponentType.EXAMPLES, ComponentType.GRAMMAR_NOTE, ComponentType.GLOSSARY);

        assertTrue(structureBO.configureStructure("chapter-1", requested).isValid());

        List<ChapterComponent> saved = facade.savedStructure("chapter-1");
        assertTypesAndOrder(saved, requested);
        assertEquals("examples-id", saved.get(0).getComponentId());
        assertEquals("سلام — اردو مثال", saved.get(0).getContent());
        assertEquals("glossary-id", saved.get(2).getComponentId());
        assertEquals("واژه — لفظ", saved.get(2).getContent());
        ChapterComponent added = saved.get(1);
        assertNotNull(UUID.fromString(added.getComponentId()));
        assertEquals("chapter-1", added.getChapterId());
        assertEquals("", added.getContent());
    }

    @Test
    public void removingTypeOmitsItsComponentAndPreservesGlossaryEntries() {
        seedExistingStructure();
        facade.addEntry(new GlossaryEntry("entry-1", "chapter-1", "سلام", "سلام"));

        assertTrue(structureBO.configureStructure("chapter-1",
                Collections.singletonList(ComponentType.GLOSSARY)).isValid());

        List<ChapterComponent> saved = facade.savedStructure("chapter-1");
        assertTypesAndOrder(saved, Collections.singletonList(ComponentType.GLOSSARY));
        assertEquals("glossary-id", saved.get(0).getComponentId());
        assertNull(facade.getComponentById("examples-id"));
        assertEquals("سلام", facade.getEntryById("entry-1").getPersianWord());
        assertEquals(0, facade.glossaryDeleteCalls);
    }

    @Test
    public void unchangedSelectionKeepsTheSameIdsAndContentOnRepeatedSaves() {
        seedExistingStructure();
        List<ComponentType> requested = Arrays.asList(ComponentType.EXAMPLES, ComponentType.GLOSSARY);

        assertTrue(structureBO.configureStructure("chapter-1", requested).isValid());
        assertTrue(structureBO.configureStructure("chapter-1", requested).isValid());

        assertOriginalValues(facade.savedStructure("chapter-1"));
        assertEquals(2, facade.saveCalls);
    }

    @Test
    public void savingOneChapterLeavesOtherChapterAndItsGlossaryUnchanged() {
        seedExistingStructure();
        facade.addChapter(new Chapter("chapter-2", "Other chapter"));
        facade.seedStructure("chapter-2", Collections.singletonList(
                new ChapterComponent("other-component", "chapter-2", ComponentType.GLOSSARY, 0, "Other content")));
        facade.addEntry(new GlossaryEntry("other-entry", "chapter-2", "کتاب", "کتاب"));

        assertTrue(structureBO.configureStructure("chapter-1",
                Collections.singletonList(ComponentType.GLOSSARY)).isValid());

        ChapterComponent other = facade.savedStructure("chapter-2").get(0);
        assertEquals("other-component", other.getComponentId());
        assertEquals("Other content", other.getContent());
        assertEquals("کتاب", facade.getEntryById("other-entry").getUrduMeaning());
        assertEquals("فصل اول", facade.savedChapter("chapter-1").getTitle());
    }

    @Test
    public void falseSaveResultPreservesSavedStructureAndLoadedObjects() {
        List<ChapterComponent> original = seedExistingStructure();
        facade.setFailNextWrite(true);

        ValidationResult result = structureBO.configureStructure("chapter-1",
                Arrays.asList(ComponentType.GLOSSARY, ComponentType.GRAMMAR_NOTE, ComponentType.EXAMPLES));

        assertError(result, "general");
        assertEquals(1, facade.saveCalls);
        assertTypesAndOrder(facade.lastAttemptedStructure, Arrays.asList(
                ComponentType.GLOSSARY, ComponentType.GRAMMAR_NOTE, ComponentType.EXAMPLES));
        assertOriginalValues(original);
        assertOriginalValues(facade.savedStructure("chapter-1"));
    }

    @Test
    public void saveExceptionReturnsAnErrorAndPreservesSavedStructure() {
        seedExistingStructure();
        facade.saveFailure = dataFailure();

        ValidationResult result = structureBO.configureStructure("chapter-1",
                Arrays.asList(ComponentType.GLOSSARY, ComponentType.EXAMPLES));

        assertError(result, "general");
        assertEquals(1, facade.saveCalls);
        assertOriginalValues(facade.savedStructure("chapter-1"));
    }

    @Test
    public void structureReadFailurePreventsAnySave() {
        seedExistingStructure();
        facade.structureReadFailure = dataFailure();

        ValidationResult result = structureBO.configureStructure("chapter-1",
                Collections.singletonList(ComponentType.GLOSSARY));

        assertError(result, "general");
        assertEquals(1, facade.structureReads);
        assertEquals(0, facade.saveCalls);
        assertOriginalValues(facade.savedStructure("chapter-1"));
    }

    @Test
    public void chapterReadFailurePreventsReadingComponentsOrSaving() {
        facade.chapterReadFailure = dataFailure();

        ValidationResult result = structureBO.configureStructure("chapter-1",
                Collections.singletonList(ComponentType.GLOSSARY));

        assertError(result, "general");
        assertEquals(0, facade.structureReads);
        assertEquals(0, facade.saveCalls);
    }

    @Test
    public void chapterIdIsTrimmedForLookupAndEverySavedComponent() {
        assertTrue(structureBO.configureStructure("  chapter-1  ",
                Collections.singletonList(ComponentType.GLOSSARY)).isValid());

        assertEquals("chapter-1", facade.lastChapterId);
        assertEquals("chapter-1", facade.lastStructureChapterId);
        assertEquals("chapter-1", facade.lastSavedChapterId);
        assertEquals("chapter-1", facade.savedStructure("chapter-1").get(0).getChapterId());
    }

    @Test
    public void selectionIsSnapshottedBeforeDatabaseReads() {
        List<ComponentType> requested = new ArrayList<>(Arrays.asList(
                ComponentType.EXAMPLES, ComponentType.GLOSSARY));
        facade.onStructureRead = requested::clear;

        assertTrue(structureBO.configureStructure("chapter-1", requested).isValid());

        assertTypesAndOrder(facade.savedStructure("chapter-1"),
                Arrays.asList(ComponentType.EXAMPLES, ComponentType.GLOSSARY));
    }

    @Test
    public void failedSaveCanBeRetriedWithoutLosingRetainedComponents() {
        seedExistingStructure();
        List<ComponentType> requested = Arrays.asList(
                ComponentType.GLOSSARY, ComponentType.GRAMMAR_NOTE, ComponentType.EXAMPLES);
        facade.setFailNextWrite(true);

        assertFalse(structureBO.configureStructure("chapter-1", requested).isValid());
        assertTrue(structureBO.configureStructure("chapter-1", requested).isValid());

        List<ChapterComponent> saved = facade.savedStructure("chapter-1");
        assertTypesAndOrder(saved, requested);
        assertEquals("glossary-id", saved.get(0).getComponentId());
        assertEquals("examples-id", saved.get(2).getComponentId());
        assertEquals("سلام — اردو مثال", saved.get(2).getContent());
    }

    private List<ChapterComponent> seedExistingStructure() {
        List<ChapterComponent> original = Arrays.asList(
                new ChapterComponent("examples-id", "chapter-1", ComponentType.EXAMPLES, 0, "سلام — اردو مثال"),
                new ChapterComponent("glossary-id", "chapter-1", ComponentType.GLOSSARY, 1, "واژه — لفظ"));
        facade.seedStructure("chapter-1", original);
        return original;
    }

    private void assertRejectedWithoutDataAccess(String id, List<ComponentType> requested, String field) {
        seedExistingStructure();

        assertError(structureBO.configureStructure(id, requested), field);

        assertEquals(0, facade.chapterReads);
        assertEquals(0, facade.structureReads);
        assertEquals(0, facade.saveCalls);
        assertOriginalValues(facade.savedStructure("chapter-1"));
    }

    private void assertOriginalValues(List<ChapterComponent> components) {
        assertTypesAndOrder(components, Arrays.asList(ComponentType.EXAMPLES, ComponentType.GLOSSARY));
        assertEquals("examples-id", components.get(0).getComponentId());
        assertEquals("سلام — اردو مثال", components.get(0).getContent());
        assertEquals("glossary-id", components.get(1).getComponentId());
        assertEquals("واژه — لفظ", components.get(1).getContent());
    }

    private void assertTypesAndOrder(List<ChapterComponent> components, List<ComponentType> requested) {
        assertEquals(requested.size(), components.size());
        for (int index = 0; index < requested.size(); index++) {
            assertEquals(requested.get(index), components.get(index).getType());
            assertEquals(index, components.get(index).getOrderIndex());
        }
    }

    private void assertError(ValidationResult result, String field) {
        assertFalse(result.isValid());
        assertEquals(field, result.getField());
        assertNotNull(result.getMessage());
        assertFalse(result.getMessage().trim().isEmpty());
    }

    private DataAccessException dataFailure() {
        return new DataAccessException("Test data failure", new SQLException("Test database failure"));
    }

    private static class RecordingDALFacade extends InMemoryDALFacade {
        private int chapterReads;
        private int structureReads;
        private int saveCalls;
        private int glossaryDeleteCalls;
        private String lastChapterId;
        private String lastStructureChapterId;
        private String lastSavedChapterId;
        private List<ChapterComponent> lastAttemptedStructure;
        private DataAccessException chapterReadFailure;
        private DataAccessException structureReadFailure;
        private DataAccessException saveFailure;
        private Runnable onStructureRead;

        void seedStructure(String chapterId, List<ChapterComponent> components) {
            super.saveStructure(chapterId, components);
        }

        List<ChapterComponent> savedStructure(String chapterId) {
            return super.getComponentsByChapterId(chapterId);
        }

        Chapter savedChapter(String chapterId) {
            return super.getChapterById(chapterId);
        }

        @Override
        public Chapter getChapterById(String id) {
            chapterReads++;
            lastChapterId = id;
            if (chapterReadFailure != null) {
                throw chapterReadFailure;
            }
            return super.getChapterById(id);
        }

        @Override
        public List<ChapterComponent> getComponentsByChapterId(String chapterId) {
            structureReads++;
            lastStructureChapterId = chapterId;
            if (structureReadFailure != null) {
                throw structureReadFailure;
            }
            if (onStructureRead != null) {
                onStructureRead.run();
            }
            return super.getComponentsByChapterId(chapterId);
        }

        @Override
        public boolean saveStructure(String chapterId, List<ChapterComponent> components) {
            saveCalls++;
            lastSavedChapterId = chapterId;
            lastAttemptedStructure = new ArrayList<>(components);
            if (saveFailure != null) {
                throw saveFailure;
            }
            return super.saveStructure(chapterId, components);
        }

        @Override
        public boolean deleteEntriesByChapterId(String chapterId) {
            glossaryDeleteCalls++;
            throw new AssertionError("Configuring structure must not delete glossary entries");
        }
    }
}
