package com.persianlearning.presentation.view;

import com.persianlearning.model.Chapter;
import com.persianlearning.model.GlossaryEntry;
import com.persianlearning.presentation.controller.GlossaryController;

import javax.swing.BorderFactory;
import javax.swing.JButton;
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
import java.awt.BorderLayout;
import java.awt.ComponentOrientation;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

public class GlossaryView {
    private GlossaryController controller;

    private JFrame frame;
    private JComboBox<String> chapterCombo;
    private DefaultTableModel tableModel;
    private JTable table;
    private JTextField persianField;
    private JTextField urduField;

    private List<Chapter> currentChapters = new ArrayList<>();
    private List<GlossaryEntry> currentEntries = new ArrayList<>();
    private boolean loadingChapters = false;
    private Runnable onBack;

    public void setController(GlossaryController controller) {
        this.controller = controller;
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    public void setVisible(boolean visible) {
        createWindowIfNeeded();
        if (visible && controller != null) {
            controller.showChapters();
        }
        frame.setVisible(visible);
    }

    public void displayChapters(List<Chapter> chapters) {
        createWindowIfNeeded();
        if (chapters == null) {
            currentChapters = new ArrayList<>();
        } else {
            currentChapters = chapters;
        }

        // the combo box fires events while we fill it basically just so ignore them
        loadingChapters = true;
        chapterCombo.removeAllItems();
        for (Chapter chapter : currentChapters) {
            chapterCombo.addItem(chapter.getTitle());
        }
        loadingChapters = false;

        if (currentChapters.isEmpty()) {
            displayGlossary(new ArrayList<GlossaryEntry>());
        } else if (controller != null) {
            controller.showGlossary(currentChapters.get(0).getChapterId());
        }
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
        JOptionPane.showMessageDialog(frame, message);
    }

    // the window is created only when needed, so tests can run without a screen
    private void createWindowIfNeeded() {
        if (frame == null) {
            initUI();
        }
    }

    private String getSelectedChapterId() {
        int index = chapterCombo.getSelectedIndex();
        if (index >= 0 && index < currentChapters.size()) {
            return currentChapters.get(index).getChapterId();
        }
        return null;
    }

    private String getSelectedEntryId() {
        int row = table.getSelectedRow();
        if (row >= 0 && row < currentEntries.size()) {
            return currentEntries.get(row).getEntryId();
        }
        return null;
    }

    private void initUI() {
        Font rtlFont = AppTheme.FONT_RTL;

        frame = new JFrame("Manage Chapter Glossary - Persian Learning App");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(740, 580);
        frame.setLocationRelativeTo(null);
        frame.getContentPane().setBackground(AppTheme.BG_PAGE);
        frame.getContentPane().setLayout(new BorderLayout(0, 0));

        JPanel topBar = new JPanel(new BorderLayout(12, 0));
        topBar.setBackground(AppTheme.ACCENT_LIGHT);
        topBar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 2, 0, AppTheme.ACCENT),
            BorderFactory.createEmptyBorder(10, 16, 10, 16)
        ));
        JButton backBtn = AppTheme.backButton();
        backBtn.addActionListener(e -> {
            frame.setVisible(false);
            if (onBack != null) onBack.run();
        });
        JLabel heading = AppTheme.headingLabel("Manage Glossary");
        heading.setForeground(AppTheme.ACCENT);
        topBar.add(backBtn, BorderLayout.WEST);
        topBar.add(heading, BorderLayout.CENTER);

        // Chapter selector
        chapterCombo = new JComboBox<>();
        AppTheme.styleComboBox(chapterCombo);
        chapterCombo.addActionListener(e -> {
            if (!loadingChapters && controller != null && getSelectedChapterId() != null) {
                controller.showGlossary(getSelectedChapterId());
            }
        });
        JPanel chapterRow = new JPanel(new BorderLayout(8, 0));
        chapterRow.setOpaque(false);
        chapterRow.add(AppTheme.captionLabel("CHAPTER:"), BorderLayout.WEST);
        chapterRow.add(chapterCombo, BorderLayout.CENTER);
        topBar.add(chapterRow, BorderLayout.EAST);
        frame.getContentPane().add(topBar, BorderLayout.NORTH);

        //words meanings tabble 
        tableModel = new DefaultTableModel(new Object[]{"Persian word", "Urdu meaning"}, 0);
        table = new JTable(tableModel);
        table.setDefaultEditor(Object.class, null);
        AppTheme.styleTable(table);
        table.setRowHeight(32);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && controller != null && getSelectedEntryId() != null) {
                controller.viewEntry(getSelectedEntryId());
            }
        });
        JScrollPane tableScroll = new JScrollPane(table);
        AppTheme.styleScrollPane(tableScroll);
        tableScroll.setBorder(BorderFactory.createEmptyBorder());
        frame.getContentPane().add(tableScroll, BorderLayout.CENTER);

      
        persianField = new JTextField();
        persianField.setFont(rtlFont);
        persianField.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        persianField.setBackground(AppTheme.BG_INPUT);
        persianField.setForeground(AppTheme.TEXT_PRIMARY);
        persianField.setBorder(AppTheme.inputBorder());

        urduField = new JTextField();
        urduField.setFont(rtlFont);
        urduField.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        urduField.setBackground(AppTheme.BG_INPUT);
        urduField.setForeground(AppTheme.TEXT_PRIMARY);
        urduField.setBorder(AppTheme.inputBorder());

        JButton addButton    = AppTheme.primaryButton("Add");
        JButton editButton   = AppTheme.secondaryButton("Save Changes");
        JButton deleteButton = AppTheme.dangerButton("Delete");

        addButton.addActionListener(e -> {
            if (controller == null) return;
            String chapterId = getSelectedChapterId();
            if (chapterId == null) { displayMessage("Please select a chapter first."); return; }
            controller.addEntry(chapterId, persianField.getText(), urduField.getText());
        });
        editButton.addActionListener(e -> {
            if (controller == null) return;
            String entryId = getSelectedEntryId();
            if (entryId == null) { displayMessage("Please select a glossary entry from the table to edit."); return; }
            controller.editEntry(entryId, persianField.getText(), urduField.getText());
        });
        deleteButton.addActionListener(e -> {
            if (controller == null) return;
            String entryId = getSelectedEntryId();
            if (entryId == null) { displayMessage("Please select a glossary entry to delete."); return; }
            int choice = JOptionPane.showConfirmDialog(frame, controller.getDeleteWarning(entryId),
                    "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            controller.deleteEntry(entryId, choice == JOptionPane.YES_OPTION);
        });

        JPanel fieldsPanel = new JPanel(new GridLayout(2, 2, 8, 8));
        fieldsPanel.setOpaque(false);
        fieldsPanel.add(AppTheme.captionLabel("Persian word:"));  fieldsPanel.add(persianField);
        fieldsPanel.add(AppTheme.captionLabel("Urdu meaning:"));  fieldsPanel.add(urduField);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttonPanel.setOpaque(false);
        buttonPanel.add(deleteButton);
        buttonPanel.add(editButton);
        buttonPanel.add(addButton);

        JPanel bottomPanel = new JPanel(new BorderLayout(0, 10));
        bottomPanel.setBackground(AppTheme.BG_PAGE);
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(12, 16, 14, 16));
        bottomPanel.add(fieldsPanel,  BorderLayout.CENTER);
        bottomPanel.add(buttonPanel,  BorderLayout.SOUTH);
        frame.getContentPane().add(bottomPanel, BorderLayout.SOUTH);
    }
}