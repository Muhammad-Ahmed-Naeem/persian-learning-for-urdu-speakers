package com.persianlearning.presentation.view;

import javax.swing.BorderFactory;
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
import javax.swing.DefaultListModel;
import javax.swing.JList;
import javax.swing.ListSelectionModel;
import javax.swing.JTextArea;
import javax.swing.JTextField;


import com.persianlearning.business.exception.EmptyAttemptException;
import com.persianlearning.business.facade.IBusinessFacade;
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

    private List<Question> currentQuestions;
    private int currentQuestionIndex;

    private Runnable onBackToChapter;
    private Runnable onSubmissionSuccess;

    private final DefaultListModel<Question> questionModel = new DefaultListModel<>();
    private final JList<Question> questionList = new JList<>(questionModel);
    private final ActiveIndexRenderer indexRenderer = new ActiveIndexRenderer();
    private ActiveAttemptDTO attemptForIndex;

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

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.BORDER_LIGHT));
        JLabel brand = AppTheme.headingLabel("فارسی کی پہلی کتاب");
        header.add(brand, BorderLayout.EAST);
        header.add(AppTheme.subheadingLabel("مطالعہ گاہ"), BorderLayout.WEST);
        mainPanel.add(header, BorderLayout.NORTH);

        JPanel centerPanel = new JPanel(new BorderLayout(0, 12));
        centerPanel.setOpaque(false);
        chapterTitleLabel = AppTheme.headingLabel("مشق");
        chapterTitleLabel.setHorizontalAlignment(JLabel.RIGHT);
        questionIndexLabel = AppTheme.captionLabel("سوال ۰ از ۰");
        questionIndexLabel.setHorizontalAlignment(JLabel.RIGHT);
        questionTypeLabel = AppTheme.headingLabel("سوال");
        questionTypeLabel.setHorizontalAlignment(JLabel.RIGHT);

        JPanel title = new JPanel(new BorderLayout(12, 4));
        title.setOpaque(false);
        title.add(chapterTitleLabel, BorderLayout.EAST);
        title.add(questionIndexLabel, BorderLayout.WEST);
        JPanel questionHeaderBox = new JPanel(new BorderLayout(0, 8));
        questionHeaderBox.setOpaque(false);
        questionHeaderBox.add(title, BorderLayout.NORTH);
        questionHeaderBox.add(questionTypeLabel, BorderLayout.CENTER);
        promptArea = readingArea("سوال", 3);
        promptArea.setFont(AppTheme.FONT_RTL.deriveFont(23f));
        questionHeaderBox.add(scrollText(promptArea), BorderLayout.SOUTH);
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

        inputCardPanel.add(new JScrollPane(mcqPanel), ExerciseType.MULTIPLE_CHOICE.name());
        inputCardPanel.add(matchingPanel, ExerciseType.VOCABULARY_MATCHING.name());
        inputCardPanel.add(completionPanel, ExerciseType.SENTENCE_COMPLETION.name());
        inputCardPanel.add(translationPanel, ExerciseType.TRANSLATION.name());
        inputCardPanel.add(typingPanel, ExerciseType.PERSIAN_TYPING.name());

        centerPanel.add(inputCardPanel, BorderLayout.CENTER);
        mainPanel.add(buildQuestionIndex(), BorderLayout.WEST);
        mainPanel.add(centerPanel, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(10, 4));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, AppTheme.BORDER_LIGHT));
        statusLabel = AppTheme.captionLabel("");
        statusLabel.setHorizontalAlignment(JLabel.RIGHT);
        footer.add(statusLabel, BorderLayout.NORTH);
        JPanel nav = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        nav.setOpaque(false);
        btnSubmit = AppTheme.primaryButton("مشق جمع کریں");
        btnSubmit.addActionListener(e -> promptSubmitConfirmation());
        btnNext = AppTheme.secondaryButton("اگلا سوال");
        btnNext.addActionListener(e -> navigateNext());
        btnPrev = AppTheme.secondaryButton("پچھلا سوال");
        btnPrev.addActionListener(e -> navigatePrevious());
        nav.add(btnSubmit);
        nav.add(btnNext);
        nav.add(btnPrev);
        footer.add(nav, BorderLayout.WEST);
        btnCancel = AppTheme.secondaryButton("سبق پر واپس جائیں");
        btnCancel.addActionListener(e -> exitExercise());
        footer.add(btnCancel, BorderLayout.EAST);
        mainPanel.add(footer, BorderLayout.SOUTH);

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
            frame.setSize(1020, 680);
            frame.setLocationRelativeTo(null);
        }
    }

    private JPanel buildQuestionIndex() {
        JPanel index = new JPanel(new BorderLayout(0, 10));
        index.setBorder(BorderFactory.createEmptyBorder(14, 12, 14, 12));
        index.setBackground(AppTheme.ACCENT);
        JLabel heading = AppTheme.subheadingLabel("سوالات");
        heading.setForeground(AppTheme.TEXT_ON_ACCENT);
        heading.setHorizontalAlignment(JLabel.RIGHT);
        index.add(heading, BorderLayout.NORTH);
        questionList.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        questionList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        questionList.setBackground(AppTheme.ACCENT);
        questionList.setCellRenderer(indexRenderer);
        questionList.setFixedCellHeight(62);
        questionList.getAccessibleContext().setAccessibleName("سوالات");
        questionList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) navigateTo(questionList.getSelectedIndex());
        });
        JScrollPane scroll = new JScrollPane(questionList);
        scroll.setBorder(null);
        scroll.setPreferredSize(new Dimension(204, 240));
        index.add(scroll, BorderLayout.CENTER);
        return index;
    }

    private final class ActiveIndexRenderer extends JPanel implements javax.swing.ListCellRenderer<Question> {
        private final JLabel title = new JLabel("", JLabel.RIGHT);
        private final JLabel state = new JLabel("", JLabel.RIGHT);

        ActiveIndexRenderer() {
            super(new GridLayout(2, 1));
            title.setFont(AppTheme.FONT_RTL.deriveFont(java.awt.Font.BOLD));
            state.setFont(AppTheme.FONT_RTL.deriveFont(14f));
            title.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
            add(title);
            add(state);
        }

        @Override public Component getListCellRendererComponent(JList<? extends Question> list, Question q,
                int index, boolean selected, boolean focus) {
            LearnerResponseDTO response = attemptForIndex.getResponseFor(q.getQuestionId());
            title.setText((index + 1) + "   " + typeLabel(q.getExerciseType()));
            state.setText(response != null && response.isAnswered() ? "حل شدہ" : "جواب باقی");
            if (selected) state.setText("موجودہ سوال");
            setBackground(selected ? AppTheme.SELECTION_BG : AppTheme.ACCENT);
            title.setForeground(selected ? AppTheme.TEXT_PRIMARY : AppTheme.TEXT_ON_ACCENT);
            state.setForeground(selected ? AppTheme.TEXT_SECONDARY : AppTheme.TEXT_ON_ACCENT);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(focus ? AppTheme.BORDER_FOCUS : getBackground()),
                    BorderFactory.createEmptyBorder(2, 8, 2, 8)));
            return this;
        }
    }

    private static String typeLabel(ExerciseType type) {
        switch (type) {
            case MULTIPLE_CHOICE: return "کثیر الانتخاب";
            case VOCABULARY_MATCHING: return "جوڑی ملانا";
            case SENTENCE_COMPLETION: return "جملہ مکمل کریں";
            case TRANSLATION: return "ترجمہ";
            case PERSIAN_TYPING: return "فارسی ٹائپنگ";
            default: throw new IllegalArgumentException("Unknown exercise type: " + type);
        }
    }

    private static JTextArea readingArea(String name, int rows) {
        JTextArea area = new JTextArea(rows, 18);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(AppTheme.FONT_RTL);
        area.setBackground(AppTheme.BG_PAGE);
        area.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        area.getAccessibleContext().setAccessibleName(name);
        return area;
    }

    private static JScrollPane scrollText(JTextArea area) {
        JScrollPane scroll = new JScrollPane(area, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        return scroll;
    }

    private void initMcqPanel() {
        mcqPanel = new JPanel();
        mcqPanel.setLayout(new BoxLayout(mcqPanel, BoxLayout.Y_AXIS));
        mcqPanel.setBackground(AppTheme.BG_PANEL);
        mcqRadioButtons = new ArrayList<>();
    }

    private void initMatchingPanel() {
        matchingPanel = new JPanel(new BorderLayout());
        matchingPanel.setOpaque(false);
        matchingCombos = new ArrayList<>();
    }

    private static JTextField answerField() {
        JTextField field = AppTheme.styledTextField();
        field.setFont(AppTheme.FONT_RTL.deriveFont(22f));
        field.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        field.getAccessibleContext().setAccessibleName("آپ کا جواب");
        return field;
    }

    private JPanel textQuestion(JTextArea source, String sourceTitle, JTextField field) {
        JPanel form = new JPanel(new BorderLayout(0, 10));
        form.setOpaque(false);
        JPanel fields = new JPanel(new BorderLayout(0, 8));
        fields.setOpaque(false);
        if (source != null) {
            JPanel context = new JPanel(new BorderLayout(0, 4));
            context.setOpaque(false);
            JLabel label = AppTheme.subheadingLabel(sourceTitle);
            label.setHorizontalAlignment(JLabel.RIGHT);
            context.add(label, BorderLayout.NORTH);
            context.add(scrollText(source), BorderLayout.CENTER);
            fields.add(context, BorderLayout.NORTH);
        }
        JLabel answer = AppTheme.subheadingLabel("آپ کا جواب");
        answer.setHorizontalAlignment(JLabel.RIGHT);
        answer.setLabelFor(field);
        fields.add(answer, BorderLayout.CENTER);
        fields.add(field, BorderLayout.SOUTH);
        form.add(fields, BorderLayout.NORTH);
        return form;
    }

    private void initCompletionPanel() {
        incompleteSentenceArea = readingArea("ادھورا جملہ", 2);
        completionTextField = answerField();
        completionPanel = textQuestion(incompleteSentenceArea, "ادھورا جملہ", completionTextField);
    }

    private void initTranslationPanel() {
        translationSourceArea = readingArea("اصل عبارت", 2);
        translationTextField = answerField();
        translationPanel = textQuestion(translationSourceArea, "اصل عبارت", translationTextField);
    }

    private void initTypingPanel() {
        typingTextField = answerField();
        typingPanel = textQuestion(null, null, typingTextField);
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

        attemptForIndex = attempt;
        questionModel.clear();
        for (Question question : questions) questionModel.addElement(question);
        this.currentQuestions = questions;
        this.currentQuestionIndex = 0;
        questionList.setSelectedIndex(0);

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
            questionTypeLabel.setText(typeLabel(type));
        }
        if (promptArea != null) {
            promptArea.setText(q.getPrompt());
            promptArea.setCaretPosition(0);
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
                rb.setBackground(AppTheme.BG_PANEL);
                rb.setAlignmentX(Component.RIGHT_ALIGNMENT);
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
            grid.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
            grid.setOpaque(false);

            List<String> rightOptions = new ArrayList<>();
            rightOptions.add("");
            for (MatchingPairDTO p : pairs) {
                rightOptions.add(p.getRightItem());
            }

            for (MatchingPairDTO p : pairs) {
                JLabel lblLeft = new JLabel(p.getLeftItem());
                lblLeft.setFont(AppTheme.FONT_RTL);
                lblLeft.setHorizontalAlignment(JLabel.RIGHT);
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
                translationSourceArea.setCaretPosition(0);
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
        navigateTo(currentQuestionIndex + 1);
    }

    public void navigatePrevious() {
        navigateTo(currentQuestionIndex - 1);
    }

    private void navigateTo(int index) {
        if (currentQuestions == null || index < 0 || index >= currentQuestions.size()
                || index == currentQuestionIndex) return;
        saveCurrentResponse();
        currentQuestionIndex = index;
        questionList.setSelectedIndex(index);
        questionList.ensureIndexIsVisible(index);
        loadCurrentQuestion();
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
        String[] options = {"جمع کریں", "واپس مشق پر جائیں"};
        return JOptionPane.showOptionDialog(frame, content, "مشق جمع کریں؟", JOptionPane.YES_NO_OPTION,
                messageType, null, options, options[1]);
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

    JRadioButton getMcqOption(int index) { return mcqRadioButtons.get(index); }
    JList<Question> getQuestionList() { return questionList; }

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
