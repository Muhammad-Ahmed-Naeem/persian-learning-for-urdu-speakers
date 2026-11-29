package com.persianlearning.presentation.view;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

import com.persianlearning.business.state.ScreenContext;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dto.AlternativeCompletion;
import com.persianlearning.dto.SentenceCompletionQuestion;

import java.awt.BorderLayout;
import java.awt.ComponentOrientation;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

final class SentenceCompletionEditorPanel extends JPanel {

    private final JLabel title = AppTheme.headingLabel("New question");
    private final JTextArea prompt = inputArea("prompt", 1);
    private final JTextArea sentence = inputArea("sentence", 2);
    private final JTextArea modelAnswer = inputArea("modelAnswer", 1);
    private final JTextField alternativeInput = AppTheme.styledTextField();
    private final DefaultListModel<String> alternatives = new DefaultListModel<>();
    private final JList<String> alternativeList = new JList<>(alternatives);
    private final JTextArea status = new JTextArea(2, 24);
    private final JButton add = button("Add", "addAlternative");
    private final JButton update = button("Update", "updateAlternative");
    private final JButton remove = button("Remove", "removeAlternative");
    private final JButton moveUp = button("Move up", "moveAlternativeUp");
    private final JButton moveDown = button("Move down", "moveAlternativeDown");
    private final JButton save = AppTheme.primaryButton("Save question");
    private final JButton cancel = button("Cancel", "cancel");
    private final Predicate<String> confirmRemoval;
    private final ScreenContext editorState = new ScreenContext();
    private boolean busy;

    SentenceCompletionEditorPanel(Runnable saveAction, Runnable cancelAction, Predicate<String> confirmRemoval) {
        super(new BorderLayout(0, 8));
        this.confirmRemoval = confirmRemoval;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 0));
        add(title, BorderLayout.NORTH);

        JPanel inputs = new JPanel(new GridBagLayout());
        inputs.setOpaque(false);
        GridBagConstraints row = new GridBagConstraints();
        row.gridwidth = GridBagConstraints.REMAINDER;
        row.weightx = 1.0;
        row.fill = GridBagConstraints.HORIZONTAL;
        row.insets = new Insets(0, 0, 5, 0);
        inputs.add(field("Prompt", scrollPane(prompt)), row);
        inputs.add(field("Incomplete sentence (use ___ for the blank)", scrollPane(sentence)), row);
        row.insets = new Insets(0, 0, 0, 0);
        inputs.add(field("Model answer", scrollPane(modelAnswer)), row);

        JPanel body = new JPanel(new BorderLayout(0, 8));
        body.setOpaque(false);
        body.add(inputs, BorderLayout.NORTH);
        body.add(buildAlternativesPanel(), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        save.setName("sentenceCompletion.editor.save");
        save.addActionListener(event -> saveAction.run());
        cancel.addActionListener(event -> cancelAction.run());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(cancel);
        actions.add(save);

        status.setName("sentenceCompletion.editor.status");
        status.setFont(AppTheme.FONT_SMALL);
        status.setForeground(AppTheme.TEXT_SECONDARY);
        status.setOpaque(false);
        status.setEditable(false);
        status.setFocusable(false);
        status.setLineWrap(true);
        status.setWrapStyleWord(true);

        JPanel footer = new JPanel(new BorderLayout(0, 4));
        footer.setOpaque(false);
        footer.add(status, BorderLayout.CENTER);
        footer.add(actions, BorderLayout.SOUTH);
        add(footer, BorderLayout.SOUTH);
        updateAlternativeActions();
    }

    private JPanel buildAlternativesPanel() {
        alternativeInput.setName("sentenceCompletion.editor.alternativeInput");
        alternativeInput.setFont(AppTheme.FONT_RTL);
        alternativeInput.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        alternativeInput.getAccessibleContext().setAccessibleName("Alternative answer");
        alternativeList.setName("sentenceCompletion.editor.alternatives");
        alternativeList.getAccessibleContext().setAccessibleName("Accepted alternatives");
        alternativeList.setFont(AppTheme.FONT_RTL);
        alternativeList.setBackground(AppTheme.BG_LIST);
        alternativeList.setForeground(AppTheme.TEXT_PRIMARY);
        alternativeList.setSelectionBackground(AppTheme.SELECTION_BG);
        alternativeList.setSelectionForeground(AppTheme.SELECTION_FG);
        alternativeList.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        alternativeList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        alternativeList.setCellRenderer(SentenceCompletionView.plainTextRenderer());
        alternativeList.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                alternativeInput.setText(alternativeList.getSelectedValue());
                updateAlternativeActions();
            }
        });

        add.addActionListener(event -> addAlternative());
        update.addActionListener(event -> updateAlternative());
        remove.addActionListener(event -> removeAlternative());
        moveUp.addActionListener(event -> moveAlternative(-1));
        moveDown.addActionListener(event -> moveAlternative(1));

        JPanel inputActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        inputActions.setOpaque(false);
        inputActions.add(add);
        inputActions.add(update);
        JPanel inputRow = new JPanel(new BorderLayout(6, 0));
        inputRow.setOpaque(false);
        inputRow.add(alternativeInput, BorderLayout.CENTER);
        inputRow.add(inputActions, BorderLayout.EAST);

        JPanel reorder = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        reorder.setOpaque(false);
        reorder.add(remove);
        reorder.add(moveUp);
        reorder.add(moveDown);

        JPanel controls = new JPanel(new BorderLayout(0, 5));
        controls.setOpaque(false);
        controls.add(inputRow, BorderLayout.CENTER);
        controls.add(reorder, BorderLayout.SOUTH);

        JScrollPane listScroll = scrollPane(alternativeList);
        listScroll.setPreferredSize(new Dimension(180, 60));
        JPanel panel = new JPanel(new BorderLayout(0, 5));
        panel.setOpaque(false);
        JLabel label = AppTheme.captionLabel("Accepted alternatives (optional)");
        label.setLabelFor(alternativeInput);
        panel.add(label, BorderLayout.NORTH);
        panel.add(listScroll, BorderLayout.CENTER);
        panel.add(controls, BorderLayout.SOUTH);
        return panel;
    }

    private java.util.List<String> savedForm;

    boolean hasUnsavedChanges() {
        return savedForm != null && (!savedForm.equals(formValues()) || hasUnappliedAlternative());
    }

    private java.util.List<String> formValues() {
        java.util.List<String> values = new java.util.ArrayList<>();
        values.add(getPrompt());
        values.add(getSentence());
        values.add(getModelAnswer());
        for (int i = 0; i < alternatives.size(); i++) values.add(alternatives.get(i));
        return values;
    }

    void open(SentenceCompletionQuestion question) {
        alternativeList.clearSelection();
        alternatives.clear();
        alternativeInput.setText("");
        status.setText("");
        if (question == null) {
            title.setText("New question");
            prompt.setText("");
            sentence.setText("");
            modelAnswer.setText("");
        } else {
            title.setText("Edit question");
            prompt.setText(question.getPrompt());
            sentence.setText(question.getIncompleteSentence());
            modelAnswer.setText(question.getModelCompletion());
            for (AlternativeCompletion alternative : question.getAlternatives()) {
                alternatives.addElement(alternative.getAlternativeText());
            }
        }
        savedForm = formValues();
        prompt.setCaretPosition(0);
        sentence.setCaretPosition(0);
        modelAnswer.setCaretPosition(0);
        updateAlternativeActions();
    }

    String getPrompt() {
        return prompt.getText();
    }

    String getSentence() {
        return sentence.getText();
    }

    String getModelAnswer() {
        return modelAnswer.getText();
    }

    List<AlternativeCompletion> getAlternatives() {
        List<AlternativeCompletion> copy = new ArrayList<>();
        for (int index = 0; index < alternatives.size(); index++) {
            copy.add(new AlternativeCompletion(null, null, alternatives.getElementAt(index), index + 1));
        }
        return copy;
    }

    boolean hasUnappliedAlternative() {
        String text = alternativeInput.getText();
        String selected = alternativeList.getSelectedValue();
        if (selected == null) {
            return !text.isEmpty();
        }
        return !selected.equals(text);
    }

    void showStatus(String message) {
        status.setText(message);
    }

    void showValidationError(ValidationResult result) {
        String field = result.getField();
        String message = result.getMessage();
        if ("prompt".equals(field)) {
            showFieldError("Prompt", message, prompt);
        } else if ("sentence".equals(field)) {
            showFieldError("Incomplete sentence", message, sentence);
        } else if ("modelCompletion".equals(field)) {
            showFieldError("Model answer", message, modelAnswer);
        } else if ("alternatives".equals(field)) {
            showFieldError("Accepted alternatives", message, alternativeInput);
        } else {
            showStatus(message);
        }
    }

    private void showFieldError(String label, String message, JComponent input) {
        showStatus(label + ": " + message);
        input.requestFocusInWindow();
    }

    void setBusy(boolean busy) {
        this.busy = busy;
        updateAlternativeActions();
    }

    private void addAlternative() {
        String text = alternativeInput.getText();
        if (text.trim().isEmpty()) {
            showFieldError("Accepted alternatives", "Enter an alternative answer first.", alternativeInput);
            return;
        }
        alternativeList.clearSelection();
        alternatives.addElement(text);
        alternativeInput.setText("");
        status.setText("");
        updateAlternativeActions();
    }

    private void updateAlternative() {
        int index = alternativeList.getSelectedIndex();
        if (index < 0) {
            return;
        }
        String text = alternativeInput.getText();
        if (text.trim().isEmpty()) {
            showFieldError("Accepted alternatives", "Enter an alternative answer first.", alternativeInput);
            return;
        }
        alternatives.set(index, text);
        status.setText("");
    }

    private void removeAlternative() {
        int index = alternativeList.getSelectedIndex();
        if (index < 0 || !confirmRemoval.test(alternatives.getElementAt(index))) {
            return;
        }
        alternativeList.clearSelection();
        alternatives.remove(index);
        alternativeInput.setText("");
        status.setText("");
        updateAlternativeActions();
    }

    private void moveAlternative(int offset) {
        int index = alternativeList.getSelectedIndex();
        int next = index + offset;
        if (index < 0 || next < 0 || next >= alternatives.size()) {
            return;
        }
        if (hasUnappliedAlternative()) {
            showStatus("Select Update before moving this alternative.");
            return;
        }
        String answer = alternatives.getElementAt(index);
        alternatives.set(index, alternatives.getElementAt(next));
        alternatives.set(next, answer);
        alternativeList.setSelectedIndex(next);
        alternativeList.ensureIndexIsVisible(next);
        status.setText("");
    }

    private void updateAlternativeActions() {
        if (busy) {
            editorState.busy();
        } else {
            editorState.edit();
        }
        editorState.child(alternativeList.getSelectedIndex(), alternatives.size());
        boolean fields = editorState.fieldsEnabled();
        prompt.setEditable(fields);
        sentence.setEditable(fields);
        modelAnswer.setEditable(fields);
        alternativeInput.setEditable(fields);
        alternativeList.setEnabled(fields);
        save.setEnabled(editorState.canSave());
        cancel.setEnabled(editorState.canCancel());
        add.setEnabled(editorState.canAddChild());
        update.setEnabled(editorState.canUpdateChild());
        remove.setEnabled(editorState.canRemoveChild());
        moveUp.setEnabled(editorState.canMoveChildUp());
        moveDown.setEnabled(editorState.canMoveChildDown());
    }

    private static JButton button(String label, String name) {
        JButton button = AppTheme.secondaryButton(label);
        button.setName("sentenceCompletion.editor." + name);
        return button;
    }

    private static JTextArea inputArea(String name, int rows) {
        JTextArea area = new JTextArea(rows, 24);
        area.setName("sentenceCompletion.editor." + name);
        area.setFont(AppTheme.FONT_RTL);
        area.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        area.setBackground(AppTheme.BG_PANEL);
        area.setForeground(AppTheme.TEXT_PRIMARY);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setMargin(new Insets(4, 8, 4, 8));
        return area;
    }

    private static JPanel field(String name, JScrollPane input) {
        JPanel panel = new JPanel(new BorderLayout(0, 2));
        panel.setOpaque(false);
        JLabel label = AppTheme.captionLabel(name);
        label.setLabelFor(input.getViewport().getView());
        panel.add(label, BorderLayout.NORTH);
        panel.add(input, BorderLayout.CENTER);
        return panel;
    }

    private static JScrollPane scrollPane(JComponent input) {
        JScrollPane scroll = new JScrollPane(input);
        scroll.setBorder(AppTheme.panelBorder());
        return scroll;
    }
}
