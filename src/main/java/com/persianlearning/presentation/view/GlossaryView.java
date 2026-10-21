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

    public void setController(GlossaryController controller) {
        this.controller = controller;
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
        // tahoma works for both languages
        Font font = new Font("Tahoma", Font.PLAIN, 16);

        frame = new JFrame("Manage Chapter Glossary - Persian Learning App");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(680, 520);
        frame.setLocationRelativeTo(null);

        chapterCombo = new JComboBox<>();
        chapterCombo.setFont(font);
        chapterCombo.addActionListener(e -> {
            if (!loadingChapters && controller != null && getSelectedChapterId() != null) {
                controller.showGlossary(getSelectedChapterId());
            }
        });

        tableModel = new DefaultTableModel(new Object[]{"Persian word", "Urdu meaning"}, 0);
        table = new JTable(tableModel);
        table.setDefaultEditor(Object.class, null);
        table.setFont(font);
        table.setRowHeight(28);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && controller != null && getSelectedEntryId() != null) {
                controller.viewEntry(getSelectedEntryId());
            }
        });

        // persian and urdu go right to left
        table.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        persianField = new JTextField();
        persianField.setFont(font);
        persianField.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        urduField = new JTextField();
        urduField.setFont(font);
        urduField.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

        JButton addButton = new JButton("Add");
        JButton editButton = new JButton("Save changes");
        JButton deleteButton = new JButton("Delete");

        addButton.addActionListener(e -> {
            if (controller == null) {
                return;
            }
            String chapterId = getSelectedChapterId();
            if (chapterId == null) {
                displayMessage("Please select a chapter first.");
                return;
            }
            controller.addEntry(chapterId, persianField.getText(), urduField.getText());
        });

        editButton.addActionListener(e -> {
            if (controller == null) {
                return;
            }
            String entryId = getSelectedEntryId();
            if (entryId == null) {
                displayMessage("Please select a glossary entry from the table to edit.");
                return;
            }
            controller.editEntry(entryId, persianField.getText(), urduField.getText());
        });

        deleteButton.addActionListener(e -> {
            if (controller == null) {
                return;
            }
            String entryId = getSelectedEntryId();
            if (entryId == null) {
                displayMessage("Please select a glossary entry to delete.");
                return;
            }
            // just ask before deleting
            int choice = JOptionPane.showConfirmDialog(frame, controller.getDeleteWarning(entryId),
                    "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            controller.deleteEntry(entryId, choice == JOptionPane.YES_OPTION);
        });

        JPanel topPanel = new JPanel(new BorderLayout(5, 5));
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 5, 10));
        topPanel.add(new JLabel("Chapter:"), BorderLayout.WEST);
        topPanel.add(chapterCombo, BorderLayout.CENTER);

        JPanel fieldsPanel = new JPanel(new GridLayout(2, 2, 5, 5));
        fieldsPanel.add(new JLabel("Persian word:"));
        fieldsPanel.add(persianField);
        fieldsPanel.add(new JLabel("Urdu meaning:"));
        fieldsPanel.add(urduField);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonPanel.add(addButton);
        buttonPanel.add(editButton);
        buttonPanel.add(deleteButton);

        JPanel bottomPanel = new JPanel(new BorderLayout(5, 5));
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(5, 10, 10, 10));
        bottomPanel.add(fieldsPanel, BorderLayout.CENTER);
        bottomPanel.add(buttonPanel, BorderLayout.SOUTH);

        frame.getContentPane().add(topPanel, BorderLayout.NORTH);
        frame.getContentPane().add(new JScrollPane(table), BorderLayout.CENTER);
        frame.getContentPane().add(bottomPanel, BorderLayout.SOUTH);
    }
}