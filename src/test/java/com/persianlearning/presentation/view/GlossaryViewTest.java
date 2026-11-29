package com.persianlearning.presentation.view;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.business.bo.GlossaryBO;
import com.persianlearning.business.facade.BusinessFacade;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.InvocationInterceptor;
import org.junit.jupiter.api.extension.ReflectiveInvocationContext;
import org.junit.jupiter.api.extension.ExtendWith;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicReference;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.GlossaryEntry;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(GlossaryViewTest.SwingThread.class)
public class GlossaryViewTest {
    static class SwingThread implements InvocationInterceptor {
        @Override
        public void interceptTestMethod(Invocation<Void> run, ReflectiveInvocationContext<Method> method,
                                        ExtensionContext context) throws Throwable {
            onEdt(run);
        }

        @Override
        public void interceptBeforeEachMethod(Invocation<Void> run, ReflectiveInvocationContext<Method> method,
                                              ExtensionContext context) throws Throwable {
            onEdt(run);
        }

        @Override
        public void interceptAfterEachMethod(Invocation<Void> run, ReflectiveInvocationContext<Method> method,
                                             ExtensionContext context) throws Throwable {
            onEdt(run);
        }

        private void onEdt(Invocation<Void> run) throws Throwable {
            AtomicReference<Throwable> failure = new AtomicReference<>();
            SwingUtilities.invokeAndWait(() -> {
                try {
                    run.proceed();
                } catch (Throwable thrown) {
                    failure.set(thrown);
                }
            });
            if (failure.get() != null) {
                throw failure.get();
            }
        }
    }

    private static final String CH1 = "chapter-1";
    private static final String CH2 = "chapter-2";
    private static final String WARNING = "This glossary entry will be permanently deleted. Do you wish to continue?";

    private InMemoryDALFacade dalFacade;
    private GlossaryBO glossaryBO;
    private GlossaryView view;
    private List<GlossaryView> extraViews;
    private DialogCloser closer;

    // ye wala helper closes  pop up  dialogs automatically taake tests hang na hon.
    private static class DialogCloser {
        private final int answer;
        private final List<Window> seen = new ArrayList<Window>();
        private final List<String> messages = new ArrayList<String>();
        private final javax.swing.Timer timer;

        DialogCloser(int answer) {
            this.answer = answer;
            timer = new javax.swing.Timer(25, event -> closeDialogs());
        }

        void start() {
            timer.start();
        }

        void stopNow() {
            timer.stop();
        }

        List<String> getMessages() {
            return messages;
        }

        private void closeDialogs() {
            for (Window window : Window.getWindows()) {
                if (window instanceof JDialog && window.isShowing() && !seen.contains(window)) {
                    JOptionPane pane = findPane(window);
                    if (pane != null) {
                        seen.add(window);
                        messages.add(String.valueOf(pane.getMessage()));
                        pane.setValue(answer);
                    }
                }
            }
        }

        private JOptionPane findPane(Container parent) {
            for (Component c : parent.getComponents()) {
                if (c instanceof JOptionPane) {
                    return (JOptionPane) c;
                }
                if (c instanceof Container) {
                    JOptionPane found = findPane((Container) c);
                    if (found != null) {
                        return found;
                    }
                }
            }
            return null;
        }
    }

    // GUI tests need a screen is liye screen na hone par tests skip ho jate hain.
    @BeforeAll
    public static void setUpAll() {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(), "no screen available - view tests skipped");
    }

    // All windows are closed at the end taake koi window open na rahe.
    @AfterAll
    public static void tearDownAll() {
        for (Window window : Window.getWindows()) {
            window.dispose();
        }
    }

    // Fresh test data is created taake har test independently run ho.
    @BeforeEach
    public void setUp() {
        dalFacade = new InMemoryDALFacade();
        dalFacade.addChapter(new Chapter(CH1, "Chapter One"));
        dalFacade.addChapter(new Chapter(CH2, "Chapter Two"));
        glossaryBO = new GlossaryBO(dalFacade);
        view = new GlossaryView();
        view.setBusinessFacade(new BusinessFacade(new ChapterBO(dalFacade), null, null, glossaryBO));
        glossaryBO.addObserver(view);
        AdminView dashboard = new AdminView();
        dashboard.setGlossaryView(view);
        dashboard.openGlossaryView();
        extraViews = new ArrayList<GlossaryView>();
        closer = null;
    }

    // Windows and data are cleaned up taake next test affect na ho.
    @AfterEach
    public void tearDown() throws Exception {
        if (closer != null) {
            closer.stopNow();
        }
        disposeWindow(view);
        for (GlossaryView extra : extraViews) {
            disposeWindow(extra);
        }
        dalFacade.reset();
    }

    private Object getField(GlossaryView target, String name) throws Exception {
        Field field = GlossaryView.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private void setField(GlossaryView target, String name, Object value) throws Exception {
        Field field = GlossaryView.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private Object callPrivate(GlossaryView target, String name) throws Exception {
        Method method = GlossaryView.class.getDeclaredMethod(name);
        method.setAccessible(true);
        return method.invoke(target);
    }

    private void disposeWindow(GlossaryView target) throws Exception {
        Object frame = getField(target, "frame");
        if (frame != null) {
            ((JFrame) frame).dispose();
        }
    }

    // This view has no controller taake controller ke baghair behaviour test ho sake.
    private GlossaryView newViewWithoutController() {
        GlossaryView plain = new GlossaryView();
        extraViews.add(plain);
        return plain;
    }

    // Helper methods access private GUI components taake repeated code likhna na pare.
    private JComboBox<?> combo(GlossaryView target) throws Exception {
        return (JComboBox<?>) getField(target, "chapterCombo");
    }

    private JTable table(GlossaryView target) throws Exception {
        return (JTable) getField(target, "table");
    }

    private DefaultTableModel tableModel(GlossaryView target) throws Exception {
        return (DefaultTableModel) getField(target, "tableModel");
    }

    private JTextField persianField(GlossaryView target) throws Exception {
        return (JTextField) getField(target, "persianField");
    }

    private JTextField urduField(GlossaryView target) throws Exception {
        return (JTextField) getField(target, "urduField");
    }

    private JButton button(GlossaryView target, String text) throws Exception {
        JFrame frame = (JFrame) getField(target, "frame");
        return findButton(frame.getContentPane(), text);
    }

    private JButton findButton(Container parent, String text) {
        for (Component c : parent.getComponents()) {
            if (c instanceof JButton && text.equals(((JButton) c).getText())) {
                return (JButton) c;
            }
            if (c instanceof Container) {
                JButton found = findButton((Container) c, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private void addEntry(String id, String chapterId, String persian, String urdu) {
        dalFacade.addEntry(new GlossaryEntry(id, chapterId, persian, urdu));
    }

    private void showChapters() throws Exception {
        view.displayChapters(glossaryBO.getChapters());
        combo(view).setSelectedIndex(0);
    }

    @Test
    public void dashboardCanOpenAfterStartupPublishesChapters() throws Exception {
        GlossaryView fresh = newViewWithoutController();
        fresh.setBusinessFacade(new BusinessFacade(new ChapterBO(dalFacade), null, null, glossaryBO));
        fresh.displayChapters(glossaryBO.getChapters());
        assertNull(getField(fresh, "frame"));

        AdminView dashboard = new AdminView();
        dashboard.setGlossaryView(fresh);
        dashboard.openGlossaryView();

        assertEquals(2, combo(fresh).getItemCount());
        assertEquals(-1, combo(fresh).getSelectedIndex());
        assertFalse(button(fresh, "Add").isEnabled());
        combo(fresh).setSelectedIndex(0);
        assertTrue(button(fresh, "Add").isEnabled());
    }

    private DialogCloser startCloser(int answer) {
        closer = new DialogCloser(answer);
        closer.start();
        return closer;
    }

    @Test
    public void testWindowIsCreatedOnFirstUse() throws Exception {
        GlossaryView fresh = newViewWithoutController();
        assertNull(getField(fresh, "frame"));

        fresh.displayEntry(null);

        assertNotNull(getField(fresh, "frame"));
    }

    @Test
    public void testWindowIsNotCreatedAgainOnSecondUse() throws Exception {
        GlossaryView fresh = newViewWithoutController();
        fresh.displayEntry(null);
        Object first = getField(fresh, "frame");

        fresh.displayEntry(null);

        assertTrue(first == getField(fresh, "frame"));
    }

    @Test
    public void testShowingWindowPreservesPublishedChapters() throws Exception {
        view.displayChapters(glossaryBO.getChapters());
        view.setVisible(true);

        assertTrue(((JFrame) getField(view, "frame")).isVisible());
        assertEquals(2, combo(view).getItemCount());
    }

    @Test
    public void testSetVisibleTrueWithoutController() throws Exception {
        GlossaryView plain = newViewWithoutController();

        plain.setVisible(true);

        assertTrue(((JFrame) getField(plain, "frame")).isVisible());
        assertEquals(0, combo(plain).getItemCount());
    }

    @Test
    public void testSetVisibleFalseHidesWindow() throws Exception {
        view.setVisible(false);

        assertFalse(((JFrame) getField(view, "frame")).isVisible());
    }

    @Test
    public void testDisplayChaptersNullShowsNothing() throws Exception {
        view.displayChapters(null);

        assertEquals(0, combo(view).getItemCount());
        assertEquals(0, tableModel(view).getRowCount());
    }

    @Test
    public void testDisplayChaptersOneChapterShowsItsEntries() throws Exception {
        addEntry("e1", CH1, "سلام", "ہیلو");

        view.displayChapters(Collections.singletonList(new Chapter(CH1, "Chapter One")));

        assertEquals(-1, combo(view).getSelectedIndex());
        combo(view).setSelectedIndex(0);
        assertEquals(1, combo(view).getItemCount());
        assertEquals(1, tableModel(view).getRowCount());
    }

    @Test
    public void testChoosingFirstOfTwoChaptersLoadsItsEntries() throws Exception {
        addEntry("e1", CH1, "سلام", "ہیلو");
        addEntry("e2", CH2, "کتاب", "کتاب");

        showChapters();

        assertEquals(2, combo(view).getItemCount());
        assertEquals(0, combo(view).getSelectedIndex());
        assertEquals(1, tableModel(view).getRowCount());
        assertEquals("سلام", tableModel(view).getValueAt(0, 0));
    }

    @Test
    public void testDisplayChaptersEmptyListShowsNothing() throws Exception {
        view.displayChapters(new ArrayList<Chapter>());

        assertEquals(0, combo(view).getItemCount());
        assertEquals(0, tableModel(view).getRowCount());
    }

    @Test
    public void testDisplayChaptersWithoutControllerDoesNotLoadEntries() throws Exception {
        addEntry("e1", CH1, "سلام", "ہیلو");
        GlossaryView plain = newViewWithoutController();

        plain.showView();
        plain.displayChapters(glossaryBO.getChapters());

        assertEquals(2, combo(plain).getItemCount());
        assertEquals(0, tableModel(plain).getRowCount());
    }

    @Test
    public void testDisplayGlossaryNullClearsTableAndFields() throws Exception {
        view.displayEntry(new GlossaryEntry("x", CH1, "کلمه", "لفظ"));

        view.displayGlossary(null);

        assertEquals(0, tableModel(view).getRowCount());
        assertEquals("", persianField(view).getText());
        assertEquals("", urduField(view).getText());
    }

    @Test
    public void testDisplayGlossaryOneEntry() throws Exception {
        List<GlossaryEntry> entries = new ArrayList<GlossaryEntry>();
        entries.add(new GlossaryEntry("e1", CH1, "سلام", "ہیلو"));

        view.displayGlossary(entries);

        assertEquals(1, tableModel(view).getRowCount());
        assertEquals("سلام", tableModel(view).getValueAt(0, 0));
        assertEquals("ہیلو", tableModel(view).getValueAt(0, 1));
    }

    @Test
    public void testDisplayGlossaryTwoEntries() throws Exception {
        List<GlossaryEntry> entries = new ArrayList<GlossaryEntry>();
        entries.add(new GlossaryEntry("e1", CH1, "سلام", "ہیلو"));
        entries.add(new GlossaryEntry("e2", CH1, "کتاب", "کتاب"));

        view.displayGlossary(entries);

        assertEquals(2, tableModel(view).getRowCount());
        assertEquals("کتاب", tableModel(view).getValueAt(1, 0));
    }

    @Test
    public void testDisplayEntryFillsTheFields() throws Exception {
        view.displayEntry(new GlossaryEntry("e1", CH1, "سلام", "ہیلو"));

        assertEquals("سلام", persianField(view).getText());
        assertEquals("ہیلو", urduField(view).getText());
    }

    @Test
    public void testDisplayEntryNullKeepsTheFields() throws Exception {
        view.displayEntry(new GlossaryEntry("e1", CH1, "سلام", "ہیلو"));

        view.displayEntry(null);

        assertEquals("سلام", persianField(view).getText());
        assertEquals("ہیلو", urduField(view).getText());
    }

    @Test
    public void testDisplayMessageShowsDialog() {
        startCloser(JOptionPane.OK_OPTION);

        view.displayMessage("hello");

        closer.stopNow();
        assertTrue(closer.getMessages().contains("hello"));
    }

    @Test
    public void testSelectedChapterIdWhenChapterIsSelected() throws Exception {
        showChapters();

        assertEquals(CH1, callPrivate(view, "getSelectedChapterId"));
    }

    @Test
    public void testSelectedChapterIdWhenNothingIsSelected() throws Exception {
        showChapters();
        combo(view).setSelectedIndex(-1);

        assertNull(callPrivate(view, "getSelectedChapterId"));
    }

    @Test
    public void testRemovedChapterClearsSelectionAndEntries() throws Exception {
        showChapters();
        view.displayChapters(Collections.singletonList(new Chapter(CH2, "Chapter Two")));
        assertEquals(-1, combo(view).getSelectedIndex());
        assertEquals(0, tableModel(view).getRowCount());
        assertFalse(button(view, "Add").isEnabled());

        assertNull(callPrivate(view, "getSelectedChapterId"));
    }

    @Test
    public void testSelectedEntryIdWhenRowIsSelected() throws Exception {
        addEntry("e1", CH1, "سلام", "ہیلو");
        showChapters();
        table(view).setRowSelectionInterval(0, 0);

        assertEquals("e1", callPrivate(view, "getSelectedEntryId"));
    }

    @Test
    public void testSelectedEntryIdWhenNothingIsSelected() throws Exception {
        addEntry("e1", CH1, "سلام", "ہیلو");
        showChapters();

        assertNull(callPrivate(view, "getSelectedEntryId"));
    }

    @Test
    public void testSelectedEntryIdWhenRowIsBeyondEntryList() throws Exception {
        addEntry("e1", CH1, "سلام", "ہیلو");
        showChapters();
        table(view).setRowSelectionInterval(0, 0);
        setField(view, "currentEntries", new ArrayList<GlossaryEntry>());

        assertNull(callPrivate(view, "getSelectedEntryId"));
    }

    @Test
    public void testPickingAnotherChapterLoadsItsEntries() throws Exception {
        addEntry("e1", CH1, "سلام", "ہیلو");
        addEntry("e2", CH2, "کتاب", "کتاب");
        showChapters();

        combo(view).setSelectedIndex(1);

        assertEquals(1, tableModel(view).getRowCount());
        assertEquals("کتاب", tableModel(view).getValueAt(0, 0));
    }

    @Test
    public void testChapterRefreshPreservesSelectionAndDraft() throws Exception {
        addEntry("e1", CH1, "سلام", "ہیلو");
        addEntry("e2", CH2, "کتاب", "کتاب");
        showChapters();
        persianField(view).setText("درود");
        view.displayChapters(java.util.Arrays.asList(new Chapter(CH2, "Chapter Two"), new Chapter(CH1, "Renamed")));
        assertEquals(1, combo(view).getSelectedIndex());
        assertEquals("درود", persianField(view).getText());

        assertEquals("سلام", tableModel(view).getValueAt(0, 0));
    }

    @Test
    public void testComboChangeWithoutControllerDoesNothing() throws Exception {
        addEntry("e1", CH1, "سلام", "ہیلو");
        GlossaryView plain = newViewWithoutController();
        plain.showView();
        plain.displayChapters(glossaryBO.getChapters());

        combo(plain).setSelectedIndex(1);

        assertEquals(0, tableModel(plain).getRowCount());
    }

    @Test
    public void testClearingChapterSelectionClearsEntries() throws Exception {
        addEntry("e1", CH1, "سلام", "ہیلو");
        showChapters();

        combo(view).setSelectedIndex(-1);

        assertEquals(0, tableModel(view).getRowCount());
    }

    @Test
    public void testSelectingRowShowsEntryInFields() throws Exception {
        addEntry("e1", CH1, "سلام", "ہیلو");
        showChapters();

        table(view).setRowSelectionInterval(0, 0);

        assertEquals("سلام", persianField(view).getText());
        assertEquals("ہیلو", urduField(view).getText());
    }

    @Test
    public void testSelectionStillAdjustingIsIgnored() throws Exception {
        addEntry("e1", CH1, "سلام", "ہیلو");
        showChapters();

        table(view).getSelectionModel().setValueIsAdjusting(true);
        table(view).setRowSelectionInterval(0, 0);
        assertEquals("", persianField(view).getText());

        table(view).getSelectionModel().setValueIsAdjusting(false);
        assertEquals("سلام", persianField(view).getText());
    }

    @Test
    public void testSelectingRowWithoutControllerDoesNothing() throws Exception {
        GlossaryView plain = newViewWithoutController();
        List<GlossaryEntry> entries = new ArrayList<GlossaryEntry>();
        entries.add(new GlossaryEntry("e1", CH1, "سلام", "ہیلو"));
        plain.displayGlossary(entries);

        table(plain).setRowSelectionInterval(0, 0);

        assertEquals("", persianField(plain).getText());
    }

    @Test
    public void testClearingSelectionKeepsTheFields() throws Exception {
        addEntry("e1", CH1, "سلام", "ہیلو");
        showChapters();
        table(view).setRowSelectionInterval(0, 0);

        table(view).clearSelection();

        assertEquals("سلام", persianField(view).getText());
    }

    @Test
    public void testAddButtonWithoutControllerDoesNothing() throws Exception {
        GlossaryView plain = newViewWithoutController();
        plain.displayEntry(null);
        startCloser(JOptionPane.OK_OPTION);

        button(plain, "Add").doClick();

        closer.stopNow();
        assertTrue(closer.getMessages().isEmpty());
    }

    @Test
    public void testAddButtonWithoutChapterIsDisabled() throws Exception {
        view.displayChapters(new ArrayList<Chapter>());
        assertFalse(button(view, "Add").isEnabled());
    }

    @Test
    public void testAddButtonSavesEntry() throws Exception {
        showChapters();
        persianField(view).setText("سلام");
        urduField(view).setText("ہیلو");
        startCloser(JOptionPane.OK_OPTION);

        button(view, "Add").doClick();

        closer.stopNow();
        assertEquals(1, dalFacade.getEntriesByChapterId(CH1).size());
        assertTrue(closer.getMessages().contains("Glossary entry added successfully."));
        assertEquals(1, tableModel(view).getRowCount());
    }

    @Test
    public void testSaveButtonWithoutControllerDoesNothing() throws Exception {
        GlossaryView plain = newViewWithoutController();
        plain.displayEntry(null);
        startCloser(JOptionPane.OK_OPTION);

        button(plain, "Save Changes").doClick();

        closer.stopNow();
        assertTrue(closer.getMessages().isEmpty());
    }

    @Test
    public void testSaveButtonWithoutSelectedEntryIsDisabled() throws Exception {
        showChapters();
        assertFalse(button(view, "Save Changes").isEnabled());
    }

    @Test
    public void testSaveButtonUpdatesEntry() throws Exception {
        addEntry("e1", CH1, "سلام", "ہیلو");
        showChapters();
        table(view).setRowSelectionInterval(0, 0);
        persianField(view).setText("درود");
        urduField(view).setText("آداب");
        startCloser(JOptionPane.OK_OPTION);

        button(view, "Save Changes").doClick();

        closer.stopNow();
        assertEquals("درود", dalFacade.getEntryById("e1").getPersianWord());
        assertEquals("آداب", dalFacade.getEntryById("e1").getUrduMeaning());
        assertTrue(closer.getMessages().contains("Glossary entry updated successfully."));
    }

    @Test
    public void testDeleteButtonWithoutControllerDoesNothing() throws Exception {
        GlossaryView plain = newViewWithoutController();
        plain.displayEntry(null);
        startCloser(JOptionPane.YES_OPTION);

        button(plain, "Delete").doClick();

        closer.stopNow();
        assertTrue(closer.getMessages().isEmpty());
    }

    @Test
    public void testDeleteButtonWithoutSelectedEntryIsDisabled() throws Exception {
        showChapters();
        assertFalse(button(view, "Delete").isEnabled());
    }

    @Test
    public void testDeleteButtonConfirmedDeletesEntry() throws Exception {
        addEntry("e1", CH1, "سلام", "ہیلو");
        showChapters();
        table(view).setRowSelectionInterval(0, 0);
        startCloser(JOptionPane.YES_OPTION);

        button(view, "Delete").doClick();

        closer.stopNow();
        assertNull(dalFacade.getEntryById("e1"));
        assertTrue(closer.getMessages().contains(WARNING));
        assertTrue(closer.getMessages().contains("Glossary entry deleted successfully."));
    }

    @Test
    public void testDeleteButtonCancelledKeepsEntry() throws Exception {
        addEntry("e1", CH1, "سلام", "ہیلو");
        showChapters();
        table(view).setRowSelectionInterval(0, 0);
        startCloser(JOptionPane.NO_OPTION);

        button(view, "Delete").doClick();

        closer.stopNow();
        assertNotNull(dalFacade.getEntryById("e1"));
        assertTrue(closer.getMessages().contains(WARNING));
        assertTrue(closer.getMessages().contains("Deletion was not confirmed. The glossary entry was not changed."));
    }
}