package com.persianlearning.presentation.view;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.business.state.ScreenContext;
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

// UC-09 View: Persian-Typing Questions UI Skeleton
public class PersianTypingView implements Observer {

    private IBusinessFacade businessFacade;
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

    public void setBusinessFacade(IBusinessFacade businessFacade) {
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
        JPanel headerPanel = new JPanel(new BorderLayout(12, 0));
        headerPanel.setBackground(AppTheme.ACCENT_LIGHT);
        headerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, AppTheme.ACCENT),
                BorderFactory.createEmptyBorder(10, 16, 10, 16)
        ));

        JButton backBtn = AppTheme.backButton();
        backBtn.addActionListener(e -> goBack());

        JLabel titleLabel = AppTheme.headingLabel("UC-09: Persian-Typing Questions (سوالات تایپ فارسی)");
        titleLabel.setForeground(AppTheme.ACCENT);
        chapterTitleLabel = AppTheme.captionLabel("No chapter selected");

        JPanel titleBlock = new JPanel(new GridLayout(2, 1, 0, 2));
        titleBlock.setOpaque(false);
        titleBlock.add(titleLabel);
        titleBlock.add(chapterTitleLabel);

        headerPanel.add(backBtn, BorderLayout.WEST);
        headerPanel.add(titleBlock, BorderLayout.CENTER);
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
        questionsTable.setFont(AppTheme.FONT_BODY);
        questionsTable.setRowHeight(24);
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

        JScrollPane tableScroll = new JScrollPane(questionsTable);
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
        alternativesTable.setRowHeight(24);
        alternativesTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                applyScreenState();
            }
        });
        alternativesTable.getColumnModel().getColumn(0).setMaxWidth(60);
        JScrollPane altsScroll = new JScrollPane(alternativesTable);
        altsScroll.setPreferredSize(new Dimension(380, 110));
        altsScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        formFields.add(altsScroll);
        formFields.add(Box.createVerticalStrut(6));

        JPanel addAltPanel = new JPanel(new BorderLayout(6, 0));
        addAltPanel.setOpaque(false);
        addAltPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        addAltPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        newAltField = new JTextField();
        newAltField.setFont(AppTheme.FONT_RTL);
        newAltField.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

        btnAddAlt = AppTheme.secondaryButton("+ Add Alternative");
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

    public void openForChapter(String chapterId, String chapterTitle) {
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
        if (frame != null) {
            frame.setVisible(true);
        }
    }

    public void setVisible(boolean visible) {
        if (frame != null) {
            frame.setVisible(visible);
        }
    }

    // UC-09: prototype to load questions into JTable from businessFacade
    public void loadQuestions() {
        // TODO: UC-09 implement populating questionsTable with questions from businessFacade
    }

    // UC-09: update button states using Noor state pattern ScreenContext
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

    // UC-09: prototype for row selection and form population
    private void onQuestionSelected() {
        // TODO: UC-09 load question details into promptField modelAnswerField and alternativesTable
    }

    // UC-09: prototype to read text and add alternative answer
    public void addAlternativeFromField() {
        // TODO: UC-09 read newAltField and add row into alternativesModel
    }

    public void addAlternative(String alternativeText) {
        // TODO: UC-09 add alternative to model and call applyScreenState
    }

    public void removeAlternative(int row) {
        // TODO: UC-09 remove alternative at given row index
    }

    public void moveAlternativeUp(int row) {
        // TODO: UC-09 swap alternative with previous row
    }

    public void moveAlternativeDown(int row) {
        // TODO: UC-09 swap alternative with next row
    }

    // UC-09: prototype to save created or edited question
    public void saveQuestion() {
        // TODO: UC-09 gather fields call createPersianTypingQuestion or updatePersianTypingQuestion
    }

    // UC-09: prototype to delete question after confirmation
    public void deleteQuestion() {
        // TODO: UC-09 show confirmation dialog and call businessFacade.deletePersianTypingQuestion
    }

    // UC-09: prototype to move question up in chapter order
    public void moveQuestionUp() {
        // TODO: UC-09 call businessFacade.movePersianTypingQuestionUp
    }

    // UC-09: prototype to move question down in chapter order
    public void moveQuestionDown() {
        // TODO: UC-09 call businessFacade.movePersianTypingQuestionDown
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

    // Programmatic getters for tests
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
