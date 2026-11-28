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
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static com.persianlearning.presentation.view.NavigationTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

public class ChapterStructureSelectionDialogTest {
    private TrackingFacade facade;
    private TestView view;
    private JPanel editor;
    private Chapter firstChapter;

    @BeforeEach public void setUp() throws Exception {
        facade = new TrackingFacade();
        firstChapter = new Chapter("chapter-1", "سلام اور تعارف");
        facade.addChapter(firstChapter);
        facade.addChapter(new Chapter("chapter-2", "سلام اور تعارف"));
        facade.seed("chapter-1", ComponentType.EXAMPLES, ComponentType.GLOSSARY);
        facade.seed("chapter-2", ComponentType.GRAMMAR_NOTE, ComponentType.GLOSSARY);
        onEdt(() -> {
            view = new TestView();
            new ChapterStructureController(new ChapterStructureBO(facade), view);
            editor = view.getEditorPanel();
            return null;
        });
    }

    @AfterEach public void finishWorkers() throws Exception {
        if (facade.allowChapters != null) { facade.allowChapters.countDown(); }
        if (facade.allowSave != null) { facade.allowSave.countDown(); }
        awaitEditor(view);
        assertFalse(facade.calledOnEdt.get(), "Persistence work must run off the Swing event thread");
    }

    @Test public void confirmationUsesTheSavedIdEvenWhenTitlesMatch() throws Exception {
        view.selectedIndex = 1;
        openSelection();
        assertEquals("chapter-2", facade.lastComponentChapterId);
        assertEquals("سلام اور تعارف", label("chapter"));
        assertEquals(Arrays.asList(ComponentType.GRAMMAR_NOTE, ComponentType.GLOSSARY), draft());
        assertEquals(1, view.dialogCalls);
        assertEquals(1, facade.chapterReads.get());
        assertEquals(0, facade.saves.get());
        assertTrue(onEdt(() -> renderedChoice(0).contains("chapter-1")));
        assertTrue(onEdt(() -> renderedChoice(1).contains("chapter-2")));
    }

    @Test public void cancellingInitialSelectionDoesNotLoadOrSaveAStructure() throws Exception {
        view.acceptSelection = false;
        openSelection();
        assertEquals(1, view.dialogCalls);
        assertEquals(0, facade.componentReads.get());
        assertEquals(0, facade.saves.get());
        assertTrue(draft().isEmpty());
        assertEquals("Select a chapter", label("chapter"));
    }

    @Test public void emptyListExplainsWhereToCreateAChapter() throws Exception {
        facade.reset();
        openSelection();
        assertEquals(0, view.dialogCalls);
        assertTrue(status().contains("Create a chapter in Manage Chapters (UC-01)"));
        assertEquals(0, facade.componentReads.get());
        assertEquals(0, facade.saves.get());
        assertFalse(enabled("save"));
    }

    @Test public void lookupFailurePreservesDraftAndAllowsRetryWithoutLeakingDetails() throws Exception {
        openFirst();
        addDialogue();
        List<ComponentType> previous = draft();
        facade.chapterFailure = new DataAccessException("Internal connection detail", new SQLException("Test failure"));
        openSelection();
        assertEquals(previous, draft());
        assertEquals("سلام اور تعارف", label("chapter"));
        assertTrue(enabled("save"));
        assertEquals("Could not load chapters. Open UC-02 to try again.", status());
        assertEquals(0, view.dialogCalls);
        facade.chapterFailure = null;
        view.selectedIndex = 1;
        view.allowDiscard = true;
        openSelection();
        assertEquals("chapter-2", facade.lastComponentChapterId);
        assertEquals(0, facade.saves.get());
    }

    @Test public void cancellingPreservesTheUnsavedDraftAndStatus() throws Exception {
        openFirst();
        addDialogue();
        List<ComponentType> previous = draft();
        String previousStatus = status();
        int reads = facade.componentReads.get();
        view.acceptSelection = false;
        openSelection();
        assertEquals(previous, draft());
        assertEquals(previousStatus, status());
        assertEquals(reads, facade.componentReads.get());
        assertEquals(0, view.discardPrompts);
        assertTrue(enabled("save"));
    }

    @Test public void decliningDiscardKeepsTheOriginalChapterAndDraft() throws Exception {
        openFirst();
        addDialogue();
        List<ComponentType> previous = draft();
        int reads = facade.componentReads.get();
        view.selectedIndex = 1;
        openSelection();
        assertEquals(previous, draft());
        assertEquals(reads, facade.componentReads.get());
        assertEquals("chapter-1", facade.lastComponentChapterId);
        assertEquals(1, view.discardPrompts);
        assertEquals(0, facade.saves.get());
    }

    @Test public void acceptingDiscardLoadsTheChoiceWithoutSavingTheOldDraft() throws Exception {
        openFirst();
        addDialogue();
        view.selectedIndex = 1;
        view.allowDiscard = true;
        openSelection();
        assertEquals(Arrays.asList(ComponentType.GRAMMAR_NOTE, ComponentType.GLOSSARY), draft());
        assertEquals("chapter-2", facade.lastComponentChapterId);
        assertEquals(1, view.discardPrompts);
        assertEquals(2, facade.saved("chapter-1").size());
        assertEquals(0, facade.saves.get());
    }

    @Test public void sameChapterKeepsItsDraftAndRefreshesItsSavedTitle() throws Exception {
        openFirst();
        addDialogue();
        List<ComponentType> previous = draft();
        int reads = facade.componentReads.get();
        facade.updateChapter(new Chapter("chapter-1", "نیا عنوان"));
        openSelection();
        assertEquals("نیا عنوان", label("chapter"));
        assertEquals(previous, draft());
        assertEquals(reads, facade.componentReads.get());
        assertEquals(0, view.discardPrompts);
    }

    @Test public void reopeningReloadsCreationRenameAndDeletion() throws Exception {
        view.acceptSelection = false;
        openSelection();
        facade.deleteChapter("chapter-1");
        facade.updateChapter(new Chapter("chapter-2", "Renamed"));
        facade.addChapter(new Chapter("chapter-3", "New chapter"));
        openSelection();
        assertEquals(2, view.lastChoices.size());
        assertEquals("chapter-2", view.lastChoices.get(0).getChapterId());
        assertEquals("Renamed", view.lastChoices.get(0).getTitle());
        assertEquals("chapter-3", view.lastChoices.get(1).getChapterId());
        assertEquals(2, facade.chapterReads.get());
        assertEquals(0, facade.componentReads.get());
    }

    @Test public void lookupPreventsDuplicateRequestsEditingAndContextSwitches() throws Exception {
        openFirst();
        addDialogue();
        List<ComponentType> previous = draft();
        int reads = facade.componentReads.get();
        view.acceptSelection = false;
        facade.chaptersEntered = new CountDownLatch(1);
        facade.allowChapters = new CountDownLatch(1);
        try {
            view.openChapterSelection();
            assertTrue(facade.chaptersEntered.await(5, TimeUnit.SECONDS));
            assertFalse(enabled("save"));
            assertFalse(enabled("cancel"));
            assertFalse(enabled("reload"));
            view.openChapterSelection();
            view.openForChapter("chapter-2", "Other chapter");
            click(editor, "structure.save");
            assertEquals(1, facade.chapterReads.get());
            assertEquals(reads, facade.componentReads.get());
            assertEquals(0, view.dialogCalls);
        } finally {
            facade.allowChapters.countDown();
            awaitEditor(view);
        }
        assertEquals(previous, draft());
        assertTrue(enabled("save"));
        assertEquals(0, facade.saves.get());
    }

    @Test public void anActiveSavePreventsOpeningSelection() throws Exception {
        openFirst();
        addDialogue();
        facade.saveEntered = new CountDownLatch(1);
        facade.allowSave = new CountDownLatch(1);
        try {
            click(editor, "structure.save");
            assertTrue(facade.saveEntered.await(5, TimeUnit.SECONDS));
            view.openChapterSelection();
            assertEquals(0, facade.chapterReads.get());
            assertEquals(0, view.dialogCalls);
        } finally {
            facade.allowSave.countDown();
            awaitEditor(view);
        }
        assertEquals(1, facade.saves.get());
    }

    @Test public void theDialogKeepsEditorActionsAndRepeatedSelectionDisabled() throws Exception {
        openFirst();
        addDialogue();
        List<ComponentType> previous = draft();
        view.acceptSelection = false;
        view.dialogAction = () -> {
            assertFalse(named(editor, "structure.save", JButton.class).isEnabled());
            assertFalse(named(editor, "structure.cancel", JButton.class).isEnabled());
            view.openChapterSelection();
            view.openForChapter("chapter-2", "Other chapter");
            named(editor, "structure.save", JButton.class).doClick(0);
        };
        openSelection();
        assertEquals(1, view.dialogCalls);
        assertEquals(1, facade.chapterReads.get());
        assertEquals(previous, draft());
        assertEquals(0, facade.saves.get());
    }

    @Test public void choicesAreSnapshotsRatherThanMutableChapterReferences() throws Exception {
        view.dialogAction = () -> firstChapter.setTitle("Changed after lookup");
        openSelection();
        assertEquals("سلام اور تعارف", view.lastChoices.get(0).getTitle());
        assertEquals("سلام اور تعارف", label("chapter"));
        assertEquals("chapter-1", facade.lastComponentChapterId);
    }

    @Test public void malformedChoicesFailWithoutOpeningAnEditor() throws Exception {
        facade.addChapter(new Chapter(null, "Invalid record"));
        openSelection();
        assertEquals("Could not load chapters. Open UC-02 to try again.", status());
        assertEquals(0, view.dialogCalls);
        assertEquals(0, facade.componentReads.get());
        assertEquals(0, facade.saves.get());
    }

    @Test public void missingControllerIsRejectedBeforeLoading() {
        ChapterStructureView disconnected = new ChapterStructureView();
        assertThrows(IllegalStateException.class, disconnected::openChapterSelection);
        assertEquals(0, facade.chapterReads.get());
    }

    private void openSelection() throws Exception { view.openChapterSelection(); awaitEditor(view); }
    private void openFirst() throws Exception { view.openForChapter("chapter-1", "سلام اور تعارف"); awaitEditor(view); }

    private void addDialogue() throws Exception {
        onEdt(() -> {
            JList<?> list = named(editor, "structure.available", JList.class);
            for (int index = 0; index < list.getModel().getSize(); index++) {
                if (list.getModel().getElementAt(index) == ComponentType.PERSIAN_DIALOGUE) {
                    list.setSelectedIndex(index);
                    named(editor, "structure.add", JButton.class).doClick(0);
                    return null;
                }
            }
            throw new AssertionError("Dialogue component not available");
        });
    }

    private List<ComponentType> draft() throws Exception {
        return onEdt(() -> {
            JList<?> list = named(editor, "structure.selected", JList.class);
            List<ComponentType> types = new ArrayList<>();
            for (int index = 0; index < list.getModel().getSize(); index++) { types.add((ComponentType) list.getModel().getElementAt(index)); }
            return types;
        });
    }

    private String label(String name) throws Exception { return onEdt(() -> named(editor, "structure." + name, JLabel.class).getText()); }
    private String status() throws Exception { return onEdt(() -> named(editor, "structure.status", JTextArea.class).getText()); }
    private boolean enabled(String name) throws Exception { return onEdt(() -> named(editor, "structure." + name, JButton.class).isEnabled()); }

    private String renderedChoice(int index) {
        JComboBox<Chapter> combo = choices(view.lastPanel);
        return ((JLabel) combo.getRenderer().getListCellRendererComponent(
                new JList<Chapter>(), combo.getItemAt(index), index, false, false)).getText();
    }

    @SuppressWarnings("unchecked")
    private static JComboBox<Chapter> choices(JPanel panel) {
        return (JComboBox<Chapter>) named(panel, "structure.chapterChoice", JComboBox.class);
    }

    private static class TestView extends ChapterStructureView {
        private boolean acceptSelection = true;
        private boolean allowDiscard;
        private int selectedIndex;
        private int dialogCalls;
        private int discardPrompts;
        private JPanel lastPanel;
        private List<Chapter> lastChoices;
        private Runnable dialogAction;

        @Override protected boolean confirmChapterSelection(JPanel panel) {
            assertTrue(SwingUtilities.isEventDispatchThread());
            dialogCalls++;
            lastPanel = panel;
            JComboBox<Chapter> combo = choices(panel);
            lastChoices = new ArrayList<>();
            for (int index = 0; index < combo.getItemCount(); index++) { lastChoices.add(combo.getItemAt(index)); }
            combo.setSelectedIndex(selectedIndex);
            if (dialogAction != null) { dialogAction.run(); }
            return acceptSelection;
        }

        @Override protected boolean confirmDiscardChanges() { discardPrompts++; return allowDiscard; }
    }

    private static class TrackingFacade extends InMemoryDALFacade {
        private final AtomicInteger chapterReads = new AtomicInteger();
        private final AtomicInteger componentReads = new AtomicInteger();
        private final AtomicInteger saves = new AtomicInteger();
        private final AtomicBoolean calledOnEdt = new AtomicBoolean();
        private volatile DataAccessException chapterFailure;
        private volatile String lastComponentChapterId;
        private volatile CountDownLatch chaptersEntered;
        private volatile CountDownLatch allowChapters;
        private volatile CountDownLatch saveEntered;
        private volatile CountDownLatch allowSave;

        void seed(String id, ComponentType... types) {
            List<ChapterComponent> components = new ArrayList<>();
            for (ComponentType type : types) { components.add(new ChapterComponent(id + type.name(), id, type, components.size(), "")); }
            super.saveStructure(id, components);
        }

        List<ChapterComponent> saved(String id) { return super.getComponentsByChapterId(id); }
        private void recordThread() { if (SwingUtilities.isEventDispatchThread()) { calledOnEdt.set(true); } }

        @Override public List<Chapter> getAllChapters() {
            recordThread();
            chapterReads.incrementAndGet();
            if (chaptersEntered != null) { chaptersEntered.countDown(); }
            waitFor(allowChapters);
            if (chapterFailure != null) { throw chapterFailure; }
            return super.getAllChapters();
        }

        @Override public Chapter getChapterById(String id) { recordThread(); return super.getChapterById(id); }

        @Override public List<ChapterComponent> getComponentsByChapterId(String id) {
            recordThread();
            componentReads.incrementAndGet();
            lastComponentChapterId = id;
            return super.getComponentsByChapterId(id);
        }

        @Override public boolean saveStructure(String id, List<ChapterComponent> components) {
            recordThread();
            saves.incrementAndGet();
            if (saveEntered != null) { saveEntered.countDown(); }
            waitFor(allowSave);
            return super.saveStructure(id, components);
        }

        private void waitFor(CountDownLatch latch) {
            if (latch == null) { return; }
            try {
                if (!latch.await(5, TimeUnit.SECONDS)) { throw new AssertionError("Test worker was not released"); }
            } catch (InterruptedException failure) {
                Thread.currentThread().interrupt();
                throw new AssertionError(failure);
            }
        }
    }
}
