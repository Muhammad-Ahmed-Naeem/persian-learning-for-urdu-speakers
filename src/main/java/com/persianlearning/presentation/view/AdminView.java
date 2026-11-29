package com.persianlearning.presentation.view;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

import java.awt.BorderLayout;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.util.List;

public class AdminView implements Observer {

    private JFrame frame;
    private JPanel mainPanel;

    private JButton structureButton;
    private JButton contentButton;

    private ChapterView chapterView;
    private ChapterStructureView structureView;
    private ChapterContentView contentView;
    private GlossaryView glossaryView;
    private ExerciseManagementView exerciseManagementView;
    private LearnerChapterView learnerChapterView;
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

        JPanel buttonPanel = new JPanel(new GridLayout(5, 1, 0, 10));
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

        // Bottom Bar: Switch Role
        JPanel bottomBar = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 8));
        bottomBar.setOpaque(false);
        JButton btnSwitchRole = AppTheme.secondaryButton("◄ Switch Role / Portal Selection (تغییر نقش)");
        btnSwitchRole.addActionListener(e -> switchRole());
        bottomBar.add(btnSwitchRole);
        mainPanel.add(bottomBar, BorderLayout.SOUTH);

        if (!GraphicsEnvironment.isHeadless()) {
            frame = new JFrame("Administrator Dashboard - Persian Learning App");
            frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            frame.setSize(540, 480);
            frame.setLocationRelativeTo(null);
            frame.setContentPane(mainPanel);
            frame.getRootPane().putClientProperty("apple.awt.fullWindowContent", true);
            frame.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override
                public void windowClosing(java.awt.event.WindowEvent e) {
                    switchRole();
                }
            });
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
        if (chapterView != null) chapterView.setExerciseEditor(exerciseManagementView);
        if (chapterView != null) chapterView.setGlossaryEditor(glossaryView);
        if (chapterView != null) chapterView.setContentEditor(contentView);
        if (chapterView != null) chapterView.setStructureEditor(structureView);
    }

    public void setStructureView(ChapterStructureView structureView) {
        this.structureView = structureView;
        if (chapterView != null) chapterView.setStructureEditor(structureView);
        structureButton.setEnabled(structureView != null);
    }

    public void setContentView(ChapterContentView contentView) {
        this.contentView = contentView;
        if (chapterView != null) chapterView.setContentEditor(contentView);
        updateContentButtonState();
    }

    public void setGlossaryView(GlossaryView glossaryView) {
        this.glossaryView = glossaryView;
        if (chapterView != null) chapterView.setGlossaryEditor(glossaryView);
    }

    public void setExerciseManagementView(ExerciseManagementView exerciseManagementView) {
        this.exerciseManagementView = exerciseManagementView;
        if (chapterView != null) chapterView.setExerciseEditor(exerciseManagementView);
    }

    public void setLearnerChapterView(LearnerChapterView learnerChapterView) {
        this.learnerChapterView = learnerChapterView;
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
        if (contentView == null) {
            return;
        }
        if (frame != null) frame.setVisible(false);
        contentView.showView();
    }

    public void openGlossaryView() {
        if (glossaryView == null) {
            return;
        }
        if (frame != null) frame.setVisible(false);
        glossaryView.showView();
    }

    public void openExerciseManagementView() {
        if (exerciseManagementView == null) {
            return;
        }
        if (frame != null) frame.setVisible(false);
        exerciseManagementView.setVisible(true);
    }

    public void openLearnerChapterView() {
        if (learnerChapterView == null) {
            return;
        }
        if (frame != null) frame.setVisible(false);
        learnerChapterView.showPortal();
    }

    private Runnable onBackToPortalSelection;

    public void setOnBackToPortalSelection(Runnable onBackToPortalSelection) {
        this.onBackToPortalSelection = onBackToPortalSelection;
    }

    private void switchRole() {
        if (frame != null) {
            frame.setVisible(false);
        }
        if (onBackToPortalSelection != null) {
            onBackToPortalSelection.run();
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

    @Override
    public void update(Observable subject) {
        javax.swing.SwingUtilities.invokeLater(this::updateContentButtonState);
    }
}
