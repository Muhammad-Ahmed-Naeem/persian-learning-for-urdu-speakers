package com.persianlearning.presentation.view;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.model.Chapter;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.util.List;

public class AdminView {

    private JFrame frame;
    private JPanel mainPanel;

    private JButton structureButton;
    private JButton contentButton;

    private ChapterView chapterView;
    private ChapterStructureView structureView;
    private ChapterContentView contentView;
    private GlossaryView glossaryView;
    private ChapterBO chapterBO;

    public AdminView() {
        initUI();
    }

    private void initUI() {
        mainPanel = new JPanel(new BorderLayout(10, 15));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel titleLabel = new JLabel(
                "Persian Learning App (Administration)",
                SwingConstants.CENTER
        );
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        mainPanel.add(titleLabel, BorderLayout.NORTH);

        JPanel buttonPanel = new JPanel(new GridLayout(4, 1, 10, 10));

        JButton chapterButton = new JButton(
                "1. Manage Chapters & Basic Details (UC-01)"
        );

        structureButton = new JButton(
                "2. Configure Chapter Structure (UC-02)"
        );

        contentButton = new JButton(
                "3. Manage Instructional Content (UC-03)"
        );

        JButton glossaryButton = new JButton(
                "4. Manage Chapter Glossary (UC-04)"
        );

        chapterButton.setName("admin.chapters");
        structureButton.setName("admin.structure");
        contentButton.setName("admin.content");
        glossaryButton.setName("admin.glossary");

        chapterButton.addActionListener(e -> openChapterView());
        structureButton.addActionListener(e -> openStructureView());
        contentButton.addActionListener(e -> openContentView());
        glossaryButton.addActionListener(e -> openGlossaryView());

        buttonPanel.add(chapterButton);
        buttonPanel.add(structureButton);
        buttonPanel.add(contentButton);
        buttonPanel.add(glossaryButton);

        mainPanel.add(buttonPanel, BorderLayout.CENTER);

        if (!GraphicsEnvironment.isHeadless()) {
            frame = new JFrame(
                    "Persian Learning App - Administrator Dashboard"
            );
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(500, 380);
            frame.setLocationRelativeTo(null);
            frame.setContentPane(mainPanel);
        }

        structureButton.setEnabled(false);
        contentButton.setEnabled(false);
    }

    public void setChapterBO(ChapterBO chapterBO) {
        this.chapterBO = chapterBO;
        updateContentButtonState();
    }

    public void setChapterView(ChapterView chapterView) {
        this.chapterView = chapterView;
    }

    public void setStructureView(ChapterStructureView structureView) {
        this.structureView = structureView;
        structureButton.setEnabled(structureView != null);
    }

    public void setContentView(ChapterContentView contentView) {
        this.contentView = contentView;
        updateContentButtonState();
    }

    public void setGlossaryView(GlossaryView glossaryView) {
        this.glossaryView = glossaryView;
    }

    private void updateContentButtonState() {
        contentButton.setEnabled(contentView != null && chapterBO != null);
    }

    public void showMainMenu() {
        if (frame != null) {
            frame.setVisible(true);
        }
    }

    public void openChapterView() {
        if (chapterView != null) {
            chapterView.setVisible(true);
        }
    }

    public void openStructureView() {
        if (structureView != null) {
            structureView.openChapterSelection();
        }
    }

    public void openContentView() {
        if (contentView == null || chapterBO == null) {
            return;
        }

        if (GraphicsEnvironment.isHeadless()) {
            return;
        }

        List<Chapter> chapters;

        try {
            chapters = chapterBO.getAllChapters();
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(
                    frame,
                    "Could not load chapters. Please try again.",
                    "UC-03 Error",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        if (chapters == null || chapters.isEmpty()) {
            JOptionPane.showMessageDialog(
                    frame,
                    "No chapters found. Create a chapter in UC-01 first.",
                    "UC-03",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        String[] chapterChoices = new String[chapters.size()];

        for (int index = 0; index < chapters.size(); index++) {
            Chapter chapter = chapters.get(index);
            chapterChoices[index] =
                    chapter.getTitle() + " [" + chapter.getChapterId() + "]";
        }

        String selectedChoice = (String) JOptionPane.showInputDialog(
                frame,
                "Select a chapter to manage its instructional content:",
                "Open UC-03",
                JOptionPane.PLAIN_MESSAGE,
                null,
                chapterChoices,
                chapterChoices[0]
        );

        if (selectedChoice == null) {
            return;
        }

        for (int index = 0; index < chapterChoices.length; index++) {
            if (chapterChoices[index].equals(selectedChoice)) {
                Chapter selectedChapter = chapters.get(index);

                contentView.openForChapter(
                        selectedChapter.getChapterId(),
                        selectedChapter.getTitle()
                );
                return;
            }
        }
    }

    public void openGlossaryView() {
        if (glossaryView == null || chapterBO == null) {
            return;
        }

        if (GraphicsEnvironment.isHeadless()) {
            return;
        }

        List<Chapter> chapters;

        try {
            chapters = chapterBO.getAllChapters();
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(
                    frame,
                    "Could not load chapters. Please try again.",
                    "UC-04 Error",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        if (chapters == null || chapters.isEmpty()) {
            JOptionPane.showMessageDialog(
                    frame,
                    "No chapters found. Create a chapter in UC-01 first.",
                    "UC-04",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        String[] chapterChoices = new String[chapters.size()];

        for (int index = 0; index < chapters.size(); index++) {
            Chapter chapter = chapters.get(index);
            chapterChoices[index] =
                    chapter.getTitle() + " [" + chapter.getChapterId() + "]";
        }

        String selectedChoice = (String) JOptionPane.showInputDialog(
                frame,
                "Select a chapter to manage its glossary:",
                "Open UC-04",
                JOptionPane.PLAIN_MESSAGE,
                null,
                chapterChoices,
                chapterChoices[0]
        );

        if (selectedChoice == null) {
            return;
        }

        for (int index = 0; index < chapterChoices.length; index++) {
            if (chapterChoices[index].equals(selectedChoice)) {
                Chapter selectedChapter = chapters.get(index);

                glossaryView.openForChapter(
                        selectedChapter.getChapterId(),
                        selectedChapter.getTitle()
                );
                return;
            }
        }
    }

    JPanel getDashboardPanel() {
        return mainPanel;
    }
}
