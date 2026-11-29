package com.persianlearning.presentation.view;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;

import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.business.state.ScreenContext;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dto.AlternativeCompletion;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.dto.SentenceCompletionQuestion;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;
import java.util.concurrent.ExecutionException;

public class SentenceCompletionView implements Observer {

    private static final String LOADING_DETAILS = "Loading question details...";

    private final DefaultListModel<QuestionDTO> questions = new DefaultListModel<>();
    private final DefaultListModel<String> alternatives = new DefaultListModel<>();
    private final JList<QuestionDTO> questionList = new JList<>(questions);
    private final JList<String> alternativeList = new JList<>(alternatives);
    private final DefaultListCellRenderer questionRenderer = plainTextRenderer();

    private IBusinessFacade businessFacade;
    private JFrame frame;
    private JPanel mainPanel;
    private JLabel chapterTitleLabel;
    private JLabel statusLabel;
    private JTextArea promptArea;
    private JTextArea sentenceArea;
    private JTextArea modelAnswerArea;
    private JButton backButton;
    private JButton reloadButton;
    private JButton newButton;
    private JButton editButton;
    private JButton deleteButton;
    private JButton moveUpButton;
    private JButton moveDownButton;
    private final ScreenContext questionFlow = new ScreenContext();
    private final CardLayout detailLayout = new CardLayout();
    private JPanel detailCards;
    private SentenceCompletionEditorPanel editor;
    private SentenceCompletionQuestion selectedQuestion;
    private String editingQuestionId;
    private boolean editorOpen;
    private boolean deletingQuestion;
    private boolean movingQuestion;
    private String currentChapterId;
    private Runnable onBack;
    private SwingWorker<List<QuestionDTO>, Void> questionLoader;
    private SwingWorker<SentenceCompletionQuestion, Void> detailLoader;
    private SwingWorker<ValidationResult, Void> saveWorker;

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

        JPanel headerPanel = new JPanel(new BorderLayout(12, 0));
        headerPanel.setBackground(AppTheme.ACCENT_LIGHT);
        headerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, AppTheme.ACCENT),
                BorderFactory.createEmptyBorder(10, 16, 10, 16)
        ));

        backButton = AppTheme.backButton();
        backButton.setName("sentenceCompletion.back");
        backButton.addActionListener(e -> goBack());

        JLabel titleLabel = AppTheme.headingLabel("Sentence Completion");
        titleLabel.setForeground(AppTheme.ACCENT);
        chapterTitleLabel = AppTheme.captionLabel("No chapter selected");
        chapterTitleLabel.setFont(AppTheme.FONT_RTL);
        chapterTitleLabel.setName("sentenceCompletion.chapter");

        JPanel titleBlock = new JPanel(new GridLayout(2, 1, 0, 2));
        titleBlock.setOpaque(false);
        titleBlock.add(titleLabel);
        titleBlock.add(chapterTitleLabel);

        headerPanel.add(backButton, BorderLayout.WEST);
        headerPanel.add(titleBlock, BorderLayout.CENTER);
        mainPanel.add(headerPanel, BorderLayout.NORTH);

        JPanel questionPanel = buildQuestionPanel();
        detailCards = new JPanel(detailLayout);
        detailCards.setOpaque(false);
        detailCards.add(buildDetailPanel(), "details");
        editor = new SentenceCompletionEditorPanel(this::saveQuestion, this::closeEditor,
                this::confirmAlternativeRemoval);
        detailCards.add(editor, "editor");
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, questionPanel, detailCards);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setDividerLocation(275);
        split.setResizeWeight(0.32);
        mainPanel.add(split, BorderLayout.CENTER);

        statusLabel = AppTheme.captionLabel("Select a chapter to load questions.");
        statusLabel.setName("sentenceCompletion.status");
        mainPanel.add(statusLabel, BorderLayout.SOUTH);
        updateQuestionActions();

        if (!GraphicsEnvironment.isHeadless()) {
            frame = new JFrame("Sentence Completion - Persian Learning App");
            frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            frame.setSize(900, 690);
            frame.setMinimumSize(new Dimension(730, 625));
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

    private JPanel buildQuestionPanel() {
        configureList(questionList, "sentenceCompletion.questions", "Saved questions");
        questionList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        questionList.setFixedCellHeight(34);
        questionList.setCellRenderer((list, question, index, selected, hasFocus) -> {
            String sentence = "";
            if (question != null) {
                sentence = question.getIncompleteSentence();
            }
            return questionRenderer.getListCellRendererComponent(list, sentence, index, selected, hasFocus);
        });
        questionList.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                loadSelectedQuestion();
            }
        });

        reloadButton = AppTheme.secondaryButton("Reload");
        reloadButton.setName("sentenceCompletion.reload");
        reloadButton.addActionListener(e -> loadQuestions());

        JPanel controls = new JPanel(new BorderLayout(8, 0));
        controls.setOpaque(false);
        JLabel label = AppTheme.captionLabel("Saved questions");
        label.setLabelFor(questionList);
        controls.add(label, BorderLayout.CENTER);
        controls.add(reloadButton, BorderLayout.EAST);

        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 4));
        panel.setOpaque(false);
        panel.add(controls, BorderLayout.NORTH);
        panel.add(scrollPane(questionList), BorderLayout.CENTER);

        newButton = AppTheme.primaryButton("New question");
        newButton.setName("sentenceCompletion.new");
        newButton.addActionListener(event -> clearForm());
        editButton = AppTheme.secondaryButton("Edit selected");
        editButton.setName("sentenceCompletion.edit");
        editButton.addActionListener(event -> openEditor(selectedQuestion));
        JPanel actions = new JPanel(new GridLayout(1, 2, 6, 0));
        actions.setOpaque(false);
        actions.add(newButton);
        actions.add(editButton);
        deleteButton = AppTheme.dangerButton("Delete selected");
        deleteButton.setName("sentenceCompletion.delete");
        deleteButton.addActionListener(event -> deleteQuestion());

        moveUpButton = AppTheme.secondaryButton("Move up");
        moveUpButton.setName("sentenceCompletion.moveUp");
        moveUpButton.addActionListener(event -> moveQuestionUp());
        moveDownButton = AppTheme.secondaryButton("Move down");
        moveDownButton.setName("sentenceCompletion.moveDown");
        moveDownButton.addActionListener(event -> moveQuestionDown());

        JPanel orderActions = new JPanel(new GridLayout(1, 2, 6, 0));
        orderActions.setOpaque(false);
        orderActions.add(moveUpButton);
        orderActions.add(moveDownButton);

        JPanel footer = new JPanel(new GridLayout(0, 1, 0, 6));
        footer.setOpaque(false);
        footer.add(actions);
        footer.add(orderActions);
        footer.add(deleteButton);
        panel.add(footer, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildDetailPanel() {
        promptArea = readOnlyArea("sentenceCompletion.prompt");
        sentenceArea = readOnlyArea("sentenceCompletion.sentence");
        modelAnswerArea = readOnlyArea("sentenceCompletion.modelAnswer");
        configureList(alternativeList, "sentenceCompletion.alternatives", "Accepted alternatives");
        alternativeList.setCellRenderer(plainTextRenderer());

        JPanel panel = new JPanel(new GridLayout(0, 1, 0, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 0));
        panel.setOpaque(false);
        panel.add(detailField("Prompt", promptArea));
        panel.add(detailField("Incomplete sentence", sentenceArea));
        panel.add(detailField("Model answer", modelAnswerArea));
        panel.add(detailField("Accepted alternatives", alternativeList));
        return panel;
    }

    private JPanel detailField(String label, JComponent component) {
        JPanel field = new JPanel(new BorderLayout(0, 3));
        field.setOpaque(false);
        JLabel caption = AppTheme.captionLabel(label);
        caption.setLabelFor(component);
        field.add(caption, BorderLayout.NORTH);
        field.add(scrollPane(component), BorderLayout.CENTER);
        return field;
    }

    static DefaultListCellRenderer plainTextRenderer() {
        DefaultListCellRenderer renderer = new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean hasFocus) {
                super.getListCellRendererComponent(list, value, index, selected, hasFocus);
                setBorder(BorderFactory.createCompoundBorder(getBorder(),
                        BorderFactory.createEmptyBorder(2, 8, 2, 8)));
                return this;
            }
        };
        renderer.putClientProperty("html.disable", Boolean.TRUE);
        renderer.setHorizontalAlignment(JLabel.LEADING);
        return renderer;
    }

    private void configureList(JList<?> list, String name, String accessibleName) {
        list.setName(name);
        list.getAccessibleContext().setAccessibleName(accessibleName);
        list.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        list.setFont(AppTheme.FONT_RTL);
        list.setBackground(AppTheme.BG_LIST);
        list.setForeground(AppTheme.TEXT_PRIMARY);
        list.setSelectionBackground(AppTheme.SELECTION_BG);
        list.setSelectionForeground(AppTheme.SELECTION_FG);
    }

    private JTextArea readOnlyArea(String name) {
        JTextArea area = new JTextArea(2, 24);
        area.setName(name);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(AppTheme.FONT_RTL);
        area.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        area.setMargin(new Insets(5, 8, 5, 8));
        area.setBackground(AppTheme.BG_PANEL);
        area.setForeground(AppTheme.TEXT_PRIMARY);
        return area;
    }

    private JScrollPane scrollPane(JComponent content) {
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(AppTheme.panelBorder());
        return scroll;
    }

    public void openForChapter(String chapterId, String chapterTitle) {
        if (questionChangeInProgress()) {
            return;
        }
        closeEditor();
        currentChapterId = chapterId;
        if (chapterTitle != null && !chapterTitle.trim().isEmpty()) {
            chapterTitleLabel.setText("Chapter: " + chapterTitle);
        } else if (chapterId != null && !chapterId.trim().isEmpty()) {
            chapterTitleLabel.setText("Chapter ID: " + chapterId);
        } else {
            chapterTitleLabel.setText("No chapter selected");
        }
        loadQuestions();
        if (frame != null && javax.swing.SwingUtilities.getWindowAncestor(mainPanel) == frame) {
            frame.setVisible(true);
            frame.toFront();
        }
    }

    public void setVisible(boolean visible) {
        if (!visible) {
            cancelQuestionLoad();
            cancelDetailLoad();
        }
        if (frame != null) {
            frame.setVisible(visible);
        }
    }

    public void loadQuestions() {
        loadQuestions(null);
    }

    private void loadQuestions(String successMessage) {
        loadQuestions(successMessage, null);
    }

    private void loadQuestions(String successMessage, String selectedId) {
        if (questionChangeInProgress()) {
            return;
        }
        cancelQuestionLoad();
        cancelDetailLoad();
        questionList.clearSelection();
        questions.clear();
        clearQuestionDetails();

        String chapterId = currentChapterId;
        IBusinessFacade facade = businessFacade;
        if (chapterId == null || chapterId.trim().isEmpty()) {
            statusLabel.setText("Select a chapter to load questions.");
            return;
        }
        if (facade == null) {
            statusLabel.setText("Sentence completion is unavailable.");
            return;
        }

        statusLabel.setText("Loading questions...");
        questionLoader = new SwingWorker<List<QuestionDTO>, Void>() {
            @Override
            protected List<QuestionDTO> doInBackground() {
                return facade.getSentenceCompletionQuestions(chapterId);
            }

            @Override
            protected void done() {
                if (questionLoader != this) {
                    return;
                }
                questionLoader = null;
                try {
                    for (QuestionDTO question : get()) {
                        questions.addElement(question);
                    }
                    if (selectedId != null) {
                        restoreSelection(selectedId);
                    }
                    if (successMessage != null) {
                        statusLabel.setText(successMessage);
                    } else if (questions.isEmpty()) {
                        statusLabel.setText("No sentence-completion questions are saved for this chapter.");
                    } else {
                        statusLabel.setText("Select a question to view its details.");
                    }
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    showListFailure(successMessage, "Loading questions was interrupted.");
                } catch (ExecutionException failure) {
                    showListFailure(successMessage, "Could not load questions.");
                }
            }
        };
        questionLoader.execute();
    }

    private void restoreSelection(String questionId) {
        for (int index = 0; index < questions.size(); index++) {
            if (questionId.equals(questions.getElementAt(index).getQuestionId())) {
                questionList.setSelectedIndex(index);
                questionList.ensureIndexIsVisible(index);
                return;
            }
        }
    }

    private void showListFailure(String successMessage, String readMessage) {
        if (successMessage != null) {
            statusLabel.setText(successMessage + " Select Reload to refresh the list.");
        } else {
            statusLabel.setText(readMessage + " Select Reload to try again.");
        }
    }

    private void loadSelectedQuestion() {
        if (editorOpen || questionChangeInProgress()) {
            return;
        }
        cancelDetailLoad();
        clearQuestionDetails();
        QuestionDTO selected = questionList.getSelectedValue();
        if (selected == null) {
            if (!questions.isEmpty()) {
                statusLabel.setText("Select a question to view its details.");
            }
            return;
        }

        String questionId = selected.getQuestionId();
        IBusinessFacade facade = businessFacade;
        statusLabel.setText(LOADING_DETAILS);
        detailLoader = new SwingWorker<SentenceCompletionQuestion, Void>() {
            @Override
            protected SentenceCompletionQuestion doInBackground() {
                return facade.getSentenceCompletionQuestion(questionId);
            }

            @Override
            protected void done() {
                // Purana jawab nayi selection par na dikhao.
                if (detailLoader != this) {
                    return;
                }
                detailLoader = null;
                updateQuestionActions();
                try {
                    SentenceCompletionQuestion question = get();
                    if (question == null) {
                        statusLabel.setText("This question is no longer available. Select Reload to update the list.");
                        return;
                    }
                    showQuestionDetails(question);
                    if (LOADING_DETAILS.equals(statusLabel.getText())) {
                        statusLabel.setText(" ");
                    }
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    statusLabel.setText("Loading details was interrupted. Select Reload to try again.");
                } catch (ExecutionException failure) {
                    statusLabel.setText("Could not load question details. Select Reload to try again.");
                }
            }
        };
        updateQuestionActions();
        detailLoader.execute();
    }

    private void showQuestionDetails(SentenceCompletionQuestion question) {
        selectedQuestion = question;
        updateQuestionActions();
        promptArea.setText(question.getPrompt());
        sentenceArea.setText(question.getIncompleteSentence());
        modelAnswerArea.setText(question.getModelCompletion());
        promptArea.setCaretPosition(0);
        sentenceArea.setCaretPosition(0);
        modelAnswerArea.setCaretPosition(0);
        for (AlternativeCompletion alternative : question.getAlternatives()) {
            alternatives.addElement(alternative.getAlternativeText());
        }
    }

    private void clearQuestionDetails() {
        selectedQuestion = null;
        updateQuestionActions();
        promptArea.setText("");
        sentenceArea.setText("");
        modelAnswerArea.setText("");
        alternatives.clear();
    }

    private void cancelQuestionLoad() {
        if (questionLoader != null) {
            SwingWorker<List<QuestionDTO>, Void> previous = questionLoader;
            questionLoader = null;
            previous.cancel(true);
        }
    }

    private void cancelDetailLoad() {
        if (detailLoader != null) {
            SwingWorker<SentenceCompletionQuestion, Void> previous = detailLoader;
            detailLoader = null;
            previous.cancel(true);
        }
    }

    private void openEditor(SentenceCompletionQuestion question) {
        if (!newButton.isEnabled()) {
            return;
        }
        cancelDetailLoad();
        editingQuestionId = null;
        if (question != null) {
            editingQuestionId = question.getQuestionId();
        }
        editor.open(question);
        editorOpen = true;
        detailLayout.show(detailCards, "editor");
        updateQuestionActions();
    }

    private void closeEditor() {
        if (editorOpen && saveWorker == null) {
            editorOpen = false;
            editingQuestionId = null;
            detailLayout.show(detailCards, "details");
            updateQuestionActions();
        }
    }

    private void updateQuestionActions() {
        boolean chapterReady = currentChapterId != null && !currentChapterId.trim().isEmpty()
                && businessFacade != null;
        boolean busy = questionChangeInProgress();
        int selectedIndex = questionList.getSelectedIndex();
        if (busy) {
            questionFlow.busy();
        } else if (!chapterReady) {
            questionFlow.unavailable();
        } else if (editorOpen) {
            questionFlow.edit();
        } else if (selectedQuestion != null) {
            questionFlow.select(selectedIndex, questions.size());
        } else {
            questionFlow.ready();
        }
        if (detailLoader != null) {
            questionFlow.holdCreate();
        }
        backButton.setEnabled(questionFlow.canGoBack());
        questionList.setEnabled(questionFlow.listEnabled());
        reloadButton.setEnabled(questionFlow.canReload());
        newButton.setEnabled(questionFlow.canCreate());
        editButton.setEnabled(questionFlow.canEdit());
        deleteButton.setEnabled(questionFlow.canDelete());
        moveUpButton.setEnabled(questionFlow.canMoveUp());
        moveDownButton.setEnabled(questionFlow.canMoveDown());
    }

    boolean hasUnsavedChanges() {
        return editorOpen && editor.hasUnsavedChanges();
    }

    boolean questionChangeInProgress() {
        return saveWorker != null || deletingQuestion || movingQuestion;
    }

    protected boolean confirmAlternativeRemoval(String answer) {
        return !GraphicsEnvironment.isHeadless()
                && JOptionPane.showConfirmDialog(mainPanel, "Remove this accepted alternative?\n\n" + answer,
                "Remove alternative", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    public void saveQuestion() {
        if (!editorOpen || saveWorker != null) {
            return;
        }
        if (editor.hasUnappliedAlternative()) {
            editor.showStatus("Select Add or Update to apply the alternative you typed before saving.");
            return;
        }

        IBusinessFacade facade = businessFacade;
        String chapterId = currentChapterId;
        String questionId = editingQuestionId;
        String prompt = editor.getPrompt();
        String sentence = editor.getSentence();
        String modelAnswer = editor.getModelAnswer();
        List<AlternativeCompletion> accepted = editor.getAlternatives();

        editor.setBusy(true);
        editor.showStatus("Saving question...");
        saveWorker = new SwingWorker<ValidationResult, Void>() {
            @Override
            protected ValidationResult doInBackground() {
                if (questionId == null) {
                    return facade.createSentenceCompletion(chapterId, prompt, sentence, modelAnswer, accepted);
                }
                return facade.updateSentenceCompletion(questionId, prompt, sentence, modelAnswer, accepted);
            }

            @Override
            protected void done() {
                saveWorker = null;
                editor.setBusy(false);
                updateQuestionActions();
                try {
                    ValidationResult result = get();
                    if (!result.isValid()) {
                        // Ghalti par form ka matn aur jawabat sambhal kar rakho.
                        editor.showValidationError(result);
                        return;
                    }
                    closeEditor();
                    if (questionId == null) {
                        loadQuestions("Question created.");
                    } else {
                        loadQuestions("Question updated.");
                    }
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    editor.showStatus("Saving was interrupted. Select Reload to check the list before trying again.");
                } catch (ExecutionException failure) {
                    editor.showStatus(failureMessage(failure));
                }
            }
        };
        updateQuestionActions();
        saveWorker.execute();
    }

    public void deleteQuestion() {
        if (!deleteButton.isEnabled()) {
            return;
        }

        IBusinessFacade facade = businessFacade;
        String questionId = selectedQuestion.getQuestionId();
        deletingQuestion = true;
        updateQuestionActions();
        statusLabel.setText("Loading deletion details...");

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                return facade.getSentenceCompletionDeleteWarning(questionId);
            }

            @Override
            protected void done() {
                String warning;
                try {
                    warning = get();
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    finishDeletion("Loading deletion details was interrupted.");
                    return;
                } catch (ExecutionException failure) {
                    finishDeletion(failureMessage(failure));
                    return;
                }

                // Tasdeeq milne ke baad hi sawal delete karo.
                if (confirmQuestionDeletion(warning)) {
                    deleteConfirmedQuestion(facade, questionId);
                } else {
                    finishDeletion("Deletion cancelled.");
                }
            }
        }.execute();
    }

    protected boolean confirmQuestionDeletion(String warning) {
        if (GraphicsEnvironment.isHeadless()) {
            return false;
        }
        JTextArea message = readOnlyArea("sentenceCompletion.deleteWarning");
        message.setComponentOrientation(ComponentOrientation.LEFT_TO_RIGHT);
        message.setText(warning);
        message.setCaretPosition(0);
        message.setRows(10);
        message.setColumns(40);
        return JOptionPane.showConfirmDialog(mainPanel, scrollPane(message), "Delete question",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    private void deleteConfirmedQuestion(IBusinessFacade facade, String questionId) {
        statusLabel.setText("Deleting question...");
        new SwingWorker<ValidationResult, Void>() {
            @Override
            protected ValidationResult doInBackground() {
                return facade.deleteSentenceCompletion(questionId, true);
            }

            @Override
            protected void done() {
                try {
                    ValidationResult result = get();
                    if (result.isValid()) {
                        deletingQuestion = false;
                        loadQuestions("Question deleted.");
                    } else {
                        finishDeletion(result.getMessage());
                    }
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    finishDeletion("Deletion was interrupted. Select Reload to check the list.");
                } catch (ExecutionException failure) {
                    finishDeletion(failureMessage(failure));
                }
            }
        }.execute();
    }

    private String failureMessage(ExecutionException failure) {
        Throwable cause = failure.getCause();
        if (cause != null && cause.getMessage() != null) {
            return cause.getMessage();
        }
        return "The sentence-completion action could not be completed. Reload the list and try again.";
    }

    private void finishDeletion(String message) {
        deletingQuestion = false;
        updateQuestionActions();
        statusLabel.setText(message);
    }

    public void moveQuestionUp() {
        if (moveUpButton.isEnabled()) {
            moveQuestion(-1);
        }
    }

    public void moveQuestionDown() {
        if (moveDownButton.isEnabled()) {
            moveQuestion(1);
        }
    }

    private void moveQuestion(int direction) {
        IBusinessFacade facade = businessFacade;
        String chapterId = currentChapterId;
        String questionId = selectedQuestion.getQuestionId();

        movingQuestion = true;
        updateQuestionActions();
        statusLabel.setText("Saving question order...");

        new SwingWorker<ValidationResult, Void>() {
            @Override
            protected ValidationResult doInBackground() {
                return facade.moveSentenceCompletionQuestion(chapterId, questionId, direction);
            }

            @Override
            protected void done() {
                movingQuestion = false;
                updateQuestionActions();
                try {
                    ValidationResult result = get();
                    if (result.isValid()) {
                        // Database ka naya order parho aur wahi sawal selected rakho.
                        loadQuestions("Question order saved.", questionId);
                    } else {
                        statusLabel.setText(result.getMessage());
                    }
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    statusLabel.setText("Saving the order was interrupted. Select Reload to check the list.");
                } catch (ExecutionException failure) {
                    statusLabel.setText(failureMessage(failure));
                }
            }
        }.execute();
    }

    public void clearForm() {
        openEditor(null);
    }

    JPanel getContentPanel() {
        return mainPanel;
    }

    private void goBack() {
        if (questionChangeInProgress()) {
            return;
        }
        if (editorOpen) {
            closeEditor();
            return;
        }
        setVisible(false);
        if (onBack != null) {
            onBack.run();
        }
    }

    @Override
    public void update(Observable subject) {
        javax.swing.SwingUtilities.invokeLater(() -> { if (currentChapterId != null) { loadQuestions(); } });
    }
}
