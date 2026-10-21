package com.persianlearning.presentation.view;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.business.bo.ChapterStructureBO;
import com.persianlearning.model.Chapter;
import com.persianlearning.model.ChapterComponent;
import com.persianlearning.presentation.controller.ChapterController;
import com.persianlearning.presentation.controller.ChapterStructureController;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static com.persianlearning.presentation.view.NavigationTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

public class UC02NavigationTest {
    private AdminView dashboard;
    private QuietChapterView chapters;
    private RecordingStructureView structure;
    private RecordingFacade facade;

    @BeforeEach public void setUp() throws Exception {
        facade = new RecordingFacade();
        facade.addChapter(new Chapter("chapter-1", "Same title"));
        facade.addChapter(new Chapter("chapter-2", "Same title"));
        onEdt(() -> {
            dashboard = new AdminView();
            chapters = new QuietChapterView();
            structure = new RecordingStructureView();
            new ChapterController(new ChapterBO(facade), chapters).showChapterList();
            new ChapterStructureController(new ChapterStructureBO(facade), structure);
            dashboard.setChapterView(chapters);
            dashboard.setStructureView(structure);
            return null;
        });
        facade.reads.set(0);
        facade.readOnEdt = false;
    }

    @AfterEach public void finishWorkers() throws Exception {
        if (facade.release != null) { facade.release.countDown(); }
        awaitEditor(structure);
        assertFalse(facade.readOnEdt);
    }

    @Test public void dashboardOpensTheDialogWithoutOpeningChapterManagement() throws Exception {
        open();
        assertFalse(chapters.visibleRequested);
        assertEquals(1, structure.dialogCalls);
        assertEquals(2, structure.choices.size());
        assertNull(structure.openedId);
    }

    @Test public void chapterCrudControlsRemainOutsideTheSelectionDialog() throws Exception {
        open();
        onEdt(() -> {
            for (String action : new String[]{"create", "rename", "delete", "refresh"}) {
                assertNotNull(named(chapters.getChapterPanel(), "chapter." + action, JButton.class));
                assertThrows(AssertionError.class, () -> named(structure.dialogPanel, "chapter." + action, JButton.class));
            }
            assertThrows(AssertionError.class, () -> named(chapters.getChapterPanel(), "chapter.structure", JButton.class));
            assertThrows(AssertionError.class, () -> named(structure.dialogPanel, "chapter.title", JTextField.class));
            return null;
        });
    }

    @Test public void duplicateTitlesOpenTheChosenChapterByItsId() throws Exception {
        structure.accept = true;
        structure.selectedIndex = 1;
        open();
        assertEquals("chapter-2", structure.openedId);
        assertEquals("Same title", structure.openedTitle);
        assertEquals("chapter-2", facade.lastComponentChapterId);
        assertEquals(1, structure.dialogCalls);
    }

    @Test public void unsavedUc01RenameDoesNotBecomeTheUc02Title() throws Exception {
        onEdt(() -> {
            named(chapters.getChapterPanel(), "chapter.list", JList.class).setSelectedIndex(0);
            named(chapters.getChapterPanel(), "chapter.title", JTextField.class).setText("Unsaved rename");
            return null;
        });
        structure.accept = true;
        open();
        assertEquals("chapter-1", structure.openedId);
        assertEquals("Same title", structure.openedTitle);
    }

    @Test public void reopeningReloadsCreatedRenamedAndDeletedChapters() throws Exception {
        open();
        facade.deleteChapter("chapter-1");
        facade.updateChapter(new Chapter("chapter-2", "Renamed"));
        facade.addChapter(new Chapter("chapter-3", "New chapter"));
        open();
        assertEquals("chapter-2", structure.choices.get(0).getChapterId());
        assertEquals("Renamed", structure.choices.get(0).getTitle());
        assertEquals("chapter-3", structure.choices.get(1).getChapterId());
        assertEquals(2, facade.reads.get());
        assertNull(structure.openedId);
    }

    @Test public void cancellingFromTheDashboardDoesNotLoadAComponentOrOpenAnEditor() throws Exception {
        open();
        assertEquals(0, facade.componentReads.get());
        assertNull(structure.openedId);
        assertEquals(1, structure.dialogCalls);
    }

    @Test public void uc01SelectionIsUnchangedByTheUc02Dialog() throws Exception {
        onEdt(() -> { named(chapters.getChapterPanel(), "chapter.list", JList.class).setSelectedIndex(1); return null; });
        open();
        click(dashboard.getDashboardPanel(), "admin.chapters");
        assertTrue(chapters.visibleRequested);
        assertEquals(1, onEdt(() -> named(chapters.getChapterPanel(), "chapter.list", JList.class).getSelectedIndex()));
    }

    @Test public void uc02CanBeWiredWithoutAChapterManagementView() throws Exception {
        onEdt(() -> {
            AdminView independent = new AdminView();
            independent.setStructureView(structure);
            named(independent.getDashboardPanel(), "admin.structure", JButton.class).doClick(0);
            return null;
        });
        awaitEditor(structure);
        assertEquals(1, structure.dialogCalls);
        assertEquals(2, structure.choices.size());
    }

    @Test public void disconnectingStructureViewDisablesTheDashboardAction() throws Exception {
        onEdt(() -> { dashboard.setStructureView(null); return null; });
        assertFalse(onEdt(() -> named(dashboard.getDashboardPanel(), "admin.structure", JButton.class).isEnabled()));
        click(dashboard.getDashboardPanel(), "admin.structure");
        assertEquals(0, facade.reads.get());
        assertEquals(0, structure.dialogCalls);
    }

    @Test public void emptyLookupGuidesTheAdministratorToUc01() throws Exception {
        facade.reset();
        open();
        assertTrue(status().contains("Create a chapter in Manage Chapters (UC-01)"));
        assertEquals(0, structure.dialogCalls);
        assertNull(structure.openedId);
    }

    @Test public void aFailedLookupCanBeRetriedFromTheDashboard() throws Exception {
        facade.fail = true;
        open();
        assertTrue(status().contains("Could not load chapters"));
        assertEquals(0, structure.dialogCalls);
        facade.fail = false;
        open();
        assertEquals(1, structure.dialogCalls);
        assertEquals(2, structure.choices.size());
    }

    @Test public void loadingRunsOffEdtAndRepeatedDashboardClicksDoNotDuplicateIt() throws Exception {
        facade.started = new CountDownLatch(1);
        facade.release = new CountDownLatch(1);
        try {
            click(dashboard.getDashboardPanel(), "admin.structure");
            assertTrue(facade.started.await(3, TimeUnit.SECONDS));
            assertFalse(facade.readOnEdt);
            assertFalse(onEdt(() -> named(structure.getEditorPanel(), "structure.cancel", JButton.class).isEnabled()));
            click(dashboard.getDashboardPanel(), "admin.structure");
            assertEquals(1, facade.reads.get());
            assertEquals(0, structure.dialogCalls);
        } finally {
            facade.release.countDown();
            awaitEditor(structure);
        }
        assertEquals(1, structure.dialogCalls);
    }

    @Test public void replacingStructureViewChangesTheDashboardTarget() throws Exception {
        RecordingStructureView replacement = onEdt(() -> {
            RecordingStructureView next = new RecordingStructureView();
            new ChapterStructureController(new ChapterStructureBO(facade), next);
            dashboard.setStructureView(next);
            return next;
        });
        click(dashboard.getDashboardPanel(), "admin.structure");
        awaitEditor(replacement);
        assertEquals(1, replacement.dialogCalls);
        assertEquals(0, structure.dialogCalls);
    }

    @Test public void clearingUc01SelectionPreventsAccidentalRenameOrDelete() throws Exception {
        onEdt(() -> {
            JList<?> list = named(chapters.getChapterPanel(), "chapter.list", JList.class);
            list.setSelectedIndex(0);
            list.clearSelection();
            named(chapters.getChapterPanel(), "chapter.title", JTextField.class).setText("Wrong rename");
            return null;
        });
        click(chapters.getChapterPanel(), "chapter.rename");
        assertTrue(chapters.message.contains("select a chapter"));
        assertEquals("Same title", facade.getChapterById("chapter-1").getTitle());
        click(chapters.getChapterPanel(), "chapter.delete");
        assertEquals(0, chapters.deleteWarnings);
    }

    @Test public void aNewDashboardKeepsUc02DisabledUntilItsViewIsConnected() throws Exception {
        onEdt(() -> {
            AdminView incomplete = new AdminView();
            incomplete.setChapterView(chapters);
            assertFalse(named(incomplete.getDashboardPanel(), "admin.structure", JButton.class).isEnabled());
            incomplete.openStructureView();
            return null;
        });
        assertEquals(0, facade.reads.get());
        assertEquals(0, structure.dialogCalls);
    }

    private void open() throws Exception { click(dashboard.getDashboardPanel(), "admin.structure"); awaitEditor(structure); }
    private String status() throws Exception { return onEdt(() -> named(structure.getEditorPanel(), "structure.status", JTextArea.class).getText()); }

    private static class RecordingStructureView extends ChapterStructureView {
        private boolean accept;
        private int selectedIndex;
        private int dialogCalls;
        private JPanel dialogPanel;
        private List<Chapter> choices;
        private String openedId;
        private String openedTitle;

        @Override @SuppressWarnings("unchecked")
        protected boolean confirmChapterSelection(JPanel panel) {
            assertTrue(SwingUtilities.isEventDispatchThread());
            dialogCalls++;
            dialogPanel = panel;
            JComboBox<Chapter> combo = (JComboBox<Chapter>) named(panel, "structure.chapterChoice", JComboBox.class);
            choices = new ArrayList<>();
            for (int index = 0; index < combo.getItemCount(); index++) { choices.add(combo.getItemAt(index)); }
            combo.setSelectedIndex(selectedIndex);
            return accept;
        }

        @Override public void openForChapter(String id, String title) {
            openedId = id;
            openedTitle = title;
            super.openForChapter(id, title);
        }
    }

    private static class QuietChapterView extends ChapterView {
        private boolean visibleRequested;
        private int deleteWarnings;
        private String message;
        @Override public void setVisible(boolean visible) { visibleRequested = visible; }
        @Override public void displayMessage(String message) { this.message = message; }
        @Override public void displayDeleteWarning(String message) { deleteWarnings++; }
    }

    private static class RecordingFacade extends InMemoryDALFacade {
        private final AtomicInteger reads = new AtomicInteger();
        private final AtomicInteger componentReads = new AtomicInteger();
        private volatile boolean fail;
        private volatile boolean readOnEdt;
        private volatile String lastComponentChapterId;
        private volatile CountDownLatch started;
        private volatile CountDownLatch release;

        @Override public List<Chapter> getAllChapters() {
            reads.incrementAndGet();
            readOnEdt = SwingUtilities.isEventDispatchThread();
            if (started != null) {
                started.countDown();
                try {
                    if (!release.await(5, TimeUnit.SECONDS)) { throw new IllegalStateException("Timed out"); }
                } catch (InterruptedException failure) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(failure);
                }
            }
            if (fail) { throw new IllegalStateException("Simulated lookup failure"); }
            return super.getAllChapters();
        }

        @Override public List<ChapterComponent> getComponentsByChapterId(String id) {
            if (SwingUtilities.isEventDispatchThread()) { readOnEdt = true; }
            componentReads.incrementAndGet();
            lastComponentChapterId = id;
            return super.getComponentsByChapterId(id);
        }
    }
}
