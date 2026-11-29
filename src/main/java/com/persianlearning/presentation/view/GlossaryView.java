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

        if (businessFacade != null) {
            displayGlossary(businessFacade.getGlossaryEntries(selectedChapterId));
        } else if (controller != null) {
            controller.showGlossary(selectedChapterId);
        }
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
        applyGlossaryState();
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
        addButton.setEnabled(selectedChapterId != null && entryState.canCreate());
        editButton.setEnabled(entryState.canEdit());
        deleteButton.setEnabled(entryState.canDelete());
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

    protected boolean confirmDiscardChanges() {
        return !java.awt.GraphicsEnvironment.isHeadless() && JOptionPane.showConfirmDialog(mainPanel,
                "Discard unsaved glossary changes?", "Unsaved changes",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    void goBack() {
        if (onWorkspaceClose != null) {
            int row = table.getSelectedRow();
            GlossaryEntry entry = row >= 0 && row < currentEntries.size() ? currentEntries.get(row) : null;
            String word = entry == null ? "" : entry.getPersianWord();
            String meaning = entry == null ? "" : entry.getUrduMeaning();
            if ((!persianField.getText().equals(word) || !urduField.getText().equals(meaning))
                    && !confirmDiscardChanges()) return;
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
        JPanel topBar = new JPanel(new BorderLayout(12, 0));
        topBar.setBackground(AppTheme.ACCENT_LIGHT);
        topBar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 2, 0, AppTheme.ACCENT),
            BorderFactory.createEmptyBorder(10, 16, 10, 16)
        ));
        JButton backBtn = AppTheme.backButton();
        backBtn.addActionListener(e -> goBack());

        JLabel heading = AppTheme.headingLabel("Manage Glossary");
        heading.setForeground(AppTheme.ACCENT);

        currentChapterLabel = AppTheme.captionLabel("No chapter selected");

        JPanel headingText = new JPanel(new GridLayout(2, 1, 0, 2));
        headingText.setOpaque(false);
        headingText.add(heading);
        headingText.add(currentChapterLabel);

        topBar.add(backBtn, BorderLayout.WEST);
        topBar.add(headingText, BorderLayout.CENTER);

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
                if (businessFacade != null) {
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
            if (businessFacade != null) {
                ValidationResult result = businessFacade.addGlossaryEntry(chapterId, persianField.getText(), urduField.getText());
                if (result.isValid()) {
                    displayMessage("Glossary entry added successfully.");
                    displayGlossary(businessFacade.getGlossaryEntries(chapterId));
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
            if (businessFacade != null) {
                ValidationResult result = businessFacade.updateGlossaryEntry(entryId, persianField.getText(), urduField.getText());
                if (result.isValid()) {
                    displayMessage("Glossary entry updated successfully.");
                    if (getSelectedChapterId() != null) {
                        displayGlossary(businessFacade.getGlossaryEntries(getSelectedChapterId()));
                    }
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
            if (businessFacade != null) {
                String warning = businessFacade.getGlossaryDeleteWarning(entryId);
                int choice = JOptionPane.showConfirmDialog(mainPanel, warning,
                        "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                ValidationResult result = businessFacade.deleteGlossaryEntry(entryId, choice == JOptionPane.YES_OPTION);
                if (result.isValid()) {
                    displayMessage("Glossary entry deleted successfully.");
                    if (getSelectedChapterId() != null) {
                        displayGlossary(businessFacade.getGlossaryEntries(getSelectedChapterId()));
                    }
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
        javax.swing.SwingUtilities.invokeLater(() -> {
            if (subject instanceof ChapterBO) {
                displayChapters(((ChapterBO) subject).currentChapters());
                return;
            }
            String chapterId = getSelectedChapterId();
            if (chapterId == null || businessFacade == null) {
                return;
            }
            displayGlossary(businessFacade.getGlossaryEntries(chapterId));
            displayMessage("Glossary updated.");
        });
    }
}
