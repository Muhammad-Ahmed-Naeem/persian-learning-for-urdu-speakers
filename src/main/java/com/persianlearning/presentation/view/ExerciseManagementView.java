package com.persianlearning.presentation.view;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.business.state.TypeGate;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ExerciseManagementView implements Observer {

    private IBusinessFacade businessFacade;
    private JFrame frame;
    private JPanel mainPanel;
    private JLabel currentChapterLabel;
    private JComboBox<Chapter> chapterChooser;
    private boolean suppressChapterChoice;

    // Checkboxes for chapter exercise configuration
    private JCheckBox mcqCheckBox;
    private JCheckBox matchingCheckBox;
    private JCheckBox sentenceCompletionCheckBox;
    private JCheckBox translationCheckBox;
    private JCheckBox persianTypingCheckBox;

    private JButton btnMcq;
    private JButton btnMatching;
    private JButton btnSentence;
    private JButton btnTranslation;
    private JButton btnPersianTyping;

    // Sub-views for each use case
    private McqView mcqView;
    private VocabularyMatchingView matchingView;
    private SentenceCompletionView sentenceCompletionView;
    private TranslationView translationView;
    private PersianTypingView persianTypingView;

    private String currentChapterId;
    private String currentChapterTitle;
    private Runnable onBack;
    private JPanel chooserRow;
    private Runnable onWorkspaceClose;
    private List<ExerciseType> savedTypes = Collections.emptyList();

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

    public void setPersianTypingView(PersianTypingView persianTypingView) {
        this.persianTypingView = persianTypingView;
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
        backButton.setName("exercises.back");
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

        chapterChooser = new JComboBox<Chapter>();
        chapterChooser.setName("exercises.chapterChooser");
        chapterChooser.setRenderer(new DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(
                    javax.swing.JList<?> source, Object value, int index, boolean selected, boolean focused) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        source, value, index, selected, focused);
                if (value instanceof Chapter) {
                    label.setText(((Chapter) value).getTitle());
                }
                return label;
            }
        });
        chapterChooser.addActionListener(event -> {
            if (suppressChapterChoice) {
                return;
            }
            Chapter selected = (Chapter) chapterChooser.getSelectedItem();
            if (selected != null) {
                openForChapter(selected.getChapterId(), selected.getTitle());
            }
        });
        chooserRow = new JPanel(new BorderLayout(8, 0));
        chooserRow.setOpaque(false);
        chooserRow.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        chooserRow.add(AppTheme.captionLabel("Chapter"), BorderLayout.WEST);
        chooserRow.add(chapterChooser, BorderLayout.CENTER);

        JPanel north = new JPanel(new BorderLayout());
        north.setOpaque(false);
        north.add(headerPanel, BorderLayout.NORTH);
        north.add(chooserRow, BorderLayout.SOUTH);
        mainPanel.add(north, BorderLayout.NORTH);

        // Center: Exercise type configuration + launchers
        JPanel centerPanel = new JPanel(new BorderLayout(0, 16));
        centerPanel.setOpaque(false);

        // Section 1: Config checkboxes
        JPanel configBox = new JPanel(new BorderLayout(0, 8));
        configBox.setOpaque(false);
        configBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Active Exercise Types for this Chapter"),
                BorderFactory.createEmptyBorder(6, 12, 8, 12)
        ));

        JPanel checkGrid = new JPanel(new GridLayout(3, 2, 10, 8));
        checkGrid.setOpaque(false);

        mcqCheckBox = new JCheckBox("Multiple-Choice Questions (MCQ)");
        matchingCheckBox = new JCheckBox("Vocabulary-Matching Questions");
        sentenceCompletionCheckBox = new JCheckBox("Sentence-Completion Questions");
        sentenceCompletionCheckBox.setName("exercises.enableSentenceCompletion");
        translationCheckBox = new JCheckBox("Translation Questions");
        persianTypingCheckBox = new JCheckBox("Persian-Typing Questions");
        persianTypingCheckBox.setName("exercises.enablePersianTyping");

        mcqCheckBox.setOpaque(false);
        matchingCheckBox.setOpaque(false);
        sentenceCompletionCheckBox.setOpaque(false);
        translationCheckBox.setOpaque(false);
        persianTypingCheckBox.setOpaque(false);

        checkGrid.add(mcqCheckBox);
        checkGrid.add(matchingCheckBox);
        checkGrid.add(sentenceCompletionCheckBox);
        checkGrid.add(translationCheckBox);
        checkGrid.add(persianTypingCheckBox);

        JButton saveConfigBtn = AppTheme.secondaryButton("Save Exercise Configuration");
        saveConfigBtn.setName("exercises.saveConfiguration");
        saveConfigBtn.addActionListener(e -> saveConfiguration());

        JPanel configBottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        configBottom.setOpaque(false);
        configBottom.add(saveConfigBtn);

        configBox.add(checkGrid, BorderLayout.CENTER);
        configBox.add(configBottom, BorderLayout.SOUTH);
        centerPanel.add(configBox, BorderLayout.NORTH);

        // Section 2: Manage Questions Buttons (UC-05 to UC-09)
        JPanel exerciseButtonsPanel = new JPanel(new GridLayout(5, 1, 0, 10));
        exerciseButtonsPanel.setOpaque(false);
        exerciseButtonsPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Manage Questions by Exercise Type"),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)
        ));
        exerciseButtonsPanel.setPreferredSize(new Dimension(560, 260));
        exerciseButtonsPanel.setMinimumSize(new Dimension(500, 220));

        btnMcq = AppTheme.primaryButton("1.  UC-05: Multiple-Choice Questions");
        btnMatching = AppTheme.primaryButton("2.  UC-06: Vocabulary-Matching Questions");
        btnSentence = AppTheme.primaryButton("3.  UC-07: Sentence-Completion Questions");
        btnTranslation = AppTheme.primaryButton("4.  UC-08: Translation Questions");
        btnPersianTyping = AppTheme.primaryButton("5.  UC-09: Persian-Typing Questions");
        btnMcq.setName("exercises.openMcq");
        btnMatching.setName("exercises.openMatching");
        btnSentence.setName("exercises.openSentenceCompletion");
        btnTranslation.setName("exercises.openTranslation");
        btnPersianTyping.setName("exercises.openPersianTyping");
        applySavedConfiguration(Collections.emptyList());

        btnMcq.addActionListener(e -> openMcqView());
        btnMatching.addActionListener(e -> openMatchingView());
        btnSentence.addActionListener(e -> openSentenceCompletionView());
        btnTranslation.addActionListener(e -> openTranslationView());
        btnPersianTyping.addActionListener(e -> openPersianTypingView());

        exerciseButtonsPanel.add(btnMcq);
        exerciseButtonsPanel.add(btnMatching);
        exerciseButtonsPanel.add(btnSentence);
        exerciseButtonsPanel.add(btnTranslation);
        exerciseButtonsPanel.add(btnPersianTyping);

        centerPanel.add(exerciseButtonsPanel, BorderLayout.CENTER);
        centerPanel.add(AppTheme.captionLabel("Enable an exercise type above and save the configuration to open it."),
                BorderLayout.SOUTH);
        mainPanel.add(centerPanel, BorderLayout.CENTER);

        if (!GraphicsEnvironment.isHeadless()) {
            frame = new JFrame("Manage Chapter Exercises - Persian Learning App");
            frame.setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
            frame.setSize(740, 680);
            frame.setMinimumSize(new Dimension(640, 620));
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

    void openInWorkspace(ChapterDTO chapter, Runnable onClose) {
        onWorkspaceClose = onClose;
        chooserRow.setVisible(false);
        openForChapter(chapter.getChapterId(), chapter.getTitle());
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

        if (onWorkspaceClose == null) setVisible(true);
    }

    public void setVisible(boolean visible) {
        if (onWorkspaceClose != null) {
            java.awt.Window workspace = javax.swing.SwingUtilities.getWindowAncestor(mainPanel);
            if (workspace != null) workspace.setVisible(visible);
        } else if (frame != null) {
            if (visible && mainPanel.getParent() != frame.getLayeredPane()) frame.setContentPane(mainPanel);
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

        savedTypes = new ArrayList<>(activeTypes);
        // Buttons sirf save ki hui settings se enable hon.
        mcqCheckBox.setSelected(activeTypes.contains(ExerciseType.MULTIPLE_CHOICE));
        matchingCheckBox.setSelected(activeTypes.contains(ExerciseType.VOCABULARY_MATCHING));
        sentenceCompletionCheckBox.setSelected(activeTypes.contains(ExerciseType.SENTENCE_COMPLETION));
        translationCheckBox.setSelected(activeTypes.contains(ExerciseType.TRANSLATION));
        persianTypingCheckBox.setSelected(activeTypes.contains(ExerciseType.PERSIAN_TYPING));

        btnMcq.setEnabled(typeGate(mcqCheckBox.isSelected()).allowsOpen());
        btnMatching.setEnabled(typeGate(matchingCheckBox.isSelected()).allowsOpen());
        btnSentence.setEnabled(typeGate(sentenceCompletionCheckBox.isSelected()).allowsOpen());
        btnTranslation.setEnabled(typeGate(translationCheckBox.isSelected()).allowsOpen());
        btnPersianTyping.setEnabled(typeGate(persianTypingCheckBox.isSelected()).allowsOpen());
    }

    private List<ExerciseType> selectedTypes() {
        List<ExerciseType> types = new ArrayList<>();
        if (mcqCheckBox.isSelected()) types.add(ExerciseType.MULTIPLE_CHOICE);
        if (matchingCheckBox.isSelected()) types.add(ExerciseType.VOCABULARY_MATCHING);
        if (sentenceCompletionCheckBox.isSelected()) types.add(ExerciseType.SENTENCE_COMPLETION);
        if (translationCheckBox.isSelected()) types.add(ExerciseType.TRANSLATION);
        if (persianTypingCheckBox.isSelected()) types.add(ExerciseType.PERSIAN_TYPING);
        return types;
    }

    private void saveConfiguration() {
        if (businessFacade == null || currentChapterId == null) {
            return;
        }
        List<ExerciseType> types = selectedTypes();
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
            JOptionPane.showMessageDialog(mainPanel, message, title, messageType);
        }
    }

    private void openMcqView() {
        if (mcqView != null && currentChapterId != null) {
            setVisible(false);
            mcqView.openForChapter(currentChapterId, currentChapterTitle);
        }
    }

    private void openMatchingView() {
        if (matchingView != null && currentChapterId != null) {
            setVisible(false);
            matchingView.openForChapter(currentChapterId, currentChapterTitle);
        }
    }

    private void openSentenceCompletionView() {
        if (sentenceCompletionView != null && currentChapterId != null) {
            setVisible(false);
            sentenceCompletionView.openForChapter(currentChapterId, currentChapterTitle);
        }
    }

    private void openTranslationView() {
        if (translationView != null && currentChapterId != null) {
            setVisible(false);
            translationView.openForChapter(currentChapterId, currentChapterTitle);
        }
    }

    private void openPersianTypingView() {
        if (persianTypingView != null && currentChapterId != null) {
            setVisible(false);
            persianTypingView.openForChapter(currentChapterId, currentChapterTitle);
        }
    }

    private TypeGate typeGate(boolean selected) {
        if (selected) {
            return TypeGate.open();
        }
        return TypeGate.closed();
    }

    JPanel getContentPanel() {
        return mainPanel;
    }

    protected boolean confirmDiscardChanges() {
        return !GraphicsEnvironment.isHeadless() && JOptionPane.showConfirmDialog(mainPanel,
                "Discard unsaved exercise configuration changes?", "Unsaved changes",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    void goBack() {
        if (onWorkspaceClose != null) {
            List<ExerciseType> draft = selectedTypes();
            if (!(draft.containsAll(savedTypes) && savedTypes.containsAll(draft)) && !confirmDiscardChanges()) return;
            currentChapterId = null;
            currentChapterTitle = null;
            chapterChooser.setSelectedIndex(-1);
            currentChapterLabel.setText("No chapter selected");
            applySavedConfiguration(Collections.emptyList());
            chooserRow.setVisible(true);
            Runnable close = onWorkspaceClose;
            onWorkspaceClose = null;
            close.run();
            return;
        }
        if (frame != null) {
            frame.setVisible(false);
        }
        if (onBack != null) {
            onBack.run();
        }
    }

    @Override
    public void update(Observable subject) {
        javax.swing.SwingUtilities.invokeLater(() -> {
            if (subject instanceof ChapterBO) {
                applyChapterNotice((ChapterBO) subject);
                return;
            }
            if (currentChapterId != null) {
                loadConfiguration();
            }
        });
    }

    private void applyChapterNotice(ChapterBO source) {
        java.util.List<Chapter> chapters = source.currentChapters();
        String keep = currentChapterId;
        suppressChapterChoice = true;
        chapterChooser.removeAllItems();
        Chapter match = null;
        for (int i = 0; i < chapters.size(); i++) {
            Chapter chapter = chapters.get(i);
            chapterChooser.addItem(chapter);
            if (keep != null && keep.equals(chapter.getChapterId())) {
                match = chapter;
            }
        }
        if (match != null) {
            chapterChooser.setSelectedItem(match);
            currentChapterTitle = match.getTitle();
            if (currentChapterLabel != null) {
                currentChapterLabel.setText("Selected Chapter: " + match.getTitle());
            }
        } else {
            chapterChooser.setSelectedIndex(-1);
            currentChapterId = null;
            currentChapterTitle = null;
            if (currentChapterLabel != null) {
                currentChapterLabel.setText("No chapter selected");
            }
            applySavedConfiguration(Collections.emptyList());
        }
        suppressChapterChoice = false;
    }
}
