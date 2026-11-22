package com.persianlearning.presentation.view;

import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.model.ExerciseType;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ExerciseManagementView {

    private IBusinessFacade businessFacade;
    private JFrame frame;
    private JPanel mainPanel;
    private JLabel currentChapterLabel;

    // Checkboxes for chapter exercise configuration
    private JCheckBox mcqCheckBox;
    private JCheckBox matchingCheckBox;
    private JCheckBox sentenceCompletionCheckBox;
    private JCheckBox translationCheckBox;

    private JButton btnMcq;
    private JButton btnMatching;
    private JButton btnSentence;
    private JButton btnTranslation;

    // Sub-views for each use case
    private McqView mcqView;
    private VocabularyMatchingView matchingView;
    private SentenceCompletionView sentenceCompletionView;
    private TranslationView translationView;

    private String currentChapterId;
    private String currentChapterTitle;
    private Runnable onBack;

    public ExerciseManagementView() {
        initUI();
    }

    public void setBusinessFacade(IBusinessFacade businessFacade) {
        this.businessFacade = businessFacade;
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    public void setMcqView(McqView mcqView) {
        this.mcqView = mcqView;
    }

    public void setVocabularyMatchingView(VocabularyMatchingView matchingView) {
        this.matchingView = matchingView;
    }

    public void setSentenceCompletionView(SentenceCompletionView sentenceCompletionView) {
        this.sentenceCompletionView = sentenceCompletionView;
    }

    public void setTranslationView(TranslationView translationView) {
        this.translationView = translationView;
    }

    private void initUI() {
        mainPanel = new JPanel(new BorderLayout(0, 16));
        mainPanel.setBackground(AppTheme.BG_PAGE);
        mainPanel.setBorder(AppTheme.cardPadding());

        // Header bar
        JPanel headerPanel = new JPanel(new BorderLayout(12, 0));
        headerPanel.setBackground(AppTheme.ACCENT_LIGHT);
        headerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, AppTheme.ACCENT),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)
        ));

        JButton backButton = AppTheme.backButton();
        backButton.addActionListener(e -> goBack());

        JLabel titleLabel = AppTheme.headingLabel("Chapter Exercises Management");
        titleLabel.setForeground(AppTheme.ACCENT);
        currentChapterLabel = AppTheme.captionLabel("No chapter selected");

        JPanel titleBlock = new JPanel(new GridLayout(2, 1, 0, 2));
        titleBlock.setOpaque(false);
        titleBlock.add(titleLabel);
        titleBlock.add(currentChapterLabel);

        headerPanel.add(backButton, BorderLayout.WEST);
        headerPanel.add(titleBlock, BorderLayout.CENTER);
        mainPanel.add(headerPanel, BorderLayout.NORTH);

        // Center: Exercise type configuration + launchers
        JPanel centerPanel = new JPanel(new BorderLayout(0, 16));
        centerPanel.setOpaque(false);

        // Section 1: Config checkboxes
        JPanel configBox = new JPanel(new BorderLayout(0, 8));
        configBox.setOpaque(false);
        configBox.setBorder(BorderFactory.createTitledBorder("Active Exercise Types for this Chapter"));

        JPanel checkGrid = new JPanel(new GridLayout(2, 2, 10, 10));
        checkGrid.setOpaque(false);

        mcqCheckBox = new JCheckBox("Multiple-Choice Questions (MCQ)");
        matchingCheckBox = new JCheckBox("Vocabulary-Matching Questions");
        sentenceCompletionCheckBox = new JCheckBox("Sentence-Completion Questions");
        sentenceCompletionCheckBox.setName("exercises.enableSentenceCompletion");
        translationCheckBox = new JCheckBox("Translation Questions");

        mcqCheckBox.setOpaque(false);
        matchingCheckBox.setOpaque(false);
        sentenceCompletionCheckBox.setOpaque(false);
        translationCheckBox.setOpaque(false);

        checkGrid.add(mcqCheckBox);
        checkGrid.add(matchingCheckBox);
        checkGrid.add(sentenceCompletionCheckBox);
        checkGrid.add(translationCheckBox);

        JButton saveConfigBtn = AppTheme.secondaryButton("Save Exercise Configuration");
        saveConfigBtn.setName("exercises.saveConfiguration");
        saveConfigBtn.addActionListener(e -> saveConfiguration());

        JPanel configBottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        configBottom.setOpaque(false);
        configBottom.add(saveConfigBtn);

        configBox.add(checkGrid, BorderLayout.CENTER);
        configBox.add(configBottom, BorderLayout.SOUTH);
        centerPanel.add(configBox, BorderLayout.NORTH);

        // Section 2: Manage Questions Buttons (UC-05 to UC-08)
        JPanel exerciseButtonsPanel = new JPanel(new GridLayout(4, 1, 0, 10));
        exerciseButtonsPanel.setOpaque(false);
        exerciseButtonsPanel.setBorder(BorderFactory.createTitledBorder("Manage Questions by Exercise Type"));

        btnMcq = AppTheme.primaryButton("1.  UC-05: Multiple-Choice Questions");
        btnMatching = AppTheme.primaryButton("2.  UC-06: Vocabulary-Matching Questions");
        btnSentence = AppTheme.primaryButton("3.  UC-07: Sentence-Completion Questions");
        btnTranslation = AppTheme.primaryButton("4.  UC-08: Translation Questions");
        btnMcq.setName("exercises.openMcq");
        btnMatching.setName("exercises.openMatching");
        btnSentence.setName("exercises.openSentenceCompletion");
        btnTranslation.setName("exercises.openTranslation");
        applySavedConfiguration(Collections.emptyList());

        btnMcq.addActionListener(e -> openMcqView());
        btnMatching.addActionListener(e -> openMatchingView());
        btnSentence.addActionListener(e -> openSentenceCompletionView());
        btnTranslation.addActionListener(e -> openTranslationView());

        exerciseButtonsPanel.add(btnMcq);
        exerciseButtonsPanel.add(btnMatching);
        exerciseButtonsPanel.add(btnSentence);
        exerciseButtonsPanel.add(btnTranslation);

        centerPanel.add(exerciseButtonsPanel, BorderLayout.CENTER);
        centerPanel.add(AppTheme.captionLabel("Enable an exercise type above and save the configuration to open it."),
                BorderLayout.SOUTH);
        mainPanel.add(centerPanel, BorderLayout.CENTER);

        if (!GraphicsEnvironment.isHeadless()) {
            frame = new JFrame("Manage Chapter Exercises - Persian Learning App");
            frame.setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
            frame.setSize(620, 520);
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

        if (currentChapterLabel != null) {
            if (chapterTitle == null) {
                currentChapterLabel.setText("Selected Chapter: " + chapterId);
            } else {
                currentChapterLabel.setText("Selected Chapter: " + chapterTitle);
            }
        }

        loadConfiguration();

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

    private void loadConfiguration() {
        List<ExerciseType> activeTypes = Collections.emptyList();
        if (businessFacade != null && currentChapterId != null) {
            try {
                activeTypes = businessFacade.getConfiguredExerciseTypes(currentChapterId);
            } catch (RuntimeException failure) {
                showConfigurationMessage("Could not load the saved exercise configuration.", "Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
        applySavedConfiguration(activeTypes);
    }

    private void applySavedConfiguration(List<ExerciseType> activeTypes) {
        if (activeTypes == null) {
            activeTypes = Collections.emptyList();
        }

        // Buttons sirf save ki hui settings se enable hon.
        mcqCheckBox.setSelected(activeTypes.contains(ExerciseType.MULTIPLE_CHOICE));
        matchingCheckBox.setSelected(activeTypes.contains(ExerciseType.VOCABULARY_MATCHING));
        sentenceCompletionCheckBox.setSelected(activeTypes.contains(ExerciseType.SENTENCE_COMPLETION));
        translationCheckBox.setSelected(activeTypes.contains(ExerciseType.TRANSLATION));

        btnMcq.setEnabled(mcqCheckBox.isSelected());
        btnMatching.setEnabled(matchingCheckBox.isSelected());
        btnSentence.setEnabled(sentenceCompletionCheckBox.isSelected());
        btnTranslation.setEnabled(translationCheckBox.isSelected());
    }

    private void saveConfiguration() {
        if (businessFacade == null || currentChapterId == null) {
            return;
        }
        List<ExerciseType> types = new ArrayList<>();
        if (mcqCheckBox.isSelected()) types.add(ExerciseType.MULTIPLE_CHOICE);
        if (matchingCheckBox.isSelected()) types.add(ExerciseType.VOCABULARY_MATCHING);
        if (sentenceCompletionCheckBox.isSelected()) types.add(ExerciseType.SENTENCE_COMPLETION);
        if (translationCheckBox.isSelected()) types.add(ExerciseType.TRANSLATION);

        ValidationResult result = businessFacade.saveConfiguredExerciseTypes(currentChapterId, types);
        if (result != null && result.isValid()) {
            applySavedConfiguration(types);
            showConfigurationMessage("Exercise configuration updated successfully.", "Saved",
                    JOptionPane.INFORMATION_MESSAGE);
        } else {
            String error = "Failed to save configuration";
            if (result != null) {
                error = result.getMessage();
            }
            showConfigurationMessage(error, "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showConfigurationMessage(String message, String title, int messageType) {
        if (frame != null) {
            JOptionPane.showMessageDialog(frame, message, title, messageType);
        }
    }

    private void openMcqView() {
        if (mcqView != null && currentChapterId != null) {
            if (frame != null) frame.setVisible(false);
            mcqView.openForChapter(currentChapterId, currentChapterTitle);
        }
    }

    private void openMatchingView() {
        if (matchingView != null && currentChapterId != null) {
            if (frame != null) frame.setVisible(false);
            matchingView.openForChapter(currentChapterId, currentChapterTitle);
        }
    }

    private void openSentenceCompletionView() {
        if (sentenceCompletionView != null && currentChapterId != null) {
            if (frame != null) frame.setVisible(false);
            sentenceCompletionView.openForChapter(currentChapterId, currentChapterTitle);
        }
    }

    private void openTranslationView() {
        if (translationView != null && currentChapterId != null) {
            if (frame != null) frame.setVisible(false);
            translationView.openForChapter(currentChapterId, currentChapterTitle);
        }
    }

    JPanel getContentPanel() {
        return mainPanel;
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
