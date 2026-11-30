package com.persianlearning.presentation.view;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.business.bo.ChapterContentBO;
import com.persianlearning.business.bo.GlossaryBO;
import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.dto.ComponentType;
import javax.swing.JTabbedPane;
import com.persianlearning.business.bo.ChapterStructureBO;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.dto.ChapterComponent;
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
    private ChapterBO chapterBO;

    @BeforeEach public void setUp() throws Exception {
        facade = new RecordingFacade();
        facade.addChapter(new Chapter("chapter-1", "Same title"));
        facade.addChapter(new Chapter("chapter-2", "Same title"));
        chapterBO = new ChapterBO(facade);
        onEdt(() -> {
            dashboard = new AdminView();
            chapters = new QuietChapterView();
            structure = new RecordingStructureView();
            new ChapterController(chapterBO, chapters);
            new ChapterStructureController(new ChapterStructureBO(facade), structure);
            dashboard.setChapterView(chapters);
            dashboard.setStructureView(structure);
            return null;
        });
        chapterBO.addObserver(chapters);
        chapterBO.addObserver(structure);
        chapterBO.publishChapters();
        onEdt(() -> null);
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
        assertEquals(1, structure.opens);
        assertEquals(2, choices(structure).size());
        assertNull(structure.openedId);
        assertEquals(0, facade.reads.get());
    }

    @Test public void chapterCrudControlsRemainOutsideTheSelectionDialog() throws Exception {
        open();
        onEdt(() -> {
            for (String action : new String[]{"create", "rename", "delete", "refresh"}) {
                assertNotNull(named(chapters.getChapterPanel(), "chapter." + action, JButton.class));
                assertThrows(AssertionError.class, () -> named(structure.getEditorPanel(), "chapter." + action, JButton.class));
            }
            assertThrows(AssertionError.class, () -> named(chapters.getChapterPanel(), "chapter.structure", JButton.class));
            assertThrows(AssertionError.class, () -> named(structure.getEditorPanel(), "chapter.title", JTextField.class));
            return null;
        });
    }

    @Test public void workspaceStructureUsesSelectedIdAndReturnsToOverview() throws Exception {
        onEdt(() -> {
            JPanel panel = chapters.getChapterPanel();
            javax.swing.JTabbedPane tabs = named(panel, "chapter.tabs", javax.swing.JTabbedPane.class);
            assertFalse(tabs.isEnabledAt(1));
            named(panel, "chapter.list", JList.class).setSelectedIndex(1);
            named(panel, "chapter.title", JTextField.class).setText("Unsaved rename");
            tabs.setSelectedIndex(1);
            assertTrue(named(panel, "chapter.list", JList.class).isEnabled());
            assertFalse(named(panel, "structure.chapterChooser", JComboBox.class).isVisible());
            return null;
        });
        awaitEditor(structure);
        assertEquals("chapter-2", facade.lastComponentChapterId);
        assertEquals("Same title", structure.openedTitle);
        click(chapters.getChapterPanel(), "structure.cancel");
        onEdt(() -> {
            JPanel panel = chapters.getChapterPanel();
            assertEquals(0, named(panel, "chapter.tabs", javax.swing.JTabbedPane.class).getSelectedIndex());
            assertTrue(named(panel, "chapter.list", JList.class).isEnabled());
            assertEquals("Unsaved rename", named(panel, "chapter.title", JTextField.class).getText());
            return null;
        });
        open();
        assertTrue(onEdt(() -> named(structure.getEditorPanel(), "structure.chapterChooser", JComboBox.class).isVisible()));
    }

    @Test public void structureSwitchPreservesDraftOnCancelAndDiscardsOnlyOnConfirmation() throws Exception {
        JPanel panel = chapters.getChapterPanel();
        onEdt(() -> {
            named(panel, "chapter.list", JList.class).setSelectedIndex(0);
            named(panel, "chapter.tabs", JTabbedPane.class).setSelectedIndex(1);
            return null;
        });
        awaitEditor(structure);
        onEdt(() -> {
            named(panel, "chapter.list", JList.class).setSelectedIndex(1);
            return null;
        });
        awaitEditor(structure);
        assertEquals(0, structure.discardPrompts);
        assertEquals("chapter-2", facade.lastComponentChapterId);
        onEdt(() -> {
            JList<?> list = named(panel, "chapter.list", JList.class);
            JList<?> draft = named(panel, "structure.selected", JList.class);
            named(panel, "structure.available", JList.class).setSelectedValue(ComponentType.EXAMPLES, true);
            named(panel, "structure.add", JButton.class).doClick(0);
            int reads = facade.componentReads.get();
            list.setSelectedIndex(0);
            assertEquals(1, structure.discardPrompts);
            assertEquals(1, list.getSelectedIndex());
            assertEquals(ComponentType.EXAMPLES, draft.getSelectedValue());
            assertEquals(reads, facade.componentReads.get());
            structure.allowDiscard = true;
            list.setSelectedIndex(0);
            assertEquals(2, structure.discardPrompts);
            return null;
        });
        awaitEditor(structure);
        assertEquals("chapter-1", facade.lastComponentChapterId);
        onEdt(() -> {
            assertEquals(1, named(panel, "chapter.tabs", JTabbedPane.class).getSelectedIndex());
            assertEquals(0, named(panel, "chapter.list", JList.class).getSelectedIndex());
            JList<?> draft = named(panel, "structure.selected", JList.class);
            assertEquals(1, draft.getModel().getSize());
            assertEquals(ComponentType.GLOSSARY, draft.getModel().getElementAt(0));
            return null;
        });
    }

    @Test public void contentTabProtectsDraftAndSavesToSelectedChapterBeforeSwitching() throws Exception {
        for (String id : new String[]{"chapter-1", "chapter-2"}) {
            facade.saveStructure(id, java.util.Arrays.asList(
                    new ChapterComponent(id + "-note", id, ComponentType.GRAMMAR_NOTE, 0, "Original"),
                    new ChapterComponent(id + "-words", id, ComponentType.GLOSSARY, 1, null)));
        }
        CountDownLatch loaded = new CountDownLatch(1);
        ChapterContentView content = onEdt(() -> new ChapterContentView() {
            @Override public void displayConfiguredComponents(List<ChapterComponent> components) {
                super.displayConfiguredComponents(components);
                if (!components.isEmpty()) loaded.countDown();
            }
            @Override protected boolean confirmDiscardChanges() { return false; }
        });
        JPanel panel = chapters.getChapterPanel();
        onEdt(() -> {
            new ChapterContentController(new ChapterContentBO(facade), content);
            dashboard.setContentView(content);
            JTabbedPane tabs = named(panel, "chapter.tabs", JTabbedPane.class);
            assertFalse(tabs.isEnabledAt(2));
            named(panel, "chapter.list", JList.class).setSelectedIndex(1);
            tabs.setSelectedIndex(2);
            return null;
        });
        assertTrue(loaded.await(8, TimeUnit.SECONDS));
        onEdt(() -> {
            JTabbedPane tabs = named(panel, "chapter.tabs", JTabbedPane.class);
            named(panel, "content.componentList", JList.class).setSelectedValue("Grammar Note (done)", true);
            named(panel, "content.editor", JTextArea.class).setText("Updated");
            tabs.setSelectedIndex(1);
            assertEquals(2, tabs.getSelectedIndex());
            named(panel, "content.save", JButton.class).doClick(0);
            assertEquals("Original", facade.getComponentById("chapter-1-note").getContent());
            assertEquals("Updated", facade.getComponentById("chapter-2-note").getContent());
            tabs.setSelectedIndex(1);
            assertEquals(1, tabs.getSelectedIndex());
            assertEquals("chapter-2", structure.openedId);
            return null;
        });
        awaitEditor(structure);
        click(panel, "structure.cancel");
        onEdt(() -> {
            assertEquals(0, named(panel, "chapter.tabs", JTabbedPane.class).getSelectedIndex());
            dashboard.openContentView();
            assertTrue(named(content.getContentPanel(), "content.chapterChooser", JComboBox.class).getParent().isVisible());
            assertEquals(0, named(content.getContentPanel(), "content.componentList", JList.class).getModel().getSize());
            content.setVisible(false);
            return null;
        });
    }

    @Test public void contentChapterSwitchGuardsSelectedComponentAndText() throws Exception {
        for (String id : new String[]{"chapter-1", "chapter-2"}) {
            facade.saveStructure(id, java.util.Collections.singletonList(
                    new ChapterComponent(id + "-note", id, ComponentType.GRAMMAR_NOTE, 0, id)));
        }
        java.util.concurrent.BlockingQueue<String> loads = new java.util.concurrent.LinkedBlockingQueue<>();
        AtomicInteger prompts = new AtomicInteger();
        JPanel panel = chapters.getChapterPanel();
        onEdt(() -> {
            ChapterContentView editor = new ChapterContentView() {
                @Override public void displayConfiguredComponents(List<ChapterComponent> rows) {
                    super.displayConfiguredComponents(rows);
                    if (!rows.isEmpty()) loads.add(rows.get(0).getChapterId());
                }
                @Override protected boolean confirmDiscardChanges() { return prompts.incrementAndGet() == 2; }
            };
            editor.setBusinessFacade(new BusinessFacade(chapterBO, null, new ChapterContentBO(facade), null));
            dashboard.setContentView(editor);
            named(panel, "chapter.list", JList.class).setSelectedIndex(0);
            named(panel, "chapter.tabs", JTabbedPane.class).setSelectedIndex(2);
            return null;
        });
        assertEquals("chapter-1", loads.poll(8, TimeUnit.SECONDS));
        onEdt(() -> {
            JList<?> list = named(panel, "chapter.list", JList.class);
            assertTrue(list.isEnabled());
            list.setSelectedIndex(1);
            return null;
        });
        assertEquals("chapter-2", loads.poll(8, TimeUnit.SECONDS));
        onEdt(() -> {
            JList<?> list = named(panel, "chapter.list", JList.class);
            JList<?> components = named(panel, "content.componentList", JList.class);
            JTextArea text = named(panel, "content.editor", JTextArea.class);
            components.setSelectedIndex(0);
            text.setText("Unpublished draft");
            list.setSelectedIndex(0);
            assertEquals(1, prompts.get());
            assertEquals(1, list.getSelectedIndex());
            assertEquals(0, components.getSelectedIndex());
            assertEquals("Unpublished draft", text.getText());
            list.setSelectedIndex(0);
            return null;
        });
        assertEquals("chapter-1", loads.poll(8, TimeUnit.SECONDS));
        assertEquals(2, prompts.get());
        assertEquals("chapter-2", facade.getComponentById("chapter-2-note").getContent());
        assertEquals(2, onEdt(() -> named(panel, "chapter.tabs", JTabbedPane.class).getSelectedIndex()));
    }

    @Test public void glossaryChapterSwitchGuardsExistingEntryAndNewWordDrafts() throws Exception {
        facade.addEntry(new com.persianlearning.dto.GlossaryEntry("entry","chapter-2","Word","Meaning"));
        AtomicInteger prompts = new AtomicInteger();
        JPanel panel = onEdt(chapters::getChapterPanel);
        JList<?> list = onEdt(() -> named(panel, "chapter.list", JList.class));
        JTabbedPane tabs = onEdt(() -> named(panel, "chapter.tabs", JTabbedPane.class));
        onEdt(() -> {
            GlossaryView editor = new GlossaryView() {
                @Override protected boolean confirmDiscardChanges() { return prompts.incrementAndGet() % 2 == 0; }
            };
            editor.setBusinessFacade(new BusinessFacade(chapterBO, null, null, new GlossaryBO(facade)));
            dashboard.setGlossaryView(editor);
            list.setSelectedIndex(0);
            tabs.setSelectedIndex(3);
            assertTrue(list.isEnabled());
            list.setSelectedIndex(1);
            assertEquals(0, prompts.get());
            return null;
        });
        awaitGlossaryReady(panel);
        javax.swing.JTable entries = onEdt(() -> named(panel, "glossary.entries", javax.swing.JTable.class));
        JTextField word = onEdt(() -> named(panel, "glossary.word", JTextField.class));
        JTextField meaning = onEdt(() -> named(panel, "glossary.meaning", JTextField.class));
        onEdt(() -> {
            entries.setRowSelectionInterval(0, 0);
            meaning.setText("Edited meaning");
            list.setSelectedIndex(0);
            assertEquals(1, list.getSelectedIndex());
            assertEquals(0, entries.getSelectedRow());
            assertEquals("Word", word.getText());
            assertEquals("Edited meaning", meaning.getText());
            list.setSelectedIndex(0);
            return null;
        });
        awaitGlossaryReady(panel);
        onEdt(() -> {
            assertEquals(0, entries.getRowCount());
            assertEquals("", meaning.getText());
            word.setText("New word");
            list.setSelectedIndex(1);
            assertEquals(0, list.getSelectedIndex());
            assertEquals("New word", word.getText());
            list.setSelectedIndex(1);
            return null;
        });
        awaitGlossaryReady(panel);
        onEdt(() -> {
            assertEquals(4, prompts.get());
            assertEquals("Meaning", entries.getValueAt(0, 1));
            assertEquals(3, tabs.getSelectedIndex());
            return null;
        });
    }

    @Test public void cancelRemoveContentPreservesSelectedComponentSavedTextAndDraft() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeFalse(java.awt.GraphicsEnvironment.isHeadless());
        List<ChapterComponent> rows = java.util.Arrays.asList(
                new ChapterComponent("reading", "chapter-1", ComponentType.PERSIAN_READING, 0, "Reading"),
                new ChapterComponent("note", "chapter-1", ComponentType.GRAMMAR_NOTE, 1, "Saved note"));
        facade.saveStructure("chapter-1", rows);
        onEdt(() -> {
            ChapterContentView view = new ChapterContentView();
            view.setBusinessFacade(new BusinessFacade(chapterBO, null, new ChapterContentBO(facade), null));
            view.displayConfiguredComponents(rows);
            JPanel panel = view.getContentPanel();
            JList<?> list = named(panel, "content.componentList", JList.class);
            list.setSelectedIndex(1);
            JTextArea editor = named(panel, "content.editor", JTextArea.class);
            editor.setText("Unsaved draft");
            JButton remove = named(panel, "content.remove", JButton.class);
            assertEquals(AppTheme.dangerButton("Remove Content").getForeground(), remove.getForeground());
            java.util.concurrent.CompletableFuture<Void> checked = new java.util.concurrent.CompletableFuture<>();
            SwingUtilities.invokeLater(() -> {
                for (java.awt.Window window : java.awt.Window.getWindows()) {
                    if (!(window instanceof javax.swing.JDialog) || !window.isShowing()) continue;
                    javax.swing.JDialog dialog = (javax.swing.JDialog) window;
                    if (!"Remove Content".equals(dialog.getTitle())) continue;
                    try {
                        javax.swing.JOptionPane pane = (javax.swing.JOptionPane) dialog.getContentPane().getComponent(0);
                        assertEquals("Remove saved content from Grammar Note?", pane.getMessage());
                        JButton defaultButton = dialog.getRootPane().getDefaultButton();
                        assertEquals("Cancel", defaultButton.getText());
                        defaultButton.doClick(0);
                        checked.complete(null);
                    } catch (Throwable error) {
                        checked.completeExceptionally(error);
                    } finally {
                        dialog.dispose();
                    }
                    return;
                }
            });
            remove.doClick(0);
            assertTrue(checked.isDone());
            checked.join();
            assertEquals(1, list.getSelectedIndex());
            assertEquals("Unsaved draft", editor.getText());
            assertEquals("Saved note", facade.getComponentById("note").getContent());
            return null;
        });
    }

    @Test public void contentSaveReadsOnceAndKeepsSuccessStatusAfterObserverRefresh() throws Exception {
        facade.saveStructure("chapter-1", java.util.Collections.singletonList(
                new ChapterComponent("note", "chapter-1", ComponentType.GRAMMAR_NOTE, 0, "Original")));
        CountDownLatch firstLoad = new CountDownLatch(1);
        CountDownLatch refresh = new CountDownLatch(1);
        ChapterContentView view = onEdt(() -> new ChapterContentView() {
            @Override public void displayConfiguredComponents(List<ChapterComponent> rows) {
                super.displayConfiguredComponents(rows);
                if (rows.isEmpty()) return;
                if (firstLoad.getCount() > 0) firstLoad.countDown();
                else refresh.countDown();
            }
        });
        onEdt(() -> {
            BusinessFacade business = new BusinessFacade(chapterBO, null, new ChapterContentBO(facade), null);
            view.setBusinessFacade(business);
            business.addContentObserver(view);
            view.openForChapter("chapter-1", "Lesson");
            return null;
        });
        assertTrue(firstLoad.await(8, TimeUnit.SECONDS));
        JPanel panel = view.getContentPanel();
        onEdt(() -> {
            facade.componentReads.set(0);
            named(panel, "content.componentList", JList.class).setSelectedIndex(0);
            named(panel, "content.editor", JTextArea.class).setText("Updated");
            named(panel, "content.save", JButton.class).doClick(0);
            return null;
        });
        assertTrue(refresh.await(8, TimeUnit.SECONDS));
        onEdt(() -> {
            assertEquals(1, facade.componentReads.get());
            assertEquals("Content saved successfully.", named(panel, "content.status", javax.swing.JLabel.class).getText());
            view.setVisible(false);
            return null;
        });
    }

    @Test public void slowGlossaryCannotReplaceNewChapterAndFailedReadCanBeRetried() throws Exception {
        CountDownLatch slowStarted = new CountDownLatch(1);
        CountDownLatch releaseSlow = new CountDownLatch(1);
        CountDownLatch slowFinished = new CountDownLatch(1);
        CountDownLatch failed = new CountDownLatch(1);
        AtomicInteger tries = new AtomicInteger();
        InMemoryDALFacade storage = new InMemoryDALFacade() {
            @Override public List<com.persianlearning.dto.GlossaryEntry> getEntriesByChapterId(String id) {
                assertFalse(SwingUtilities.isEventDispatchThread());
                if ("B".equals(id)) {
                    slowStarted.countDown();
                    // Simulate a database read that finishes even after cancellation.
                    for (;;) {
                        try {
                            if (!releaseSlow.await(8, TimeUnit.SECONDS)) throw new AssertionError("Timed out");
                            break;
                        } catch (InterruptedException ignored) { }
                    }
                    slowFinished.countDown();
                }
                if ("C".equals(id) && tries.incrementAndGet() == 1) {
                    throw new com.persianlearning.dal.exception.DataAccessException("Offline", null);
                }
                return java.util.Collections.singletonList(
                        new com.persianlearning.dto.GlossaryEntry(id, id, id, "meaning"));
            }
        };
        GlossaryView editor = onEdt(GlossaryView::new);
        JPanel panel = onEdt(() -> {
            editor.setBusinessFacade(new BusinessFacade(chapterBO, null, null, new GlossaryBO(storage)));
            editor.getGlossaryPanel();
            editor.openInWorkspace(new ChapterDTO("A", "A"), () -> {});
            return editor.getGlossaryPanel();
        });
        try {
            awaitGlossaryReady(panel);
            onEdt(() -> {
                named(panel, "glossary.status", javax.swing.JLabel.class).addPropertyChangeListener("text", e -> {
                    if ("فرہنگ لوڈ نہیں ہو سکی۔ دوبارہ کوشش کریں۔".equals(e.getNewValue())) failed.countDown();
                });
                editor.switchWorkspaceChapter(new ChapterDTO("B", "B"));
                return null;
            });
            assertTrue(slowStarted.await(8, TimeUnit.SECONDS));
            onEdt(() -> {
                assertEquals("فرہنگ لوڈ ہو رہی ہے…", named(panel, "glossary.status", javax.swing.JLabel.class).getText());
                assertEquals(0, named(panel, "glossary.entries", javax.swing.JTable.class).getRowCount());
                assertFalse(named(panel, "glossary.add", JButton.class).isEnabled());
                assertFalse(named(panel, "glossary.word", JTextField.class).isEditable());
                editor.switchWorkspaceChapter(new ChapterDTO("C", "C"));
                return null;
            });
            assertTrue(failed.await(8, TimeUnit.SECONDS));
            onEdt(() -> {
                JButton retry = named(panel, "glossary.retry", JButton.class);
                assertTrue(retry.isVisible());
                retry.doClick(0);
                return null;
            });
            awaitGlossaryReady(panel);
            releaseSlow.countDown();
            assertTrue(slowFinished.await(8, TimeUnit.SECONDS));
            onEdt(() -> {
                assertEquals("C", named(panel, "glossary.entries", javax.swing.JTable.class).getValueAt(0, 0));
                assertFalse(named(panel, "glossary.retry", JButton.class).isVisible());
                assertEquals(2, tries.get());
                return null;
            });
        } finally {
            releaseSlow.countDown();
            onEdt(() -> { editor.goBack(); return null; });
        }
    }

    @Test public void glossaryTabSavesToSelectedChapterAndRestoresStandaloneChooser() throws Exception {
        AtomicInteger confirmations = new AtomicInteger();
        AtomicInteger refreshes = new AtomicInteger();
        GlossaryView glossary = onEdt(() -> new GlossaryView() {
                @Override public void displayMessage(String message) {
                    assertEquals("Glossary entry added successfully.", message);
                    confirmations.incrementAndGet();
                }
                @Override public void displayGlossary(List<com.persianlearning.dto.GlossaryEntry> entries) {
                    super.displayGlossary(entries);
                    refreshes.incrementAndGet();
                }
                @Override protected boolean confirmDiscardChanges() { return false; }
        });
        JPanel panel = chapters.getChapterPanel();
        onEdt(() -> {
            BusinessFacade business = new BusinessFacade(chapterBO, null, null, new GlossaryBO(facade));
            glossary.setBusinessFacade(business);
            business.addGlossaryObserver(glossary);
            glossary.displayChapters(chapterBO.currentChapters());
            dashboard.setGlossaryView(glossary);
            JTabbedPane tabs = named(panel, "chapter.tabs", JTabbedPane.class);
            int tab = tabs.indexOfTab("Glossary");
            assertFalse(tabs.isEnabledAt(tab));
            named(panel, "chapter.list", JList.class).setSelectedIndex(1);
            tabs.setSelectedIndex(tab);
            return null;
        });
        awaitGlossaryReady(panel);
        onEdt(() -> {
            JTabbedPane tabs = named(panel, "chapter.tabs", JTabbedPane.class);
            int tab = tabs.indexOfTab("Glossary");
            JComboBox<?> chooser = named(panel, "glossary.chapterChooser", JComboBox.class);
            assertFalse(chooser.getParent().isVisible());
            named(panel, "glossary.word", JTextField.class).setText("\u0622\u0628");
            named(panel, "glossary.meaning", JTextField.class).setText("\u067e\u0627\u0646\u06cc");
            tabs.setSelectedIndex(0);
            assertEquals(tab, tabs.getSelectedIndex());
            refreshes.set(0);
            named(panel, "glossary.add", JButton.class).doClick(0);
            assertTrue(facade.getEntriesByChapterId("chapter-1").isEmpty());
            assertEquals(1, facade.getEntriesByChapterId("chapter-2").size());
            return null;
        });
        awaitGlossaryReady(panel);
        onEdt(() -> {
            assertEquals(1, refreshes.get());
            assertEquals(1, confirmations.get());
            JTabbedPane tabs = named(panel, "chapter.tabs", JTabbedPane.class);
            JComboBox<?> chooser = named(panel, "glossary.chapterChooser", JComboBox.class);
            named(panel, "glossary.close", JButton.class).doClick(0);
            assertEquals(0, tabs.getSelectedIndex());
            assertEquals(1, named(panel, "chapter.list", JList.class).getSelectedIndex());
            dashboard.openGlossaryView();
            assertTrue(chooser.getParent().isVisible());
            assertEquals(-1, chooser.getSelectedIndex());
            assertFalse(named(glossary.getGlossaryPanel(), "glossary.add", JButton.class).isEnabled());
            glossary.setVisible(false);
            return null;
        });
    }

    @Test public void duplicateTitlesOpenTheChosenChapterByItsId() throws Exception {
        open();
        selectChoice(structure, 1);
        assertEquals("chapter-2", structure.openedId);
        assertEquals("Same title", structure.openedTitle);
        assertEquals("chapter-2", facade.lastComponentChapterId);
        assertEquals(1, structure.opens);
        assertEquals(0, facade.reads.get());
    }

    @Test public void unsavedUc01RenameDoesNotBecomeTheUc02Title() throws Exception {
        onEdt(() -> {
            named(chapters.getChapterPanel(), "chapter.list", JList.class).setSelectedIndex(0);
            named(chapters.getChapterPanel(), "chapter.title", JTextField.class).setText("Unsaved rename");
            return null;
        });
        open();
        selectChoice(structure, 0);
        assertEquals("chapter-1", structure.openedId);
        assertEquals("Same title", structure.openedTitle);
    }

    @Test public void reopeningReloadsCreatedRenamedAndDeletedChapters() throws Exception {
        open();
        facade.deleteChapter("chapter-1");
        facade.updateChapter(new Chapter("chapter-2", "Renamed"));
        facade.addChapter(new Chapter("chapter-3", "New chapter"));
        chapterBO.publishChapters();
        onEdt(() -> null);
        open();
        List<Chapter> refreshed = choices(structure);
        assertEquals("chapter-2", refreshed.get(0).getChapterId());
        assertEquals("Renamed", refreshed.get(0).getTitle());
        assertEquals("chapter-3", refreshed.get(1).getChapterId());
        assertEquals(1, facade.reads.get());
        assertNull(structure.openedId);
    }

    @Test public void cancellingFromTheDashboardDoesNotLoadAComponentOrOpenAnEditor() throws Exception {
        open();
        assertEquals(0, facade.componentReads.get());
        assertNull(structure.openedId);
        assertEquals(1, structure.opens);
        assertEquals(0, facade.reads.get());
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
        assertEquals(1, structure.opens);
        assertEquals(2, choices(structure).size());
        assertEquals(0, facade.reads.get());
    }

    @Test public void disconnectingStructureViewDisablesTheDashboardAction() throws Exception {
        onEdt(() -> { dashboard.setStructureView(null); return null; });
        assertFalse(onEdt(() -> named(dashboard.getDashboardPanel(), "admin.structure", JButton.class).isEnabled()));
        click(dashboard.getDashboardPanel(), "admin.structure");
        assertEquals(0, facade.reads.get());
        assertEquals(0, structure.opens);
    }

    @Test public void emptyLookupGuidesTheAdministratorToUc01() throws Exception {
        facade.reset();
        chapterBO.publishChapters();
        onEdt(() -> null);
        open();
        assertTrue(status().contains("Manage Chapters"));
        assertNull(structure.openedId);
        assertEquals(0, facade.componentReads.get());
    }

    @Test public void aFailedLookupCanBeRetriedFromTheDashboard() throws Exception {
        facade.fail = true;
        IllegalStateException failure = assertThrows(IllegalStateException.class, chapterBO::publishChapters);
        assertTrue(failure.getMessage().contains("Simulated lookup failure"));
        facade.fail = false;
        facade.reads.set(0);
        chapterBO.publishChapters();
        onEdt(() -> null);
        open();
        assertEquals(2, choices(structure).size());
        assertEquals(1, facade.reads.get());
        assertEquals(1, structure.opens);
    }

    @Test public void loadingRunsOffEdtAndRepeatedDashboardClicksDoNotDuplicateIt() throws Exception {
        assertFalse(facade.readOnEdt);
        click(dashboard.getDashboardPanel(), "admin.structure");
        click(dashboard.getDashboardPanel(), "admin.structure");
        awaitEditor(structure);
        assertEquals(0, facade.reads.get());
        assertEquals(2, structure.opens);
        assertTrue(onEdt(() -> named(structure.getEditorPanel(), "structure.cancel", JButton.class).isEnabled()));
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
        assertEquals(1, replacement.opens);
        assertEquals(0, structure.opens);
    }

    @Test public void overviewKeepsTheSelectedIdAndDraftAcrossRefreshAndClearsDeletedSelection() throws Exception {
        onEdt(() -> {
            JPanel panel = chapters.getChapterPanel();
            JList<?> list = named(panel, "chapter.list", JList.class);
            JTextField title = named(panel, "chapter.title", JTextField.class);
            list.setSelectedIndex(1);
            title.setText("Draft title");
            ChapterDTO first = new ChapterDTO("chapter-1", "Same title");
            ChapterDTO second = new ChapterDTO("chapter-2", "Same title");
            chapters.displayChapterList(java.util.Arrays.asList(second, first));
            assertEquals(0, list.getSelectedIndex());
            assertEquals("Draft title", title.getText());
            chapters.displayChapterList(java.util.Collections.singletonList(first));
            assertEquals(-1, list.getSelectedIndex());
            assertEquals("", title.getText());
            assertFalse(named(panel, "chapter.delete", JButton.class).isEnabled());
            return null;
        });
    }

    @Test public void togglingChapterListKeepsSelectionAndDraft() throws Exception {
        onEdt(() -> {
            JPanel panel = chapters.getChapterPanel();
            JList<?> list = named(panel, "chapter.list", JList.class);
            list.setSelectedIndex(1);
            JTextField title = named(panel, "chapter.title", JTextField.class);
            title.setText("Pending rename");
            JButton toggle = named(panel, "chapter.toggleList", JButton.class);
            javax.swing.JSplitPane split = (javax.swing.JSplitPane)
                    javax.swing.SwingUtilities.getAncestorOfClass(javax.swing.JSplitPane.class, list);
            split.setSize(760, 440);
            toggle.doClick(0);
            assertNull(split.getLeftComponent());
            assertEquals(0, split.getDividerSize());
            assertEquals("Show chapter list", toggle.getText());
            toggle.doClick(0);
            assertTrue(javax.swing.SwingUtilities.isDescendingFrom(list, split));
            assertEquals(1, list.getSelectedIndex());
            assertEquals("Pending rename", title.getText());
            assertEquals(0, chapters.titlePrompts);
            return null;
        });
    }

    @Test public void overviewSwitchProtectsTitleDraftUntilDiscarded() throws Exception {
        onEdt(() -> {
            JPanel panel = chapters.getChapterPanel();
            JList<?> list = named(panel, "chapter.list", JList.class);
            JTextField title = named(panel, "chapter.title", JTextField.class);
            list.setSelectedIndex(0);
            title.setText("Draft title");

            list.setSelectedIndex(1);
            assertEquals(0, list.getSelectedIndex());
            assertEquals("Draft title", title.getText());
            chapters.displayChapter(new ChapterDTO("chapter-2", "Same title"));
            assertEquals(0, list.getSelectedIndex());
            assertEquals("Draft title", title.getText());
            assertEquals(2, chapters.titlePrompts);

            chapters.discardTitle = true;
            list.setSelectedIndex(1);
            assertEquals(1, list.getSelectedIndex());
            assertEquals("Same title", title.getText());
            title.setText("Temporary edit");
            title.setText("Same title");
            list.setSelectedIndex(0);
            assertEquals(0, list.getSelectedIndex());
            assertEquals("Same title", title.getText());
            assertEquals(3, chapters.titlePrompts);
            return null;
        });
        assertEquals("Same title", facade.getChapterById("chapter-1").getTitle());
    }

    @Test public void clearingUc01SelectionPreventsAccidentalRenameOrDelete() throws Exception {
        onEdt(() -> {
            JList<?> list = named(chapters.getChapterPanel(), "chapter.list", JList.class);
            list.setSelectedIndex(0);
            list.clearSelection();
            named(chapters.getChapterPanel(), "chapter.title", JTextField.class).setText("Wrong rename");
            return null;
        });
        assertFalse(onEdt(() -> named(chapters.getChapterPanel(), "chapter.rename", JButton.class).isEnabled()));
        assertFalse(onEdt(() -> named(chapters.getChapterPanel(), "chapter.delete", JButton.class).isEnabled()));
        click(chapters.getChapterPanel(), "chapter.rename");
        click(chapters.getChapterPanel(), "chapter.delete");
        assertEquals("Same title", facade.getChapterById("chapter-1").getTitle());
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
        assertEquals(0, structure.opens);
    }

    private static void awaitGlossaryReady(JPanel panel) throws Exception {
        java.util.concurrent.CompletableFuture<Void> ready = new java.util.concurrent.CompletableFuture<>();
        onEdt(() -> {
            JButton add = named(panel, "glossary.add", JButton.class);
            if (add.isEnabled()) ready.complete(null);
            else add.addPropertyChangeListener("enabled", event -> {
                if (Boolean.TRUE.equals(event.getNewValue())) ready.complete(null);
            });
            return null;
        });
        ready.get(8, TimeUnit.SECONDS);
    }

    private void open() throws Exception { click(dashboard.getDashboardPanel(), "admin.structure"); awaitEditor(structure); }
    private String status() throws Exception { return onEdt(() -> named(structure.getEditorPanel(), "structure.status", JTextArea.class).getText()); }

    private List<Chapter> choices(ChapterStructureView view) throws Exception {
        return onEdt(() -> {
            JComboBox<Chapter> combo = named(view.getEditorPanel(), "structure.chapterChooser", JComboBox.class);
            List<Chapter> items = new ArrayList<Chapter>();
            for (int index = 0; index < combo.getItemCount(); index++) {
                items.add(combo.getItemAt(index));
            }
            return items;
        });
    }

    private void selectChoice(ChapterStructureView view, int index) throws Exception {
        onEdt(() -> {
            JComboBox<Chapter> combo = named(view.getEditorPanel(), "structure.chapterChooser", JComboBox.class);
            if (combo.getSelectedIndex() == index) {
                Chapter chapter = combo.getItemAt(index);
                view.openForChapter(chapter.getChapterId(), chapter.getTitle());
            } else {
                combo.setSelectedIndex(index);
            }
            return null;
        });
        awaitEditor(view);
    }

    private static class RecordingStructureView extends ChapterStructureView {
        private int discardPrompts;
        private boolean allowDiscard;
        @Override protected boolean confirmDiscardChanges() {
            discardPrompts++;
            return allowDiscard;
        }
        private int opens;
        private String openedId;
        private String openedTitle;

        @Override public void openChapterSelection() {
            opens++;
            super.openChapterSelection();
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
        private int titlePrompts;
        private boolean discardTitle;
        @Override protected boolean confirmDiscardTitleChanges() {
            titlePrompts++;
            return discardTitle;
        }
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
