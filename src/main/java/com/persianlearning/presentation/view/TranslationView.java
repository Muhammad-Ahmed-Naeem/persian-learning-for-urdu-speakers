package com.persianlearning.presentation.view;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import com.persianlearning.business.facade.ExerciseAuthoringFacade;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dto.AlternativeAnswerDTO;
import com.persianlearning.dto.AlternativeTranslation;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// UC-08 View - Translation Questions (Member 4)
public class TranslationView implements Observer {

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
    private JTextField sourceTextField;
    private JTextField modelTranslationField;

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
    private String editingQuestionId = null;
    private final com.persianlearning.business.state.ScreenContext translationState =
            new com.persianlearning.business.state.ScreenContext();

    public TranslationView() {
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

        // 1. Header bar with back button
        JButton backBtn = AppTheme.backButton();
        backBtn.addActionListener(e -> goBack());
        chapterTitleLabel = AppTheme.captionLabel("No chapter selected");
        JPanel headerPanel = AppTheme.adminHeader(AppTheme.headingLabel("Translation Questions (سوالات ترجمه)"), chapterTitleLabel, backBtn);
        mainPanel.add(headerPanel, BorderLayout.NORTH);

        // 2. Center Content Split Pane: Left = Question List, Right = Question Editor
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setResizeWeight(0.42);
        splitPane.setOpaque(false);
        splitPane.setBorder(null);

        // Left: Question list panel
        JPanel leftPanel = new JPanel(new BorderLayout(0, 8));
        leftPanel.setOpaque(false);
        leftPanel.setBorder(BorderFactory.createCompoundBorder(
                AppTheme.panelBorder(),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));

        JLabel listHeader = AppTheme.subheadingLabel("Chapter Translation Questions");
        leftPanel.add(listHeader, BorderLayout.NORTH);

        questionsModel = new DefaultTableModel(new String[]{"ID", "Order", "Prompt", "Source", "Model", "Alts"}, 0) {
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

        // Hide question ID column from view
        questionsTable.getColumnModel().getColumn(0).setMinWidth(0);
        questionsTable.getColumnModel().getColumn(0).setMaxWidth(0);
        questionsTable.getColumnModel().getColumn(0).setPreferredWidth(0);
        questionsTable.getColumnModel().getColumn(1).setPreferredWidth(45);
        questionsTable.getColumnModel().getColumn(2).setPreferredWidth(110);
        questionsTable.getColumnModel().getColumn(3).setPreferredWidth(110);
        questionsTable.getColumnModel().getColumn(4).setPreferredWidth(110);
        questionsTable.getColumnModel().getColumn(5).setPreferredWidth(45);

        JScrollPane tableScroll = new JScrollPane(questionsTable,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        AppTheme.styleScrollPane(tableScroll);
        leftPanel.add(tableScroll, BorderLayout.CENTER);

        // Question order and deletion buttons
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

        // Right: Question Editor Panel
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

        // Prompt field
        JLabel lblPrompt = new JLabel("Prompt (ہدایت / عنوان):");
        lblPrompt.setFont(AppTheme.FONT_BODY);
        lblPrompt.setAlignmentX(Component.LEFT_ALIGNMENT);
        promptField = new JTextField();
        promptField.setName("translation.prompt");
        promptField.setFont(AppTheme.FONT_RTL);
        promptField.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        promptField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        promptField.setAlignmentX(Component.LEFT_ALIGNMENT);
        formFields.add(lblPrompt);
        formFields.add(promptField);
        formFields.add(Box.createVerticalStrut(4));

        // Source text field
        JLabel lblSource = new JLabel("Source Text (فارسی متن):");
        lblSource.setFont(AppTheme.FONT_BODY);
        lblSource.setAlignmentX(Component.LEFT_ALIGNMENT);
        sourceTextField = new JTextField();
        sourceTextField.setName("translation.source");
        sourceTextField.setFont(AppTheme.FONT_RTL);
        sourceTextField.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        sourceTextField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        sourceTextField.setAlignmentX(Component.LEFT_ALIGNMENT);
        formFields.add(lblSource);
        formFields.add(sourceTextField);
        formFields.add(Box.createVerticalStrut(4));

        // Model translation field
        JLabel lblModel = new JLabel("Required Model Translation (لازمی اردو ترجمہ):");
        lblModel.setFont(AppTheme.FONT_BODY);
        lblModel.setAlignmentX(Component.LEFT_ALIGNMENT);
        modelTranslationField = new JTextField();
        modelTranslationField.setName("translation.model");
        modelTranslationField.setFont(AppTheme.FONT_RTL);
        modelTranslationField.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        modelTranslationField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        modelTranslationField.setAlignmentX(Component.LEFT_ALIGNMENT);
        formFields.add(lblModel);
        formFields.add(modelTranslationField);
        formFields.add(Box.createVerticalStrut(6));

        // Alternative Accepted Translations Section
        JLabel lblAlts = AppTheme.subheadingLabel("Alternative Accepted Translations (اختیاری قابل قبول متبادل):");
        lblAlts.setAlignmentX(Component.LEFT_ALIGNMENT);
        formFields.add(lblAlts);
        formFields.add(Box.createVerticalStrut(4));

        alternativesModel = new DefaultTableModel(new String[]{"Order", "Alternative Translation"}, 0) {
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
                applyTranslationState();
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

        // New Alternative Input & Controls
        JPanel altInputRow = new JPanel(new BorderLayout(6, 0));
        altInputRow.setOpaque(false);
        altInputRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        altInputRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));

        newAltField = new JTextField();
        newAltField.setName("translation.alternative");
        newAltField.setFont(AppTheme.FONT_RTL);
        newAltField.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        btnAddAlt = AppTheme.secondaryButton("+ Add Alternative");
        btnAddAlt.setName("translation.addAlternative");
        btnAddAlt.addActionListener(e -> addAlternativeFromField());

        altInputRow.add(newAltField, BorderLayout.CENTER);
        altInputRow.add(btnAddAlt, BorderLayout.EAST);
        formFields.add(altInputRow);
        formFields.add(Box.createVerticalStrut(6));

        // Alt table control buttons
        JPanel altButtonsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        altButtonsPanel.setOpaque(false);
        altButtonsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        btnAltUp = AppTheme.secondaryButton("▲ Up");
        btnAltUp.addActionListener(e -> moveAlternativeUp(alternativesTable.getSelectedRow()));

        btnAltDown = AppTheme.secondaryButton("▼ Down");
        btnAltDown.addActionListener(e -> moveAlternativeDown(alternativesTable.getSelectedRow()));

        btnRemoveAlt = AppTheme.dangerButton("- Remove");
        btnRemoveAlt.addActionListener(e -> removeAlternative(alternativesTable.getSelectedRow()));

        altButtonsPanel.add(btnAltUp);
        altButtonsPanel.add(btnAltDown);
        altButtonsPanel.add(btnRemoveAlt);
        formFields.add(altButtonsPanel);

        rightPanel.add(formFields, BorderLayout.CENTER);

        // Editor bottom action buttons
        JPanel editorBottom = new JPanel(new BorderLayout(10, 0));
        editorBottom.setOpaque(false);

        statusLabel = new JLabel(" ");
        statusLabel.setFont(AppTheme.FONT_SMALL);
        statusLabel.setForeground(AppTheme.ACCENT);
        editorBottom.add(statusLabel, BorderLayout.WEST);

        JPanel actionButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionButtons.setOpaque(false);

        btnClear = AppTheme.secondaryButton("Clear / New");
        btnClear.addActionListener(e -> clearForm());

        btnSave = AppTheme.primaryButton("Save Question");
        btnSave.setName("translation.save");
        btnSave.addActionListener(e -> saveQuestion());

        actionButtons.add(btnClear);
        actionButtons.add(btnSave);
        editorBottom.add(actionButtons, BorderLayout.EAST);

        rightPanel.add(editorBottom, BorderLayout.SOUTH);

        splitPane.setLeftComponent(leftPanel);
        splitPane.setRightComponent(rightPanel);
        mainPanel.add(splitPane, BorderLayout.CENTER);

        if (!GraphicsEnvironment.isHeadless()) {
            frame = new JFrame("Translation Questions - Persian Learning App");
            frame.setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
            frame.setSize(880, 620);
            frame.setLocationRelativeTo(null);
            frame.setContentPane(mainPanel);
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    goBack();
                }
            });
        }
        translationState.ready();
        applyTranslationState();
    }

    JPanel getContentPanel() { return mainPanel; }

    public void openForChapter(String chapterId, String chapterTitle) {
        if (!java.util.Objects.equals(currentChapterId, chapterId)) {
            questionsModel.setRowCount(0);
        }
        this.currentChapterId = chapterId;
        this.currentChapterTitle = chapterTitle;
        if (chapterTitleLabel != null) {
            if (chapterTitle == null) {
                chapterTitleLabel.setText("Chapter ID: " + chapterId);
            } else {
                chapterTitleLabel.setText("Chapter: " + chapterTitle);
            }
        }
        clearForm();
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
        refreshQuestions();
    }

    private boolean refreshQuestions() {
        if (questionsModel == null || currentChapterId == null || businessFacade == null) return false;
        List<QuestionDTO> questions;
        try {
            questions = businessFacade.getTranslationQuestions(currentChapterId);
        } catch (RuntimeException failure) {
            showError("Could not refresh questions. Any displayed rows may be out of date. " + failure.getMessage());
            return false;
        }
        questionsModel.setRowCount(0);
        if (questions != null) {
            for (QuestionDTO q : questions) {
                int altsCount = (q.getAlternativeTranslations() != null) ? q.getAlternativeTranslations().size() : 0;
                questionsModel.addRow(new Object[]{
                        q.getQuestionId(),
                        q.getDisplayOrder(),
                        q.getPrompt(),
                        q.getSourceText(),
                        q.getModelAnswer(),
                        altsCount
                });
            }
        }
        restoreTranslationSelection();
        return true;
    }

    private void restoreTranslationSelection() {
        if (editingQuestionId == null || questionsModel == null) {
            translationState.ready();
            applyTranslationState();
            return;
        }
        for (int i = 0; i < questionsModel.getRowCount(); i++) {
            if (editingQuestionId.equals(questionsModel.getValueAt(i, 0))) {
                questionsTable.setRowSelectionInterval(i, i);
                return;
            }
        }
        translationState.ready();
        applyTranslationState();
    }

    private void refreshAfterConflict() {
        restoringDraftSelection = true;
        try {
            if (refreshQuestions()) {
                int row = questionsTable.getSelectedRow();
                if (row >= 0) translationState.select(row, questionsModel.getRowCount());
                applyTranslationState();
            }
        } finally {
            restoringDraftSelection = false;
        }
    }

    private void applyTranslationState() {
        int altRow = alternativesTable == null ? -1 : alternativesTable.getSelectedRow();
        int altCount = alternativesModel == null ? 0 : alternativesModel.getRowCount();
        translationState.child(altRow, altCount);
        if (questionsTable != null) {
            questionsTable.setEnabled(translationState.listEnabled());
        }
        if (btnSave == null) {
            return;
        }
        btnQuestionUp.setEnabled(translationState.canMoveUp());
        btnQuestionDown.setEnabled(translationState.canMoveDown());
        btnDelete.setEnabled(translationState.canDelete());
        btnSave.setEnabled(translationState.canWrite());
        btnClear.setEnabled(translationState.canClear());
        btnAddAlt.setEnabled(translationState.canAddChild());
        btnRemoveAlt.setEnabled(translationState.canUpdateChild());
        btnAltUp.setEnabled(translationState.canMoveChildUp());
        btnAltDown.setEnabled(translationState.canMoveChildDown());
    }

    private boolean restoringDraftSelection;

    private void onQuestionSelected() {
        if (restoringDraftSelection) return;
        int row = questionsTable.getSelectedRow();
        if (row < 0 || row >= questionsModel.getRowCount()) {
            translationState.ready();
            applyTranslationState();
            return;
        }
        String qId = (String) questionsModel.getValueAt(row, 0);
        if (businessFacade == null) return;
        com.persianlearning.dto.TranslationQuestion q;
        try {
            q = businessFacade.getTranslationQuestion(qId);
            if (q == null) throw new IllegalStateException("This question is no longer available.");
        } catch (RuntimeException failure) {
            restoringDraftSelection = true;
            try {
                questionsTable.clearSelection();
                restoreTranslationSelection();
            } finally {
                restoringDraftSelection = false;
            }
            showError("Could not open the question. " + failure.getMessage());
            return;
        }
        editingQuestionId = qId;
        translationState.select(row, questionsModel.getRowCount());
        promptField.setText(q.getPrompt());
        sourceTextField.setText(q.getSourceText());
        modelTranslationField.setText(q.getModelTranslation());

        alternativesModel.setRowCount(0);
        List<AlternativeTranslation> alts = q.getAlternatives();
        if (alts != null) {
            for (AlternativeTranslation a : alts) {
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
        applyTranslationState();
    }

    public void addAlternativeFromField() {
        String text = (newAltField != null) ? newAltField.getText() : null;
        if (text == null || text.trim().isEmpty()) {
            showError("Alternative translation cannot be blank.");
            return;
        }
        addAlternative(text.trim());
        if (newAltField != null) {
            newAltField.setText("");
        }
    }

    public void addAlternative(String alternativeText) {
        if (alternativesModel != null && alternativeText != null) {
            int nextOrder = alternativesModel.getRowCount() + 1;
            alternativesModel.addRow(new Object[]{nextOrder, alternativeText.trim()});
            applyTranslationState();
        }
    }

    public void removeAlternative(int row) {
        if (alternativesModel != null && row >= 0 && row < alternativesModel.getRowCount()) {
            alternativesModel.removeRow(row);
            renumberAlternatives();
            applyTranslationState();
        }
    }

    public void moveAlternativeUp(int row) {
        if (alternativesModel != null && row > 0 && row < alternativesModel.getRowCount()) {
            Object order1 = alternativesModel.getValueAt(row, 0);
            Object text1 = alternativesModel.getValueAt(row, 1);
            Object order2 = alternativesModel.getValueAt(row - 1, 0);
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

        String prompt = (promptField != null) ? promptField.getText() : "";
        String sourceText = (sourceTextField != null) ? sourceTextField.getText() : "";
        String modelTranslation = (modelTranslationField != null) ? modelTranslationField.getText() : "";

        List<AlternativeTranslation> alts = new ArrayList<>();
        if (alternativesModel != null) {
            for (int i = 0; i < alternativesModel.getRowCount(); i++) {
                String text = (String) alternativesModel.getValueAt(i, 1);
                alts.add(new AlternativeTranslation(null, editingQuestionId, text, i));
            }
        }

        ValidationResult result;
        try {
            if (editingQuestionId == null) {
                result = businessFacade.createTranslationQuestion(currentChapterId, prompt, sourceText, modelTranslation, alts);
            } else {
                result = businessFacade.updateTranslationQuestion(editingQuestionId, prompt, sourceText, modelTranslation, alts);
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
        int row = questionsTable.getSelectedRow();
        if (row < 0 || row >= questionsModel.getRowCount()) {
            showError("Please select a question from the list to delete.");
            return;
        }

        String qId = (String) questionsModel.getValueAt(row, 0);
        if (businessFacade == null) return;
        String warning;
        try {
            warning = businessFacade.getTranslationDeleteWarning(qId);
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
                res = businessFacade.deleteTranslationQuestion(qId, true);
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

    public void moveQuestionUp() {
        int row = questionsTable.getSelectedRow();
        if (row <= 0 || row >= questionsModel.getRowCount()) {
            return;
        }

        String qId = (String) questionsModel.getValueAt(row, 0);
        if (businessFacade != null) {
            try {
                if (businessFacade.moveTranslationQuestionUp(currentChapterId, qId)) {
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
        int row = questionsTable.getSelectedRow();
        if (row < 0 || row >= questionsModel.getRowCount() - 1) {
            return;
        }

        String qId = (String) questionsModel.getValueAt(row, 0);
        if (businessFacade != null) {
            try {
                if (businessFacade.moveTranslationQuestionDown(currentChapterId, qId)) {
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

    private java.util.List<String> savedForm;

    boolean hasUnsavedChanges() {
        return savedForm != null && (!savedForm.equals(formValues()) || !newAltField.getText().isEmpty());
    }

    private java.util.List<String> formValues() {
        java.util.List<String> values = new java.util.ArrayList<>();
        values.add(promptField.getText());
        values.add(sourceTextField.getText());
        values.add(modelTranslationField.getText());
        for (int i = 0; i < alternativesModel.getRowCount(); i++) {
            values.add((String) alternativesModel.getValueAt(i, 1));
        }
        return values;
    }

    public void clearForm() {
        editingQuestionId = null;
        if (promptField != null) promptField.setText("");
        if (sourceTextField != null) sourceTextField.setText("");
        if (modelTranslationField != null) modelTranslationField.setText("");
        if (newAltField != null) newAltField.setText("");
        if (alternativesModel != null) alternativesModel.setRowCount(0);
        if (questionsTable != null) questionsTable.clearSelection();
        if (statusLabel != null) statusLabel.setText("Ready");
        translationState.ready();
        savedForm = formValues();
        applyTranslationState();
    }

    private void showError(String message) {
        if (!GraphicsEnvironment.isHeadless() && frame != null) {
            JOptionPane.showMessageDialog(mainPanel, message, "Question editor", JOptionPane.ERROR_MESSAGE);
        }
        if (statusLabel != null) {
            statusLabel.setText("Error: " + message);
        }
    }

    private void goBack() {
        if (frame != null) {
            frame.setVisible(false);
        }
        if (onBack != null) {
            onBack.run();
        }
    }

    // Getters for programmatic inspection and headless tests
    public JTextField getPromptField() { return promptField; }
    public JTextField getSourceTextField() { return sourceTextField; }
    public JTextField getModelTranslationField() { return modelTranslationField; }
    public JTextField getNewAltField() { return newAltField; }
    public JTable getQuestionsTable() { return questionsTable; }
    public DefaultTableModel getQuestionsModel() { return questionsModel; }
    public JTable getAlternativesTable() { return alternativesTable; }
    public DefaultTableModel getAlternativesModel() { return alternativesModel; }
    public JLabel getStatusLabel() { return statusLabel; }
    public String getEditingQuestionId() { return editingQuestionId; }

    @Override
    public void update(Observable subject) {
        javax.swing.SwingUtilities.invokeLater(() -> { if (currentChapterId != null) { loadQuestions(); } });
    }
}
