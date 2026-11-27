package com.persianlearning.presentation.view;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.business.bo.ChapterStructureBO;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterComponent;
import com.persianlearning.dto.ComponentType;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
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

import static com.persianlearning.presentation.view.NavigationTestSupport.click;
import static com.persianlearning.presentation.view.NavigationTestSupport.named;
import static com.persianlearning.presentation.view.NavigationTestSupport.onEdt;
import static com.persianlearning.presentation.view.NavigationTestSupport.awaitEditor;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ChapterStructureSelectionDialogTest {
    private TrackingFacade facade;
    private TestView view;
    private JPanel editor;
    private ChapterBO chapterBO;
    private Chapter firstChapter;

    @BeforeEach public void setUp() throws Exception {
        facade = new TrackingFacade();
        firstChapter = new Chapter("chapter-1", "سلام اور تعارف");
        facade.addChapter(firstChapter);
        facade.addChapter(new Chapter("chapter-2", "سلام اور تعارف"));
        facade.seed("chapter-1", ComponentType.EXAMPLES, ComponentType.GLOSSARY);
        facade.seed("chapter-2", ComponentType.GRAMMAR_NOTE, ComponentType.GLOSSARY);
        chapterBO = new ChapterBO(facade);
        onEdt(() -> {
            view = new TestView();
            new ChapterStructureController(new ChapterStructureBO(facade), view);
            editor = view.getEditorPanel();
            return null;
        });
        chapterBO.addObserver(view);
        chapterBO.publishChapters();
        onEdt(() -> null);
        facade.chapterReads.set(0);
    }

    @AfterEach public void finishWorkers() throws Exception {
        if (facade.allowComponents != null) { facade.allowComponents.countDown(); }
        if (facade.allowSave != null) { facade.allowSave.countDown(); }
        awaitEditor(view);
        assertFalse(facade.calledOnEdt.get(), "Persistence work must run off the Swing event thread");
    }

    @Test public void confirmationUsesTheSavedIdEvenWhenTitlesMatch() throws Exception {
        select(1);
        assertEquals("chapter-2", facade.lastComponentChapterId);
        assertEquals("سلام اور تعارف", label("chapter"));
        assertEquals(Arrays.asList(ComponentType.GRAMMAR_NOTE, ComponentType.GLOSSARY), draft());
        assertEquals(0, facade.chapterReads.get());
        assertEquals(0, facade.saves.get());
        assertEquals("chapter-1", comboItem(0).getChapterId());
        assertEquals("chapter-2", comboItem(1).getChapterId());
        assertEquals("سلام اور تعارف", renderedChoice(0));
        assertEquals("سلام اور تعارف", renderedChoice(1));
    }

    @Test public void cancellingInitialSelectionDoesNotLoadOrSaveAStructure() throws Exception {
        openSelection();
        assertEquals(0, facade.componentReads.get());
        assertEquals(0, facade.saves.get());
        assertTrue(draft().isEmpty());
        assertEquals("Select a chapter", label("chapter"));
    }

    @Test public void emptyListExplainsWhereToCreateAChapter() throws Exception {
        facade.reset();
        chapterBO.publishChapters();
        onEdt(() -> null);
        openSelection();
        assertTrue(status().contains("Manage Chapters"));
        assertEquals(0, facade.componentReads.get());
        assertEquals(0, facade.saves.get());
        assertFalse(enabled("save"));
    }

    @Test public void lookupFailurePreservesDraftAndAllowsRetryWithoutLeakingDetails() throws Exception {
        openFirst();
        addDialogue();
        List<ComponentType> previous = draft();
        facade.componentFailure = new DataAccessException("Internal connection detail", new SQLException("Test failure"));
        view.allowDiscard = true;
        click(editor, "structure.reload");
        awaitEditor(view);
        assertEquals(previous, draft());
        assertEquals("سلام اور تعارف", label("chapter"));
        assertFalse(status().contains("Internal connection"));
        assertFalse(status().contains("SQLException"));
        assertTrue(status().contains("could not") || status().contains("Could not"));
        facade.componentFailure = null;
        view.allowDiscard = true;
        select(1);
        assertEquals("chapter-2", facade.lastComponentChapterId);
        assertEquals(0, facade.saves.get());
    }

    @Test public void cancellingPreservesTheUnsavedDraftAndStatus() throws Exception {
        openFirst();
        addDialogue();
        List<ComponentType> previous = draft();
        String previousStatus = status();
        int reads = facade.componentReads.get();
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
        select(1);
        assertEquals(previous, draft());
        assertEquals(reads, facade.componentReads.get());
        assertEquals("chapter-1", facade.lastComponentChapterId);
        assertEquals(1, view.discardPrompts);
        assertEquals(0, facade.saves.get());
    }

    @Test public void acceptingDiscardLoadsTheChoiceWithoutSavingTheOldDraft() throws Exception {
        openFirst();
        addDialogue();
        view.allowDiscard = true;
        select(1);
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
        chapterBO.publishChapters();
        onEdt(() -> null);
        assertEquals("نیا عنوان", label("chapter"));
        assertEquals(previous, draft());
        assertEquals(reads, facade.componentReads.get());
        assertEquals(0, view.discardPrompts);
    }

    @Test public void reopeningReloadsCreationRenameAndDeletion() throws Exception {
        openSelection();
        facade.deleteChapter("chapter-1");
        facade.updateChapter(new Chapter("chapter-2", "Renamed"));
        facade.addChapter(new Chapter("chapter-3", "New chapter"));
        chapterBO.publishChapters();
        onEdt(() -> null);
        assertEquals(2, comboCount());
        assertEquals("chapter-2", comboItem(0).getChapterId());
        assertEquals("Renamed", comboItem(0).getTitle());
        assertEquals("chapter-3", comboItem(1).getChapterId());
        assertEquals(1, facade.chapterReads.get());
        assertEquals(0, facade.componentReads.get());
    }

    @Test public void lookupPreventsDuplicateRequestsEditingAndContextSwitches() throws Exception {
        openFirst();
        addDialogue();
        int reads = facade.componentReads.get();
        view.allowDiscard = true;
        facade.componentsEntered = new CountDownLatch(1);
        facade.allowComponents = new CountDownLatch(1);
        try {
            click(editor, "structure.reload");
            assertTrue(facade.componentsEntered.await(5, TimeUnit.SECONDS));
            assertFalse(enabled("save"));
            assertFalse(enabled("cancel"));
            assertFalse(enabled("reload"));
            view.openForChapter("chapter-2", "Other chapter");
            click(editor, "structure.save");
            assertEquals(reads + 1, facade.componentReads.get());
            assertEquals(0, facade.saves.get());
        } finally {
            facade.allowComponents.countDown();
            awaitEditor(view);
        }
        assertTrue(enabled("reload"));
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
            int reads = facade.componentReads.get();
            view.openChapterSelection();
            view.openForChapter("chapter-2", "Other chapter");
            assertEquals(0, facade.chapterReads.get());
            assertEquals(reads, facade.componentReads.get());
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
        view.allowDiscard = true;
        facade.componentsEntered = new CountDownLatch(1);
        facade.allowComponents = new CountDownLatch(1);
        try {
            click(editor, "structure.reload");
            assertTrue(facade.componentsEntered.await(5, TimeUnit.SECONDS));
            assertFalse(enabled("save"));
            assertFalse(enabled("cancel"));
            assertEquals(previous, draft());
            view.openChapterSelection();
            view.openForChapter("chapter-2", "Other chapter");
            click(editor, "structure.save");
            assertEquals(0, facade.saves.get());
        } finally {
            facade.allowComponents.countDown();
            awaitEditor(view);
        }
        assertEquals(0, facade.saves.get());
    }

    @Test public void choicesAreSnapshotsRatherThanMutableChapterReferences() throws Exception {
        firstChapter.setTitle("Changed after lookup");
        select(0);
        assertEquals("سلام اور تعارف", comboItem(0).getTitle());
        assertEquals("سلام اور تعارف", label("chapter"));
        assertEquals("chapter-1", facade.lastComponentChapterId);
    }

    @Test public void malformedChoicesFailWithoutOpeningAnEditor() throws Exception {
        facade.addChapter(new Chapter(null, "Invalid record"));
        chapterBO.publishChapters();
        onEdt(() -> null);
        int invalid = indexOfTitle("Invalid record");
        Exception failure = assertThrows(Exception.class, () -> onEdt(() -> {
            combo().setSelectedIndex(invalid);
            return null;
        }));
        Throwable cause = failure.getCause() == null ? failure : failure.getCause();
        assertTrue(cause instanceof IllegalArgumentException);
        assertEquals(0, facade.componentReads.get());
        assertEquals(0, facade.saves.get());
        assertEquals("Select a chapter", label("chapter"));
    }

    @Test public void missingControllerIsRejectedBeforeLoading() {
        ChapterStructureView disconnected = new ChapterStructureView();
        assertThrows(IllegalStateException.class, () -> disconnected.openForChapter("chapter-1", "Title"));
        assertEquals(0, facade.chapterReads.get());
    }

    private void openSelection() throws Exception { view.openChapterSelection(); awaitEditor(view); }
    private void openFirst() throws Exception { view.openForChapter("chapter-1", "سلام اور تعارف"); awaitEditor(view); }

    private void select(int index) throws Exception {
        onEdt(() -> {
            JComboBox<Chapter> chapters = combo();
            if (chapters.getSelectedIndex() == index) {
                Chapter chapter = chapters.getItemAt(index);
                view.openForChapter(chapter.getChapterId(), chapter.getTitle());
            } else {
                chapters.setSelectedIndex(index);
            }
            return null;
        });
        awaitEditor(view);
    }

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
            List<ComponentType> types = new ArrayList<ComponentType>();
            for (int index = 0; index < list.getModel().getSize(); index++) {
                types.add((ComponentType) list.getModel().getElementAt(index));
            }
            return types;
        });
    }

    private String label(String name) throws Exception {
        return onEdt(() -> named(editor, "structure." + name, JLabel.class).getText());
    }

    private String status() throws Exception {
        return onEdt(() -> named(editor, "structure.status", JTextArea.class).getText());
    }

    private boolean enabled(String name) throws Exception {
        return onEdt(() -> named(editor, "structure." + name, JButton.class).isEnabled());
    }

    @SuppressWarnings("unchecked")
    private JComboBox<Chapter> combo() {
        return (JComboBox<Chapter>) named(editor, "structure.chapterChooser", JComboBox.class);
    }

    private Chapter comboItem(int index) throws Exception {
        return onEdt(() -> combo().getItemAt(index));
    }

    private int comboCount() throws Exception {
        return onEdt(() -> combo().getItemCount());
    }

    private int indexOfTitle(String title) throws Exception {
        return onEdt(() -> {
            JComboBox<Chapter> chapters = combo();
            for (int index = 0; index < chapters.getItemCount(); index++) {
                if (title.equals(chapters.getItemAt(index).getTitle())) {
                    return index;
                }
            }
            throw new AssertionError("Missing chapter " + title);
        });
    }

    private String renderedChoice(int index) throws Exception {
        return onEdt(() -> {
            JComboBox<Chapter> chapters = combo();
            return ((JLabel) chapters.getRenderer().getListCellRendererComponent(
                    new JList<Chapter>(), chapters.getItemAt(index), index, false, false)).getText();
        });
    }

    private static class TestView extends ChapterStructureView {
        private boolean allowDiscard;
        private int discardPrompts;

        @Override protected boolean confirmDiscardChanges() {
            discardPrompts++;
            return allowDiscard;
        }
    }

    private static class TrackingFacade extends InMemoryDALFacade {
        private final AtomicInteger chapterReads = new AtomicInteger();
        private final AtomicInteger componentReads = new AtomicInteger();
        private final AtomicInteger saves = new AtomicInteger();
        private final AtomicBoolean calledOnEdt = new AtomicBoolean();
        private volatile DataAccessException componentFailure;
        private volatile String lastComponentChapterId;
        private volatile CountDownLatch componentsEntered;
        private volatile CountDownLatch allowComponents;
        private volatile CountDownLatch saveEntered;
        private volatile CountDownLatch allowSave;

        void seed(String id, ComponentType... types) {
            List<ChapterComponent> components = new ArrayList<ChapterComponent>();
            for (ComponentType type : types) {
                components.add(new ChapterComponent(id + type.name(), id, type, components.size(), ""));
            }
            super.saveStructure(id, components);
        }

        List<ChapterComponent> saved(String id) { return super.getComponentsByChapterId(id); }
        private void recordThread() { if (SwingUtilities.isEventDispatchThread()) { calledOnEdt.set(true); } }

        @Override public List<Chapter> getAllChapters() {
            recordThread();
            chapterReads.incrementAndGet();
            return super.getAllChapters();
        }

        @Override public List<ChapterComponent> getComponentsByChapterId(String id) {
            recordThread();
            componentReads.incrementAndGet();
            lastComponentChapterId = id;
            if (componentsEntered != null) { componentsEntered.countDown(); }
            waitFor(allowComponents);
            if (componentFailure != null) { throw componentFailure; }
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
