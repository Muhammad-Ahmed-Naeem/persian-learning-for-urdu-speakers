package com.persianlearning.presentation.view;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.business.state.ScreenContext;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.MatchingPair;
import com.persianlearning.dto.Question;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;

// UC-11 View: Attempt a Chapter Exercise UI Skeleton
public class ExerciseAttemptView implements Observer {

    private IBusinessFacade businessFacade;
    private JFrame frame;
    private JPanel mainPanel;

    private JLabel chapterTitleLabel;
    private JLabel questionIndexLabel;
    private JLabel questionTypeLabel;
    private JTextArea promptArea;

    private CardLayout inputCardLayout;
    private JPanel inputCardPanel;

    // Sub-input panels for each question type
    // 1. MCQ
    private JPanel mcqPanel;
    private ButtonGroup mcqGroup;
    private List<JRadioButton> mcqRadioButtons;

    // 2. Matching
    private JPanel matchingPanel;
    private DefaultTableModel matchingTableModel;
    private JTable matchingTable;
    private List<MatchingPair> currentConfiguredPairs;
    private List<JComboBox<String>> matchingCombos;

    // 3. Sentence Completion
    private JPanel completionPanel;
    private JTextField completionTextField;

    // 4. Translation
    private JPanel translationPanel;
    private JTextArea translationSourceArea;
    private JTextField translationTextField;

    // 5. Persian Typing
    private JPanel typingPanel;
    private JTextField typingTextField;

    // Navigation buttons
    private JButton btnPrev;
    private JButton btnNext;
    private JButton btnSubmit;
    private JButton btnCancel;
    private JLabel statusLabel;

    private String currentChapterId;
    private String currentChapterTitle;
    private List<Question> currentQuestions;
    private int currentQuestionIndex;

    private Runnable onBackToChapter;
    private Runnable onSubmissionSuccess;

    private final ScreenContext screenState = new ScreenContext();

    public ExerciseAttemptView() {
        initUI();
    }

    public void setBusinessFacade(IBusinessFacade businessFacade) {
        this.businessFacade = businessFacade;
    }

    public void setOnBackToChapter(Runnable onBackToChapter) {
        this.onBackToChapter = onBackToChapter;
    }

    public void setOnSubmissionSuccess(Runnable onSubmissionSuccess) {
        this.onSubmissionSuccess = onSubmissionSuccess;
    }

    private void initUI() {
        mainPanel = new JPanel(new BorderLayout(0, 12));
        mainPanel.setBackground(AppTheme.BG_PAGE);
        mainPanel.setBorder(AppTheme.cardPadding());

        // Header
        JPanel headerPanel = new JPanel(new BorderLayout(12, 0));
        headerPanel.setBackground(AppTheme.ACCENT_LIGHT);
        headerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, AppTheme.ACCENT),
                BorderFactory.createEmptyBorder(10, 16, 10, 16)
        ));

        btnCancel = AppTheme.secondaryButton("← واپس سبق پر (Exit)");
        btnCancel.addActionListener(e -> exitExercise());

        chapterTitleLabel = AppTheme.headingLabel("حل مشق (Chapter Exercise)");
        chapterTitleLabel.setForeground(AppTheme.ACCENT);
        questionIndexLabel = AppTheme.captionLabel("سوال ۰ از ۰");

        JPanel headerTitles = new JPanel(new GridLayout(2, 1, 0, 2));
        headerTitles.setOpaque(false);
        headerTitles.add(chapterTitleLabel);
        headerTitles.add(questionIndexLabel);

        headerPanel.add(btnCancel, BorderLayout.WEST);
        headerPanel.add(headerTitles, BorderLayout.CENTER);
        mainPanel.add(headerPanel, BorderLayout.NORTH);

        // Center Question Area
        JPanel centerPanel = new JPanel(new BorderLayout(0, 10));
        centerPanel.setOpaque(false);
        centerPanel.setBorder(BorderFactory.createCompoundBorder(
                AppTheme.panelBorder(),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)
        ));

        // Question Info Box
        JPanel questionHeaderBox = new JPanel(new BorderLayout(0, 6));
        questionHeaderBox.setOpaque(false);

        questionTypeLabel = AppTheme.subheadingLabel("مشق کی قسم (Exercise Type)");
        questionTypeLabel.setForeground(AppTheme.ACCENT);
        questionHeaderBox.add(questionTypeLabel, BorderLayout.NORTH);

        promptArea = new JTextArea();
        promptArea.setFont(AppTheme.FONT_RTL);
        promptArea.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        promptArea.setEditable(false);
        promptArea.setLineWrap(true);
        promptArea.setWrapStyleWord(true);
        promptArea.setBackground(new Color(248, 250, 252));
        promptArea.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 232, 240)),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        questionHeaderBox.add(promptArea, BorderLayout.CENTER);
        centerPanel.add(questionHeaderBox, BorderLayout.NORTH);

        // Input Card Panel
        inputCardLayout = new CardLayout();
        inputCardPanel = new JPanel(inputCardLayout);
        inputCardPanel.setOpaque(false);

        initMcqPanel();
        initMatchingPanel();
        initCompletionPanel();
        initTranslationPanel();
        initTypingPanel();

        inputCardPanel.add(mcqPanel, "MCQ");
        inputCardPanel.add(matchingPanel, "MATCHING");
        inputCardPanel.add(completionPanel, "COMPLETION");
        inputCardPanel.add(translationPanel, "TRANSLATION");
        inputCardPanel.add(typingPanel, "TYPING");

        centerPanel.add(inputCardPanel, BorderLayout.CENTER);
        mainPanel.add(centerPanel, BorderLayout.CENTER);

        // Bottom Navigation Bar
        JPanel bottomBar = new JPanel(new BorderLayout());
        bottomBar.setOpaque(false);

        statusLabel = AppTheme.captionLabel("تمام سوالات کے جوابات دیں اور مکمل ہونے پر مشق جمع کرائیں");
        bottomBar.add(statusLabel, BorderLayout.WEST);

        JPanel navControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        navControls.setOpaque(false);

        btnPrev = AppTheme.secondaryButton("◄ پچھلا سوال (Previous)");
        btnPrev.addActionListener(e -> navigatePrevious());

        btnNext = AppTheme.secondaryButton("اگلا سوال ► (Next)");
        btnNext.addActionListener(e -> navigateNext());

        btnSubmit = AppTheme.primaryButton("مشق جمع کرائیں (Submit Exercise)");
        btnSubmit.addActionListener(e -> promptSubmitConfirmation());

        navControls.add(btnPrev);
        navControls.add(btnNext);
        navControls.add(btnSubmit);
        bottomBar.add(navControls, BorderLayout.EAST);

        mainPanel.add(bottomBar, BorderLayout.SOUTH);

        if (!GraphicsEnvironment.isHeadless()) {
            frame = new JFrame("فارسی کی پہلی کتاب - حل مشق (Exercise Attempt)");
            frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            frame.setSize(860, 620);
            frame.setLocationRelativeTo(null);
            frame.setContentPane(mainPanel);
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    exitExercise();
                }
            });
        }
    }

    private void initMcqPanel() {
        mcqPanel = new JPanel();
        mcqPanel.setLayout(new BoxLayout(mcqPanel, BoxLayout.Y_AXIS));
        mcqPanel.setOpaque(false);
        mcqPanel.setBorder(BorderFactory.createTitledBorder("درست جواب کا انتخاب کریں (Multiple Choice)"));
        mcqGroup = new ButtonGroup();
        mcqRadioButtons = new ArrayList<>();
    }

    private void initMatchingPanel() {
        matchingPanel = new JPanel(new BorderLayout(0, 6));
        matchingPanel.setOpaque(false);
        matchingPanel.setBorder(BorderFactory.createTitledBorder("الفاظ کو معانی سے ملائیں (Vocabulary Matching)"));

        matchingTableModel = new DefaultTableModel(new String[]{"فارسی لفظ (Persian)", "اردو معنی (Urdu Meaning)"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        matchingTable = new JTable(matchingTableModel);
        matchingTable.setFont(AppTheme.FONT_RTL);
        matchingTable.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        matchingTable.setRowHeight(26);

        JScrollPane scroll = new JScrollPane(matchingTable);
        matchingPanel.add(scroll, BorderLayout.CENTER);
        matchingCombos = new ArrayList<>();
    }

    private void initCompletionPanel() {
        completionPanel = new JPanel();
        completionPanel.setLayout(new BoxLayout(completionPanel, BoxLayout.Y_AXIS));
        completionPanel.setOpaque(false);
        completionPanel.setBorder(BorderFactory.createTitledBorder("خالی جگہ پر کریں (Sentence Completion)"));

        JLabel lblInstruction = new JLabel("خالی جگہ کے لیے مناسب فارسی لفظ یا فقرہ درج کریں:");
        if (AppTheme.FONT_RTL != null) {
            lblInstruction.setFont(AppTheme.FONT_RTL);
        } else {
            lblInstruction.setFont(AppTheme.FONT_BODY);
        }
        lblInstruction.setAlignmentX(Component.LEFT_ALIGNMENT);
        completionPanel.add(lblInstruction);
        completionPanel.add(Box.createVerticalStrut(8));

        completionTextField = new JTextField();
        completionTextField.setFont(AppTheme.FONT_RTL);
        completionTextField.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        completionTextField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        completionTextField.setAlignmentX(Component.LEFT_ALIGNMENT);
        completionPanel.add(completionTextField);
    }

    private void initTranslationPanel() {
        translationPanel = new JPanel();
        translationPanel.setLayout(new BoxLayout(translationPanel, BoxLayout.Y_AXIS));
        translationPanel.setOpaque(false);
        translationPanel.setBorder(BorderFactory.createTitledBorder("جملے کا ترجمہ کریں (Translation)"));

        JLabel lblSource = new JLabel("اصل عبارت (Source Text):");
        if (AppTheme.FONT_RTL != null) {
            lblSource.setFont(AppTheme.FONT_RTL);
        } else {
            lblSource.setFont(AppTheme.FONT_BODY);
        }
        lblSource.setAlignmentX(Component.LEFT_ALIGNMENT);
        translationPanel.add(lblSource);
        translationPanel.add(Box.createVerticalStrut(4));

        translationSourceArea = new JTextArea();
        translationSourceArea.setFont(AppTheme.FONT_RTL);
        translationSourceArea.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        translationSourceArea.setEditable(false);
        translationSourceArea.setLineWrap(true);
        translationSourceArea.setWrapStyleWord(true);
        translationSourceArea.setBackground(new Color(241, 245, 249));
        translationSourceArea.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        translationSourceArea.setAlignmentX(Component.LEFT_ALIGNMENT);
        translationPanel.add(translationSourceArea);
        translationPanel.add(Box.createVerticalStrut(10));

        JLabel lblYourTranslation = new JLabel("آپ کا ترجمہ (Your Translation):");
        if (AppTheme.FONT_RTL != null) {
            lblYourTranslation.setFont(AppTheme.FONT_RTL);
        } else {
            lblYourTranslation.setFont(AppTheme.FONT_BODY);
        }
        lblYourTranslation.setAlignmentX(Component.LEFT_ALIGNMENT);
        translationPanel.add(lblYourTranslation);
        translationPanel.add(Box.createVerticalStrut(4));

        translationTextField = new JTextField();
        translationTextField.setFont(AppTheme.FONT_RTL);
        translationTextField.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        translationTextField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        translationTextField.setAlignmentX(Component.LEFT_ALIGNMENT);
        translationPanel.add(translationTextField);
    }

    private void initTypingPanel() {
        typingPanel = new JPanel();
        typingPanel.setLayout(new BoxLayout(typingPanel, BoxLayout.Y_AXIS));
        typingPanel.setOpaque(false);
        typingPanel.setBorder(BorderFactory.createTitledBorder("فارسی عبارت ٹائپ کریں (Persian Typing)"));

        JLabel lblInstruction = new JLabel("دی گئی عبارت کو درست املا کے ساتھ فارسی میں ٹائپ کریں:");
        if (AppTheme.FONT_RTL != null) {
            lblInstruction.setFont(AppTheme.FONT_RTL);
        } else {
            lblInstruction.setFont(AppTheme.FONT_BODY);
        }
        lblInstruction.setAlignmentX(Component.LEFT_ALIGNMENT);
        typingPanel.add(lblInstruction);
        typingPanel.add(Box.createVerticalStrut(8));

        typingTextField = new JTextField();
        typingTextField.setFont(AppTheme.FONT_RTL);
        typingTextField.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        typingTextField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        typingTextField.setAlignmentX(Component.LEFT_ALIGNMENT);
        typingPanel.add(typingTextField);
    }

    // UC-11: prototype to start attempt and open exercise window
    public void startAttemptForChapter(String chapterId, String chapterTitle) {
        // TODO: UC-11 call businessFacade.startExerciseAttempt and load first question
        this.currentChapterId = chapterId;
        this.currentChapterTitle = chapterTitle;
        if (frame != null) {
            frame.setVisible(true);
        }
    }

    public void setVisible(boolean visible) {
        if (frame != null) {
            frame.setVisible(visible);
        }
    }

    // UC-11: FR-EA-06 prototype to preserve current answer in active attempt
    public void saveCurrentResponse() {
        // TODO: UC-11 extract answer from active card and call businessFacade.recordLearnerResponse
    }

    // UC-11: prototype to render current question card based on exercise type
    private void loadCurrentQuestion() {
        // TODO: UC-11 switch input card to MCQ MATCHING COMPLETION TRANSLATION or TYPING
    }

    public void navigateNext() {
        // TODO: UC-11 save response and advance question index
    }

    public void navigatePrevious() {
        // TODO: UC-11 save response and move to previous question index
    }

    // UC-11: FR-EA-08, FR-EA-09 prototype for submission confirmation and unanswered warning
    public void promptSubmitConfirmation() {
        // TODO: UC-11 check unanswered questions via businessFacade.getUnansweredQuestions
        // Display warning dialog before proceeding to submitAttempt
    }

    private void submitAttempt() {
        // TODO: UC-11 call businessFacade.confirmAndSubmitExercise and trigger onSubmissionSuccess
    }

    private void exitExercise() {
        // TODO: UC-11 cancel or preserve responses and return to chapter reading
        if (frame != null) {
            frame.setVisible(false);
        }
        if (onBackToChapter != null) {
            onBackToChapter.run();
        }
    }

    // Getters for tests
    public int getCurrentQuestionIndex() { return currentQuestionIndex; }
    public List<Question> getCurrentQuestions() { return currentQuestions; }
    public JTextField getCompletionTextField() { return completionTextField; }
    public JTextField getTranslationTextField() { return translationTextField; }
    public JTextField getTypingTextField() { return typingTextField; }
    public JButton getPrevButton() { return btnPrev; }
    public JButton getNextButton() { return btnNext; }
    public JButton getSubmitButton() { return btnSubmit; }
    public JLabel getStatusLabel() { return statusLabel; }

    @Override
    public void update(Observable subject) {
    }
}
