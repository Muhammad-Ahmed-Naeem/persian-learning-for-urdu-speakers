package com.persianlearning.presentation.view;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import java.util.ArrayList;
import java.util.List;

import com.persianlearning.business.facade.ExerciseAuthoringFacade;
import com.persianlearning.business.state.ScreenContext;
import com.persianlearning.business.validation.TextNormalizer;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dto.AlternativePersianTyping;
import com.persianlearning.dto.PersianTypingQuestion;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;


public class PersianTypingView implements Observer {

    private ExerciseAuthoringFacade businessFacade;
    private JFrame frame;
    private JPanel mainPanel;
    private JLabel chapterTitleLabel;

    private String currentChapterId;
    private String currentChapterTitle;
    private Runnable onBack;

    // UI Components
    private JTable questionsTable;
    private DefaultTableModel questionsModel;

    private JTextField promptField;
    private JTextField modelAnswerField;

    private JTable alternativesTable;
    private DefaultTableModel alternativesModel;
    private JTextField newAltField;

    private JButton btnAddAlt;
    private JButton btnRemoveAlt;
    private JButton btnAltUp;
    private JButton btnAltDown;

    private JButton btnSave;
    private JButton btnDelete;
    private JButton btnClear;
    private JButton btnQuestionUp;
    private JButton btnQuestionDown;

    private JLabel statusLabel;
    private String editingQuestionId;
    private final ScreenContext screenState = new ScreenContext();

    public PersianTypingView() {
        initUI();
    }

    public void setBusinessFacade(ExerciseAuthoringFacade businessFacade) {
        this.businessFacade = businessFacade;
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    private void initUI() {
        mainPanel = new JPanel(new BorderLayout(0, 10));
        mainPanel.setBackground(AppTheme.BG_PAGE);
        mainPanel.setBorder(AppTheme.cardPadding());

        // Header bar with back button
        JButton backBtn = AppTheme.backButton();
        backBtn.addActionListener(e -> goBack());
        chapterTitleLabel = AppTheme.captionLabel("No chapter selected");
        JPanel headerPanel = AppTheme.adminHeader(AppTheme.headingLabel("Persian Typing Questions (سوالات تایپ فارسی)"), chapterTitleLabel, backBtn);
        mainPanel.add(headerPanel, BorderLayout.NORTH);

        // Center split pane: left list, right editor
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setResizeWeight(0.42);
        splitPane.setOpaque(false);
        splitPane.setBorder(null);

        // Left question list panel
        JPanel leftPanel = new JPanel(new BorderLayout(0, 8));
        leftPanel.setOpaque(false);
        leftPanel.setBorder(BorderFactory.createCompoundBorder(
                AppTheme.panelBorder(),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));

        JLabel listHeader = AppTheme.subheadingLabel("Chapter Persian-Typing Questions");
        leftPanel.add(listHeader, BorderLayout.NORTH);

        questionsModel = new DefaultTableModel(new String[]{"ID", "Order", "Prompt", "Model Answer", "Alts"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        questionsTable = new JTable(questionsModel);
        questionsTable.setFont(AppTheme.FONT_RTL);
        questionsTable.setRowHeight(Math.max(24, questionsTable.getFontMetrics(questionsTable.getFont()).getHeight() + 8));
        questionsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        questionsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onQuestionSelected();
            }
        });

        questionsTable.getColumnModel().getColumn(0).setMinWidth(0);
        questionsTable.getColumnModel().getColumn(0).setMaxWidth(0);
        questionsTable.getColumnModel().getColumn(0).setPreferredWidth(0);
        questionsTable.getColumnModel().getColumn(1).setPreferredWidth(45);
        questionsTable.getColumnModel().getColumn(2).setPreferredWidth(130);
        questionsTable.getColumnModel().getColumn(3).setPreferredWidth(130);
        questionsTable.getColumnModel().getColumn(4).setPreferredWidth(45);

        JScrollPane tableScroll = new JScrollPane(questionsTable,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        AppTheme.styleScrollPane(tableScroll);
        leftPanel.add(tableScroll, BorderLayout.CENTER);

        JPanel leftButtonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        leftButtonPanel.setOpaque(false);

        btnQuestionUp = AppTheme.secondaryButton("▲ Up");
        btnQuestionUp.addActionListener(e -> moveQuestionUp());

        btnQuestionDown = AppTheme.secondaryButton("▼ Down");
        btnQuestionDown.addActionListener(e -> moveQuestionDown());

        btnDelete = AppTheme.dangerButton("Delete");
        btnDelete.addActionListener(e -> deleteQuestion());

        leftButtonPanel.add(btnQuestionUp);
        leftButtonPanel.add(btnQuestionDown);
        leftButtonPanel.add(btnDelete);
        leftPanel.add(leftButtonPanel, BorderLayout.SOUTH);

        // Right question editor panel
        JPanel rightPanel = new JPanel(new BorderLayout(0, 10));
        rightPanel.setOpaque(false);
        rightPanel.setBorder(BorderFactory.createCompoundBorder(
                AppTheme.panelBorder(),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)
        ));

        JPanel formFields = new JPanel();
        formFields.setLayout(new BoxLayout(formFields, BoxLayout.Y_AXIS));
        formFields.setOpaque(false);

        JLabel formHeader = AppTheme.subheadingLabel("Question Editor (تدوین سوال)");
        formHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
        formFields.add(formHeader);
        formFields.add(Box.createVerticalStrut(8));

        JLabel lblPrompt = new JLabel("Prompt (ہدایت / سوال):");
        lblPrompt.setFont(AppTheme.FONT_BODY);
        lblPrompt.setAlignmentX(Component.LEFT_ALIGNMENT);
        promptField = new JTextField();
        promptField.setName("typing.prompt");
        promptField.setFont(AppTheme.FONT_RTL);
        promptField.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        promptField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        promptField.setAlignmentX(Component.LEFT_ALIGNMENT);
        formFields.add(lblPrompt);
        formFields.add(promptField);
        formFields.add(Box.createVerticalStrut(8));

        JLabel lblModel = new JLabel("Model Persian Answer (جواب نمونہ فارسی):");
        lblModel.setFont(AppTheme.FONT_BODY);
        lblModel.setAlignmentX(Component.LEFT_ALIGNMENT);
        modelAnswerField = new JTextField();
        modelAnswerField.setName("typing.model");
        modelAnswerField.setFont(AppTheme.FONT_RTL);
        modelAnswerField.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        modelAnswerField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        modelAnswerField.setAlignmentX(Component.LEFT_ALIGNMENT);
        formFields.add(lblModel);
        formFields.add(modelAnswerField);
        formFields.add(Box.createVerticalStrut(12));

        JLabel lblAlts = AppTheme.subheadingLabel("Accepted Alternative Answers (متبادل قابل قبول جوابات)");
        lblAlts.setAlignmentX(Component.LEFT_ALIGNMENT);
        formFields.add(lblAlts);
        formFields.add(Box.createVerticalStrut(4));

        alternativesModel = new DefaultTableModel(new String[]{"Order", "Alternative Persian Text"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        alternativesTable = new JTable(alternativesModel);
        alternativesTable.setFont(AppTheme.FONT_RTL);
        alternativesTable.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        alternativesTable.setRowHeight(Math.max(24, alternativesTable.getFontMetrics(alternativesTable.getFont()).getHeight() + 8));
        alternativesTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                applyScreenState();
            }
        });
        alternativesTable.getColumnModel().getColumn(0).setMaxWidth(60);
        JScrollPane altsScroll = new JScrollPane(alternativesTable,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        AppTheme.styleScrollPane(altsScroll);
        altsScroll.setPreferredSize(new Dimension(380, 74));
        altsScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        formFields.add(altsScroll);
        formFields.add(Box.createVerticalStrut(6));

        JPanel addAltPanel = new JPanel(new BorderLayout(6, 0));
        addAltPanel.setOpaque(false);
        addAltPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        addAltPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        newAltField = new JTextField();
        newAltField.setName("typing.alternative");
        newAltField.setFont(AppTheme.FONT_RTL);
        newAltField.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

        btnAddAlt = AppTheme.secondaryButton("+ Add Alternative");
        btnAddAlt.setName("typing.addAlternative");
        btnAddAlt.addActionListener(e -> addAlternativeFromField());

        addAltPanel.add(newAltField, BorderLayout.CENTER);
        addAltPanel.add(btnAddAlt, BorderLayout.EAST);
        formFields.add(addAltPanel);
        formFields.add(Box.createVerticalStrut(6));

        JPanel altControlsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        altControlsPanel.setOpaque(false);
        altControlsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        btnRemoveAlt = AppTheme.secondaryButton("Remove Alternative");
        btnRemoveAlt.addActionListener(e -> {
            int row = alternativesTable.getSelectedRow();
            if (row >= 0) {
                removeAlternative(row);
            }
        });

        btnAltUp = AppTheme.secondaryButton("▲ Move Up");
        btnAltUp.addActionListener(e -> {
            int row = alternativesTable.getSelectedRow();
            if (row > 0) {
                moveAlternativeUp(row);
            }
        });

        btnAltDown = AppTheme.secondaryButton("▼ Move Down");
        btnAltDown.addActionListener(e -> {
            int row = alternativesTable.getSelectedRow();
            if (row >= 0 && row < alternativesModel.getRowCount() - 1) {
                moveAlternativeDown(row);
            }
        });

        altControlsPanel.add(btnRemoveAlt);
        altControlsPanel.add(btnAltUp);
        altControlsPanel.add(btnAltDown);
        formFields.add(altControlsPanel);

        rightPanel.add(formFields, BorderLayout.CENTER);

        JPanel rightBottomPanel = new JPanel(new BorderLayout());
        rightBottomPanel.setOpaque(false);

        JPanel actionButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        actionButtons.setOpaque(false);

        btnClear = AppTheme.secondaryButton("Clear Form");
        btnClear.addActionListener(e -> clearForm());

        btnSave = AppTheme.primaryButton("Save Question");
        btnSave.setName("typing.save");
        btnSave.addActionListener(e -> saveQuestion());

        actionButtons.add(btnClear);
        actionButtons.add(btnSave);

        statusLabel = AppTheme.captionLabel("Ready");
        rightBottomPanel.add(statusLabel, BorderLayout.WEST);
        rightBottomPanel.add(actionButtons, BorderLayout.EAST);
        rightPanel.add(rightBottomPanel, BorderLayout.SOUTH);

        splitPane.setLeftComponent(leftPanel);
        splitPane.setRightComponent(rightPanel);
        mainPanel.add(splitPane, BorderLayout.CENTER);

        if (!GraphicsEnvironment.isHeadless()) {
            frame = new JFrame("Manage Persian-Typing Questions - Persian Learning App");
            frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            frame.setSize(960, 620);
            frame.setLocationRelativeTo(null);
            frame.setContentPane(mainPanel);
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    goBack();
                }
            });
        }
        screenState.ready();
        applyScreenState();
    }

    JPanel getContentPanel() { return mainPanel; }

    public void openForChapter(String chapterId, String chapterTitle) {
        if (!java.util.Objects.equals(currentChapterId, chapterId)) {
            questionsModel.setRowCount(0);
        }
        this.currentChapterId = chapterId;
        this.currentChapterTitle = chapterTitle;
        if (chapterTitleLabel != null) {
            String title = "No chapter selected";
            if (chapterTitle != null) {
                title = chapterTitle;
            }
            chapterTitleLabel.setText("Chapter: " + title);
        }
        clearForm();
        loadQuestions();
        if (frame != null && javax.swing.SwingUtilities.getWindowAncestor(mainPanel) == frame) {
            frame.setVisible(true);
        }
    }

    public void setVisible(boolean visible) {
        if (frame != null) {
            frame.setVisible(visible);
        }
    }

    // loading questions into JTable from facade..
    public void loadQuestions() {
        refreshQuestions();
    }

    private boolean refreshQuestions() {
        if (questionsModel == null || currentChapterId == null || businessFacade == null) return false;
        List<QuestionDTO> questions;
        try {
            questions = businessFacade.getPersianTypingQuestions(currentChapterId);
        } catch (RuntimeException failure) {
            showError("Could not refresh questions. Any displayed rows may be out of date. " + failure.getMessage());
            return false;
        }
        questionsModel.setRowCount(0);
        if (questions != null) {
            for (QuestionDTO q : questions) {
                int altsCount = 0;
                if (q.getAlternativePersianTypings() != null) {
                    altsCount = q.getAlternativePersianTypings().size();
                }
                questionsModel.addRow(new Object[]{
                        q.getQuestionId(),
                        q.getDisplayOrder(),
                        q.getPrompt(),
                        q.getModelAnswer(),
                        altsCount
                });
            }
        }
        restoreSelection();
        return true;
    }

    private void restoreSelection() {
        if (editingQuestionId == null || questionsModel == null) {
            screenState.ready();
            applyScreenState();
            return;
        }
        for (int i = 0; i < questionsModel.getRowCount(); i++) {
            if (editingQuestionId.equals(questionsModel.getValueAt(i, 0))) {
                questionsTable.setRowSelectionInterval(i, i);
                return;
            }
        }
        screenState.ready();
        applyScreenState();
    }

    // UC-09: update button states using Noor state pattern ScreenContext
    private void refreshAfterConflict() {
        restoringDraftSelection = true;
        try {
            if (refreshQuestions()) {
                int row = questionsTable.getSelectedRow();
                if (row >= 0) screenState.select(row, questionsModel.getRowCount());
                applyScreenState();
            }
        } finally {
            restoringDraftSelection = false;
        }
    }

    private void applyScreenState() {
        int altRow = -1;
        if (alternativesTable != null) {
            altRow = alternativesTable.getSelectedRow();
        }
        int altCount = 0;
        if (alternativesModel != null) {
            altCount = alternativesModel.getRowCount();
        }
        screenState.child(altRow, altCount);

        if (questionsTable != null) {
            questionsTable.setEnabled(screenState.listEnabled());
        }
        if (btnSave == null) {
            return;
        }
        btnQuestionUp.setEnabled(screenState.canMoveUp());
        btnQuestionDown.setEnabled(screenState.canMoveDown());
        btnDelete.setEnabled(screenState.canDelete());
        btnSave.setEnabled(screenState.canWrite());
        btnClear.setEnabled(screenState.canClear());
        btnAddAlt.setEnabled(screenState.canAddChild());
        btnRemoveAlt.setEnabled(screenState.canUpdateChild());
        btnAltUp.setEnabled(screenState.canMoveChildUp());
        btnAltDown.setEnabled(screenState.canMoveChildDown());
    }

    // row selection
    private boolean restoringDraftSelection;

    private void onQuestionSelected() {
        if (restoringDraftSelection) return;
        int row = -1;
        if (questionsTable != null) {
            row = questionsTable.getSelectedRow();
        }
        if (row < 0 || row >= questionsModel.getRowCount()) {
            screenState.ready();
            applyScreenState();
            return;
        }
        String qId = (String) questionsModel.getValueAt(row, 0);
        if (businessFacade == null) return;
        com.persianlearning.dto.PersianTypingQuestion q;
        try {
            q = businessFacade.getPersianTypingQuestion(qId);
            if (q == null) throw new IllegalStateException("This question is no longer available.");
        } catch (RuntimeException failure) {
            restoringDraftSelection = true;
            try {
                questionsTable.clearSelection();
                restoreSelection();
            } finally {
                restoringDraftSelection = false;
            }
            showError("Could not open the question. " + failure.getMessage());
            return;
        }
        editingQuestionId = qId;
        screenState.select(row, questionsModel.getRowCount());
        promptField.setText(q.getPrompt());
        modelAnswerField.setText(q.getModelAnswer());

        alternativesModel.setRowCount(0);
        List<AlternativePersianTyping> alts = q.getAlternatives();
        if (alts != null) {
            for (AlternativePersianTyping a : alts) {
                alternativesModel.addRow(new Object[]{
                        a.getOrderIndex() + 1,
                        a.getAlternativeText()
                });
            }
        }
        newAltField.setText("");
        savedForm = formValues();
        if (statusLabel != null) {
            statusLabel.setText("Editing Question #" + q.getDisplayOrder());
        }
        applyScreenState();
    }

  
    public void addAlternativeFromField() {
        String text = null;
        if (newAltField != null) {
            text = newAltField.getText();
        }
        if (text == null || text.trim().isEmpty()) {
            showError("Alternative answer cannot be blank.");
            return;
        }
        boolean added = addAlternative(text.trim());
        if (added && newAltField != null) {
            newAltField.setText("");
        }
    }

    public boolean addAlternative(String alternativeText) {
        if (alternativesModel == null || alternativeText == null) {
            return false;
        }
        String trimmed = alternativeText.trim();
        if (trimmed.isEmpty()) {
            showError("Alternative answer cannot be blank.");
            return false;
        }

        String normalized = TextNormalizer.normalize(trimmed);
        if (normalized.isEmpty()) {
            showError("Alternative answer contains only ignorable characters.");
            return false;
        }

        if (modelAnswerField != null) {
            String model = modelAnswerField.getText();
            if (model != null && !model.trim().isEmpty()) {
                String normalizedModel = TextNormalizer.normalize(model.trim());
                if (normalized.equals(normalizedModel)) {
                    showError("Alternative answer \"" + trimmed + "\" is equivalent to the model Persian answer.");
                    return false;
                }
            }
        }

        for (int i = 0; i < alternativesModel.getRowCount(); i++) {
            String existing = (String) alternativesModel.getValueAt(i, 1);
            if (existing != null) {
                String normalizedExisting = TextNormalizer.normalize(existing.trim());
                if (normalized.equals(normalizedExisting)) {
                    showError("Duplicate alternative answer found: \"" + trimmed + "\".");
                    return false;
                }
            }
        }

        int nextOrder = alternativesModel.getRowCount() + 1;
        alternativesModel.addRow(new Object[]{nextOrder, trimmed});
        applyScreenState();
        return true;
    }

    public void removeAlternative(int row) {
        if (alternativesModel != null && row >= 0 && row < alternativesModel.getRowCount()) {
            alternativesModel.removeRow(row);
            renumberAlternatives();
            applyScreenState();
        }
    }

    public void moveAlternativeUp(int row) {
        if (alternativesModel != null && row > 0 && row < alternativesModel.getRowCount()) {
            Object text1 = alternativesModel.getValueAt(row, 1);
            Object text2 = alternativesModel.getValueAt(row - 1, 1);

            alternativesModel.setValueAt(text1, row - 1, 1);
            alternativesModel.setValueAt(text2, row, 1);
            alternativesTable.setRowSelectionInterval(row - 1, row - 1);
            renumberAlternatives();
        }
    }

    public void moveAlternativeDown(int row) {
        if (alternativesModel != null && row >= 0 && row < alternativesModel.getRowCount() - 1) {
            Object text1 = alternativesModel.getValueAt(row, 1);
            Object text2 = alternativesModel.getValueAt(row + 1, 1);

            alternativesModel.setValueAt(text2, row, 1);
            alternativesModel.setValueAt(text1, row + 1, 1);
            alternativesTable.setRowSelectionInterval(row + 1, row + 1);
            renumberAlternatives();
        }
    }

    private void renumberAlternatives() {
        if (alternativesModel != null) {
            for (int i = 0; i < alternativesModel.getRowCount(); i++) {
                alternativesModel.setValueAt(i + 1, i, 0);
            }
        }
    }

    
    public void saveQuestion() {
        if (currentChapterId == null) {
            showError("No active chapter selected.");
            return;
        }

        String prompt = "";
        if (promptField != null) {
            prompt = promptField.getText();
        }
        String modelAnswer = "";
        if (modelAnswerField != null) {
            modelAnswer = modelAnswerField.getText();
        }

        List<AlternativePersianTyping> alts = new ArrayList<>();
        if (alternativesModel != null) {
            for (int i = 0; i < alternativesModel.getRowCount(); i++) {
                String text = (String) alternativesModel.getValueAt(i, 1);
                alts.add(new AlternativePersianTyping(null, editingQuestionId, text, i));
            }
        }

        ValidationResult result;
        try {
            if (editingQuestionId == null) {
                result = businessFacade.createPersianTypingQuestion(currentChapterId, prompt, modelAnswer, alts);
            } else {
                result = businessFacade.updatePersianTypingQuestion(editingQuestionId, prompt, modelAnswer, alts);
            }
        } catch (RuntimeException failure) {
            showError(failure.getMessage());
            return;
        }

        if (result.isValid()) {
            if (statusLabel != null) {
                statusLabel.setText("Question saved successfully.");
            }
            clearForm();
            loadQuestions();
        } else {
            if ("version".equals(result.getField())) refreshAfterConflict();
            showError(result.getMessage());
        }
    }

  
    public void deleteQuestion() {
        int row = -1;
        if (questionsTable != null) {
            row = questionsTable.getSelectedRow();
        }
        if (row < 0 || row >= questionsModel.getRowCount()) {
            showError("Please select a question from the list to delete.");
            return;
        }

        String qId = (String) questionsModel.getValueAt(row, 0);
        if (businessFacade == null) return;
        String warning;
        try {
            warning = businessFacade.getPersianTypingDeleteWarning(qId);
        } catch (RuntimeException failure) {
            showError("Could not verify the deletion. " + failure.getMessage());
            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                frame,
                warning,
                "Confirm Question Deletion",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        if (choice == JOptionPane.YES_OPTION) {
            ValidationResult res;
            try {
                res = businessFacade.deletePersianTypingQuestion(qId, true);
            } catch (RuntimeException failure) {
                showError(failure.getMessage());
                return;
            }
            if (res.isValid()) {
                clearForm();
                if (refreshQuestions() && statusLabel != null) {
                    statusLabel.setText("Question deleted successfully.");
                }
            } else {
                if ("version".equals(res.getField())) refreshAfterConflict();
                showError(res.getMessage());
            }
        }
    }

    // UC-09: move question up in chapter order
    public void moveQuestionUp() {
        int row = -1;
        if (questionsTable != null) {
            row = questionsTable.getSelectedRow();
        }
        if (row <= 0 || row >= questionsModel.getRowCount()) {
            return;
        }

        String qId = (String) questionsModel.getValueAt(row, 0);
        if (businessFacade != null) {
            try {
                if (businessFacade.movePersianTypingQuestionUp(currentChapterId, qId)) {
                    editingQuestionId = qId;
                    refreshQuestions();
                }
            } catch (com.persianlearning.contract.ConcurrencyConflictException conflict) {
                refreshAfterConflict();
                showError(conflict.getMessage());
            } catch (RuntimeException failure) {
                showError(failure.getMessage());
            }
        }
    }


    public void moveQuestionDown() {
        int row = -1;
        if (questionsTable != null) {
            row = questionsTable.getSelectedRow();
        }
        if (row < 0 || row >= questionsModel.getRowCount() - 1) {
            return;
        }

        String qId = (String) questionsModel.getValueAt(row, 0);
        if (businessFacade != null) {
            try {
                if (businessFacade.movePersianTypingQuestionDown(currentChapterId, qId)) {
                    editingQuestionId = qId;
                    refreshQuestions();
                }
            } catch (com.persianlearning.contract.ConcurrencyConflictException conflict) {
                refreshAfterConflict();
                showError(conflict.getMessage());
            } catch (RuntimeException failure) {
                showError(failure.getMessage());
            }
        }
    }

    private void showError(String message) {
        if (!GraphicsEnvironment.isHeadless()) {
            JOptionPane.showMessageDialog(mainPanel, message, "Question editor", JOptionPane.ERROR_MESSAGE);
        }
        if (statusLabel != null) {
            statusLabel.setText("Error: " + message);
        }
    }

    private java.util.List<String> savedForm;

    boolean hasUnsavedChanges() {
        return savedForm != null && (!savedForm.equals(formValues()) || !newAltField.getText().isEmpty());
    }

    private java.util.List<String> formValues() {
        java.util.List<String> values = new java.util.ArrayList<>();
        values.add(promptField.getText());
        values.add(modelAnswerField.getText());
        for (int i = 0; i < alternativesModel.getRowCount(); i++) {
            values.add((String) alternativesModel.getValueAt(i, 1));
        }
        return values;
    }

    public void clearForm() {
        editingQuestionId = null;
        if (promptField != null) {
            promptField.setText("");
        }
        if (modelAnswerField != null) {
            modelAnswerField.setText("");
        }
        if (newAltField != null) {
            newAltField.setText("");
        }
        if (alternativesModel != null) {
            alternativesModel.setRowCount(0);
        }
        if (questionsTable != null) {
            questionsTable.clearSelection();
        }
        if (statusLabel != null) {
            statusLabel.setText("Ready");
        }
        screenState.ready();
        savedForm = formValues();
        applyScreenState();
    }

    private void goBack() {
        if (frame != null) {
            frame.setVisible(false);
        }
        if (onBack != null) {
            onBack.run();
        }
    }


    public JTextField getPromptField() { return promptField; }
    public JTextField getModelAnswerField() { return modelAnswerField; }
    public JTextField getNewAltField() { return newAltField; }
    public JTable getQuestionsTable() { return questionsTable; }
    public DefaultTableModel getQuestionsModel() { return questionsModel; }
    public JTable getAlternativesTable() { return alternativesTable; }
    public DefaultTableModel getAlternativesModel() { return alternativesModel; }
    public JLabel getStatusLabel() { return statusLabel; }
    public String getEditingQuestionId() { return editingQuestionId; }

    @Override
    public void update(Observable subject) {
        javax.swing.SwingUtilities.invokeLater(() -> {
            if (currentChapterId != null) {
                loadQuestions();
            }
        });
    }
}
