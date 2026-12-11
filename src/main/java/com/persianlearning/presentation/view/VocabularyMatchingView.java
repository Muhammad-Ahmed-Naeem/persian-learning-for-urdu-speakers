package com.persianlearning.presentation.view;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

import com.persianlearning.business.exception.BlankPromptException;
import com.persianlearning.business.exception.ChapterNotFoundException;
import com.persianlearning.business.exception.ConflictingPairException;
import com.persianlearning.business.exception.DeletionNotConfirmedException;
import com.persianlearning.business.exception.DuplicatePairException;
import com.persianlearning.business.exception.IncompletePairException;
import com.persianlearning.business.exception.InsufficientPairsException;
import com.persianlearning.business.exception.InvalidDisplayOrderException;
import com.persianlearning.business.exception.QuestionNotFoundException;
import com.persianlearning.business.facade.ExerciseAuthoringFacade;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.business.exception.StorageFailureException;
import com.persianlearning.dto.GlossaryEntry;
import com.persianlearning.dto.MatchingPair;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.dto.VocabularyMatchingQuestion;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.ComponentOrientation;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;

public class VocabularyMatchingView implements Observer {

    private ExerciseAuthoringFacade businessFacade;
    private JFrame frame;
    private JPanel mainPanel;
    private JLabel chapterTitleLabel;
    private JTextArea messageArea;
    private DefaultListModel<String> questionModel;
    private DefaultListModel<String> pairModel;
    private DefaultListModel<String> glossaryModel;
    private JList<String> questionList;
    private JList<String> pairList;
    private JList<String> glossaryList;
    private JTextField promptField;
    private JTextField leftField;
    private JTextField rightField;
    private JButton addPairButton;
    private JButton updatePairButton;
    private JButton removePairButton;
    private JButton pairUpButton;
    private JButton pairDownButton;
    private JButton useGlossaryButton;
    private JButton newQuestionButton;
    private JButton saveQuestionButton;
    private JButton questionUpButton;
    private JButton questionDownButton;
    private JButton deleteQuestionButton;
    private JButton confirmDeleteButton;
    private JButton cancelDeleteButton;
    private final com.persianlearning.business.state.ScreenContext questionState =
            new com.persianlearning.business.state.ScreenContext();

    private String currentChapterId;
    private String currentChapterTitle;
    private String selectedQuestionId;
    private Runnable onBack;
    private final List<QuestionDTO> questions = new ArrayList<QuestionDTO>();
    private final List<MatchingPair> draftPairs = new ArrayList<MatchingPair>();
    private final List<GlossaryEntry> glossaryEntries = new ArrayList<GlossaryEntry>();
    private boolean suppressSelection;

    public VocabularyMatchingView() {
        initUI();
    }

    public void setBusinessFacade(ExerciseAuthoringFacade businessFacade) {
        this.businessFacade = businessFacade;
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    private void initUI() {
        mainPanel = new JPanel(new BorderLayout(8, 8));
        mainPanel.setBackground(AppTheme.BG_PAGE);
        mainPanel.setBorder(AppTheme.cardPadding());

        JButton backBtn = AppTheme.backButton();
        backBtn.addActionListener(e -> goBack());
        chapterTitleLabel = AppTheme.captionLabel("No chapter selected");
        JPanel headerPanel = AppTheme.adminHeader(AppTheme.headingLabel("Vocabulary Matching Questions"), chapterTitleLabel, backBtn);
        mainPanel.add(headerPanel, BorderLayout.NORTH);

        questionModel = new DefaultListModel<String>();
        questionList = new JList<String>(questionModel);
        questionList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        AppTheme.styleList(questionList);
        questionList.setFont(AppTheme.FONT_RTL);
        questionList.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        questionList.addListSelectionListener(e -> {
            if (!suppressSelection && !e.getValueIsAdjusting()) {
                showSelectedQuestion();
            }
        });
        JScrollPane questionScroll = new JScrollPane(questionList);
        questionScroll.setPreferredSize(new Dimension(220, 360));
        questionScroll.setBorder(BorderFactory.createTitledBorder("Questions"));

        glossaryModel = new DefaultListModel<String>();
        glossaryList = new JList<String>(glossaryModel);
        glossaryList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        AppTheme.styleList(glossaryList);
        glossaryList.setFont(AppTheme.FONT_RTL);
        glossaryList.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        JScrollPane glossaryScroll = new JScrollPane(glossaryList);
        glossaryScroll.setPreferredSize(new Dimension(220, 360));
        glossaryScroll.setBorder(BorderFactory.createTitledBorder("Chapter glossary"));

        promptField = rtlField();
        promptField.setName("matching.prompt");
        leftField = rtlField();
        leftField.setName("matching.left");
        rightField = rtlField();
        rightField.setName("matching.right");
        pairModel = new DefaultListModel<String>();
        pairList = new JList<String>(pairModel);
        pairList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        AppTheme.styleList(pairList);
        pairList.setFont(AppTheme.FONT_RTL);
        pairList.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        pairList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                fillPairFields();
                applyMatchingState();
            }
        });
        JScrollPane pairScroll = new JScrollPane(pairList);
        pairScroll.setBorder(BorderFactory.createTitledBorder("Correct pairs"));

        JPanel sides = new JPanel(new GridLayout(1, 2, 8, 0));
        sides.setOpaque(false);
        sides.add(labeled("Left item", leftField));
        sides.add(labeled("Right item", rightField));
        JPanel pairButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        pairButtons.setOpaque(false);
        addPairButton = AppTheme.primaryButton("Add pair");
        updatePairButton = AppTheme.secondaryButton("Update pair");
        removePairButton = AppTheme.dangerButton("Remove pair");
        pairUpButton = AppTheme.secondaryButton("Pair up");
        pairDownButton = AppTheme.secondaryButton("Pair down");
        useGlossaryButton = AppTheme.secondaryButton("Use glossary term");
        addPairButton.setName("matching.addPair");
        addPairButton.addActionListener(e -> addDraftPair());
        updatePairButton.addActionListener(e -> updateDraftPair());
        removePairButton.addActionListener(e -> removeDraftPair());
        pairUpButton.addActionListener(e -> moveDraftPair(-1));
        pairDownButton.addActionListener(e -> moveDraftPair(1));
        useGlossaryButton.addActionListener(e -> importFromGlossary());
        pairButtons.add(useGlossaryButton);
        pairButtons.add(addPairButton);
        pairButtons.add(updatePairButton);
        pairButtons.add(removePairButton);
        pairButtons.add(pairUpButton);
        pairButtons.add(pairDownButton);

        JPanel editor = new JPanel(new BorderLayout(0, 4));
        editor.setOpaque(false);
        editor.add(sides, BorderLayout.NORTH);
        editor.add(pairButtons, BorderLayout.SOUTH);
        JPanel form = new JPanel(new BorderLayout(0, 8));
        form.setOpaque(false);
        form.add(labeled("Prompt", promptField), BorderLayout.NORTH);
        form.add(pairScroll, BorderLayout.CENTER);
        form.add(editor, BorderLayout.SOUTH);

        JPanel center = new JPanel(new BorderLayout(8, 0));
        center.setOpaque(false);
        center.add(questionScroll, BorderLayout.WEST);
        center.add(form, BorderLayout.CENTER);
        center.add(glossaryScroll, BorderLayout.EAST);
        mainPanel.add(center, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        actions.setOpaque(false);
        newQuestionButton = AppTheme.secondaryButton("New question");
        saveQuestionButton = AppTheme.primaryButton("Save question");
        questionUpButton = AppTheme.secondaryButton("Move question up");
        questionDownButton = AppTheme.secondaryButton("Move question down");
        deleteQuestionButton = AppTheme.dangerButton("Delete question");
        confirmDeleteButton = AppTheme.dangerButton("Confirm delete");
        cancelDeleteButton = AppTheme.secondaryButton("Cancel delete");
        newQuestionButton.addActionListener(e -> clearForm());
        saveQuestionButton.setName("matching.save");
        saveQuestionButton.addActionListener(e -> saveQuestion());
        questionUpButton.addActionListener(e -> moveQuestionUp());
        questionDownButton.addActionListener(e -> moveQuestionDown());
        deleteQuestionButton.addActionListener(e -> deleteQuestion());
        confirmDeleteButton.addActionListener(e -> confirmDelete(true));
        cancelDeleteButton.addActionListener(e -> confirmDelete(false));
        actions.add(newQuestionButton);
        actions.add(saveQuestionButton);
        actions.add(questionUpButton);
        actions.add(questionDownButton);
        actions.add(deleteQuestionButton);
        actions.add(confirmDeleteButton);
        actions.add(cancelDeleteButton);
        messageArea = new JTextArea(3, 40);
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        messageArea.setEditable(false);
        messageArea.setOpaque(false);
        messageArea.setFont(AppTheme.FONT_BODY);
        messageArea.setText(" ");
        JPanel south = new JPanel(new BorderLayout(0, 4));
        south.setOpaque(false);
        south.add(actions, BorderLayout.NORTH);
        south.add(messageArea, BorderLayout.CENTER);
        mainPanel.add(south, BorderLayout.SOUTH);

        if (!GraphicsEnvironment.isHeadless()) {
            frame = AppTheme.frame("Vocabulary Matching Questions - Persian Learning App");
            frame.setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
            frame.setSize(1100, 720);
            frame.setLocationRelativeTo(null);
            frame.setContentPane(mainPanel);
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    goBack();
                }
            });
        }
        questionState.ready();
        applyMatchingState();
    }

    JPanel getContentPanel() { return mainPanel; }

    public void openForChapter(String chapterId, String chapterTitle) {
        this.currentChapterId = chapterId;
        this.currentChapterTitle = chapterTitle;
        if (chapterTitleLabel != null) {
            String title = chapterTitle == null ? chapterId : chapterTitle;
            chapterTitleLabel.setText("Chapter: " + title + "    |    Vocabulary matching");
        }
        clearForm();
        loadGlossary();
        loadQuestions();
        if (frame != null && javax.swing.SwingUtilities.getWindowAncestor(mainPanel) == frame) {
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
        questions.clear();
        if (questionModel != null) {
            suppressSelection = true;
            questionModel.clear();
            suppressSelection = false;
        }
        if (businessFacade == null || currentChapterId == null) {
            return;
        }
        try {
            List<QuestionDTO> found = businessFacade.getMatchingQuestions(currentChapterId);
            if (found == null) {
                return;
            }
            for (int i = 0; i < found.size(); i++) {
                QuestionDTO question = found.get(i);
                questions.add(question);
                if (questionModel != null) {
                    questionModel.addElement(question.getDisplayOrder() + ".  " + question.getPrompt());
                }
            }
        } catch (RuntimeException exception) {
            showFailure(exception);
        }
        syncQuestionState();
    }

    public void saveQuestion() {
        if (businessFacade == null || currentChapterId == null) {
            show("Choose a chapter before saving a question.");
            return;
        }
        try {
            ValidationResult result;
            if (selectedQuestionId == null) {
                result = businessFacade.createMatchingQuestion(currentChapterId, promptField.getText(), draftPairs);
            } else {
                result = businessFacade.updateMatchingQuestion(selectedQuestionId, promptField.getText(), draftPairs);
            }
            if (result != null && result.isValid()) {
                savedForm = formValues();
                show(selectedQuestionId == null ? "Question saved successfully." : "Question updated successfully.");
                loadQuestions();
            } else if (result != null) {
                if ("version".equals(result.getField())) loadQuestions();
                show(result.getMessage());
            }
        } catch (RuntimeException exception) {
            showFailure(exception);
        }
    }

    public void deleteQuestion() {
        if (businessFacade == null || selectedQuestionId == null) {
            show("Select a saved question to delete.");
            return;
        }
        try {
            show(businessFacade.getMatchingDeleteWarning(selectedQuestionId));
            questionState.confirmDelete();
            applyMatchingState();
        } catch (RuntimeException exception) {
            showFailure(exception);
        }
    }

    public void importFromGlossary() {
        if (businessFacade == null || glossaryList == null) {
            return;
        }
        int index = glossaryList.getSelectedIndex();
        if (index < 0 || index >= glossaryEntries.size()) {
            show("Select a glossary term. It is copied into the pairs and the glossary is not changed.");
            return;
        }
        try {
            MatchingPair pair = businessFacade.pairFromGlossary(currentChapterId, glossaryEntries.get(index).getEntryId());
            draftPairs.add(pair);
            showPairs();
            show("Glossary term added as a pair. Save the question when the pairs are ready. The glossary was not changed.");
        } catch (RuntimeException exception) {
            showFailure(exception);
        }
    }

    public void moveQuestionUp() {
        moveQuestion(true);
    }

    public void moveQuestionDown() {
        moveQuestion(false);
    }

    private java.util.List<String> savedForm;

    boolean hasUnsavedChanges() {
        return savedForm != null && (!savedForm.equals(formValues()) || hasPendingPair());
    }

    private java.util.List<String> formValues() {
        java.util.List<String> values = new java.util.ArrayList<>();
        values.add(promptField.getText());
        for (MatchingPair pair : draftPairs) {
            values.add(pair.getLeftItem());
            values.add(pair.getRightItem());
            values.add(pair.getGlossaryEntryId());
        }
        return values;
    }

    private boolean hasPendingPair() {
        int index = pairList.getSelectedIndex();
        MatchingPair selected = index < 0 ? null : draftPairs.get(index);
        return !leftField.getText().equals(selected == null ? "" : selected.getLeftItem())
                || !rightField.getText().equals(selected == null ? "" : selected.getRightItem());
    }

    public void clearForm() {
        selectedQuestionId = null;
        draftPairs.clear();
        if (promptField != null) {
            promptField.setText("");
        }
        if (leftField != null) {
            leftField.setText("");
        }
        if (rightField != null) {
            rightField.setText("");
        }
        if (questionList != null) {
            suppressSelection = true;
            questionList.clearSelection();
            suppressSelection = false;
        }
        showPairs();
        savedForm = formValues();
        questionState.ready();
        applyMatchingState();
    }

    private void confirmDelete(boolean confirmed) {
        if (businessFacade == null || selectedQuestionId == null) {
            show("Select a saved question to delete.");
            return;
        }
        String id = selectedQuestionId;
        try {
            ValidationResult result = businessFacade.deleteMatchingQuestion(id, confirmed);
            if (result != null && result.isValid()) {
                show("Question deleted successfully.");
                clearForm();
                loadQuestions();
            } else if (result != null) {
                if ("version".equals(result.getField())) loadQuestions();
                show(result.getMessage());
            }
        } catch (RuntimeException exception) {
            showFailure(exception);
        }
        if (selectedQuestionId != null) {
            syncQuestionState();
        }
    }

    private void moveQuestion(boolean moveUp) {
        if (businessFacade == null || currentChapterId == null || selectedQuestionId == null) {
            show("Select a saved question, then move it.");
            return;
        }
        try {
            ValidationResult result = businessFacade.reorderMatchingQuestion(currentChapterId, selectedQuestionId, moveUp);
            if (result != null && result.isValid()) {
                show("Question order saved successfully.");
                loadQuestions();
            } else if (result != null) {
                if ("version".equals(result.getField())) loadQuestions();
                show(result.getMessage());
            }
        } catch (RuntimeException exception) {
            showFailure(exception);
        }
    }

    private void showSelectedQuestion() {
        int index = questionList.getSelectedIndex();
        if (businessFacade == null || index < 0 || index >= questions.size()) {
            selectedQuestionId = null;
            questionState.ready();
            applyMatchingState();
            return;
        }
        try {
            VocabularyMatchingQuestion question = businessFacade.getMatchingQuestion(questions.get(index).getQuestionId());
            selectedQuestionId = question.getQuestionId();
            promptField.setText(question.getPrompt() == null ? "" : question.getPrompt());
            draftPairs.clear();
            if (question.getPairs() != null) {
                draftPairs.addAll(question.getPairs());
            }
            leftField.setText("");
            rightField.setText("");
            questionState.select(index, questions.size());
            showPairs();
            savedForm = formValues();
            applyMatchingState();
        } catch (RuntimeException exception) {
            suppressSelection = true;
            try {
                questionList.clearSelection();
                for (int i = 0; i < questions.size(); i++) {
                    if (questions.get(i).getQuestionId().equals(selectedQuestionId)) {
                        questionList.setSelectedIndex(i);
                        break;
                    }
                }
            } finally {
                suppressSelection = false;
            }
            showFailure(exception);
        }
    }

    private void addDraftPair() {
        String left = leftField.getText();
        String right = rightField.getText();
        if (left == null || left.trim().isEmpty() || right == null || right.trim().isEmpty()) {
            show("Both sides of the pair are required. Fill the left and right boxes, then click Add pair.");
            return;
        }
        draftPairs.add(new MatchingPair(null, selectedQuestionId, left, right, draftPairs.size() + 1));
        leftField.setText("");
        rightField.setText("");
        showPairs();
        show("Pair added. Click Save question when the question is ready.");
    }

    private void updateDraftPair() {
        int index = pairList.getSelectedIndex();
        if (index < 0 || index >= draftPairs.size()) {
            show("Select a pair, change the two sides, then click Update pair.");
            return;
        }
        String left = leftField.getText();
        String right = rightField.getText();
        if (left == null || left.trim().isEmpty() || right == null || right.trim().isEmpty()) {
            show("Both sides of the pair are required.");
            return;
        }
        draftPairs.get(index).setLeftItem(left);
        draftPairs.get(index).setRightItem(right);
        showPairs();
        pairList.setSelectedIndex(index);
        show("Pair updated. Click Save question to keep the change.");
    }

    private void removeDraftPair() {
        int index = pairList.getSelectedIndex();
        if (index < 0 || index >= draftPairs.size()) {
            show("Select the pair you want to remove.");
            return;
        }
        MatchingPair pair = draftPairs.get(index);
        if (frame != null) {
            int choice = JOptionPane.showConfirmDialog(mainPanel,
                    "Remove this pair?\n" + pair.getLeftItem() + " = " + pair.getRightItem()
                            + "\nIt is removed from the saved question only after you click Save question.",
                    "Remove pair", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) {
                show("Pair was not removed.");
                return;
            }
        }
        draftPairs.remove(index);
        showPairs();
        show("Pair removed from this draft. Click Save question to keep the change.");
    }

    private void moveDraftPair(int direction) {
        int index = pairList.getSelectedIndex();
        int target = index + direction;
        if (index < 0 || target < 0 || target >= draftPairs.size()) {
            return;
        }
        MatchingPair moved = draftPairs.remove(index);
        draftPairs.add(target, moved);
        showPairs();
        pairList.setSelectedIndex(target);
    }

    private void showPairs() {
        if (pairModel == null) {
            return;
        }
        pairModel.clear();
        for (int i = 0; i < draftPairs.size(); i++) {
            MatchingPair pair = draftPairs.get(i);
            pair.setOrderIndex(i + 1);
            pairModel.addElement((i + 1) + ".  " + pair.getLeftItem() + "  =  " + pair.getRightItem());
        }
        applyMatchingState();
    }

    private void syncQuestionState() {
        int index = -1;
        if (selectedQuestionId != null) {
            for (int i = 0; i < questions.size(); i++) {
                if (selectedQuestionId.equals(questions.get(i).getQuestionId())) {
                    index = i;
                    break;
                }
            }
        }
        if (index >= 0) {
            questionState.select(index, questions.size());
            if (questionList != null) {
                suppressSelection = true;
                questionList.setSelectedIndex(index);
                suppressSelection = false;
            }
        } else {
            questionState.ready();
        }
        applyMatchingState();
    }

    private void applyMatchingState() {
        int pairIndex = pairList == null ? -1 : pairList.getSelectedIndex();
        questionState.child(pairIndex, draftPairs.size());
        if (questionList != null) {
            questionList.setEnabled(questionState.listEnabled());
        }
        if (addPairButton == null) {
            return;
        }
        addPairButton.setEnabled(questionState.canAddChild());
        updatePairButton.setEnabled(questionState.canUpdateChild());
        removePairButton.setEnabled(questionState.canRemoveChild());
        pairUpButton.setEnabled(questionState.canMoveChildUp());
        pairDownButton.setEnabled(questionState.canMoveChildDown());
        useGlossaryButton.setEnabled(questionState.canUseGlossary());
        newQuestionButton.setEnabled(questionState.canCreate());
        saveQuestionButton.setEnabled(questionState.canWrite());
        questionUpButton.setEnabled(questionState.canMoveUp());
        questionDownButton.setEnabled(questionState.canMoveDown());
        deleteQuestionButton.setEnabled(questionState.canDelete());
        confirmDeleteButton.setEnabled(questionState.canConfirm());
        cancelDeleteButton.setEnabled(questionState.canCancel());
    }

    private void fillPairFields() {
        int index = pairList.getSelectedIndex();
        if (index >= 0 && index < draftPairs.size()) {
            leftField.setText(draftPairs.get(index).getLeftItem());
            rightField.setText(draftPairs.get(index).getRightItem());
        }
    }

    private void loadGlossary() {
        glossaryEntries.clear();
        if (glossaryModel != null) {
            glossaryModel.clear();
        }
        if (businessFacade == null || currentChapterId == null) {
            return;
        }
        List<GlossaryEntry> entries = businessFacade.getGlossaryEntries(currentChapterId);
        if (entries == null) {
            return;
        }
        for (int i = 0; i < entries.size(); i++) {
            GlossaryEntry entry = entries.get(i);
            glossaryEntries.add(entry);
            if (glossaryModel != null) {
                glossaryModel.addElement(entry.getPersianWord() + "  =  " + entry.getUrduMeaning());
            }
        }
    }

    private void showFailure(RuntimeException exception) {
        if (exception instanceof BlankPromptException
                || exception instanceof InsufficientPairsException
                || exception instanceof IncompletePairException
                || exception instanceof DuplicatePairException
                || exception instanceof ConflictingPairException
                || exception instanceof ChapterNotFoundException
                || exception instanceof QuestionNotFoundException
                || exception instanceof DeletionNotConfirmedException
                || exception instanceof InvalidDisplayOrderException
                || exception instanceof StorageFailureException) {
            show(exception.getMessage());
            return;
        }
        throw exception;
    }

    private void show(String message) {
        if (messageArea != null) {
            messageArea.setText(message == null ? " " : message);
            messageArea.setForeground(new Color(0x1E1512));
        }
    }

    private JTextField rtlField() {
        JTextField field = AppTheme.styledTextField();
        field.setFont(AppTheme.FONT_RTL);
        field.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        return field;
    }

    private JPanel labeled(String caption, JTextField field) {
        JPanel panel = new JPanel(new BorderLayout(6, 0));
        panel.setOpaque(false);
        panel.add(AppTheme.captionLabel(caption), BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    private void goBack() {
        if (frame != null) {
            frame.setVisible(false);
        }
        if (onBack != null) {
            onBack.run();
        }
    }

    @Override
    public void update(Observable subject) {
        javax.swing.SwingUtilities.invokeLater(() -> { if (currentChapterId != null) { loadQuestions(); } });
    }
}
