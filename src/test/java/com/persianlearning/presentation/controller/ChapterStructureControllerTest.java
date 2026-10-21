package com.persianlearning.presentation.controller;

import com.persianlearning.business.bo.ChapterStructureBO;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.model.Chapter;
import com.persianlearning.model.ChapterComponent;
import com.persianlearning.model.ComponentType;
import com.persianlearning.presentation.view.ChapterStructureView;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class ChapterStructureControllerTest {

    private List<String> events;
    private RecordingStructureBO structureBO;
    private RecordingView view;
    private ChapterStructureController controller;

    @BeforeEach
    public void setUp() {
        events = new ArrayList<>();
        structureBO = new RecordingStructureBO(events);
        view = new RecordingView(events);
        controller = new ChapterStructureController(structureBO, view);
    }

    @Test
    public void constructorConnectsViewWithoutLoadingOrSaving() {
        assertSame(controller, view.attachedController);
        assertTrue(events.isEmpty());
    }

    @Test
    public void missingBusinessObjectIsRejected() {
        assertThrows(NullPointerException.class, () -> new ChapterStructureController(null, view));
    }

    @Test
    public void missingViewIsRejected() {
        assertThrows(NullPointerException.class, () -> new ChapterStructureController(structureBO, null));
    }

    @Test
    public void supportedTypesAreObtainedFromBusinessObjectAndDisplayed() {
        controller.showSupportedComponents();

        assertEquals(structureBO.supported, view.supported);
        assertEquals(Arrays.asList("bo.supported", "view.supported"), events);
        assertEquals(0, view.structureDisplays);
    }

    @Test
    public void availableChaptersAreReturnedWithoutReplacingTheEditorDraft() {
        List<ChapterComponent> draft = structureBO.loaded;
        view.structure = draft;

        List<Chapter> chapters = controller.getAvailableChapters();

        assertSame(structureBO.availableChapters, chapters);
        assertEquals("chapter-1", chapters.get(0).getChapterId());
        assertEquals("chapter-2", chapters.get(1).getChapterId());
        assertEquals("سلام اور تعارف", chapters.get(0).getTitle());
        assertEquals(chapters.get(0).getTitle(), chapters.get(1).getTitle());
        assertSame(draft, view.structure);
        assertNull(view.message);
        assertEquals(Collections.singletonList("bo.chapters"), events);
    }

    @Test
    public void noAvailableChaptersIsReturnedWithoutDisplayingAMessage() {
        structureBO.availableChapters = Collections.emptyList();

        assertTrue(controller.getAvailableChapters().isEmpty());

        assertNull(view.message);
        assertEquals(Collections.singletonList("bo.chapters"), events);
    }

    @Test
    public void chapterLookupFailurePropagatesWithoutReplacingTheDraftOrDisplayingSuccess() {
        List<ChapterComponent> draft = structureBO.loaded;
        view.structure = draft;
        structureBO.chapterLookupFailure = dataFailure();

        DataAccessException failure = assertThrows(DataAccessException.class,
                () -> controller.getAvailableChapters());

        assertSame(structureBO.chapterLookupFailure, failure);
        assertSame(draft, view.structure);
        assertNull(view.message);
        assertEquals(Collections.singletonList("bo.chapters"), events);
    }

    @Test
    public void realBusinessObjectReturnsUpdatedChapterChoicesWithoutSavingStructure() {
        FlowDALFacade facade = seededFacade();
        List<ChapterComponent> savedStructure = facade.savedStructure();
        ChapterStructureController flow = new ChapterStructureController(new ChapterStructureBO(facade), view);
        assertEquals("فصل اول", flow.getAvailableChapters().get(0).getTitle());
        facade.updateChapter(new Chapter("chapter-1", "نیا عنوان"));
        facade.addChapter(new Chapter("chapter-2", "روزمرہ کی گفتگو"));

        List<Chapter> chapters = flow.getAvailableChapters();

        assertEquals(2, chapters.size());
        assertEquals("chapter-1", chapters.get(0).getChapterId());
        assertEquals("نیا عنوان", chapters.get(0).getTitle());
        assertEquals("chapter-2", chapters.get(1).getChapterId());
        assertEquals("روزمرہ کی گفتگو", chapters.get(1).getTitle());
        assertEquals(savedStructure, facade.savedStructure());
        assertEquals(0, facade.saveCalls);
        assertTrue(events.isEmpty(), "Chapter lookup must not load or replace the editor view");
    }

    @Test
    public void savedStructureIsLoadedAndDisplayedWithExistingData() {
        controller.loadStructure("chapter-1");

        assertEquals("chapter-1", structureBO.lastLoadedId);
        assertSame(structureBO.loaded, view.structure);
        assertEquals("examples-id", view.structure.get(0).getComponentId());
        assertEquals("سلام — اردو مثال", view.structure.get(0).getContent());
        assertEquals(Arrays.asList("bo.load", "view.structure"), events);
        assertNull(view.message);
    }

    @Test
    public void successfulEmptyLoadClearsThePreviouslyDisplayedStructure() {
        view.structure = structureBO.loaded;
        structureBO.loaded = Collections.emptyList();

        controller.loadStructure("chapter-1");

        assertTrue(view.structure.isEmpty());
        assertEquals(1, view.structureDisplays);
        assertNull(view.message);
    }

    @Test
    public void invalidChapterIdShowsTheBusinessValidationMessage() {
        structureBO.loadFailure = new IllegalArgumentException("Chapter ID is required.");

        controller.loadStructure(null);

        assertEquals("Chapter ID is required.", view.message);
        assertEquals(0, view.structureDisplays);
        assertEquals(Arrays.asList("bo.load", "view.message"), events);
    }

    @Test
    public void loadFailurePreservesTheViewAndHidesDatabaseDetails() {
        List<ChapterComponent> draft = structureBO.loaded;
        view.structure = draft;
        structureBO.loadFailure = dataFailure();

        controller.loadStructure("chapter-1");

        assertSame(draft, view.structure);
        assertEquals(0, view.structureDisplays);
        assertEquals("Could not load the chapter structure. Please try again.", view.message);
        assertFalse(view.message.contains("Internal database detail"));
    }

    @Test
    public void successfulSaveReloadsAndDisplaysBeforeReportingSuccess() {
        List<ComponentType> requested = Arrays.asList(ComponentType.EXAMPLES, ComponentType.GLOSSARY);

        controller.saveStructure("chapter-1", requested);

        assertEquals("chapter-1", structureBO.lastSavedId);
        assertSame(requested, structureBO.lastRequestedTypes);
        assertEquals("chapter-1", structureBO.lastLoadedId);
        assertSame(structureBO.loaded, view.structure);
        assertEquals("Chapter structure saved successfully.", view.message);
        assertEquals(Arrays.asList("bo.save", "bo.load", "view.structure", "view.message"), events);
    }

    @Test
    public void validationFailureShowsItsMessageWithoutReloadingOrReplacingDraft() {
        List<ChapterComponent> draft = structureBO.loaded;
        view.structure = draft;
        structureBO.saveResult = ValidationResult.error("structure", "Every chapter must include GLOSSARY.");

        controller.saveStructure("chapter-1", Collections.singletonList(ComponentType.EXAMPLES));

        assertEquals("Every chapter must include GLOSSARY.", view.message);
        assertSame(draft, view.structure);
        assertEquals(0, view.structureDisplays);
        assertEquals(Arrays.asList("bo.save", "view.message"), events);
    }

    @Test
    public void unexpectedDataAccessFailureDoesNotReportAnUnconfirmedSaveAsSuccessful() {
        structureBO.saveFailure = dataFailure();

        controller.saveStructure("chapter-1", Collections.singletonList(ComponentType.GLOSSARY));

        assertEquals("Could not confirm whether the structure was saved. "
                + "Reload the chapter before trying again.", view.message);
        assertEquals(0, view.structureDisplays);
        assertEquals(Arrays.asList("bo.save", "view.message"), events);
    }

    @Test
    public void postSaveReloadFailureReportsThatTheSaveSucceeded() {
        view.structure = structureBO.loaded;
        structureBO.loadFailure = dataFailure();

        controller.saveStructure("chapter-1", Collections.singletonList(ComponentType.GLOSSARY));

        assertEquals("Chapter structure saved, but it could not be reloaded. "
                + "Reopen the chapter to refresh the view.", view.message);
        assertEquals(0, view.structureDisplays);
        assertEquals(Arrays.asList("bo.save", "bo.load", "view.message"), events);
    }

    @Test
    public void failedLoadCanBeRetriedSuccessfully() {
        structureBO.loadFailure = dataFailure();
        controller.loadStructure("chapter-1");
        structureBO.loadFailure = null;

        controller.loadStructure("chapter-1");

        assertSame(structureBO.loaded, view.structure);
        assertEquals(1, view.structureDisplays);
        assertEquals(Arrays.asList("bo.load", "view.message", "bo.load", "view.structure"), events);
    }

    @Test
    public void realBusinessObjectRefreshesViewWithSavedIdsOrderAndContent() {
        FlowDALFacade facade = seededFacade();
        ChapterStructureController flow = new ChapterStructureController(new ChapterStructureBO(facade), view);

        flow.saveStructure("chapter-1", Arrays.asList(
                ComponentType.GLOSSARY, ComponentType.GRAMMAR_NOTE, ComponentType.EXAMPLES));

        assertEquals("Chapter structure saved successfully.", view.message);
        assertEquals(3, view.structure.size());
        assertEquals("glossary-id", view.structure.get(0).getComponentId());
        assertEquals(0, view.structure.get(0).getOrderIndex());
        assertNotNull(UUID.fromString(view.structure.get(1).getComponentId()));
        assertEquals("", view.structure.get(1).getContent());
        assertEquals("examples-id", view.structure.get(2).getComponentId());
        assertEquals("سلام — اردو مثال", view.structure.get(2).getContent());
        assertEquals(1, facade.saveCalls);
    }

    @Test
    public void realBusinessObjectSaveFailurePreservesSavedStructureAndViewDraft() {
        FlowDALFacade facade = seededFacade();
        List<ChapterComponent> draft = facade.savedStructure();
        view.structure = draft;
        facade.setFailNextWrite(true);
        ChapterStructureController flow = new ChapterStructureController(new ChapterStructureBO(facade), view);

        flow.saveStructure("chapter-1", Arrays.asList(ComponentType.GLOSSARY, ComponentType.EXAMPLES));

        assertEquals("Could not save the chapter structure. Please try again.", view.message);
        assertSame(draft, view.structure);
        assertEquals(0, view.structureDisplays);
        assertEquals("examples-id", facade.savedStructure().get(0).getComponentId());
        assertEquals(0, facade.savedStructure().get(0).getOrderIndex());
        assertEquals(1, facade.saveCalls);
    }

    @Test
    public void realBusinessObjectKeepsCommittedSaveWhenRefreshFails() {
        FlowDALFacade facade = seededFacade();
        List<ChapterComponent> previousDisplay = facade.savedStructure();
        view.structure = previousDisplay;
        facade.failReadAfterSave = true;
        ChapterStructureController flow = new ChapterStructureController(new ChapterStructureBO(facade), view);

        flow.saveStructure("chapter-1", Collections.singletonList(ComponentType.GLOSSARY));

        assertTrue(view.message.startsWith("Chapter structure saved, but"));
        assertSame(previousDisplay, view.structure);
        assertEquals(0, view.structureDisplays);
        assertEquals(1, facade.savedStructure().size());
        assertEquals(ComponentType.GLOSSARY, facade.savedStructure().get(0).getType());
        assertEquals(1, facade.saveCalls);
    }

    @Test
    public void realBusinessObjectRejectsInvalidSelectionWithoutSaving() {
        FlowDALFacade facade = seededFacade();
        ChapterStructureController flow = new ChapterStructureController(new ChapterStructureBO(facade), view);

        flow.saveStructure("chapter-1", Collections.singletonList(ComponentType.EXAMPLES));

        assertEquals("Every chapter structure must include GLOSSARY.", view.message);
        assertEquals(0, facade.saveCalls);
        assertEquals(0, view.structureDisplays);
        assertEquals(2, facade.savedStructure().size());
    }

    private FlowDALFacade seededFacade() {
        FlowDALFacade facade = new FlowDALFacade();
        facade.addChapter(new Chapter("chapter-1", "فصل اول"));
        facade.seedStructure();
        return facade;
    }

    private static DataAccessException dataFailure() {
        return new DataAccessException("Internal database detail", new SQLException("Test connection failure"));
    }

    private static class RecordingView extends ChapterStructureView {
        private final List<String> events;
        private ChapterStructureController attachedController;
        private List<ComponentType> supported;
        private List<ChapterComponent> structure;
        private String message;
        private int structureDisplays;

        RecordingView(List<String> events) {
            this.events = events;
        }

        @Override
        public void setController(ChapterStructureController controller) {
            super.setController(controller);
            attachedController = controller;
        }

        @Override
        public void displaySupportedComponents(List<ComponentType> types) {
            events.add("view.supported");
            supported = types;
        }

        @Override
        public void displayStructure(List<ChapterComponent> components) {
            events.add("view.structure");
            structure = components;
            structureDisplays++;
        }

        @Override
        public void displayMessage(String message) {
            events.add("view.message");
            this.message = message;
        }
    }

    private static class RecordingStructureBO extends ChapterStructureBO {
        private final List<String> events;
        private final List<ComponentType> supported = Arrays.asList(ComponentType.values());
        private List<Chapter> availableChapters = Arrays.asList(
                new Chapter("chapter-1", "سلام اور تعارف"),
                new Chapter("chapter-2", "سلام اور تعارف"));
        private DataAccessException chapterLookupFailure;
        private List<ChapterComponent> loaded = Arrays.asList(
                new ChapterComponent("examples-id", "chapter-1", ComponentType.EXAMPLES, 0, "سلام — اردو مثال"),
                new ChapterComponent("glossary-id", "chapter-1", ComponentType.GLOSSARY, 1, ""));
        private String lastLoadedId;
        private String lastSavedId;
        private List<ComponentType> lastRequestedTypes;
        private ValidationResult saveResult = ValidationResult.ok();
        private RuntimeException loadFailure;
        private DataAccessException saveFailure;

        RecordingStructureBO(List<String> events) {
            super(new InMemoryDALFacade());
            this.events = events;
        }

        @Override
        public List<ComponentType> getSupportedComponents() {
            events.add("bo.supported");
            return supported;
        }

        @Override
        public List<Chapter> getAvailableChapters() {
            events.add("bo.chapters");
            if (chapterLookupFailure != null) { throw chapterLookupFailure; }
            return availableChapters;
        }

        @Override
        public List<ChapterComponent> getStructure(String id) {
            events.add("bo.load");
            lastLoadedId = id;
            if (loadFailure != null) { throw loadFailure; }
            return loaded;
        }

        @Override
        public ValidationResult configureStructure(String id, List<ComponentType> types) {
            events.add("bo.save");
            lastSavedId = id;
            lastRequestedTypes = types;
            if (saveFailure != null) { throw saveFailure; }
            return saveResult;
        }
    }

    private static class FlowDALFacade extends InMemoryDALFacade {
        private int saveCalls;
        private boolean failReadAfterSave;
        private boolean readUnavailable;

        void seedStructure() {
            super.saveStructure("chapter-1", Arrays.asList(
                    new ChapterComponent("examples-id", "chapter-1", ComponentType.EXAMPLES, 0, "سلام — اردو مثال"),
                    new ChapterComponent("glossary-id", "chapter-1", ComponentType.GLOSSARY, 1, "")));
        }

        List<ChapterComponent> savedStructure() {
            return super.getComponentsByChapterId("chapter-1");
        }

        @Override
        public List<ChapterComponent> getComponentsByChapterId(String chapterId) {
            if (readUnavailable) { throw dataFailure(); }
            return super.getComponentsByChapterId(chapterId);
        }

        @Override
        public boolean saveStructure(String chapterId, List<ChapterComponent> components) {
            saveCalls++;
            boolean saved = super.saveStructure(chapterId, components);
            if (saved && failReadAfterSave) { readUnavailable = true; }
            return saved;
        }
    }
}
