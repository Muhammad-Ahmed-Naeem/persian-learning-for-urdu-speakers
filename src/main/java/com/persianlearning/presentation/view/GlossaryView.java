package com.persianlearning.presentation.view;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import java.util.concurrent.ExecutionException;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.business.state.ScreenContext;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.dto.GlossaryEntry;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;
import com.persianlearning.presentation.view.GlossaryController;

import java.awt.BorderLayout;
import java.awt.ComponentOrientation;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;

public class GlossaryView implements Observer {
    private RemoteAdminSession remote;

    void setRemoteSession(RemoteAdminSession session) {
        this.remote = session;
    }

    private IBusinessFacade businessFacade;
    private GlossaryController controller;

    private JFrame frame;
    private JPanel mainPanel;
    private JPanel chooserRow;
    private Runnable onWorkspaceClose;
    private JTable table;
    private DefaultTableModel tableModel;
    private JTextField persianField;
    private JTextField urduField;
    private JLabel currentChapterLabel;
    private final JLabel loadStatus = AppTheme.captionLabel("");
    private final JButton retry = AppTheme.secondaryButton("دوبارہ کوشش کریں");
    private SwingWorker<List<GlossaryEntry>, Void> entriesLoader;

    private String selectedChapterId;
    private List<GlossaryEntry> currentEntries = new ArrayList<>();
    private JComboBox<Chapter> chapterCombo = new JComboBox<Chapter>();
    private boolean suppressChapterChoice;
    private JButton addButton;
    private JButton editButton;
    private JButton deleteButton;
    private JButton closeButton;
    private final ScreenContext entryState = new ScreenContext();
    private Runnable onBack;

    public void setBusinessFacade(IBusinessFacade businessFacade) {
        this.businessFacade = businessFacade;
    }

    /**
     * @deprecated Retained for backward compatibility with legacy tests.
     * In the unified 3-layered architecture, use {@link #setBusinessFacade(IBusinessFacade)}.
     */
    @Deprecated
    public void setController(GlossaryController controller) {
        this.controller = controller;
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    public void openForChapter(String id, String title) {
        createWindowIfNeeded();
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Chapter ID is required.");
        }

        clearChapterSelection();
        this.selectedChapterId = id.trim();

        currentChapterLabel.setText(
                title == null || title.trim().isEmpty()
                        ? "Chapter Glossary"
                        : "Glossary for: " + title
        );

        persianField.setText("");
        urduField.setText("");

        showView();

        if (remote != null || businessFacade != null) {
            loadEntries();
        } else if (controller != null) {
            controller.showGlossary(selectedChapterId);
        }
    }

    private void saveRemoteEntry(com.persianlearning.client.RemoteTaskRunner.Operation<ValidationResult> command) {
        String id = selectedChapterId;
        remote.save(command, service -> service.getGlossaryEntryDTOs(id),
                rows -> displayGlossary(RemoteAdminSession.entries(rows)), null, rows -> {
                    String selected = getSelectedEntryId();
                    String word = persianField.getText();
                    String meaning = urduField.getText();
                    displayGlossary(RemoteAdminSession.entries(rows));
                    for (int i = 0; i < currentEntries.size(); i++) {
                        if (currentEntries.get(i).getEntryId().equals(selected)) {
                            table.setRowSelectionInterval(i, i);
                            break;
                        }
                    }
                    persianField.setText(word);
                    urduField.setText(meaning);
                });
    }

    private void loadEntries() {
        String id = selectedChapterId;
        if (id == null) return;
        resetEntryLoad();
        if (remote != null) {
            setEntryInputEnabled(false);
            remote.read(service -> service.getGlossaryEntryDTOs(id),
                    rows -> displayGlossary(RemoteAdminSession.entries(rows)), message -> showLoadFailure());
            return;
        }
        if (onWorkspaceClose == null) {
            try {
                displayGlossary(businessFacade.getGlossaryEntries(id));
            } catch (com.persianlearning.dal.exception.DataAccessException failure) {
                showLoadFailure();
            }
            return;
        }

        loadStatus.setText("فرہنگ لوڈ ہو رہی ہے…");
        setEntryInputEnabled(false);
        entriesLoader = new SwingWorker<List<GlossaryEntry>, Void>() {
            @Override protected List<GlossaryEntry> doInBackground() {
                return businessFacade.getGlossaryEntries(id);
            }

            @Override protected void done() {
                if (entriesLoader != this) return;
                entriesLoader = null;
                try {
                    displayGlossary(get());
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    showLoadFailure();
                } catch (ExecutionException failure) {
                    showLoadFailure();
                }
            }
        };
        entriesLoader.execute();
    }

    private void resetEntryLoad() {
        if (entriesLoader != null) {
            SwingWorker<List<GlossaryEntry>, Void> previous = entriesLoader;
            entriesLoader = null;
            previous.cancel(true);
        }
        retry.setVisible(false);
        loadStatus.setText("");
    }

    private void showLoadFailure() {
        loadStatus.setText("فرہنگ لوڈ نہیں ہو سکی۔ دوبارہ کوشش کریں۔");
        retry.setVisible(true);
        setEntryInputEnabled(false);
    }

    private void setEntryInputEnabled(boolean enabled) {
        table.setEnabled(enabled);
        persianField.setEditable(enabled);
        urduField.setEditable(enabled);
        applyGlossaryState();
    }

    public void showView() {
        createWindowIfNeeded();
        if (frame != null && onWorkspaceClose == null) {
            if (mainPanel.getParent() != frame.getLayeredPane()) frame.setContentPane(mainPanel);
            frame.setVisible(true);
            frame.toFront();
        }
    }

    public void setVisible(boolean visible) {
        createWindowIfNeeded();
        if (visible) showView();
        else if (frame != null) frame.setVisible(false);
    }

    public void displayChapters(List<Chapter> chapters) {
        if (chapterCombo == null) {
            return;
        }
        String keep = selectedChapterId;
        suppressChapterChoice = true;
        chapterCombo.removeAllItems();
        Chapter match = null;
        if (chapters != null) {
            for (int i = 0; i < chapters.size(); i++) {
                Chapter chapter = chapters.get(i);
                chapterCombo.addItem(chapter);
                if (keep != null && keep.equals(chapter.getChapterId())) {
                    match = chapter;
                }
            }
        }
        if (match != null) {
            chapterCombo.setSelectedItem(match);
            selectedChapterId = match.getChapterId();
            if (currentChapterLabel != null) {
                currentChapterLabel.setText("Glossary for: " + match.getTitle());
            }
        } else {
            chapterCombo.setSelectedIndex(-1);
            clearChapterSelection();
        }
        suppressChapterChoice = false;
        applyGlossaryState();
    }

    private void clearChapterSelection() {
        resetEntryLoad();
        selectedChapterId = null;
        currentEntries = new ArrayList<>();
        if (tableModel != null) {
            tableModel.setRowCount(0);
            currentChapterLabel.setText("No chapter selected");
            persianField.setText("");
            urduField.setText("");
        }
        entryState.unavailable();
        applyGlossaryState();
    }

    public void displayGlossary(List<GlossaryEntry> entries) {
        createWindowIfNeeded();
        if (entries == null) {
            currentEntries = new ArrayList<>();
        } else {
            currentEntries = entries;
        }

        tableModel.setRowCount(0);
        for (GlossaryEntry entry : currentEntries) {
            tableModel.addRow(new Object[]{entry.getPersianWord(), entry.getUrduMeaning()});
        }
        persianField.setText("");
        urduField.setText("");
        if (getSelectedChapterId() != null) {
            entryState.ready();
        } else {
            entryState.unavailable();
        }
        loadStatus.setText("");
        retry.setVisible(false);
        setEntryInputEnabled(true);
    }

    public void displayEntry(GlossaryEntry entry) {
        createWindowIfNeeded();
        if (entry != null) {
            persianField.setText(entry.getPersianWord());
            urduField.setText(entry.getUrduMeaning());
        }
    }

    public void displayMessage(String message) {
        createWindowIfNeeded();
        JOptionPane.showMessageDialog(mainPanel, message);
    }

    // the window is created only when needed, so tests can run without a screen
    private void createWindowIfNeeded() {
        if (mainPanel == null) {
            initUI();
        }
    }

    private String getSelectedChapterId() {
        return this.selectedChapterId;
    }

    private void applyGlossaryState() {
        if (addButton == null) {
            return;
        }
        addButton.setEnabled(table.isEnabled() && selectedChapterId != null && entryState.canCreate());
        editButton.setEnabled(table.isEnabled() && entryState.canEdit());
        deleteButton.setEnabled(table.isEnabled() && entryState.canDelete());
        closeButton.setEnabled(entryState.canGoBack());
    }

    private String getSelectedEntryId() {
        int row = table.getSelectedRow();
        if (row >= 0 && row < currentEntries.size()) {
            return currentEntries.get(row).getEntryId();
        }
        return null;
    }

    JPanel getGlossaryPanel() {
        createWindowIfNeeded();
        return mainPanel;
    }

    void openInWorkspace(ChapterDTO chapter, Runnable onClose) {
        onWorkspaceClose = onClose;
        chooserRow.setVisible(false);
        openForChapter(chapter.getChapterId(), chapter.getTitle());
    }

    private boolean hasUnsavedChanges() {
        int row = table.getSelectedRow();
        GlossaryEntry entry = row >= 0 && row < currentEntries.size() ? currentEntries.get(row) : null;
        String word = entry == null ? "" : entry.getPersianWord();
        String meaning = entry == null ? "" : entry.getUrduMeaning();
        return !persianField.getText().equals(word) || !urduField.getText().equals(meaning);
    }

    boolean switchWorkspaceChapter(ChapterDTO next) {
        if (hasUnsavedChanges() && !confirmDiscardChanges()) return false;
        openForChapter(next.getChapterId(), next.getTitle());
        return true;
    }

    protected boolean confirmDiscardChanges() {
        if (java.awt.GraphicsEnvironment.isHeadless()) return false;
        Object[] choices = {"Discard changes", "Cancel"};
        return JOptionPane.showOptionDialog(mainPanel, "Discard unsaved glossary changes?",
                "Unsaved changes", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE,
                null, choices, choices[1]) == 0;
    }

    void goBack() {
        if (onWorkspaceClose != null) {
            if (hasUnsavedChanges() && !confirmDiscardChanges()) return;
            clearChapterSelection();
            chapterCombo.setSelectedIndex(-1);
            chooserRow.setVisible(true);
            Runnable close = onWorkspaceClose;
            onWorkspaceClose = null;
            close.run();
            return;
        }
        if (frame != null) {
            frame.setVisible(false);
        }
        if (onBack != null) {
            onBack.run();
        }
    }

    private void initUI() {
        Font rtlFont = AppTheme.FONT_RTL;

        mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(AppTheme.BG_PAGE);
        if (!java.awt.GraphicsEnvironment.isHeadless()) {
            frame = new JFrame("Manage Chapter Glossary - Persian Learning App");
            frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            frame.addWindowListener(new WindowAdapter() {
                @Override public void windowClosing(WindowEvent e) { goBack(); }
            });
            frame.setSize(740, 580);
            frame.setLocationRelativeTo(null);
            frame.setContentPane(mainPanel);
        }

        // ---- Top bar: back button + heading + current chapter ----
        JButton backBtn = AppTheme.backButton();
        backBtn.addActionListener(e -> goBack());

        JLabel heading = AppTheme.headingLabel("Manage Glossary");
        heading.setForeground(AppTheme.ACCENT);

        currentChapterLabel = AppTheme.captionLabel("No chapter selected");

        JPanel topBar = AppTheme.adminHeader(heading, currentChapterLabel, backBtn);
        loadStatus.setName("glossary.status");
        loadStatus.setFont(AppTheme.FONT_RTL);
        retry.setFont(AppTheme.FONT_RTL);
        retry.setName("glossary.retry");
        retry.setVisible(false);
        retry.addActionListener(e -> loadEntries());
        JPanel feedback = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        feedback.setOpaque(false);
        feedback.add(loadStatus);
        feedback.add(retry);
        topBar.add(feedback, BorderLayout.EAST);

        chapterCombo.setName("glossary.chapterChooser");
        chapterCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(
                    javax.swing.JList<?> source, Object value, int index, boolean selected, boolean focused) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        source, value, index, selected, focused);
                if (value instanceof Chapter) {
                    label.setText(((Chapter) value).getTitle());
                }
                return label;
            }
        });
        chapterCombo.addActionListener(event -> {
            if (suppressChapterChoice) {
                return;
            }
            Chapter selected = (Chapter) chapterCombo.getSelectedItem();
            if (selected != null) {
                openForChapter(selected.getChapterId(), selected.getTitle());
            } else {
                clearChapterSelection();
            }
        });
        chooserRow = new JPanel(new BorderLayout(8, 0));
        chooserRow.setBackground(AppTheme.BG_PAGE);
        chooserRow.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        chooserRow.add(AppTheme.captionLabel("Chapter"), BorderLayout.WEST);
        chooserRow.add(chapterCombo, BorderLayout.CENTER);

        JPanel north = new JPanel(new BorderLayout());
        north.setOpaque(false);
        north.add(topBar, BorderLayout.NORTH);
        north.add(chooserRow, BorderLayout.SOUTH);
        mainPanel.add(north, BorderLayout.NORTH);

        // ---- Words / meanings table ----
        tableModel = new DefaultTableModel(new Object[]{"Persian word", "Urdu meaning"}, 0);
        table = new JTable(tableModel);
        table.setName("glossary.entries");
        table.setDefaultEditor(Object.class, null);
        AppTheme.styleTable(table);
        table.setRowHeight(32);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) {
                return;
            }
            if (getSelectedEntryId() != null) {
                entryState.select(table.getSelectedRow(), table.getRowCount());
                if (remote != null) {
                    displayEntry(currentEntries.get(table.getSelectedRow()));
                } else if (businessFacade != null) {
                    GlossaryEntry entry = businessFacade.getGlossaryEntry(getSelectedEntryId());
                    if (entry != null) {
                        displayEntry(entry);
                    } else {
                        displayMessage("Glossary entry not found.");
                    }
                } else if (controller != null) {
                    controller.viewEntry(getSelectedEntryId());
                }
            } else if (getSelectedChapterId() != null) {
                entryState.ready();
            } else {
                entryState.unavailable();
            }
            applyGlossaryState();
        });
        JScrollPane tableScroll = new JScrollPane(table);
        AppTheme.styleScrollPane(tableScroll);
        tableScroll.setBorder(BorderFactory.createEmptyBorder());
        mainPanel.add(tableScroll, BorderLayout.CENTER);

        // ---- Input fields ----
        persianField = new JTextField();
        persianField.setName("glossary.word");
        persianField.setFont(rtlFont);
        persianField.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        persianField.setBackground(AppTheme.BG_INPUT);
        persianField.setForeground(AppTheme.TEXT_PRIMARY);
        persianField.setBorder(AppTheme.inputBorder());

        urduField = new JTextField();
        urduField.setName("glossary.meaning");
        urduField.setFont(rtlFont);
        urduField.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        urduField.setBackground(AppTheme.BG_INPUT);
        urduField.setForeground(AppTheme.TEXT_PRIMARY);
        urduField.setBorder(AppTheme.inputBorder());

        // ---- Buttons ----
        addButton    = AppTheme.primaryButton("Add");
        addButton.setName("glossary.add");
        editButton   = AppTheme.secondaryButton("Save Changes");
        deleteButton = AppTheme.dangerButton("Delete");
        closeButton  = AppTheme.secondaryButton("Close");
        closeButton.setName("glossary.close");
        applyGlossaryState();

        addButton.addActionListener(e -> {
            String chapterId = getSelectedChapterId();
            if (chapterId == null) { displayMessage("Please select a chapter first."); return; }
            if (remote != null) {
                String word = persianField.getText();
                String meaning = urduField.getText();
                saveRemoteEntry(service -> service.addGlossaryEntry(chapterId, word, meaning));
                return;
            }
            if (businessFacade != null) {
                ValidationResult result = businessFacade.addGlossaryEntry(chapterId, persianField.getText(), urduField.getText());
                if (result.isValid()) {
                    displayMessage("Glossary entry added successfully.");
                } else {
                    displayMessage(result.getMessage());
                }
            } else if (controller != null) {
                controller.addEntry(chapterId, persianField.getText(), urduField.getText());
            }
        });
        editButton.addActionListener(e -> {
            String entryId = getSelectedEntryId();
            if (entryId == null) { displayMessage("Please select a glossary entry from the table to edit."); return; }
            if (remote != null) {
                String word = persianField.getText();
                String meaning = urduField.getText();
                saveRemoteEntry(service -> service.updateGlossaryEntry(entryId, word, meaning));
                return;
            }
            if (businessFacade != null) {
                ValidationResult result = businessFacade.updateGlossaryEntry(entryId, persianField.getText(), urduField.getText());
                if (result.isValid()) {
                    displayMessage("Glossary entry updated successfully.");
                } else {
                    displayMessage(result.getMessage());
                }
            } else if (controller != null) {
                controller.editEntry(entryId, persianField.getText(), urduField.getText());
            }
        });
        deleteButton.addActionListener(e -> {
            String entryId = getSelectedEntryId();
            if (entryId == null) { displayMessage("Please select a glossary entry to delete."); return; }
            if (remote != null) {
                remote.read(service -> service.getGlossaryDeleteWarning(entryId), warning -> {
                    int choice = JOptionPane.showConfirmDialog(mainPanel, warning, "Confirm Delete",
                            JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                    if (choice == JOptionPane.YES_OPTION) saveRemoteEntry(service -> service.deleteGlossaryEntry(entryId, true));
                });
                return;
            }
            if (businessFacade != null) {
                String warning = businessFacade.getGlossaryDeleteWarning(entryId);
                int choice = JOptionPane.showConfirmDialog(mainPanel, warning,
                        "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                ValidationResult result = businessFacade.deleteGlossaryEntry(entryId, choice == JOptionPane.YES_OPTION);
                if (result.isValid()) {
                    displayMessage("Glossary entry deleted successfully.");
                } else {
                    displayMessage(result.getMessage());
                }
            } else if (controller != null) {
                int choice = JOptionPane.showConfirmDialog(mainPanel, controller.getDeleteWarning(entryId),
                        "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                controller.deleteEntry(entryId, choice == JOptionPane.YES_OPTION);
            }
        });
        closeButton.addActionListener(e -> goBack());

        JPanel fieldsPanel = new JPanel(new GridLayout(2, 2, 8, 8));
        fieldsPanel.setOpaque(false);
        fieldsPanel.add(AppTheme.captionLabel("Persian word:"));  fieldsPanel.add(persianField);
        fieldsPanel.add(AppTheme.captionLabel("Urdu meaning:"));  fieldsPanel.add(urduField);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttonPanel.setOpaque(false);
        buttonPanel.add(closeButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(editButton);
        buttonPanel.add(addButton);

        JPanel bottomPanel = new JPanel(new BorderLayout(0, 10));
        bottomPanel.setBackground(AppTheme.BG_PAGE);
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(12, 16, 14, 16));
        bottomPanel.add(fieldsPanel, BorderLayout.CENTER);
        bottomPanel.add(buttonPanel, BorderLayout.SOUTH);
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);
    }

    @Override
    public void update(Observable subject) {
        if (!javax.swing.SwingUtilities.isEventDispatchThread()) {
            javax.swing.SwingUtilities.invokeLater(() -> update(subject));
            return;
        }
        if (subject instanceof ChapterBO) {
            displayChapters(((ChapterBO) subject).currentChapters());
            return;
        }
        String chapterId = getSelectedChapterId();
        if (chapterId != null && businessFacade != null) {
            loadEntries();
        }
    }
}
