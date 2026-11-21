package com.persianlearning.presentation.view;

import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.dto.QuestionDTO;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;

// UC-05 View - Multiple-Choice Questions (Ahmed Naeem)
public class McqView {

    private IBusinessFacade businessFacade;
    private JFrame frame;
    private JPanel mainPanel;
    private JLabel chapterTitleLabel;

    private String currentChapterId;
    private String currentChapterTitle;
    private Runnable onBack;

    // TODO (Ahmed Naeem): Declare your Swing UI components here:
    // - JTable or JList for saved MCQs
    // - JTextArea for question prompt (supports RTL Persian text)
    // - JTable or JPanel list for answer options (at least 2, 1 marked correct)
    // - Buttons: Save, Delete, Clear, Reorder, Add Option, Remove Option

    public McqView() {
        initUI();
    }

    public void setBusinessFacade(IBusinessFacade businessFacade) {
        this.businessFacade = businessFacade;
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    private void initUI() {
        mainPanel = new JPanel(new BorderLayout(0, 12));
        mainPanel.setBackground(AppTheme.BG_PAGE);
        mainPanel.setBorder(AppTheme.cardPadding());

        // Header bar with back button
        JPanel headerPanel = new JPanel(new BorderLayout(12, 0));
        headerPanel.setBackground(AppTheme.ACCENT_LIGHT);
        headerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, AppTheme.ACCENT),
                BorderFactory.createEmptyBorder(10, 16, 10, 16)
        ));

        JButton backBtn = AppTheme.backButton();
        backBtn.addActionListener(e -> goBack());

        JLabel titleLabel = AppTheme.headingLabel("UC-05: Multiple-Choice Questions");
        titleLabel.setForeground(AppTheme.ACCENT);
        chapterTitleLabel = AppTheme.captionLabel("No chapter selected");

        JPanel titleBlock = new JPanel(new GridLayout(2, 1, 0, 2));
        titleBlock.setOpaque(false);
        titleBlock.add(titleLabel);
        titleBlock.add(chapterTitleLabel);

        headerPanel.add(backBtn, BorderLayout.WEST);
        headerPanel.add(titleBlock, BorderLayout.CENTER);
        mainPanel.add(headerPanel, BorderLayout.NORTH);

        // Center content area
        // TODO (Ahmed Naeem): Replace this placeholder panel with your MCQ layout
        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setOpaque(false);
        JLabel placeholder = new JLabel("<html><center><b>MCQ Workspace (UC-05)</b><br>UI controls and question forms will be implemented by Ahmed Naeem.</center></html>", SwingConstants.CENTER);
        placeholder.setFont(AppTheme.FONT_BODY);
        centerPanel.add(placeholder, BorderLayout.CENTER);
        mainPanel.add(centerPanel, BorderLayout.CENTER);

        if (!GraphicsEnvironment.isHeadless()) {
            frame = new JFrame("UC-05: Multiple-Choice Questions - Persian Learning App");
            frame.setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
            frame.setSize(750, 580);
            frame.setLocationRelativeTo(null);
            frame.setContentPane(mainPanel);
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    goBack();
                }
            });
        }
    }

    public void openForChapter(String chapterId, String chapterTitle) {
        this.currentChapterId = chapterId;
        this.currentChapterTitle = chapterTitle;
        if (chapterTitleLabel != null) {
            if (chapterTitle == null) {
                chapterTitleLabel.setText("Chapter ID: " + chapterId);
            } else {
                chapterTitleLabel.setText("Chapter: " + chapterTitle);
            }
        }
        loadQuestions();
        if (frame != null) {
            frame.setVisible(true);
            frame.toFront();
        }
    }

    public void setVisible(boolean visible) {
        if (frame != null) {
            frame.setVisible(visible);
        }
    }

    public void loadQuestions() {
        // TODO (Ahmed Naeem):
        // 1. Fetch questions via businessFacade.getMcqQuestions(currentChapterId)
        // 2. Populate your questions table/list
    }

    public void saveQuestion() {
        // TODO (Ahmed Naeem):
        // 1. Read prompt text and options list from input controls
        // 2. Call businessFacade.createMcq(...) or businessFacade.updateMcq(...)
        // 3. Check ValidationResult: if error, display message; if ok, refresh table
    }

    public void deleteQuestion() {
        // TODO (Ahmed Naeem):
        // 1. Show confirmation dialog using businessFacade.getMcqDeleteWarning(questionId)
        // 2. Call businessFacade.deleteMcq(questionId, true) on confirmation
        // 3. Refresh questions list
    }

    public void moveQuestionUp() {
        // TODO (Ahmed Naeem): Reorder question up (FR-EX-11)
    }

    public void moveQuestionDown() {
        // TODO (Ahmed Naeem): Reorder question down (FR-EX-11)
    }

    public void clearForm() {
        // TODO (Ahmed Naeem): Reset input form fields
    }

    private void goBack() {
        if (frame != null) {
            frame.setVisible(false);
        }
        if (onBack != null) {
            onBack.run();
        }
    }
}
