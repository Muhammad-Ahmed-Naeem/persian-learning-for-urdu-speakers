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

// UC-07 View - Sentence-Completion Questions (Member 3)
public class SentenceCompletionView {

    private IBusinessFacade businessFacade;
    private JFrame frame;
    private JPanel mainPanel;
    private JLabel chapterTitleLabel;

    private String currentChapterId;
    private String currentChapterTitle;
    private Runnable onBack;

    // TODO (Member 3): Declare your Swing UI components here:
    // - JTable or JList for saved sentence completion questions
    // - JTextField for incomplete sentence (with '___' marker for blank)
    // - JTextField for required model completion
    // - JTable or list for alternative accepted completions
    // - Buttons: Save, Delete, Clear, Add Alternative, Remove Alternative

    public SentenceCompletionView() {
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

        JLabel titleLabel = AppTheme.headingLabel("UC-07: Sentence-Completion Questions");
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
        // TODO (Member 3): Replace this placeholder with your sentence-completion UI layout
        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setOpaque(false);
        JLabel placeholder = new JLabel("<html><center><b>Sentence-Completion Workspace (UC-07)</b><br>UI controls and sentence inputs will be implemented by Member 3.</center></html>", SwingConstants.CENTER);
        placeholder.setFont(AppTheme.FONT_BODY);
        centerPanel.add(placeholder, BorderLayout.CENTER);
        mainPanel.add(centerPanel, BorderLayout.CENTER);

        if (!GraphicsEnvironment.isHeadless()) {
            frame = new JFrame("UC-07: Sentence-Completion Questions - Persian Learning App");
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
        // TODO (Member 3):
        // 1. Fetch sentence completion questions via businessFacade.getSentenceCompletionQuestions(currentChapterId)
        // 2. Populate questions table or list
    }

    public void saveQuestion() {
        // TODO (Member 3):
        // 1. Read incomplete sentence, model completion, and alternatives from UI
        // 2. Call businessFacade.createSentenceCompletion(...) or updateSentenceCompletion(...)
        // 3. Handle ValidationResult and update UI accordingly
    }

    public void deleteQuestion() {
        // TODO (Member 3):
        // 1. Confirm deletion using businessFacade.getSentenceCompletionDeleteWarning(questionId)
        // 2. Call businessFacade.deleteSentenceCompletion(questionId, true)
        // 3. Refresh questions list
    }

    public void moveQuestionUp() {
        // TODO (Member 3): Reorder question up (FR-EX-11)
    }

    public void moveQuestionDown() {
        // TODO (Member 3): Reorder question down (FR-EX-11)
    }

    public void clearForm() {
        // TODO (Member 3): Clear form inputs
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
