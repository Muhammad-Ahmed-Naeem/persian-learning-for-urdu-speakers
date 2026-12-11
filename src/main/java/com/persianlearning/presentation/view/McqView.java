package com.persianlearning.presentation.view;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

import com.persianlearning.business.facade.ExerciseAuthoringFacade;
import com.persianlearning.business.state.ScreenContext;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dto.McqOption;
import com.persianlearning.dto.McqOptionDTO;
import com.persianlearning.dto.MultipleChoiceQuestion;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

import java.awt.BorderLayout;
import java.awt.ComponentOrientation;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;


public class McqView implements Observer {

    private ExerciseAuthoringFacade businessFacade;
    private JFrame frame;
    private JPanel mainPanel;
    private JLabel chapterTitleLabel;

    
    private JTable questionsTable;
    private boolean restoringSelection;
    private final JLabel questionListStatus = new JLabel();
    private DefaultTableModel questionsTableModel;
    private List<QuestionDTO> currentQuestions = new ArrayList<>();

    // reorder, del bttns
    private JButton moveUpBtn;
    private JButton moveDownBtn;
    private JButton deleteBtn;

        private JTextArea promptArea;
    private List<OptionRow> optionRows = new ArrayList<>();
    private JPanel optionsContainer;
    private ButtonGroup correctButtonGroup;
    private JButton addOptionBtn;
    private JButton removeOptionBtn;
    private JButton saveBtn;
    private JButton clearBtn;

    
    private String currentChapterId;
    private String currentChapterTitle;
    private String selectedQuestionId = null;
    private final ScreenContext questionState = new ScreenContext();
    private Runnable onBack;

  
    private static class OptionRow {
        JPanel panel;
        JLabel numberLabel;
        JTextField textField;
        JRadioButton correctRadio;

        OptionRow(int number, ButtonGroup group) {
            panel = new JPanel(new BorderLayout(8, 0));
            panel.setOpaque(false);

            numberLabel = new JLabel("Option " + number + ":");
            numberLabel.setPreferredSize(new Dimension(65, 28));
            numberLabel.setFont(AppTheme.FONT_BODY);

            textField = new JTextField();
            textField.setName("mcq.option." + number);
            textField.setFont(AppTheme.FONT_RTL);
            textField.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
            textField.setBorder(AppTheme.inputBorder());

            correctRadio = new JRadioButton("Correct");
            correctRadio.setOpaque(false);
            correctRadio.setFont(AppTheme.FONT_SMALL);
            group.add(correctRadio);

            panel.add(numberLabel, BorderLayout.WEST);
            panel.add(textField, BorderLayout.CENTER);
            panel.add(correctRadio, BorderLayout.EAST);
        }

        void updateNumber(int num) {
            numberLabel.setText("Option " + num + ":");
        }
    }

    public McqView() {
        initUI();
    }

    public void setBusinessFacade(ExerciseAuthoringFacade businessFacade) {
        this.businessFacade = businessFacade;
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    private void initUI() {
        mainPanel = new JPanel(new BorderLayout(0, 12));
        mainPanel.setBackground(AppTheme.BG_PAGE);
        mainPanel.setBorder(AppTheme.cardPadding());

        // Header panel with back navigation button
        JButton backBtn = AppTheme.backButton();
        backBtn.addActionListener(e -> goBack());
        chapterTitleLabel = AppTheme.captionLabel("No chapter selected");
        JPanel headerPanel = AppTheme.adminHeader(AppTheme.headingLabel("Multiple-Choice Questions"), chapterTitleLabel, backBtn);
        mainPanel.add(headerPanel, BorderLayout.NORTH);

        
        JPanel splitPanel = new JPanel(new GridLayout(1, 2, 16, 0));
        splitPanel.setOpaque(false);

        // left pannel for Q table and table actions
        JPanel leftPanel = createQuestionsListPanel();

        // right pannel for prompt and options form
        JPanel rightPanel = createEditorFormPanel();

        splitPanel.add(leftPanel);
        splitPanel.add(rightPanel);
        mainPanel.add(splitPanel, BorderLayout.CENTER);
        questionState.ready();
        applyMcqState();

        if (!GraphicsEnvironment.isHeadless()) {
            frame = AppTheme.frame("Multiple-Choice Questions - Persian Learning App");
            frame.setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
            frame.setSize(860, 640);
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

    private JPanel createQuestionsListPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createTitledBorder("Chapter Multiple-Choice Questions"));

      
        String[] columns = {"#", "Prompt", "Options", "Correct Answer"};
        questionsTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        questionListStatus.setName("mcq.listStatus");
        questionListStatus.setVisible(false);
        panel.add(questionListStatus, BorderLayout.NORTH);
        questionsTable = new JTable(questionsTableModel);
        questionsTable.setName("mcq.questions");
        AppTheme.styleTable(questionsTable);
        questionsTable.setRowHeight(Math.max(28, questionsTable.getFontMetrics(questionsTable.getFont()).getHeight() + 8));
        questionsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        questionsTable.getColumnModel().getColumn(0).setPreferredWidth(30);
        questionsTable.getColumnModel().getColumn(1).setPreferredWidth(170);
        questionsTable.getColumnModel().getColumn(2).setPreferredWidth(60);
        questionsTable.getColumnModel().getColumn(3).setPreferredWidth(100);

       
        questionsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onQuestionSelected();
            }
        });

        JScrollPane tableScroll = new JScrollPane(questionsTable);
        panel.add(tableScroll, BorderLayout.CENTER);

     
        JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        actionRow.setOpaque(false);

        moveUpBtn = AppTheme.secondaryButton("▲ Up");
        moveDownBtn = AppTheme.secondaryButton("▼ Down");
        deleteBtn = AppTheme.dangerButton("Delete");

        moveUpBtn.setEnabled(false);
        moveDownBtn.setEnabled(false);
        deleteBtn.setEnabled(false);

        moveUpBtn.addActionListener(e -> moveQuestionUp());
        moveDownBtn.addActionListener(e -> moveQuestionDown());
        deleteBtn.addActionListener(e -> deleteQuestion());

        actionRow.add(moveUpBtn);
        actionRow.add(moveDownBtn);
        actionRow.add(deleteBtn);

        panel.add(actionRow, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createEditorFormPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createTitledBorder("Question Details & Options"));

        JPanel formBody = new JPanel();
        formBody.setLayout(new javax.swing.BoxLayout(formBody, javax.swing.BoxLayout.Y_AXIS));
        formBody.setOpaque(false);

       
        JLabel promptLabel = new JLabel("Question Prompt (Persian / Urdu):");
        promptLabel.setFont(AppTheme.FONT_BODY);
        promptLabel.setAlignmentX(JPanel.LEFT_ALIGNMENT);

        promptArea = new JTextArea(3, 20);
        promptArea.setName("mcq.prompt");
        promptArea.setFont(AppTheme.FONT_RTL);
        promptArea.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        promptArea.setLineWrap(true);
        promptArea.setWrapStyleWord(true);
        promptArea.setBorder(AppTheme.inputBorder());

        JScrollPane promptScroll = new JScrollPane(promptArea);
        promptScroll.setAlignmentX(JPanel.LEFT_ALIGNMENT);
        promptScroll.setPreferredSize(new Dimension(360, 75));

        formBody.add(promptLabel);
        formBody.add(javax.swing.Box.createVerticalStrut(4));
        formBody.add(promptScroll);
        formBody.add(javax.swing.Box.createVerticalStrut(12));

        // 2. Options container with dynamic rows
        JLabel optionsHeaderLabel = new JLabel("Answer Options (Select the 1 correct choice):");
        optionsHeaderLabel.setFont(AppTheme.FONT_BODY);
        optionsHeaderLabel.setAlignmentX(JPanel.LEFT_ALIGNMENT);
        formBody.add(optionsHeaderLabel);
        formBody.add(javax.swing.Box.createVerticalStrut(6));

        optionsContainer = new JPanel();
        optionsContainer.setLayout(new javax.swing.BoxLayout(optionsContainer, javax.swing.BoxLayout.Y_AXIS));
        optionsContainer.setOpaque(false);
        optionsContainer.setAlignmentX(JPanel.LEFT_ALIGNMENT);

        correctButtonGroup = new ButtonGroup();

        // start with default 4 option rows
        for (int i = 1; i <= 4; i++) {
            OptionRow row = new OptionRow(i, correctButtonGroup);
            optionRows.add(row);
            optionsContainer.add(row.panel);
            optionsContainer.add(javax.swing.Box.createVerticalStrut(6));
        }
        // mark first option as checked by default
        if (!optionRows.isEmpty()) {
            optionRows.get(0).correctRadio.setSelected(true);
        }

        JScrollPane optionsScroll = new JScrollPane(optionsContainer);
        optionsScroll.setAlignmentX(JPanel.LEFT_ALIGNMENT);
        optionsScroll.setBorder(BorderFactory.createEmptyBorder());
        optionsScroll.setPreferredSize(new Dimension(360, 200));

        formBody.add(optionsScroll);
        formBody.add(javax.swing.Box.createVerticalStrut(6));

      
        JPanel optButtonRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        optButtonRow.setOpaque(false);
        optButtonRow.setAlignmentX(JPanel.LEFT_ALIGNMENT);

        addOptionBtn = AppTheme.secondaryButton("+ Add Option");
        removeOptionBtn = AppTheme.secondaryButton("- Remove Option");

        addOptionBtn.addActionListener(e -> addOptionRow());
        removeOptionBtn.addActionListener(e -> removeOptionRow());

        optButtonRow.add(addOptionBtn);
        optButtonRow.add(removeOptionBtn);
        formBody.add(optButtonRow);

        panel.add(formBody, BorderLayout.CENTER);

        
        JPanel bottomActionRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        bottomActionRow.setOpaque(false);

        clearBtn = AppTheme.secondaryButton("Clear / New");
        saveBtn = AppTheme.primaryButton("Save Question");

        clearBtn.addActionListener(e -> clearForm());
        saveBtn.setName("mcq.save");
        saveBtn.addActionListener(e -> saveQuestion());

        bottomActionRow.add(clearBtn);
        bottomActionRow.add(saveBtn);
        panel.add(bottomActionRow, BorderLayout.SOUTH);

        return panel;
    }

    private void addOptionRow() {
        if (optionRows.size() >= 8) {
            JOptionPane.showMessageDialog(mainPanel, "Maximum 8 options allowed per question.", "Option Limit", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int nextNum = optionRows.size() + 1;
        OptionRow row = new OptionRow(nextNum, correctButtonGroup);
        optionRows.add(row);
        optionsContainer.add(row.panel);
        optionsContainer.add(javax.swing.Box.createVerticalStrut(6));
        optionsContainer.revalidate();
        optionsContainer.repaint();
        applyMcqState();
    }

    private void removeOptionRow() {
        if (optionRows.size() <= 2) {
            JOptionPane.showMessageDialog(mainPanel, "An MCQ question must have at least 2 options.", "Minimum Options", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int lastIndex = optionRows.size() - 1;
        OptionRow removedRow = optionRows.remove(lastIndex);
        correctButtonGroup.remove(removedRow.correctRadio);
        optionsContainer.remove(removedRow.panel);

    
        if (optionsContainer.getComponentCount() > 0) {
            optionsContainer.remove(optionsContainer.getComponentCount() - 1);
        }

      
        boolean anySelected = false;
        for (OptionRow r : optionRows) {
            if (r.correctRadio.isSelected()) {
                anySelected = true;
                break;
            }
        }
        if (!anySelected && !optionRows.isEmpty()) {
            optionRows.get(0).correctRadio.setSelected(true);
        }

        optionsContainer.revalidate();
        optionsContainer.repaint();
        applyMcqState();
    }

    private void onQuestionSelected() {
        if (restoringSelection) return;
        int row = questionsTable.getSelectedRow();
        if (row >= 0 && row < currentQuestions.size()) {
            QuestionDTO selectedDTO = currentQuestions.get(row);
            List<McqOptionDTO> options = selectedDTO.getOptions();
            try {
                if (options == null || options.isEmpty()) {
                    options = businessFacade.getMcqOptions(selectedDTO.getQuestionId());
                }
                if (options == null || options.size() < 2 || options.size() > 8
                        || options.contains(null)) {
                    throw new IllegalStateException("The answer options are incomplete.");
                }
            } catch (RuntimeException failure) {
                restoringSelection = true;
                try {
                    questionsTable.clearSelection();
                    highlightQuestionById(selectedQuestionId);
                } finally {
                    restoringSelection = false;
                }
                showSaveMessage("Could not open the question. " + failure.getMessage(),
                        "Question details unavailable", JOptionPane.ERROR_MESSAGE);
                return;
            }
            selectedQuestionId = selectedDTO.getQuestionId();

            questionState.select(row, currentQuestions.size());
            loadQuestionIntoForm(selectedDTO, options);
        } else {
            selectedQuestionId = null;
            questionState.clear();
        }
        applyMcqState();
    }

    private void applyMcqState() {
        questionState.child(optionRows.size() > 2 ? 0 : -1, optionRows.size());
        moveUpBtn.setEnabled(questionState.canMoveUp());
        moveDownBtn.setEnabled(questionState.canMoveDown());
        deleteBtn.setEnabled(questionState.canDelete());
        if (addOptionBtn != null) {
            addOptionBtn.setEnabled(questionState.canAddChild());
        }
        if (removeOptionBtn != null) {
            removeOptionBtn.setEnabled(questionState.canRemoveExtra());
        }
        if (saveBtn != null) {
            saveBtn.setEnabled(questionState.canWrite());
        }
        if (clearBtn != null) {
            clearBtn.setEnabled(questionState.canClear());
        }
    }

    private java.util.List<String> savedForm;

    boolean hasUnsavedChanges() {
        return savedForm != null && !savedForm.equals(formValues());
    }

    private java.util.List<String> formValues() {
        java.util.List<String> values = new java.util.ArrayList<>();
        values.add(promptArea.getText());
        for (OptionRow row : optionRows) {
            values.add(row.textField.getText());
            values.add(Boolean.toString(row.correctRadio.isSelected()));
        }
        return values;
    }

    private void loadQuestionIntoForm(QuestionDTO dto, List<McqOptionDTO> options) {
        promptArea.setText(dto.getPrompt());
        while (optionRows.size() < options.size()) addOptionRow();
        while (optionRows.size() > options.size()) removeOptionRow();

        correctButtonGroup.clearSelection();
        for (int i = 0; i < options.size(); i++) {
            McqOptionDTO option = options.get(i);
            OptionRow row = optionRows.get(i);
            row.textField.setText(option.getOptionText());
            row.correctRadio.setSelected(option.isCorrect());
        }
        savedForm = formValues();
    }

    JPanel getContentPanel() { return mainPanel; }

    public void openForChapter(String chapterId, String chapterTitle) {
        if (!java.util.Objects.equals(currentChapterId, chapterId)) {
            currentQuestions = new ArrayList<>();
            questionsTableModel.setRowCount(0);
            questionListStatus.setVisible(false);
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

        while (optionRows.size() > 4) removeOptionRow();
        while (optionRows.size() < 4) addOptionRow();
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
        if (businessFacade == null || currentChapterId == null) {
            return;
        }

        try {
            currentQuestions = businessFacade.getMcqQuestions(currentChapterId);
            questionsTableModel.setRowCount(0);

            if (currentQuestions != null) {
                for (QuestionDTO q : currentQuestions) {
                    int optCount = 0;
                    String correctText = "None";

                    if (q.getOptions() != null) {
                        optCount = q.getOptions().size();
                        for (McqOptionDTO opt : q.getOptions()) {
                            if (opt.isCorrect()) {
                                correctText = opt.getOptionText();
                                break;
                            }
                        }
                    }

                    questionsTableModel.addRow(new Object[]{
                            q.getDisplayOrder(),
                            q.getPrompt(),
                            optCount + " options",
                            correctText
                    });
                }
            }
            questionListStatus.setVisible(false);
        } catch (Exception e) {
            String message = questionsTableModel.getRowCount() == 0
                    ? "Could not load this chapter's questions."
                    : "Could not refresh questions. The displayed list may be out of date.";
            questionListStatus.setText(message + " " + e.getMessage());
            questionListStatus.setVisible(true);
        }
    }

    private void refreshIfConflicted(ValidationResult result) {
        if (result == null || !"version".equals(result.getField())) return;
        restoringSelection = true;
        try {
            loadQuestions();
            highlightQuestionById(selectedQuestionId);
            int row = questionsTable.getSelectedRow();
            if (row >= 0) questionState.select(row, currentQuestions.size());
            else questionState.clear();
            applyMcqState();
        } finally {
            restoringSelection = false;
        }
    }

    public void saveQuestion() {
        if (businessFacade == null || currentChapterId == null) {
            return;
        }

        String prompt = promptArea.getText();
        List<McqOption> options = new ArrayList<>();

        for (int i = 0; i < optionRows.size(); i++) {
            OptionRow row = optionRows.get(i);
            String text = row.textField.getText();
            boolean isCorrect = row.correctRadio.isSelected();
            options.add(new McqOption(null, null, text, isCorrect, i + 1));
        }

        ValidationResult result;
        if (selectedQuestionId == null) {
            // create new MCQ
            result = businessFacade.createMcq(currentChapterId, prompt, options);
        } else {
            // update existing MCQ
            result = businessFacade.updateMcq(selectedQuestionId, prompt, options);
        }

        if (result != null && result.isValid()) {
            showSaveMessage("Question saved successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            loadQuestions();
            clearForm();
        } else {
            refreshIfConflicted(result);
            String errorMsg = "Failed to save question.";
            if (result != null && result.getMessage() != null) {
                errorMsg = result.getMessage();
            }
            showSaveMessage(errorMsg, "Question not saved", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showSaveMessage(String message, String title, int type) {
        if (!GraphicsEnvironment.isHeadless()) JOptionPane.showMessageDialog(mainPanel, message, title, type);
    }

    public void deleteQuestion() {
        if (businessFacade == null || selectedQuestionId == null) {
            return;
        }

        String warning;
        try {
            warning = businessFacade.getMcqDeleteWarning(selectedQuestionId);
        } catch (RuntimeException failure) {
            showSaveMessage("Could not verify the deletion. " + failure.getMessage(), "Deletion unavailable", JOptionPane.ERROR_MESSAGE);
            return;
        }
        int choice = JOptionPane.showConfirmDialog(
                frame,
                warning,
                "Confirm Deletion",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        if (choice == JOptionPane.YES_OPTION) {
            ValidationResult result = businessFacade.deleteMcq(selectedQuestionId, true);
            if (result != null && result.isValid()) {
                JOptionPane.showMessageDialog(mainPanel, "Question deleted successfully.", "Deleted", JOptionPane.INFORMATION_MESSAGE);
                loadQuestions();
                clearForm();
            } else {
                refreshIfConflicted(result);
                String errorMsg = "Could not delete question.";
                if (result != null && result.getMessage() != null) {
                    errorMsg = result.getMessage();
                }
                JOptionPane.showMessageDialog(mainPanel, errorMsg, "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    public void moveQuestionUp() {
        if (businessFacade == null || selectedQuestionId == null || currentChapterId == null) {
            return;
        }
        ValidationResult result = businessFacade.reorderMcq(currentChapterId, selectedQuestionId, true);
        if (result != null && result.isValid()) {
            loadQuestions();
            highlightQuestionById(selectedQuestionId);
        } else if (result != null && !result.isValid()) {
            refreshIfConflicted(result);
            showSaveMessage(result.getMessage(), "Reorder Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    public void moveQuestionDown() {
        if (businessFacade == null || selectedQuestionId == null || currentChapterId == null) {
            return;
        }
        ValidationResult result = businessFacade.reorderMcq(currentChapterId, selectedQuestionId, false);
        if (result != null && result.isValid()) {
            loadQuestions();
            highlightQuestionById(selectedQuestionId);
        } else if (result != null && !result.isValid()) {
            refreshIfConflicted(result);
            showSaveMessage(result.getMessage(), "Reorder Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void highlightQuestionById(String qId) {
        if (qId == null) return;
        for (int i = 0; i < currentQuestions.size(); i++) {
            if (qId.equals(currentQuestions.get(i).getQuestionId())) {
                questionsTable.setRowSelectionInterval(i, i);
                break;
            }
        }
    }

    public void clearForm() {
        selectedQuestionId = null;
        promptArea.setText("");
        questionsTable.clearSelection();

       
        for (OptionRow row : optionRows) {
            row.textField.setText("");
        }
        if (!optionRows.isEmpty()) {
            optionRows.get(0).correctRadio.setSelected(true);
        }

        questionState.clear();
        applyMcqState();
        savedForm = formValues();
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
