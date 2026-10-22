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

    private JFrame frame;
    private JPanel mainPanel;
    private DefaultListModel<String> listModel;
    private JList<String> chapterList;
    private JTextField titleField;
    private List<Chapter> currentChapters;
    private String selectedChapterId;
    private Runnable onBack;

    public ChapterView() {
        initUI();
    }

    private void initUI() {
        mainPanel = new JPanel(new BorderLayout(0, 0));
        mainPanel.setBackground(AppTheme.BG_PAGE);
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(AppTheme.ACCENT_LIGHT);
        topBar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 2, 0, AppTheme.ACCENT),
            BorderFactory.createEmptyBorder(10, 16, 10, 16)
        ));
        JButton backBtn = AppTheme.backButton();
        backBtn.addActionListener(e -> {
            if (frame != null) frame.setVisible(false);
            if (onBack != null) onBack.run();
        });
        JLabel title = AppTheme.headingLabel("Manage Chapters");
        title.setForeground(AppTheme.ACCENT);
        topBar.add(backBtn, BorderLayout.WEST);
        topBar.add(title,   BorderLayout.CENTER);
        titleField = AppTheme.styledTextField();
        titleField.setName("chapter.title");

        JButton createButton  = AppTheme.primaryButton("Create Chapter");
        JButton renameButton  = AppTheme.secondaryButton("Rename");
        JButton deleteButton  = AppTheme.dangerButton("Delete");
        JButton refreshButton = AppTheme.secondaryButton("Refresh");

        createButton.setName("chapter.create");
        renameButton.setName("chapter.rename");
        deleteButton.setName("chapter.delete");
        refreshButton.setName("chapter.refresh");

        createButton.addActionListener(e -> { if (controller != null) controller.createChapter(titleField.getText()); });
        renameButton.addActionListener(e -> {
            if (controller != null) {
                if (selectedChapterId != null) controller.renameChapter(selectedChapterId, titleField.getText());
                else displayMessage("Please select a chapter from the list to rename.");
            }
        });
        deleteButton.addActionListener(e -> {
            if (controller != null) {
                if (selectedChapterId != null) controller.requestDelete(selectedChapterId);
                else displayMessage("Please select a chapter to delete.");
            }
        });
        refreshButton.addActionListener(e -> { if (controller != null) controller.showChapterList(); });

        JPanel inputPanel = new JPanel(new BorderLayout(8, 8));
        inputPanel.setOpaque(false);
        inputPanel.setBorder(BorderFactory.createEmptyBorder(16, 16, 8, 16));
        inputPanel.add(AppTheme.captionLabel("CHAPTER TITLE"), BorderLayout.NORTH);
        inputPanel.add(titleField, BorderLayout.CENTER);

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionPanel.setOpaque(false);
        actionPanel.add(refreshButton);
        actionPanel.add(renameButton);
        actionPanel.add(deleteButton);
        actionPanel.add(createButton);
        inputPanel.add(actionPanel, BorderLayout.SOUTH);

        // Chapters ki list 
        listModel = new DefaultListModel<>();
        chapterList = new JList<>(listModel);
        chapterList.setName("chapter.list");
        AppTheme.styleList(chapterList);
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
            }
        });

        JScrollPane listScroll = new JScrollPane(chapterList);
        AppTheme.styleScrollPane(listScroll);

        JPanel centerPanel = new JPanel(new BorderLayout(0, 8));
        centerPanel.setOpaque(false);
        centerPanel.setBorder(BorderFactory.createEmptyBorder(0, 16, 16, 16));
        centerPanel.add(AppTheme.captionLabel("ALL CHAPTERS"), BorderLayout.NORTH);
        centerPanel.add(listScroll, BorderLayout.CENTER);

        JPanel northStack = new JPanel(new BorderLayout(0, 0));
        northStack.setOpaque(false);
        northStack.add(topBar, BorderLayout.NORTH);
        northStack.add(inputPanel, BorderLayout.CENTER);
        mainPanel.add(northStack, BorderLayout.NORTH);
        mainPanel.add(centerPanel, BorderLayout.CENTER);

        if (!GraphicsEnvironment.isHeadless()) {
            frame = new JFrame("Manage Chapters - Persian Learning App");
            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame.setSize(640, 520);
            frame.setLocationRelativeTo(null);
            frame.setContentPane(mainPanel);
        }
    }

    public void setController(ChapterController controller) {
        this.controller = controller;
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    JPanel getChapterPanel() {
        return mainPanel;
    }

    //showing all chapters..
    public void displayChapterList(List<Chapter> chapters) {
        this.currentChapters = chapters == null ? Collections.emptyList() : new ArrayList<>(chapters);
        listModel.clear();
        selectedChapterId = null;
        for (Chapter c : currentChapters) {
            listModel.addElement(c.getTitle());
        }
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
        }
    }

    
    //cascade delete warning msg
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
