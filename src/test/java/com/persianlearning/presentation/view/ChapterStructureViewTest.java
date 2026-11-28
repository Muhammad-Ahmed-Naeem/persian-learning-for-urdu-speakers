package com.persianlearning.presentation.view;

import com.persianlearning.business.bo.ChapterStructureBO;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.model.Chapter;
import com.persianlearning.model.ChapterComponent;
import com.persianlearning.model.ComponentType;
import com.persianlearning.presentation.controller.ChapterStructureController;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.event.ListDataEvent;
import javax.swing.event.ListDataListener;
import java.awt.Component;
import java.awt.Container;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

public class ChapterStructureViewTest {
    private TrackingFacade facade;
    private TestView view;

    @BeforeEach
    public void setUp() throws Exception {
        facade = new TrackingFacade();
        facade.addChapter(new Chapter("chapter-1", "Chapter One"));
        facade.addChapter(new Chapter("chapter-2", "Chapter Two"));
        view = new TestView();
        new ChapterStructureController(new ChapterStructureBO(facade), view);
        onEdt(() -> view.getEditorPanel());
    }

    @AfterEach
    public void finishPendingWork() throws Exception {
        if (facade.allowSave != null) {
            facade.allowSave.countDown();
        }
        awaitFinished();
    }

    @Test
    public void editorStartsDisabledUntilAChapterIsLoaded() throws Exception {
        assertFalse(enabled("save"));
        assertFalse(enabled("add"));
        assertFalse(enabled("reload"));
        assertEquals(0, facade.reads.get());
        assertEquals(0, facade.saves.get());
    }

    @Test
    public void openingSavedChapterLoadsItsStructureInTheBackground() throws Exception {
        openSaved();

        assertEquals(defaultTypes(), types("selected"));
        assertEquals("Chapter One", label("chapter"));
        assertEquals("Saved structure", label("draft"));
        assertFalse(enabled("save"));
        assertFalse(facade.databaseCalledOnEdt.get());
        assertEquals(0, facade.saves.get());
    }

    @Test
    public void emptyChapterStartsWithAnUnsavedGlossaryWithoutAnAutomaticWrite() throws Exception {
        view.openForChapter("chapter-1", "Chapter One");
        awaitFinished();

        assertEquals(Collections.singletonList(ComponentType.GLOSSARY), types("selected"));
        assertTrue(enabled("save"));
        assertEquals("Not saved yet", label("draft"));
        assertTrue(facade.saved().isEmpty());
        click("cancel");
        assertEquals(0, view.discardPrompts);
        assertEquals(0, facade.saves.get());
    }

    @Test
    public void addingTypeRemovesItFromAvailableChoicesAndPreventsDuplicates() throws Exception {
        openSaved();
        addDialogue();

        assertFalse(types("available").contains(ComponentType.PERSIAN_DIALOGUE));
        assertEquals(Arrays.asList(ComponentType.EXAMPLES, ComponentType.GRAMMAR_NOTE,
                ComponentType.GLOSSARY, ComponentType.PERSIAN_DIALOGUE), types("selected"));
        assertTrue(enabled("save"));
        assertEquals(0, facade.saves.get());
    }

    @Test
    public void glossaryCannotBeRemoved() throws Exception {
        openSaved();
        select("selected", ComponentType.GLOSSARY);

        assertFalse(enabled("remove"));
        click("remove");
        assertEquals(defaultTypes(), types("selected"));
        assertEquals(0, view.removalPrompts);
    }

    @Test
    public void blankOptionalComponentCanBeRemovedFromDraftWithoutDeletingStoredData() throws Exception {
        openSaved();
        select("selected", ComponentType.GRAMMAR_NOTE);
        click("remove");

        assertEquals(Arrays.asList(ComponentType.EXAMPLES, ComponentType.GLOSSARY), types("selected"));
        assertTrue(types("available").contains(ComponentType.GRAMMAR_NOTE));
        assertEquals(0, view.removalPrompts);
        assertEquals(3, facade.saved().size());
        assertEquals(0, facade.saves.get());
    }

    @Test
    public void removalOfSavedContentCanBeDeclined() throws Exception {
        openSaved();
        select("selected", ComponentType.EXAMPLES);
        click("remove");

        assertEquals(1, view.removalPrompts);
        assertEquals(ComponentType.EXAMPLES, view.lastRemovalType);
        assertEquals(defaultTypes(), types("selected"));
        assertFalse(enabled("save"));
    }

    @Test
    public void confirmedContentRemovalOnlyChangesDraftUntilSaved() throws Exception {
        openSaved();
        view.allowRemoval = true;
        select("selected", ComponentType.EXAMPLES);
        click("remove");

        assertEquals(Arrays.asList(ComponentType.GRAMMAR_NOTE, ComponentType.GLOSSARY), types("selected"));
        assertEquals("سلام — اردو مثال", facade.saved().get(0).getContent());
        assertEquals(0, facade.saves.get());
    }

    @Test
    public void glossaryCanMoveAndReturningToOriginalOrderClearsDirtyState() throws Exception {
        openSaved();
        select("selected", ComponentType.GLOSSARY);
        assertFalse(enabled("down"));
        click("up");
        assertEquals(Arrays.asList(ComponentType.EXAMPLES, ComponentType.GLOSSARY,
                ComponentType.GRAMMAR_NOTE), types("selected"));
        assertTrue(enabled("save"));

        click("down");

        assertEquals(defaultTypes(), types("selected"));
        assertFalse(enabled("save"));
    }

    @Test
    public void decliningCancelKeepsUnsavedDraft() throws Exception {
        openSaved();
        addDialogue();
        click("cancel");

        assertEquals(1, view.discardPrompts);
        assertEquals(4, types("selected").size());
        assertTrue(enabled("save"));
        assertEquals(0, facade.saves.get());
    }

    @Test
    public void confirmingCancelRestoresBaselineAndDoesNotSave() throws Exception {
        openSaved();
        addDialogue();
        view.allowDiscard = true;
        click("cancel");

        assertEquals(defaultTypes(), types("selected"));
        assertFalse(enabled("save"));
        assertFalse(enabled("reload"));
        assertEquals(3, facade.saved().size());
        assertEquals(0, facade.saves.get());
    }

    @Test
    public void saveRefreshesPersistedStructureAndClearsDirtyState() throws Exception {
        openSaved();
        addDialogue();
        click("up");
        List<ComponentType> requested = types("selected");

        click("save");
        awaitFinished();

        assertEquals(requested, types("selected"));
        assertEquals(4, facade.saved().size());
        assertEquals("examples-id", facade.saved().get(0).getComponentId());
        assertEquals("سلام — اردو مثال", facade.saved().get(0).getContent());
        assertEquals("", facade.saved().get(2).getContent());
        assertEquals("Chapter structure saved successfully.", status());
        assertEquals("Saved structure", label("draft"));
        assertFalse(enabled("save"));
        assertFalse(facade.databaseCalledOnEdt.get());
        assertEquals(1, facade.saves.get());
    }

    @Test
    public void failedSaveKeepsDraftAndSavedStructureForRetry() throws Exception {
        openSaved();
        addDialogue();
        facade.setFailNextWrite(true);
        click("save");
        awaitFinished();

        assertEquals(4, types("selected").size());
        assertEquals(3, facade.saved().size());
        assertTrue(enabled("save"));
        assertEquals("Could not save the chapter structure. Please try again.", status());
    }

    @Test
    public void busySaveDisablesEditingDuplicateSaveAndChapterSwitching() throws Exception {
        openSaved();
        addDialogue();
        facade.saveEntered = new CountDownLatch(1);
        facade.allowSave = new CountDownLatch(1);
        click("save");
        assertTrue(facade.saveEntered.await(5, TimeUnit.SECONDS));
        assertFalse(enabled("save"));
        assertFalse(enabled("add"));
        assertFalse(enabled("cancel"));
        assertFalse(enabled("reload"));
        click("save");
        view.openForChapter("chapter-2", "Chapter Two");
        assertEquals("Chapter One", label("chapter"));
        facade.allowSave.countDown();
        awaitFinished();

        assertEquals(1, facade.saves.get());
        assertEquals(4, facade.saved().size());
        assertFalse(facade.databaseCalledOnEdt.get());
    }

    @Test
    public void initialLoadFailureDisablesSaveAndCanBeRetried() throws Exception {
        facade.seed(defaultTypes());
        facade.readUnavailable = true;
        view.openForChapter("chapter-1", "Chapter One");
        awaitFinished();
        assertFalse(enabled("save"));
        assertFalse(enabled("add"));
        assertTrue(enabled("reload"));
        assertTrue(types("selected").isEmpty());
        assertTrue(status().startsWith("Could not load"));

        facade.readUnavailable = false;
        click("reload");
        awaitFinished();

        assertEquals(defaultTypes(), types("selected"));
        assertEquals("Structure loaded.", status());
        assertEquals(0, facade.saves.get());
    }

    @Test
    public void decliningReloadPreservesDraftWithoutAnotherRead() throws Exception {
        openSaved();
        addDialogue();
        int previousReads = facade.reads.get();
        click("reload");

        assertEquals(previousReads, facade.reads.get());
        assertEquals(4, types("selected").size());
        assertEquals(1, view.discardPrompts);
    }

    @Test
    public void failedReloadPreservesDraftUntilSuccessfulRetry() throws Exception {
        openSaved();
        addDialogue();
        view.allowDiscard = true;
        facade.readUnavailable = true;
        click("reload");
        awaitFinished();
        assertEquals(4, types("selected").size());
        assertFalse(enabled("save"));

        facade.readUnavailable = false;
        click("reload");
        awaitFinished();

        assertEquals(defaultTypes(), types("selected"));
        assertFalse(enabled("save"));
        assertEquals(0, facade.saves.get());
    }

    @Test
    public void postSaveRefreshFailureIsReportedWithoutUndoingTheSave() throws Exception {
        openSaved();
        addDialogue();
        facade.failReadAfterSave = true;
        click("save");
        awaitFinished();

        assertEquals(4, facade.saved().size());
        assertEquals(4, types("selected").size());
        assertTrue(status().startsWith("Chapter structure saved, but"));
        assertEquals(1, facade.saves.get());
    }

    @Test
    public void legacyStructureMissingGlossaryIsRepairedOnlyInTheDraft() throws Exception {
        facade.seed(Collections.singletonList(ComponentType.EXAMPLES));
        view.openForChapter("chapter-1", "Chapter One");
        awaitFinished();

        assertEquals(Arrays.asList(ComponentType.EXAMPLES, ComponentType.GLOSSARY), types("selected"));
        assertTrue(enabled("save"));
        assertEquals(1, facade.saved().size());
        assertEquals(0, facade.saves.get());
    }

    @Test
    public void decliningChapterSwitchKeepsExistingContextAndDraft() throws Exception {
        openSaved();
        addDialogue();
        int previousReads = facade.reads.get();

        view.openForChapter("chapter-2", "Chapter Two");

        assertEquals("Chapter One", label("chapter"));
        assertEquals(4, types("selected").size());
        assertEquals(previousReads, facade.reads.get());
    }

    @Test
    public void missingChapterIdIsRejectedBeforeLoading() {
        assertThrows(IllegalArgumentException.class, () -> view.openForChapter(null));
        assertThrows(IllegalArgumentException.class, () -> view.openForChapter(" \t "));
        assertEquals(0, facade.reads.get());
    }

    @Test
    public void backgroundCallbacksMutateSwingModelsOnlyOnTheEventThread() throws Exception {
        AtomicBoolean offEdtMutation = new AtomicBoolean();
        ListDataListener listener = new ListDataListener() {
            private void record() { if (!SwingUtilities.isEventDispatchThread()) { offEdtMutation.set(true); } }
            @Override public void intervalAdded(ListDataEvent event) { record(); }
            @Override public void intervalRemoved(ListDataEvent event) { record(); }
            @Override public void contentsChanged(ListDataEvent event) { record(); }
        };
        onEdt(() -> {
            list("available").getModel().addListDataListener(listener);
            list("selected").getModel().addListDataListener(listener);
            return null;
        });
        openSaved();
        addDialogue();
        click("save");
        awaitFinished();

        assertFalse(offEdtMutation.get());
        assertFalse(facade.databaseCalledOnEdt.get());
    }

    private void openSaved() throws Exception {
        facade.seed(defaultTypes());
        view.openForChapter("chapter-1", "Chapter One");
        awaitFinished();
    }

    private List<ComponentType> defaultTypes() {
        return Arrays.asList(ComponentType.EXAMPLES, ComponentType.GRAMMAR_NOTE, ComponentType.GLOSSARY);
    }

    private void addDialogue() throws Exception {
        select("available", ComponentType.PERSIAN_DIALOGUE);
        click("add");
    }

    private void awaitFinished() throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(6);
        while (!enabled("cancel")) {
            if (System.nanoTime() > deadline) { fail("Structure editor worker did not finish"); }
            Thread.sleep(10);
        }
    }

    private void select(String name, ComponentType type) throws Exception {
        onEdt(() -> {
            JList<?> list = list(name);
            for (int index = 0; index < list.getModel().getSize(); index++) {
                if (list.getModel().getElementAt(index) == type) {
                    list.setSelectedIndex(index);
                    return null;
                }
            }
            fail("Type is not available in " + name + ": " + type);
            return null;
        });
    }

    private List<ComponentType> types(String name) throws Exception {
        return onEdt(() -> {
            List<ComponentType> types = new ArrayList<>();
            JList<?> list = list(name);
            for (int index = 0; index < list.getModel().getSize(); index++) {
                types.add((ComponentType) list.getModel().getElementAt(index));
            }
            return types;
        });
    }

    private void click(String name) throws Exception {
        onEdt(() -> { named(name, JButton.class).doClick(0); return null; });
    }

    private boolean enabled(String name) throws Exception {
        return onEdt(() -> named(name, JButton.class).isEnabled());
    }

    private String label(String name) throws Exception {
        return onEdt(() -> named(name, JLabel.class).getText());
    }

    private String status() throws Exception {
        return onEdt(() -> named("status", JTextArea.class).getText());
    }

    private JList<?> list(String name) {
        return named(name, JList.class);
    }

    private <T extends Component> T named(String name, Class<T> type) {
        Component found = find(view.getEditorPanel(), "structure." + name);
        assertNotNull(found, "Missing editor control: " + name);
        return type.cast(found);
    }

    private Component find(Component root, String name) {
        if (name.equals(root.getName())) { return root; }
        if (root instanceof Container) {
            for (Component child : ((Container) root).getComponents()) {
                Component found = find(child, name);
                if (found != null) { return found; }
            }
        }
        return null;
    }

    private <T> T onEdt(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }

    private static class TestView extends ChapterStructureView {
        private boolean allowDiscard;
        private boolean allowRemoval;
        private int discardPrompts;
        private int removalPrompts;
        private ComponentType lastRemovalType;

        @Override
        protected boolean confirmDiscardChanges() {
            discardPrompts++;
            return allowDiscard;
        }

        @Override
        protected boolean confirmContentRemoval(ComponentType type) {
            removalPrompts++;
            lastRemovalType = type;
            return allowRemoval;
        }
    }

    private static class TrackingFacade extends InMemoryDALFacade {
        private final AtomicInteger reads = new AtomicInteger();
        private final AtomicInteger saves = new AtomicInteger();
        private final AtomicBoolean databaseCalledOnEdt = new AtomicBoolean();
        private volatile boolean readUnavailable;
        private boolean failReadAfterSave;
        private CountDownLatch saveEntered;
        private CountDownLatch allowSave;

        void seed(List<ComponentType> types) {
            List<ChapterComponent> components = new ArrayList<>();
            for (ComponentType type : types) {
                components.add(new ChapterComponent(type == ComponentType.EXAMPLES ? "examples-id" : type.name(),
                        "chapter-1", type, components.size(), type == ComponentType.EXAMPLES ? "سلام — اردو مثال" : ""));
            }
            super.saveStructure("chapter-1", components);
        }

        List<ChapterComponent> saved() {
            return super.getComponentsByChapterId("chapter-1");
        }

        private void recordThread() {
            if (SwingUtilities.isEventDispatchThread()) { databaseCalledOnEdt.set(true); }
        }

        @Override
        public Chapter getChapterById(String id) {
            recordThread();
            return super.getChapterById(id);
        }

        @Override
        public List<ChapterComponent> getComponentsByChapterId(String id) {
            recordThread();
            reads.incrementAndGet();
            if (readUnavailable) {
                throw new DataAccessException("Test read failure", new SQLException("Test database failure"));
            }
            return super.getComponentsByChapterId(id);
        }

        @Override
        public boolean saveStructure(String id, List<ChapterComponent> components) {
            recordThread();
            saves.incrementAndGet();
            if (saveEntered != null) { saveEntered.countDown(); }
            if (allowSave != null) {
                try {
                    if (!allowSave.await(5, TimeUnit.SECONDS)) { throw new AssertionError("Test save was not released"); }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError(e);
                }
            }
            boolean saved = super.saveStructure(id, components);
            if (saved && failReadAfterSave) { readUnavailable = true; }
            return saved;
        }
    }
}
