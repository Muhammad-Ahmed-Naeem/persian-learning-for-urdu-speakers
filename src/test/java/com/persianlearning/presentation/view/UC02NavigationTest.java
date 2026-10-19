package com.persianlearning.presentation.view;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.model.Chapter;
import com.persianlearning.presentation.controller.ChapterController;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JList;
import javax.swing.JTextField;
import java.util.Arrays;

import static com.persianlearning.presentation.view.NavigationTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

public class UC02NavigationTest {
    private AdminView dashboard;
    private RecordingChapterView chapters;
    private RecordingStructureView structure;
    private InMemoryDALFacade facade;

    @BeforeEach
    public void setUp() throws Exception {
        facade = new InMemoryDALFacade();
        facade.addChapter(new Chapter("chapter-1", "Same title"));
        facade.addChapter(new Chapter("chapter-2", "Same title"));
        onEdt(() -> {
            dashboard = new AdminView();
            chapters = new RecordingChapterView();
            structure = new RecordingStructureView();
            new ChapterController(new ChapterBO(facade), chapters).showChapterList();
            dashboard.setChapterView(chapters);
            dashboard.setStructureView(structure);
            return null;
        });
    }

    @Test
    public void dashboardOpensChapterSelectionBeforeOpeningAnEditor() throws Exception {
        select(0);

        click(dashboard.getDashboardPanel(), "admin.structure");

        assertEquals(1, chapters.selectionOpens);
        assertTrue(chapters.visibleRequested);
        assertEquals(-1, onEdt(() -> chapterList().getSelectedIndex()));
        assertFalse(configureEnabled());
        assertEquals(0, structure.opens);
    }

    @Test
    public void duplicateTitlesStillOpenTheSelectedChapterByItsId() throws Exception {
        select(1);
        assertTrue(configureEnabled());

        click(chapters.getChapterPanel(), "chapter.structure");

        assertEquals("chapter-2", structure.openedId);
        assertEquals("Same title", structure.openedTitle);
        assertEquals(1, structure.opens);
    }

    @Test
    public void unsavedRenameTextIsNotUsedAsTheEditorChapterTitle() throws Exception {
        select(0);
        onEdt(() -> {
            named(chapters.getChapterPanel(), "chapter.title", JTextField.class).setText("Unsaved rename");
            return null;
        });

        click(chapters.getChapterPanel(), "chapter.structure");

        assertEquals("chapter-1", structure.openedId);
        assertEquals("Same title", structure.openedTitle);
    }

    @Test
    public void refreshingTheListCannotLeaveAStaleStructureTarget() throws Exception {
        select(1);
        onEdt(() -> {
            chapters.displayChapterList(Arrays.asList(new Chapter("chapter-3", "Replacement")));
            return null;
        });

        assertFalse(configureEnabled());
        click(chapters.getChapterPanel(), "chapter.structure");
        assertEquals(0, structure.opens);
    }

    @Test
    public void navigationCanBeWiredInEitherSetterOrder() throws Exception {
        onEdt(() -> {
            AdminView alternate = new AdminView();
            RecordingChapterView alternateChapters = new RecordingChapterView();
            alternate.setStructureView(structure);
            alternate.setChapterView(alternateChapters);
            alternateChapters.displayChapterList(Arrays.asList(new Chapter("alternate-id", "Alternate")));
            named(alternateChapters.getChapterPanel(), "chapter.list", JList.class).setSelectedIndex(0);
            named(alternateChapters.getChapterPanel(), "chapter.structure", JButton.class).doClick(0);
            return null;
        });

        assertEquals("alternate-id", structure.openedId);
    }

    @Test
    public void uc01DashboardActionKeepsItsExistingChapterSelection() throws Exception {
        select(1);

        click(dashboard.getDashboardPanel(), "admin.chapters");

        assertTrue(chapters.visibleRequested);
        assertEquals(1, onEdt(() -> chapterList().getSelectedIndex()));
        assertEquals(0, chapters.selectionOpens);
    }

    @Test
    public void disconnectedEditorDisablesBothNavigationActions() throws Exception {
        select(0);
        onEdt(() -> { dashboard.setStructureView(null); return null; });

        assertFalse(configureEnabled());
        assertFalse(onEdt(() -> named(dashboard.getDashboardPanel(), "admin.structure", JButton.class).isEnabled()));
    }

    @Test
    public void displayingAChapterAlignsTheHighlightedStructureTarget() throws Exception {
        select(0);
        onEdt(() -> { chapters.displayChapter(facade.getChapterById("chapter-2")); return null; });

        click(chapters.getChapterPanel(), "chapter.structure");

        assertEquals(1, onEdt(() -> chapterList().getSelectedIndex()));
        assertEquals("chapter-2", structure.openedId);
    }

    @Test
    public void clearingSelectionPreventsAccidentalRenameOrDeleteOfPreviousChapter() throws Exception {
        select(0);
        onEdt(() -> {
            chapterList().clearSelection();
            named(chapters.getChapterPanel(), "chapter.title", JTextField.class).setText("Wrong rename");
            return null;
        });
        click(chapters.getChapterPanel(), "chapter.rename");
        assertTrue(chapters.message.contains("select a chapter"));
        assertEquals("Same title", facade.getChapterById("chapter-1").getTitle());
        click(chapters.getChapterPanel(), "chapter.delete");
        assertEquals(0, chapters.deleteWarnings);
        assertEquals(2, facade.getAllChapters().size());
        assertFalse(configureEnabled());
    }

    @Test
    public void replacingTheEditorUpdatesTheChapterNavigationTarget() throws Exception {
        RecordingStructureView replacement = new RecordingStructureView();
        onEdt(() -> { dashboard.setStructureView(replacement); return null; });
        select(0);

        click(chapters.getChapterPanel(), "chapter.structure");

        assertEquals("chapter-1", replacement.openedId);
        assertEquals(0, structure.opens);
    }

    private void select(int index) throws Exception {
        onEdt(() -> { chapterList().setSelectedIndex(index); return null; });
    }

    private JList<?> chapterList() {
        return named(chapters.getChapterPanel(), "chapter.list", JList.class);
    }

    private boolean configureEnabled() throws Exception {
        return onEdt(() -> named(chapters.getChapterPanel(), "chapter.structure", JButton.class).isEnabled());
    }

    private static class RecordingStructureView extends ChapterStructureView {
        private String openedId;
        private String openedTitle;
        private int opens;

        @Override
        public void openForChapter(String id, String title) {
            openedId = id;
            openedTitle = title;
            opens++;
        }
    }

    private static class RecordingChapterView extends ChapterView {
        private boolean visibleRequested;
        private int selectionOpens;
        private int deleteWarnings;
        private String message;

        @Override public void setVisible(boolean visible) { visibleRequested = visible; }
        @Override public void displayMessage(String message) { this.message = message; }
        @Override public void displayDeleteWarning(String message) { deleteWarnings++; }

        @Override
        public void openForStructureSelection() {
            selectionOpens++;
            super.openForStructureSelection();
        }
    }
}
