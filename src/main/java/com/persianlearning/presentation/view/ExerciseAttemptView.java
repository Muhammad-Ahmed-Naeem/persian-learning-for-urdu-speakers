package com.persianlearning.presentation.view;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import com.persianlearning.business.exception.EmptyAttemptException;
import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.business.state.ScreenContext;
import com.persianlearning.dto.ActiveAttemptDTO;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.LearnerResponseDTO;
import com.persianlearning.dto.MatchingPair;
import com.persianlearning.dto.MatchingPairDTO;
import com.persianlearning.dto.McqOptionDTO;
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
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.logging.Level;
import java.util.logging.Logger;

// UC-11 View: Attempt a Chapter Exercise UI
public class ExerciseAttemptView implements Observer {

    private static final Logger LOGGER = Logger.getLogger(ExerciseAttemptView.class.getName());
    private static final String SUBMISSION_ERROR = "مشق کا نتیجہ تیار نہیں ہو سکا۔ دوبارہ کوشش کریں۔";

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
    private JTextArea incompleteSentenceArea;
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
        promptArea.setLineWrap(true);
        promptArea.setWrapStyleWord(true);
        promptArea.setEditable(false);
        promptArea.setBackground(AppTheme.BG_PAGE);
        promptArea.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        questionHeaderBox.add(promptArea, BorderLayout.CENTER);

        centerPanel.add(questionHeaderBox, BorderLayout.NORTH);

        // Card layout container for different question type inputs
        inputCardLayout = new CardLayout();
        inputCardPanel = new JPanel(inputCardLayout);
        inputCardPanel.setOpaque(false);

        initMcqPanel();
        initMatchingPanel();
        initCompletionPanel();
        initTranslationPanel();
        initTypingPanel();

        inputCardPanel.add(mcqPanel, ExerciseType.MULTIPLE_CHOICE.name());
        inputCardPanel.add(matchingPanel, ExerciseType.VOCABULARY_MATCHING.name());
        inputCardPanel.add(completionPanel, ExerciseType.SENTENCE_COMPLETION.name());
        inputCardPanel.add(translationPanel, ExerciseType.TRANSLATION.name());
        inputCardPanel.add(typingPanel, ExerciseType.PERSIAN_TYPING.name());

        centerPanel.add(inputCardPanel, BorderLayout.CENTER);
        mainPanel.add(centerPanel, BorderLayout.CENTER);

        // Footer Navigation Controls
        JPanel footerPanel = new JPanel(new BorderLayout(10, 0));
        footerPanel.setOpaque(false);

        statusLabel = AppTheme.captionLabel("");
        footerPanel.add(statusLabel, BorderLayout.WEST);

        JPanel navButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        navButtons.setOpaque(false);

        btnPrev = AppTheme.secondaryButton("← پچھلا سوال (Previous)");
        btnPrev.addActionListener(e -> navigatePrevious());

        btnNext = AppTheme.secondaryButton("اگلا سوال (Next) →");
        btnNext.addActionListener(e -> navigateNext());

        btnSubmit = AppTheme.primaryButton("جمع کروائیں (Submit Exercise)");
        btnSubmit.addActionListener(e -> promptSubmitConfirmation());

        navButtons.add(btnPrev);
        navButtons.add(btnNext);
        navButtons.add(btnSubmit);

        footerPanel.add(navButtons, BorderLayout.EAST);
        mainPanel.add(footerPanel, BorderLayout.SOUTH);

        if (!GraphicsEnvironment.isHeadless()) {
            frame = new JFrame("مشق حل کریں - Persian Language Learning");
            frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    exitExercise();
                }
            });
            frame.setContentPane(mainPanel);
            frame.setMinimumSize(new Dimension(800, 600));
            frame.pack();
            frame.setLocationRelativeTo(null);
        }
    }

    private void initMcqPanel() {
        mcqPanel = new JPanel();
        mcqPanel.setLayout(new BoxLayout(mcqPanel, BoxLayout.Y_AXIS));
        mcqPanel.setOpaque(false);
        mcqPanel.setBorder(BorderFactory.createTitledBorder("درست جواب منتخب کریں (Select Correct Option)"));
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

        incompleteSentenceArea = new JTextArea(2, 40);
        incompleteSentenceArea.setFont(AppTheme.FONT_RTL);
        incompleteSentenceArea.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        incompleteSentenceArea.setLineWrap(true);
        incompleteSentenceArea.setWrapStyleWord(true);
        incompleteSentenceArea.setEditable(false);
        incompleteSentenceArea.setBackground(AppTheme.BG_PAGE);
        incompleteSentenceArea.setAlignmentX(Component.LEFT_ALIGNMENT);
        incompleteSentenceArea.getAccessibleContext().setAccessibleName("ادھورا جملہ");
        completionPanel.add(incompleteSentenceArea);
        completionPanel.add(Box.createVerticalStrut(8));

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

        translationSourceArea = new JTextArea(2, 40);
        translationSourceArea.setFont(AppTheme.FONT_RTL);
        translationSourceArea.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        translationSourceArea.setLineWrap(true);
        translationSourceArea.setWrapStyleWord(true);
        translationSourceArea.setEditable(false);
        translationSourceArea.setBackground(AppTheme.BG_PAGE);
        translationSourceArea.setAlignmentX(Component.LEFT_ALIGNMENT);
        translationPanel.add(translationSourceArea);
        translationPanel.add(Box.createVerticalStrut(8));

        JLabel lblInstruction = new JLabel("اردو ترجمہ درج کریں:");
        if (AppTheme.FONT_RTL != null) {
            lblInstruction.setFont(AppTheme.FONT_RTL);
        } else {
            lblInstruction.setFont(AppTheme.FONT_BODY);
        }
        lblInstruction.setAlignmentX(Component.LEFT_ALIGNMENT);
        translationPanel.add(lblInstruction);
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
        typingPanel.setBorder(BorderFactory.createTitledBorder("فارسی ٹائپنگ مشق (Persian Typing)"));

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

    // UC-11: start attempt and open exercise window
    public void startAttemptForChapter(String chapterId, String chapterTitle) {
        if (businessFacade == null) {
            throw new IllegalStateException("The exercise business facade is unavailable.");
        }
        ActiveAttemptDTO attempt = businessFacade.startExerciseAttempt(chapterId);
        if (attempt == null) {
            throw new IllegalStateException("Starting the exercise returned no attempt.");
        }
        List<Question> questions = businessFacade.getActiveExerciseQuestions();
        if (questions == null || questions.isEmpty()) {
            throw new EmptyAttemptException("chapterId", "No configured questions are available for this chapter.");
        }

        this.currentChapterId = chapterId;
        this.currentChapterTitle = chapterTitle;
        this.currentQuestions = questions;
        this.currentQuestionIndex = 0;

        if (chapterTitleLabel != null) {
            chapterTitleLabel.setText("مشق: " + ((chapterTitle != null) ? chapterTitle : ""));
        }

        loadCurrentQuestion();
        statusLabel.setText("");
        setVisible(true);
    }

    public void setVisible(boolean visible) {
        if (frame != null) {
            frame.setVisible(visible);
        }
    }

    // UC-11: FR-EA-06 preserve current answer in active attempt
    public void saveCurrentResponse() {
        if (currentQuestions == null || currentQuestions.isEmpty() || currentQuestionIndex < 0 || currentQuestionIndex >= currentQuestions.size()) {
            return;
        }

        Question q = currentQuestions.get(currentQuestionIndex);
        String qId = q.getQuestionId();
        ExerciseType type = q.getExerciseType();
        LearnerResponseDTO resp = new LearnerResponseDTO(qId, type);

        if (type == ExerciseType.MULTIPLE_CHOICE) {
            for (JRadioButton rb : mcqRadioButtons) {
                if (rb.isSelected()) {
                    resp.setSelectedOptionId((String) rb.getClientProperty("optionId"));
                    break;
                }
            }
        } else if (type == ExerciseType.VOCABULARY_MATCHING) {
            Map<String, String> pairs = new HashMap<>();
            if (matchingCombos != null && currentConfiguredPairs != null) {
                for (int i = 0; i < currentConfiguredPairs.size() && i < matchingCombos.size(); i++) {
                    String left = currentConfiguredPairs.get(i).getLeftItem();
                    String right = (String) matchingCombos.get(i).getSelectedItem();
                    if (right != null && !right.trim().isEmpty()) {
                        pairs.put(left, right);
                    }
                }
            }
            resp.setMatchingPairs(pairs);
        } else if (type == ExerciseType.SENTENCE_COMPLETION) {
            if (completionTextField != null) {
                resp.setTypedAnswer(completionTextField.getText());
            }
        } else if (type == ExerciseType.TRANSLATION) {
            if (translationTextField != null) {
                resp.setTypedAnswer(translationTextField.getText());
            }
        } else if (type == ExerciseType.PERSIAN_TYPING) {
            if (typingTextField != null) {
                resp.setTypedAnswer(typingTextField.getText());
            }
        }

        if (businessFacade != null) {
            businessFacade.recordLearnerResponse(qId, resp);
        }
    }

    // UC-11: render current question card based on exercise type
    private void loadCurrentQuestion() {
        if (currentQuestions == null || currentQuestions.isEmpty()) {
            if (questionIndexLabel != null) questionIndexLabel.setText("سوال ۰ از ۰");
            if (promptArea != null) promptArea.setText("کوئی سوال دستیاب نہیں ہے۔");
            return;
        }

        int total = currentQuestions.size();
        Question q = currentQuestions.get(currentQuestionIndex);
        ExerciseType type = q.getExerciseType();

        if (questionIndexLabel != null) {
            questionIndexLabel.setText("سوال " + (currentQuestionIndex + 1) + " از " + total);
        }
        if (questionTypeLabel != null) {
            questionTypeLabel.setText("نوعیت: " + ((type != null) ? type.getDisplayName() : ""));
        }
        if (promptArea != null) {
            promptArea.setText(q.getPrompt());
        }

        // buttons enable / disable
        if (btnPrev != null) btnPrev.setEnabled(currentQuestionIndex > 0);
        if (btnNext != null) btnNext.setEnabled(currentQuestionIndex < total - 1);

        LearnerResponseDTO savedResp = (businessFacade != null) ? businessFacade.getLearnerResponse(q.getQuestionId()) : null;

        if (type == ExerciseType.MULTIPLE_CHOICE) {
            mcqPanel.removeAll();
            mcqRadioButtons.clear();
            mcqGroup = new ButtonGroup();

            List<McqOptionDTO> options = (businessFacade != null) ? businessFacade.getMcqOptions(q.getQuestionId()) : Collections.emptyList();
            for (McqOptionDTO opt : options) {
                JRadioButton rb = new JRadioButton(opt.getOptionText());
                rb.setFont(AppTheme.FONT_RTL);
                rb.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
                rb.putClientProperty("optionId", opt.getOptionId());
                if (savedResp != null && opt.getOptionId().equals(savedResp.getSelectedOptionId())) {
                    rb.setSelected(true);
                }
                mcqGroup.add(rb);
                mcqRadioButtons.add(rb);
                mcqPanel.add(rb);
            }
            mcqPanel.revalidate();
            mcqPanel.repaint();
            inputCardLayout.show(inputCardPanel, ExerciseType.MULTIPLE_CHOICE.name());
        } else if (type == ExerciseType.VOCABULARY_MATCHING) {
            matchingCombos.clear();
            List<MatchingPairDTO> pairs = (businessFacade != null) ? businessFacade.getMatchingPairs(q.getQuestionId()) : Collections.emptyList();
            this.currentConfiguredPairs = new ArrayList<>();
            for (MatchingPairDTO p : pairs) {
                this.currentConfiguredPairs.add(new MatchingPair(p.getPairId(), q.getQuestionId(), p.getLeftItem(), p.getRightItem(), p.getOrderIndex()));
            }

            matchingPanel.removeAll();
            JPanel grid = new JPanel(new GridLayout(pairs.size(), 2, 8, 8));
            grid.setOpaque(false);

            List<String> rightOptions = new ArrayList<>();
            rightOptions.add("");
            for (MatchingPairDTO p : pairs) {
                rightOptions.add(p.getRightItem());
            }

            for (MatchingPairDTO p : pairs) {
                JLabel lblLeft = new JLabel(p.getLeftItem());
                lblLeft.setFont(AppTheme.FONT_RTL);
                grid.add(lblLeft);

                JComboBox<String> combo = new JComboBox<>(rightOptions.toArray(new String[0]));
                combo.setFont(AppTheme.FONT_RTL);
                if (savedResp != null && savedResp.getMatchingPairs() != null) {
                    String selected = savedResp.getMatchingPairs().get(p.getLeftItem());
                    if (selected != null) {
                        combo.setSelectedItem(selected);
                    }
                }
                matchingCombos.add(combo);
                grid.add(combo);
            }
            matchingPanel.add(new JScrollPane(grid), BorderLayout.CENTER);
            matchingPanel.revalidate();
            matchingPanel.repaint();
            inputCardLayout.show(inputCardPanel, ExerciseType.VOCABULARY_MATCHING.name());
        } else if (type == ExerciseType.SENTENCE_COMPLETION) {
            incompleteSentenceArea.setText(q.getIncompleteSentence());
            incompleteSentenceArea.setCaretPosition(0);
            if (completionTextField != null) {
                completionTextField.setText((savedResp != null && savedResp.getTypedAnswer() != null) ? savedResp.getTypedAnswer() : "");
            }
            inputCardLayout.show(inputCardPanel, ExerciseType.SENTENCE_COMPLETION.name());
        } else if (type == ExerciseType.TRANSLATION) {
            if (translationSourceArea != null) {
                translationSourceArea.setText(q.getSourceText());
            }
            if (translationTextField != null) {
                translationTextField.setText((savedResp != null && savedResp.getTypedAnswer() != null) ? savedResp.getTypedAnswer() : "");
            }
            inputCardLayout.show(inputCardPanel, ExerciseType.TRANSLATION.name());
        } else if (type == ExerciseType.PERSIAN_TYPING) {
            if (typingTextField != null) {
                typingTextField.setText((savedResp != null && savedResp.getTypedAnswer() != null) ? savedResp.getTypedAnswer() : "");
            }
            inputCardLayout.show(inputCardPanel, ExerciseType.PERSIAN_TYPING.name());
        }
    }

    public void navigateNext() {
        saveCurrentResponse();
        if (currentQuestions != null && currentQuestionIndex < currentQuestions.size() - 1) {
            currentQuestionIndex++;
            loadCurrentQuestion();
        }
    }

    public void navigatePrevious() {
        saveCurrentResponse();
        if (currentQuestionIndex > 0) {
            currentQuestionIndex--;
            loadCurrentQuestion();
        }
    }

    // UC-11: FR-EA-08, FR-EA-09 submission confirmation and unanswered warning
    public void promptSubmitConfirmation() {
        if (businessFacade == null) {
            return;
        }
        saveCurrentResponse();
        ActiveAttemptDTO attempt = businessFacade.getActiveExerciseAttempt();
        if (attempt == null) {
            return;
        }

        List<Integer> unanswered = attempt.getUnansweredQuestionNumbers();
        String message = "کیا آپ مشق جمع کروانا چاہتے ہیں؟ (Confirm Exercise Submission)";
        int messageType = JOptionPane.QUESTION_MESSAGE;
        if (!unanswered.isEmpty()) {
            StringJoiner questionNumbers = new StringJoiner("، ");
            for (int number : unanswered) {
                questionNumbers.add(Integer.toString(number));
            }
            message = "غیر حل شدہ سوالات\n" + questionNumbers
                    + "\nان سوالات کے لیے صفر نمبر ملیں گے۔\nکیا آپ مشق جمع کروانا چاہتے ہیں؟";
            messageType = JOptionPane.WARNING_MESSAGE;
        }

        int choice = showSubmissionConfirmation(message, messageType);
        if (choice == JOptionPane.YES_OPTION) {
            submitAttempt();
        } else {
            businessFacade.cancelExerciseSubmission();
        }
    }

    int showSubmissionConfirmation(String message, int messageType) {
        Object content = message;
        if (messageType == JOptionPane.WARNING_MESSAGE) {
            JTextArea warning = new JTextArea(message, 5, 34);
            warning.setFont(AppTheme.FONT_RTL);
            warning.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
            warning.setLineWrap(true);
            warning.setWrapStyleWord(true);
            warning.setEditable(false);
            warning.setCaretPosition(0);
            content = new JScrollPane(warning, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                    JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        }
        return JOptionPane.showConfirmDialog(frame, content, "تصدیق برائے جمع آوری (Confirm Submission)",
                JOptionPane.YES_NO_OPTION, messageType);
    }

    private void submitAttempt() {
        try {
            ExerciseResultDTO result = businessFacade.confirmAndSubmitExercise();
            if (result == null) {
                throw new IllegalStateException("Submitting the exercise returned no result.");
            }
        } catch (RuntimeException failure) {
            LOGGER.log(Level.WARNING, "Could not evaluate the submitted exercise.", failure);
            statusLabel.setText(SUBMISSION_ERROR);
            return;
        }
        statusLabel.setText("");
        setVisible(false);
        if (onSubmissionSuccess != null) {
            onSubmissionSuccess.run();
        }
    }

    private void exitExercise() {
        saveCurrentResponse();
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
    JTextArea getIncompleteSentenceArea() { return incompleteSentenceArea; }
    public JTextField getCompletionTextField() { return completionTextField; }
    public JTextField getTranslationTextField() { return translationTextField; }
    public JTextField getTypingTextField() { return typingTextField; }
    JComboBox<String> getMatchingCombo(int row) { return matchingCombos.get(row); }
    public JButton getPrevButton() { return btnPrev; }
    public JButton getNextButton() { return btnNext; }
    public JButton getSubmitButton() { return btnSubmit; }
    public JLabel getStatusLabel() { return statusLabel; }

    @Override
    public void update(Observable subject) {
    }
}
