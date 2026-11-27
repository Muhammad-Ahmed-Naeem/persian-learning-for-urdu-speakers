package com.persianlearning.presentation.view;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.business.bo.ChapterStructureBO;
import com.persianlearning.dal.dao.mysql.ChapterComponentMySQLDAO;
import com.persianlearning.dal.dao.mysql.ChapterMySQLDAO;
import com.persianlearning.dal.dao.mysql.GlossaryEntryMySQLDAO;
import com.persianlearning.dal.dao.mysql.MySQLConnectionFactory;
import com.persianlearning.dal.facade.DALFacade;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterComponent;
import com.persianlearning.dto.ComponentType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static com.persianlearning.presentation.view.NavigationTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

/** Exercises real Swing controls and MySQL with private, UUID-scoped test fixtures. */
@Tag("integration")
public class UC02NavigationIntegrationTest {
    private Connection fixtureConnection;
    private final List<String> fixtureIds = new ArrayList<>();
    private final List<String> fixtureTitles = new ArrayList<>();
    private String chapterId;
    private String chapterTitle;
    private AdminView dashboard;
    private QuietChapterView chapters;
    private DiscardingStructureView structure;
    private JPanel structurePanel;
    private ChapterController chapterController;
    private ChapterBO chapterBO;
    private ChapterMySQLDAO chapterDAO;
    private ChapterComponentMySQLDAO componentDAO;

    @BeforeEach
    public void setUp() throws Exception {
        fixtureConnection = MySQLConnectionFactory.getConnection();
        chapterDAO = new ChapterMySQLDAO();
        componentDAO = new ChapterComponentMySQLDAO();
        chapterId = UUID.randomUUID().toString();
        chapterTitle = "UC-02 navigation " + chapterId;
        fixtureIds.add(chapterId);
        assertTrue(chapterDAO.addChapter(new Chapter(chapterId, chapterTitle)));
        assertTrue(componentDAO.saveStructure(chapterId, Arrays.asList(
                new ChapterComponent(UUID.randomUUID().toString(), chapterId, ComponentType.EXAMPLES, 0, "سلام — اردو مثال"),
                new ChapterComponent(UUID.randomUUID().toString(), chapterId, ComponentType.GLOSSARY, 1, ""))));
        DALFacade facade = new DALFacade(chapterDAO, componentDAO, new GlossaryEntryMySQLDAO());
        chapterBO = new ChapterBO(facade);
        onEdt(() -> {
            dashboard = new AdminView();
            chapters = new QuietChapterView();
            structure = new DiscardingStructureView();
            chapterController = new ChapterController(chapterBO, chapters);
            new ChapterStructureController(new ChapterStructureBO(facade), structure);
            structurePanel = structure.getEditorPanel();
            dashboard.setChapterView(chapters);
            dashboard.setStructureView(structure);
            return null;
        });
        chapterBO.addObserver(chapters);
        chapterBO.addObserver(structure);
        chapterBO.publishChapters();
        onEdt(() -> null);
    }

    @AfterEach
    public void tearDown() throws Exception {
        try {
            if (structure != null) { awaitEditor(structure); }
        } finally {
            if (fixtureConnection != null) {
                try (Connection connection = fixtureConnection;
                     PreparedStatement deleteId = connection.prepareStatement("DELETE FROM chapter WHERE chapter_id = ?");
                     PreparedStatement deleteTitle = connection.prepareStatement("DELETE FROM chapter WHERE title = ?")) {
                    for (String id : fixtureIds) {
                        deleteId.setString(1, id);
                        deleteId.executeUpdate();
                    }
                    // Covers a partially completed UI create/rename before its generated ID was recorded.
                    for (String title : fixtureTitles) {
                        deleteTitle.setString(1, title);
                        deleteTitle.executeUpdate();
                    }
                }
            }
        }
    }

    @Test
    public void dashboardSelectionSaveAndReopenPreservesIdsAndContent() throws Exception {
        List<ChapterComponent> original = componentDAO.getComponentsByChapterId(chapterId);
        openFromDashboard(chapterId);
        selectStructureType("available", ComponentType.GRAMMAR_NOTE);
        click(structurePanel, "structure.add");
        click(structurePanel, "structure.up");
        click(structurePanel, "structure.save");
        awaitEditor(structure);
        assertEquals("Chapter structure saved successfully.", status());

        List<ChapterComponent> saved = componentDAO.getComponentsByChapterId(chapterId);
        assertEquals(Arrays.asList(ComponentType.EXAMPLES, ComponentType.GRAMMAR_NOTE, ComponentType.GLOSSARY), draft());
        assertEquals(original.get(0).getComponentId(), saved.get(0).getComponentId());
        assertEquals("سلام — اردو مثال", saved.get(0).getContent());
        assertEquals("", saved.get(1).getContent());
        assertEquals(original.get(1).getComponentId(), saved.get(2).getComponentId());

        click(structurePanel, "structure.cancel");
        openFromDashboard(chapterId);

        assertEquals(Arrays.asList(ComponentType.EXAMPLES, ComponentType.GRAMMAR_NOTE, ComponentType.GLOSSARY), draft());
        assertEquals(saved.get(1).getComponentId(), componentDAO.getComponentsByChapterId(chapterId).get(1).getComponentId());
    }

    @Test
    public void cancellingDraftDoesNotPersistChanges() throws Exception {
        List<ChapterComponent> original = componentDAO.getComponentsByChapterId(chapterId);
        openFromDashboard(chapterId);
        selectStructureType("available", ComponentType.PERSIAN_DIALOGUE);
        click(structurePanel, "structure.add");

        click(structurePanel, "structure.cancel");
        openFromDashboard(chapterId);

        assertEquals(Arrays.asList(ComponentType.EXAMPLES, ComponentType.GLOSSARY), draft());
        List<ChapterComponent> saved = componentDAO.getComponentsByChapterId(chapterId);
        assertEquals(2, saved.size());
        assertEquals(original.get(0).getComponentId(), saved.get(0).getComponentId());
        assertEquals("سلام — اردو مثال", saved.get(0).getContent());
    }

    @Test
    public void uc01CreateRenameRefreshAndCascadeDeleteStillWorkWithUc02() throws Exception {
        String title = "UC-01 navigation " + UUID.randomUUID();
        fixtureTitles.add(title);
        setTitle(title);
        click(chapters.getChapterPanel(), "chapter.create");
        assertEquals("Chapter created successfully.", chapters.message);
        Chapter created = chapterDAO.getAllChapters().stream()
                .filter(chapter -> title.equals(chapter.getTitle())).findFirst().orElse(null);
        assertNotNull(created);
        fixtureIds.add(created.getChapterId());
        openFromDashboard(created.getChapterId());
        click(structurePanel, "structure.save");
        awaitEditor(structure);
        String componentId = componentDAO.getComponentsByChapterId(created.getChapterId()).get(0).getComponentId();
        click(structurePanel, "structure.cancel");

        selectChapter(title);
        String renamed = "UC-01 renamed " + UUID.randomUUID();
        fixtureTitles.add(renamed);
        setTitle(renamed);
        click(chapters.getChapterPanel(), "chapter.rename");
        assertEquals("Chapter renamed successfully.", chapters.message);
        assertEquals(renamed, chapterDAO.getChapterById(created.getChapterId()).getTitle());
        assertEquals(componentId, componentDAO.getComponentsByChapterId(created.getChapterId()).get(0).getComponentId());
        openFromDashboard(created.getChapterId());
        assertEquals(renamed, onEdt(() -> named(structurePanel, "structure.chapter", JLabel.class).getText()));
        assertEquals(Arrays.asList(ComponentType.GLOSSARY), draft());
        click(structurePanel, "structure.cancel");
        click(chapters.getChapterPanel(), "chapter.refresh");
        selectChapter(renamed);

        String entryId = UUID.randomUUID().toString();
        try (PreparedStatement insert = fixtureConnection.prepareStatement(
                "INSERT INTO glossary_entry (entry_id, chapter_id, persian_word, urdu_meaning) VALUES (?, ?, ?, ?)")) {
            insert.setString(1, entryId);
            insert.setString(2, created.getChapterId());
            insert.setString(3, "واژه-" + entryId);
            insert.setString(4, "اردو معنی");
            insert.executeUpdate();
        }
        click(chapters.getChapterPanel(), "chapter.delete");
        assertTrue(chapters.deleteWarning.contains("components and glossary entries"));
        onEdt(() -> { chapterController.confirmDelete(created.getChapterId(), true); return null; });
        assertEquals("Chapter deleted successfully.", chapters.message);
        assertNull(chapterDAO.getChapterById(created.getChapterId()));
        assertTrue(componentDAO.getComponentsByChapterId(created.getChapterId()).isEmpty());
        try (PreparedStatement select = fixtureConnection.prepareStatement("SELECT entry_id FROM glossary_entry WHERE entry_id = ?")) {
            select.setString(1, entryId);
            try (ResultSet rows = select.executeQuery()) { assertFalse(rows.next()); }
        }
        assertNotNull(chapterDAO.getChapterById(chapterId));
    }

    @Test
    public void cancellingTheDashboardDialogPreservesAnUnsavedDraftAndPersistedContent() throws Exception {
        List<ChapterComponent> original = componentDAO.getComponentsByChapterId(chapterId);
        openFromDashboard(chapterId);
        selectStructureType("available", ComponentType.PERSIAN_DIALOGUE);
        click(structurePanel, "structure.add");
        List<ComponentType> previousDraft = draft();
        String previousStatus = status();
        onEdt(() -> { structure.acceptSelection = false; return null; });

        click(dashboard.getDashboardPanel(), "admin.structure");
        awaitEditor(structure);

        assertEquals(previousDraft, draft());
        assertEquals(previousStatus, status());
        assertTrue(onEdt(() -> named(structurePanel, "structure.save", JButton.class).isEnabled()));
        List<ChapterComponent> saved = componentDAO.getComponentsByChapterId(chapterId);
        assertEquals(2, saved.size());
        assertEquals(original.get(0).getComponentId(), saved.get(0).getComponentId());
        assertEquals("سلام — اردو مثال", saved.get(0).getContent());
    }

    @Test
    public void switchingChaptersThroughTheDialogDoesNotPersistTheDiscardedDraft() throws Exception {
        String otherId = UUID.randomUUID().toString();
        fixtureIds.add(otherId);
        assertTrue(chapterDAO.addChapter(new Chapter(otherId, "UC-02 switch " + otherId)));
        String otherComponentId = UUID.randomUUID().toString();
        assertTrue(componentDAO.saveStructure(otherId, Arrays.asList(
                new ChapterComponent(otherComponentId, otherId, ComponentType.GLOSSARY, 0, ""))));
        chapterBO.publishChapters();
        onEdt(() -> null);
        List<ChapterComponent> original = componentDAO.getComponentsByChapterId(chapterId);
        openFromDashboard(chapterId);
        selectStructureType("available", ComponentType.PERSIAN_DIALOGUE);
        click(structurePanel, "structure.add");

        openFromDashboard(otherId);

        assertEquals(Arrays.asList(ComponentType.GLOSSARY), draft());
        List<ChapterComponent> firstSaved = componentDAO.getComponentsByChapterId(chapterId);
        assertEquals(2, firstSaved.size());
        assertEquals(original.get(0).getComponentId(), firstSaved.get(0).getComponentId());
        assertEquals("سلام — اردو مثال", firstSaved.get(0).getContent());
        List<ChapterComponent> otherSaved = componentDAO.getComponentsByChapterId(otherId);
        assertEquals(1, otherSaved.size());
        assertEquals(otherComponentId, otherSaved.get(0).getComponentId());
    }

    private void openFromDashboard(String id) throws Exception {
        onEdt(() -> {
            named(dashboard.getDashboardPanel(), "admin.structure", JButton.class).doClick(0);
            JComboBox<Chapter> choices = named(structure.getEditorPanel(), "structure.chapterChooser", JComboBox.class);
            for (int index = 0; index < choices.getItemCount(); index++) {
                Chapter chapter = choices.getItemAt(index);
                if (id.equals(chapter.getChapterId())) {
                    if (choices.getSelectedIndex() == index) {
                        structure.openForChapter(chapter.getChapterId(), chapter.getTitle());
                    } else {
                        choices.setSelectedIndex(index);
                    }
                    return null;
                }
            }
            throw new AssertionError("Fixture chapter is not present in the chapter chooser");
        });
        awaitEditor(structure);
    }

    private void selectChapter(String title) throws Exception {
        selectChapterIn(chapters.getChapterPanel(), "chapter.list", title);
    }

    private void selectChapterIn(JPanel panel, String listName, String title) throws Exception {
        onEdt(() -> {
            JList<?> list = named(panel, listName, JList.class);
            for (int index = 0; index < list.getModel().getSize(); index++) {
                if (title.equals(list.getModel().getElementAt(index))) {
                    list.setSelectedIndex(index);
                    return null;
                }
            }
            throw new AssertionError("Fixture chapter is not present in the chapter list");
        });
    }

    private void selectStructureType(String name, ComponentType type) throws Exception {
        onEdt(() -> {
            JList<?> list = named(structure.getEditorPanel(), "structure." + name, JList.class);
            for (int index = 0; index < list.getModel().getSize(); index++) {
                if (list.getModel().getElementAt(index) == type) { list.setSelectedIndex(index); return null; }
            }
            throw new AssertionError("Component is not available in the editor");
        });
    }

    private List<ComponentType> draft() throws Exception {
        return onEdt(() -> {
            List<ComponentType> result = new ArrayList<>();
            JList<?> list = named(structure.getEditorPanel(), "structure.selected", JList.class);
            for (int index = 0; index < list.getModel().getSize(); index++) {
                result.add((ComponentType) list.getModel().getElementAt(index));
            }
            return result;
        });
    }

    private void setTitle(String title) throws Exception {
        onEdt(() -> { named(chapters.getChapterPanel(), "chapter.title", JTextField.class).setText(title); return null; });
    }

    private String status() throws Exception {
        return onEdt(() -> named(structure.getEditorPanel(), "structure.status", JTextArea.class).getText());
    }

    private static class QuietChapterView extends ChapterView {
        private String message;
        private String deleteWarning;
        @Override public void displayMessage(String message) { this.message = message; }
        @Override public void displayDeleteWarning(String warning) { deleteWarning = warning; }
        @Override public void setVisible(boolean visible) { }
    }

    private static class DiscardingStructureView extends ChapterStructureView {
        private String requestedChapterId;
        private boolean acceptSelection = true;

        @Override @SuppressWarnings("unchecked")
        protected boolean confirmChapterSelection(JPanel panel) {
            if (!acceptSelection) { return false; }
            JComboBox<Chapter> choices = (JComboBox<Chapter>) named(panel, "structure.chapterChoice", JComboBox.class);
            for (int index = 0; index < choices.getItemCount(); index++) {
                if (requestedChapterId.equals(choices.getItemAt(index).getChapterId())) {
                    choices.setSelectedIndex(index);
                    return true;
                }
            }
            throw new AssertionError("Fixture chapter is not present in the chapter dialog");
        }

        @Override protected boolean confirmDiscardChanges() { return true; }
    }
}
