package com.persianlearning.presentation.view;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.model.Chapter;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.BorderLayout;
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
    private ExerciseManagementView exerciseManagementView;
    private IBusinessFacade businessFacade;
    private ChapterBO chapterBO;

    public AdminView() {
        initUI();
    }

    private void initUI() {
        mainPanel = new JPanel(new BorderLayout(10, 20));
        mainPanel.setBackground(AppTheme.BG_PAGE);
        mainPanel.setBorder(AppTheme.cardPadding());

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(AppTheme.ACCENT_LIGHT);
        headerPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 2, 0, AppTheme.ACCENT),
            BorderFactory.createEmptyBorder(14, 20, 14, 20)
        ));

        JLabel titleLabel = AppTheme.headingLabel("فارسی کی پہلی کتاب");
        titleLabel.setForeground(AppTheme.ACCENT);
        JLabel subtitleLabel = AppTheme.subheadingLabel("Administration Dashboard");

        JPanel headerText = new JPanel(new GridLayout(2, 1, 0, 2));
        headerText.setOpaque(false);
        headerText.add(titleLabel);
        headerText.add(subtitleLabel);
        headerPanel.add(headerText, BorderLayout.CENTER);
        mainPanel.add(headerPanel, BorderLayout.NORTH);

        JPanel buttonPanel = new JPanel(new GridLayout(5, 1, 0, 12));
        buttonPanel.setOpaque(false);
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));

        JButton chapterButton   = AppTheme.primaryButton("1.  Manage Chapters & Basic Details");
        structureButton         = AppTheme.primaryButton("2.  Configure Chapter Structure");
        contentButton           = AppTheme.primaryButton("3.  Manage Instructional Content");
        JButton glossaryButton  = AppTheme.primaryButton("4.  Manage Chapter Glossary");
        JButton exerciseButton  = AppTheme.primaryButton("5.  Manage Chapter Exercises");

        chapterButton.setName("admin.chapters");
        structureButton.setName("admin.structure");
        contentButton.setName("admin.content");
        glossaryButton.setName("admin.glossary");
        exerciseButton.setName("admin.exercises");

        chapterButton.addActionListener(e -> openChapterView());
        structureButton.addActionListener(e -> openStructureView());
        contentButton.addActionListener(e -> openContentView());
        glossaryButton.addActionListener(e -> openGlossaryView());
        exerciseButton.addActionListener(e -> openExerciseManagementView());

        buttonPanel.add(chapterButton);
        buttonPanel.add(structureButton);
        buttonPanel.add(contentButton);
        buttonPanel.add(glossaryButton);
        buttonPanel.add(exerciseButton);
        mainPanel.add(buttonPanel, BorderLayout.CENTER);

        if (!GraphicsEnvironment.isHeadless()) {
            frame = new JFrame("Administrator Dashboard - Persian Learning App");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(540, 480);
            frame.setLocationRelativeTo(null);
            frame.setContentPane(mainPanel);
            frame.getRootPane().putClientProperty("apple.awt.fullWindowContent", true);
        }

        structureButton.setEnabled(false);
        contentButton.setEnabled(false);
    }

    public void setBusinessFacade(IBusinessFacade businessFacade) {
        this.businessFacade = businessFacade;
        updateContentButtonState();
    }

    /**
     * @deprecated Kept for backward compatibility with legacy tests.
     * Use {@link #setBusinessFacade(IBusinessFacade)} instead.
     */
    @Deprecated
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

    public void setExerciseManagementView(ExerciseManagementView exerciseManagementView) {
        this.exerciseManagementView = exerciseManagementView;
    }

    private void updateContentButtonState() {
        contentButton.setEnabled(contentView != null && (businessFacade != null || chapterBO != null));
    }

    public void showMainMenu() {
        if (frame != null) {
            frame.setVisible(true);
        }
    }

    public void openChapterView() {
        if (chapterView != null) {
            if (frame != null) frame.setVisible(false);
            chapterView.setVisible(true);
        }
    }

    public void openStructureView() {
        if (structureView != null) {
            if (frame != null) frame.setVisible(false);
            structureView.openChapterSelection();
        }
    }

    public void openContentView() {
        if (contentView == null || (businessFacade == null && chapterBO == null)) {
            return;
        }

        if (GraphicsEnvironment.isHeadless()) {
            return;
        }

        List<ChapterDTO> chapters;

        try {
            if (businessFacade != null) {
                chapters = businessFacade.getAllChapters();
            } else {
                chapters = chapterBO.getAllChapterDTOs();
            }
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(
                    frame,
                    "Could not load chapters. Please try again.",
                    "Error: Manage Instructional Content",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        if (chapters == null || chapters.isEmpty()) {
            JOptionPane.showMessageDialog(
                    frame,
                    "No chapters found. Create a chapter first.",
                    "Manage Instructional Content",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        // Only chapter titles are shown in the picker
        String[] chapterChoices = new String[chapters.size()];

        for (int index = 0; index < chapters.size(); index++) {
            ChapterDTO chapter = chapters.get(index);
            chapterChoices[index] = chapter.getTitle();
        }

        String selectedChoice = (String) JOptionPane.showInputDialog(
                frame,
                "Select a chapter to manage its instructional content:",
                "Open Manage Instructional Content",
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
                ChapterDTO selectedChapter = chapters.get(index);

                contentView.openForChapter(
                        selectedChapter.getChapterId(),
                        selectedChapter.getTitle()
                );
                if (frame != null) frame.setVisible(false);
                return;
            }
        }
    }

    public void openGlossaryView() {
        if (glossaryView == null || (businessFacade == null && chapterBO == null)) {
            return;
        }

        if (GraphicsEnvironment.isHeadless()) {
            return;
        }

        List<ChapterDTO> chapters;

        try {
            if (businessFacade != null) {
                chapters = businessFacade.getAllChapters();
            } else {
                chapters = chapterBO.getAllChapterDTOs();
            }
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(
                    frame,
                    "Could not load chapters. Please try again.",
                    "Error: Manage Chapter Glossary",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        if (chapters == null || chapters.isEmpty()) {
            JOptionPane.showMessageDialog(
                    frame,
                    "No chapters found. Create a chapter first.",
                    "Manage Chapter Glossary",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        // Only chapter titles are shown in the picker
        String[] chapterChoices = new String[chapters.size()];

        for (int index = 0; index < chapters.size(); index++) {
            ChapterDTO chapter = chapters.get(index);
            chapterChoices[index] = chapter.getTitle();
        }

        String selectedChoice = (String) JOptionPane.showInputDialog(
                frame,
                "Select a chapter to manage its glossary:",
                "Open Manage Chapter Glossary",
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
                ChapterDTO selectedChapter = chapters.get(index);

                glossaryView.openForChapter(
                        selectedChapter.getChapterId(),
                        selectedChapter.getTitle()
                );
                if (frame != null) frame.setVisible(false);
                return;
            }
        }
    }

    public void openExerciseManagementView() {
        if (exerciseManagementView == null || (businessFacade == null && chapterBO == null)) {
            return;
        }

        if (GraphicsEnvironment.isHeadless()) {
            return;
        }

        List<ChapterDTO> chapters;

        try {
            if (businessFacade != null) {
                chapters = businessFacade.getAllChapters();
            } else {
                chapters = chapterBO.getAllChapterDTOs();
            }
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(
                    frame,
                    "Could not load chapters. Please try again.",
                    "Error: Manage Chapter Exercises",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        if (chapters == null || chapters.isEmpty()) {
            JOptionPane.showMessageDialog(
                    frame,
                    "No chapters found. Create a chapter first.",
                    "Manage Chapter Exercises",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        String[] chapterChoices = new String[chapters.size()];

        for (int index = 0; index < chapters.size(); index++) {
            ChapterDTO chapter = chapters.get(index);
            chapterChoices[index] = chapter.getTitle();
        }

        String selectedChoice = (String) JOptionPane.showInputDialog(
                frame,
                "Select a chapter to manage its exercises:",
                "Open Manage Chapter Exercises",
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
                ChapterDTO selectedChapter = chapters.get(index);

                exerciseManagementView.openForChapter(
                        selectedChapter.getChapterId(),
                        selectedChapter.getTitle()
                );
                if (frame != null) frame.setVisible(false);
                return;
            }
        }
    }

    JPanel getDashboardPanel() {
        return mainPanel;
    }

    public void wireBackNavigation() {
        Runnable showDashboard = () -> {
            if (frame != null) {
                frame.setVisible(true);
                frame.toFront();
            }
        };
        if (chapterView   != null) chapterView.setOnBack(showDashboard);
        if (structureView != null) structureView.setOnBack(showDashboard);
        if (contentView   != null) contentView.setOnBack(showDashboard);
        if (glossaryView  != null) glossaryView.setOnBack(showDashboard);
        if (exerciseManagementView != null) exerciseManagementView.setOnBack(showDashboard);
    }
}
