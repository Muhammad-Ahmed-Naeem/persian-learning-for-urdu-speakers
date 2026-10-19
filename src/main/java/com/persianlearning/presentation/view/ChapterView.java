package com.persianlearning.presentation.view;

import com.persianlearning.model.Chapter;
import com.persianlearning.presentation.controller.ChapterController;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ChapterView {
    private ChapterController controller;
    private ChapterStructureView structureView;

    private JFrame frame;
    private JPanel mainPanel;
    private JButton configureStructureButton;
    private JLabel structureHint;
    private DefaultListModel<String> listModel;
    private JList<String> chapterList;
    private JTextField titleField;
    private List<Chapter> currentChapters;
    private String selectedChapterId;

    public ChapterView() {
        initUI();
    }

    private void initUI() {
        mainPanel = new JPanel(new BorderLayout());
        listModel = new DefaultListModel<>();
        chapterList = new JList<>(listModel);
        chapterList.setName("chapter.list");
        chapterList.setFont(new Font("SansSerif", Font.PLAIN, 14));
        chapterList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        chapterList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int index = chapterList.getSelectedIndex();
                if (index >= 0 && currentChapters != null && index < currentChapters.size()) {
                    Chapter selected = currentChapters.get(index);
                    selectedChapterId = selected.getChapterId();
                    titleField.setText(selected.getTitle());
                } else {
                    selectedChapterId = null;
                }
                updateStructureAction();
            }
        });

        titleField = new JTextField();
        titleField.setName("chapter.title");
        titleField.setFont(new Font("SansSerif", Font.PLAIN, 14));

        JButton createButton = new JButton("Create Chapter");
        JButton renameButton = new JButton("Rename");
        JButton deleteButton = new JButton("Delete");
        JButton refreshButton = new JButton("Refresh");
        createButton.setName("chapter.create");
        renameButton.setName("chapter.rename");
        deleteButton.setName("chapter.delete");
        refreshButton.setName("chapter.refresh");

        createButton.addActionListener(e -> {
            if (controller != null) {
                controller.createChapter(titleField.getText());
            }
        });

        renameButton.addActionListener(e -> {
            if (controller != null) {
                if (selectedChapterId != null) {
                    controller.renameChapter(selectedChapterId, titleField.getText());
                } else {
                    displayMessage("Please select a chapter from the list to rename.");
                }
            }
        });

        deleteButton.addActionListener(e -> {
            if (controller != null) {
                if (selectedChapterId != null) {
                    controller.requestDelete(selectedChapterId);
                } else {
                    displayMessage("Please select a chapter to delete.");
                }
            }
        });

        refreshButton.addActionListener(e -> {
            if (controller != null) {
                controller.showChapterList();
            }
        });

        // Top input panel
        JPanel inputPanel = new JPanel(new BorderLayout(5, 5));
        inputPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 5, 10));
        inputPanel.add(new JLabel("Chapter Title:"), BorderLayout.NORTH);
        inputPanel.add(titleField, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonPanel.add(createButton);
        buttonPanel.add(renameButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(refreshButton);
        inputPanel.add(buttonPanel, BorderLayout.SOUTH);

        // Center list panel
        JPanel centerPanel = new JPanel(new BorderLayout(5, 5));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(5, 10, 10, 10));
        centerPanel.add(new JLabel("All Chapters:"), BorderLayout.NORTH);
        centerPanel.add(new JScrollPane(chapterList), BorderLayout.CENTER);

        JPanel structureActions = new JPanel(new BorderLayout(10, 0));
        structureHint = new JLabel("Select a chapter to configure its structure.");
        structureHint.setName("chapter.structureHint");
        configureStructureButton = new JButton("Configure Structure");
        configureStructureButton.setName("chapter.structure");
        configureStructureButton.addActionListener(event -> openSelectedStructure());
        structureActions.add(structureHint, BorderLayout.CENTER);
        structureActions.add(configureStructureButton, BorderLayout.EAST);
        centerPanel.add(structureActions, BorderLayout.SOUTH);

        mainPanel.add(inputPanel, BorderLayout.NORTH);
        mainPanel.add(centerPanel, BorderLayout.CENTER);
        if (!GraphicsEnvironment.isHeadless()) {
            frame = new JFrame("Manage Chapters - Persian Learning App");
            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame.setSize(600, 450);
            frame.setLocationRelativeTo(null);
            frame.setContentPane(mainPanel);
        }
        updateStructureAction();
    }

    public void setController(ChapterController controller) {
        this.controller = controller;
    }

    public void setStructureView(ChapterStructureView structureView) {
        this.structureView = structureView;
        updateStructureAction();
    }

    public void openForStructureSelection() {
        chapterList.clearSelection();
        updateStructureAction();
        setVisible(true);
        chapterList.requestFocusInWindow();
    }

    private Chapter selectedChapter() {
        int index = chapterList.getSelectedIndex();
        return currentChapters != null && index >= 0 && index < currentChapters.size()
                ? currentChapters.get(index) : null;
    }

    private void openSelectedStructure() {
        Chapter chapter = selectedChapter();
        if (structureView != null && chapter != null) {
            structureView.openForChapter(chapter.getChapterId(), chapter.getTitle());
        }
    }

    private void updateStructureAction() {
        if (configureStructureButton == null) {
            return;
        }
        boolean selected = selectedChapter() != null;
        configureStructureButton.setEnabled(structureView != null && selected);
        structureHint.setText(selected ? "Configure components for the selected chapter."
                : "Select a chapter to configure its structure.");
    }

    JPanel getChapterPanel() {
        return mainPanel;
    }

    public void displayChapterList(List<Chapter> chapters) {
        this.currentChapters = chapters == null ? Collections.emptyList() : new ArrayList<>(chapters);
        listModel.clear();
        selectedChapterId = null;
        for (Chapter c : currentChapters) {
            listModel.addElement(c.getTitle());
        }
        updateStructureAction();
    }

    public void displayChapter(Chapter chapter) {
        if (chapter != null) {
            int selectedIndex = -1;
            if (currentChapters != null) {
                for (int index = 0; index < currentChapters.size(); index++) {
                    if (chapter.getChapterId().equals(currentChapters.get(index).getChapterId())) {
                        selectedIndex = index;
                        break;
                    }
                }
            }
            chapterList.setSelectedIndex(selectedIndex);
            this.selectedChapterId = chapter.getChapterId();
            titleField.setText(chapter.getTitle());
            updateStructureAction();
        }
    }

    public void displayDeleteWarning(String message) {
        int choice = JOptionPane.showConfirmDialog(
                frame,
                message,
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (controller != null && selectedChapterId != null) {
            controller.confirmDelete(selectedChapterId, choice == JOptionPane.YES_OPTION);
        }
    }

    public void displayMessage(String message) {
        JOptionPane.showMessageDialog(frame, message);
    }

    public void setVisible(boolean visible) {
        if (frame != null) {
            frame.setVisible(visible);
            if (visible) {
                frame.toFront();
            }
        }
    }
}
