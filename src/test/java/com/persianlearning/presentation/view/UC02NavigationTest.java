package com.persianlearning.presentation.view;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.model.Chapter;
import com.persianlearning.presentation.controller.ChapterController;
import com.persianlearning.presentation.controller.ChapterStructureSelectionController;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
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
    private ChapterStructureSelectionView selection;
    private RecordingFacade facade;

    @BeforeEach
    public void setUp() throws Exception {
        facade = new RecordingFacade();
        facade.addChapter(new Chapter("chapter-1", "Same title"));
        facade.addChapter(new Chapter("chapter-2", "Same title"));
        onEdt(() -> {
            dashboard = new AdminView();
            chapters = new QuietChapterView();
            structure = new RecordingStructureView();
            selection = new ChapterStructureSelectionView(structure);
            ChapterBO bo = new ChapterBO(facade);
            new ChapterController(bo, chapters).showChapterList();
            new ChapterStructureSelectionController(bo, selection);
            dashboard.setChapterView(chapters);
            dashboard.setStructureSelectionView(selection);
            return null;
        });
        facade.reads.set(0);
    }

    @Test public void uc02OpensItsOwnSelectorWithoutOpeningChapterManagement() throws Exception {
        open();
        assertFalse(chapters.visibleRequested);
        assertEquals(2, onEdt(() -> list().getModel().getSize()));
        assertFalse(configureEnabled());
        assertEquals(0, structure.opens);
    }

    @Test public void uc01HasCrudControlsAndUc02HasOnlySelectionControls() throws Exception {
        onEdt(() -> {
            for (String action : new String[]{"create", "rename", "delete", "refresh"}) {
                assertNotNull(named(chapters.getChapterPanel(), "chapter." + action, JButton.class));
                assertThrows(AssertionError.class, () -> named(selection.getSelectionPanel(), "chapter." + action, JButton.class));
            }
            assertThrows(AssertionError.class, () -> named(chapters.getChapterPanel(), "chapter.structure", JButton.class));
            assertThrows(AssertionError.class, () -> named(selection.getSelectionPanel(), "chapter.title", JTextField.class));
            return null;
        });
    }

    @Test public void duplicateTitlesStillOpenTheSelectedChapterByItsId() throws Exception {
        open();
        select(1);
        click(selection.getSelectionPanel(), "selection.configure");
        assertEquals("chapter-2", structure.openedId);
        assertEquals("Same title", structure.openedTitle);
    }

    @Test public void unsavedUc01RenameDoesNotChangeTheUc02EditorTitle() throws Exception {
        onEdt(() -> {
            named(chapters.getChapterPanel(), "chapter.list", JList.class).setSelectedIndex(0);
            named(chapters.getChapterPanel(), "chapter.title", JTextField.class).setText("Unsaved rename");
            return null;
        });
        open();
        select(0);
        click(selection.getSelectionPanel(), "selection.configure");
        assertEquals("chapter-1", structure.openedId);
        assertEquals("Same title", structure.openedTitle);
    }

    @Test public void dashboardOpenRefreshesCreatedRenamedAndDeletedChapters() throws Exception {
        open();
        select(0);
        facade.deleteChapter("chapter-1");
        facade.updateChapter(new Chapter("chapter-2", "Renamed"));
        facade.addChapter(new Chapter("chapter-3", "New chapter"));
        open();
        assertEquals(-1, onEdt(() -> list().getSelectedIndex()));
        assertEquals("Renamed", onEdt(() -> list().getModel().getElementAt(0)));
        assertEquals("New chapter", onEdt(() -> list().getModel().getElementAt(1)));
        assertFalse(configureEnabled());
        assertEquals(2, facade.reads.get());
    }

    @Test public void refreshClearsOldSelection() throws Exception {
        open();
        select(1);
        click(selection.getSelectionPanel(), "selection.refresh");
        awaitSelection(selection);
        assertFalse(configureEnabled());
        click(selection.getSelectionPanel(), "selection.configure");
        assertEquals(0, structure.opens);
    }

    @Test public void dashboardActionsKeepSelectionsIndependent() throws Exception {
        onEdt(() -> { named(chapters.getChapterPanel(), "chapter.list", JList.class).setSelectedIndex(1); return null; });
        open();
        select(0);
        click(dashboard.getDashboardPanel(), "admin.chapters");
        assertTrue(chapters.visibleRequested);
        assertEquals(1, onEdt(() -> named(chapters.getChapterPanel(), "chapter.list", JList.class).getSelectedIndex()));
        assertEquals(0, onEdt(() -> list().getSelectedIndex()));
    }

    @Test public void uc02CanBeWiredWithoutChapterManagement() throws Exception {
        onEdt(() -> {
            AdminView independent = new AdminView();
            independent.setStructureSelectionView(selection);
            named(independent.getDashboardPanel(), "admin.structure", JButton.class).doClick(0);
            return null;
        });
        awaitSelection(selection);
        assertEquals(2, onEdt(() -> list().getModel().getSize()));
    }

    @Test public void disconnectedSelectorDisablesDashboardAction() throws Exception {
        onEdt(() -> { dashboard.setStructureSelectionView(null); return null; });
        assertFalse(onEdt(() -> named(dashboard.getDashboardPanel(), "admin.structure", JButton.class).isEnabled()));
        click(dashboard.getDashboardPanel(), "admin.structure");
        assertEquals(0, facade.reads.get());
    }

    @Test public void emptyDatabaseGuidesAdminToUc01() throws Exception {
        facade.reset();
        open();
        assertTrue(status().contains("Create a chapter in Manage Chapters (UC-01)"));
        assertFalse(configureEnabled());
    }

    @Test public void failedRefreshClearsStaleTargetsAndCanBeRetried() throws Exception {
        open();
        select(0);
        facade.fail = true;
        click(selection.getSelectionPanel(), "selection.refresh");
        awaitSelection(selection);
        assertTrue(status().contains("Could not load chapters"));
        assertEquals(0, onEdt(() -> list().getModel().getSize()));
        assertFalse(configureEnabled());
        facade.fail = false;
        click(selection.getSelectionPanel(), "selection.refresh");
        awaitSelection(selection);
        assertEquals(2, onEdt(() -> list().getModel().getSize()));
    }

    @Test public void loadingRunsOffEdtAndPreventsDuplicateRequests() throws Exception {
        facade.started = new CountDownLatch(1);
        facade.release = new CountDownLatch(1);
        try {
            click(dashboard.getDashboardPanel(), "admin.structure");
            assertTrue(facade.started.await(3, TimeUnit.SECONDS));
            assertFalse(facade.readOnEdt);
            assertFalse(configureEnabled());
            assertFalse(onEdt(() -> list().isEnabled()));
            click(selection.getSelectionPanel(), "selection.refresh");
            click(dashboard.getDashboardPanel(), "admin.structure");
            assertEquals(1, facade.reads.get());
        } finally {
            facade.release.countDown();
            awaitSelection(selection);
        }
        assertTrue(onEdt(() -> list().isEnabled()));
    }

    @Test public void closeAndReopenReloadsLatestChapters() throws Exception {
        open();
        select(0);
        click(selection.getSelectionPanel(), "selection.close");
        facade.deleteChapter("chapter-1");
        open();
        assertEquals(1, onEdt(() -> list().getModel().getSize()));
        assertFalse(configureEnabled());
    }

    @Test public void nullLookupIsFailureRatherThanEmptyDatabase() throws Exception {
        onEdt(() -> {
            new ChapterStructureSelectionController(new ChapterBO(facade) {
                @Override public List<Chapter> getAllChapters() { return null; }
            }, selection);
            return null;
        });
        open();
        assertTrue(status().contains("Could not load chapters"));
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

    private void open() throws Exception { click(dashboard.getDashboardPanel(), "admin.structure"); awaitSelection(selection); }
    private void select(int index) throws Exception { onEdt(() -> { list().setSelectedIndex(index); return null; }); }
    private JList<?> list() { return named(selection.getSelectionPanel(), "selection.list", JList.class); }
    private boolean configureEnabled() throws Exception {
        return onEdt(() -> named(selection.getSelectionPanel(), "selection.configure", JButton.class).isEnabled());
    }
    private String status() throws Exception {
        return onEdt(() -> named(selection.getSelectionPanel(), "selection.status", JLabel.class).getText());
    }

    private static class RecordingStructureView extends ChapterStructureView {
        private String openedId;
        private String openedTitle;
        private int opens;
        @Override public void openForChapter(String id, String title) { openedId = id; openedTitle = title; opens++; }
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
        private volatile boolean fail;
        private volatile boolean readOnEdt;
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
    }
}
