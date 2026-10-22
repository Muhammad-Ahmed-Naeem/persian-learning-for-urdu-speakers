package com.persianlearning.presentation.view;

import com.persianlearning.model.Chapter;
import com.persianlearning.model.GlossaryEntry;
import com.persianlearning.presentation.controller.GlossaryController;

import javax.swing.BorderFactory;
import javax.swing.JButton;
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
    private JTable table;
    private DefaultTableModel tableModel;
    private JTextField persianField;
    private JTextField urduField;
    private JLabel currentChapterLabel;

    private String selectedChapterId;
    private List<GlossaryEntry> currentEntries = new ArrayList<>();

    public void setController(GlossaryController controller) {
        this.controller = controller;
    }

    public void openForChapter(String id, String title) {
        createWindowIfNeeded();
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Chapter ID is required.");
        }

        this.selectedChapterId = id.trim();
        
        currentChapterLabel.setText(
                title == null || title.trim().isEmpty()
                        ? "Chapter Glossary"
                        : "Glossary for: " + title
        );

        persianField.setText("");
        urduField.setText("");

        if (frame != null) {
            frame.setVisible(true);
            frame.toFront();
        }

        if (controller != null) {
            controller.showGlossary(selectedChapterId);
        }
    }

    public void setVisible(boolean visible) {
        createWindowIfNeeded();
        frame.setVisible(visible);
    }

    public void displayChapters(List<Chapter> chapters) {
        // Managed via AdminView popup flow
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

    private void createWindowIfNeeded() {
        if (frame == null) {
            initUI();
        }
    }

    private String getSelectedChapterId() {
        return this.selectedChapterId;
    }

    private String getSelectedEntryId() {
        int row = table.getSelectedRow();
        if (row >= 0 && row < currentEntries.size()) {
            return currentEntries.get(row).getEntryId();
        }
        return null;
    }

    private void initUI() {
        Font font = new Font("Tahoma", Font.PLAIN, 16);

        frame = new JFrame("Manage Chapter Glossary - Persian Learning App");
        frame.setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE); // Hide on close consistent with content view
        frame.setSize(680, 520);
        frame.setLocationRelativeTo(null);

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
        JButton closeButton = new JButton("Close");
        closeButton.setName("glossary.close");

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
            int choice = JOptionPane.showConfirmDialog(frame, controller.getDeleteWarning(entryId),
                    "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            controller.deleteEntry(entryId, choice == JOptionPane.YES_OPTION);
        });

        closeButton.addActionListener(e -> {
            if (frame != null) {
                frame.setVisible(false);
            }
        });

        currentChapterLabel = new JLabel("No chapter selected");
        currentChapterLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        
        JPanel topPanel = new JPanel(new BorderLayout(5, 5));
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 5, 10));
        topPanel.add(currentChapterLabel, BorderLayout.CENTER);

        JPanel fieldsPanel = new JPanel(new GridLayout(2, 2, 5, 5));
        fieldsPanel.add(new JLabel("Persian word:"));
        fieldsPanel.add(persianField);
        fieldsPanel.add(new JLabel("Urdu meaning:"));
        fieldsPanel.add(urduField);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttonPanel.add(addButton);
        buttonPanel.add(editButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(closeButton);

        JPanel formPanel = new JPanel(new BorderLayout(5, 5));
        formPanel.setBorder(BorderFactory.createEmptyBorder(5, 10, 10, 10));
        formPanel.add(fieldsPanel, BorderLayout.CENTER);
        formPanel.add(buttonPanel, BorderLayout.SOUTH);

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.add(topPanel, BorderLayout.NORTH);
        mainPanel.add(new JScrollPane(table), BorderLayout.CENTER);
        mainPanel.add(formPanel, BorderLayout.SOUTH);

        frame.setContentPane(mainPanel);
    }
}
