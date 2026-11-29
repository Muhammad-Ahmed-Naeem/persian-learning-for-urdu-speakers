package com.persianlearning.presentation.view;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JSplitPane;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import com.persianlearning.business.bo.ExerciseResultBO;
import com.persianlearning.business.exception.IncompleteResultException;
import com.persianlearning.business.exception.InvalidScoreException;
import com.persianlearning.business.exception.ResultNotAvailableException;
import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

import java.util.List;
import java.awt.BorderLayout;
import com.persianlearning.dto.ExerciseType;
import java.awt.ComponentOrientation;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.Dimension;

// UC-12 View: View Results and Corrective Feedback UI
public class ExerciseResultView implements Observer {

    private IBusinessFacade businessFacade;
    private JFrame frame;
    private JPanel mainPanel;

    private JLabel chapterTitleLabel;
    private JLabel overallScoreLabel;
    private JLabel summaryLabel;

    private JTable resultsTable;
    private DefaultTableModel resultsModel;

    private JButton btnReturnToChapter;
    private Runnable onReturnToChapter;

    private final JTextArea prompt = readingArea("سوال");
    private final JTextArea learnerAnswer = readingArea("آپ کا جواب");
    private final JTextArea modelAnswer = readingArea("نمونہ جواب");
    private final JLabel status = AppTheme.subheadingLabel(" ");
    private final JLabel score = AppTheme.subheadingLabel(" ");
    private ExerciseResultDTO displayedResult;

    public ExerciseResultView() {
        initUI();
    }

    public void setBusinessFacade(IBusinessFacade businessFacade) {
        this.businessFacade = businessFacade;
    }

    public void setOnReturnToChapter(Runnable onReturnToChapter) {
        this.onReturnToChapter = onReturnToChapter;
    }

    private void initUI() {
        mainPanel = new JPanel(new BorderLayout(0, 14));
        mainPanel.setBackground(AppTheme.BG_PAGE);
        mainPanel.setBorder(AppTheme.cardPadding());

        JPanel header = new JPanel(new BorderLayout(18, 0));
        header.setOpaque(false);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.BORDER_LIGHT));
        chapterTitleLabel = AppTheme.headingLabel("مشق کا نتیجہ");
        chapterTitleLabel.setHorizontalAlignment(JLabel.RIGHT);
        summaryLabel = AppTheme.captionLabel("کل سوالات");
        summaryLabel.setHorizontalAlignment(JLabel.RIGHT);
        JPanel chapter = new JPanel(new BorderLayout());
        chapter.setOpaque(false);
        chapter.add(chapterTitleLabel, BorderLayout.CENTER);
        chapter.add(summaryLabel, BorderLayout.SOUTH);
        overallScoreLabel = new JLabel("0.0%");
        overallScoreLabel.setFont(new Font(Font.SERIF, Font.PLAIN, 48));
        overallScoreLabel.setForeground(AppTheme.ACCENT);
        JPanel overall = new JPanel(new BorderLayout());
        overall.setOpaque(false);
        overall.add(overallScoreLabel, BorderLayout.CENTER);
        overall.add(AppTheme.captionLabel("مجموعی اسکور"), BorderLayout.SOUTH);
        header.add(overall, BorderLayout.WEST);
        header.add(chapter, BorderLayout.CENTER);
        mainPanel.add(header, BorderLayout.NORTH);

        String[] columns = new String[]{
                "نمبر", "قسم", "سوال", "آپ کا جواب", "نمونہ جواب", "اسکور ٪", "حیثیت", "تفصیلات"
        };
        resultsModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        resultsTable = new JTable(resultsModel);
        AppTheme.styleTable(resultsTable);
        resultsTable.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        resultsTable.setRowHeight(46);
        resultsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        resultsTable.getTableHeader().setReorderingAllowed(false);
        // The index shows number, type and score. The detail panel uses the full model.
        for (int column : new int[]{7, 6, 4, 3, 2}) {
            resultsTable.removeColumn(resultsTable.getColumnModel().getColumn(column));
        }
        resultsTable.getColumnModel().getColumn(0).setPreferredWidth(35);
        resultsTable.getColumnModel().getColumn(1).setPreferredWidth(150);
        resultsTable.getColumnModel().getColumn(2).setPreferredWidth(65);
        resultsTable.getAccessibleContext().setAccessibleName("سوال وار نتیجہ");
        resultsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) showSelection();
        });

        JPanel index = new JPanel(new BorderLayout(0, 10));
        index.setBackground(AppTheme.ACCENT);
        index.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JLabel indexTitle = AppTheme.subheadingLabel("سوال وار نتیجہ");
        indexTitle.setForeground(AppTheme.TEXT_ON_ACCENT);
        indexTitle.setHorizontalAlignment(JLabel.RIGHT);
        index.add(indexTitle, BorderLayout.NORTH);
        JScrollPane questions = new JScrollPane(resultsTable);
        questions.getViewport().setBackground(AppTheme.BG_PANEL);
        index.add(questions, BorderLayout.CENTER);
        index.setMinimumSize(new Dimension(185, 100));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, index, feedbackPanel());
        split.setDividerLocation(280);
        split.setBorder(null);
        split.setContinuousLayout(true);
        mainPanel.add(split, BorderLayout.CENTER);
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, AppTheme.BORDER_LIGHT));
        btnReturnToChapter = AppTheme.secondaryButton("سبق پر واپس جائیں");
        btnReturnToChapter.addActionListener(e -> returnToChapter());
        footer.add(btnReturnToChapter);
        mainPanel.add(footer, BorderLayout.SOUTH);

        if (!GraphicsEnvironment.isHeadless()) {
            frame = new JFrame("فارسی کی پہلی کتاب - نتائج مشق (Exercise Results)");
            frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            frame.setSize(1020, 640);
            frame.setLocationRelativeTo(null);
            frame.setContentPane(mainPanel);
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    returnToChapter();
                }
            });
        }
    }

    private static JTextArea readingArea(String caption) {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(AppTheme.FONT_RTL.deriveFont(22f));
        area.setBackground(AppTheme.BG_PANEL);
        area.setForeground(AppTheme.TEXT_PRIMARY);
        area.setMargin(new java.awt.Insets(4, 10, 6, 10));
        area.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        area.getAccessibleContext().setAccessibleName(caption);
        return area;
    }

    private JPanel feedbackPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(AppTheme.BG_PAGE);
        panel.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 0));
        JPanel meta = new JPanel(new BorderLayout());
        meta.setOpaque(false);
        status.setHorizontalAlignment(JLabel.RIGHT);
        meta.add(status, BorderLayout.CENTER);
        meta.add(score, BorderLayout.WEST);
        panel.add(meta, BorderLayout.NORTH);
        JPanel sections = new JPanel(new GridLayout(3, 1, 0, 10));
        sections.setOpaque(false);
        for (JTextArea area : new JTextArea[]{prompt, learnerAnswer, modelAnswer}) {
            JPanel block = new JPanel(new BorderLayout(0, 4));
            block.setOpaque(false);
            JLabel caption = AppTheme.subheadingLabel(area.getAccessibleContext().getAccessibleName());
            caption.setHorizontalAlignment(JLabel.RIGHT);
            caption.setLabelFor(area);
            block.add(caption, BorderLayout.NORTH);
            JScrollPane scroll = new JScrollPane(area, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                    JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            scroll.setBorder(AppTheme.panelBorder());
            block.add(scroll, BorderLayout.CENTER);
            sections.add(block);
        }
        panel.add(sections, BorderLayout.CENTER);
        return panel;
    }

    private void showSelection() {
        int selected = resultsTable.getSelectedRow();
        if (selected < 0) {
            prompt.setText("");
            learnerAnswer.setText("");
            modelAnswer.setText("");
            status.setText("");
            score.setText("");
            return;
        }
        int row = resultsTable.convertRowIndexToModel(selected);
        setReadingText(prompt, row, 2);
        setReadingText(learnerAnswer, row, 3);
        setReadingText(modelAnswer, row, 4);
        status.setText((String) resultsModel.getValueAt(row, 6));
        ExerciseType type = displayedResult.getQuestionResults().get(row).getExerciseType();
        if (type == ExerciseType.TRANSLATION || type == ExerciseType.PERSIAN_TYPING) {
            score.setText(resultsModel.getValueAt(row, 7) + "%");
        } else {
            score.setText(resultsModel.getValueAt(row, 5) + "%");
        }
    }

    private void setReadingText(JTextArea area, int row, int column) {
        area.setText((String) resultsModel.getValueAt(row, column));
        area.setCaretPosition(0);
    }

    // UC-12: fetch the completed result and open the result window
    public void showLatestResult() {
        try {
            if (businessFacade == null) {
                throw new ResultNotAvailableException("result",
                        "کوئی مکمل نتیجہ موجود نہیں۔ مشق جمع کروائیں، پھر نتائج دوبارہ کھولیں۔ "
                                + "(No completed result is available. Submit the exercise, then open the results again.)");
            }
            displayResult(businessFacade.getLatestExerciseResult());
            if (frame != null) {
                frame.setVisible(true);
            }
        } catch (ResultNotAvailableException ex) {
            showResultError(ex.getMessage());
        } catch (IncompleteResultException ex) {
            showResultError(ex.getMessage());
        } catch (InvalidScoreException ex) {
            showResultError(ex.getMessage());
        }
    }

    public void setVisible(boolean visible) {
        if (frame != null) {
            frame.setVisible(visible);
        }
    }

    // UC-12: fill the banner and table only after the result is complete
    public void displayResult(ExerciseResultDTO result) {
        ExerciseResultBO presenter = new ExerciseResultBO(null);
        String summary = presenter.getFormattedSummary(result);
        List<String[]> rows = presenter.buildFeedbackRows(result);

        int previousRow = displayedResult == result ? resultsTable.getSelectedRow() : 0;
        resultsTable.clearSelection();
        displayedResult = result;
        chapterTitleLabel.setText("مشق کا نتیجہ");
        if (result.getChapterTitle() != null && result.getChapterTitle().trim().length() > 0) {
            chapterTitleLabel.setText(result.getChapterTitle());
        }
        summaryLabel.setText(summary);
        overallScoreLabel.setText(ExerciseResultBO.formatDisplayScore(result.getOverallScore()) + "%");

        resultsModel.setRowCount(0);
        for (int i = 0; i < rows.size(); i++) {
            resultsModel.addRow(rows.get(i));
        }
        if (!rows.isEmpty()) {
            int selected = Math.max(0, Math.min(previousRow, rows.size() - 1));
            resultsTable.setRowSelectionInterval(selected, selected);
        }
    }

    private void showResultError(String message) {
        resultsTable.clearSelection();
        displayedResult = null;
        chapterTitleLabel.setText("مشق کا نتیجہ");
        resultsModel.setRowCount(0);
        overallScoreLabel.setText("0.0%");
        summaryLabel.setText(message);
        if (frame != null) {
            JOptionPane.showMessageDialog(frame, message, "نتائج دستیاب نہیں", JOptionPane.WARNING_MESSAGE);
            frame.setVisible(false);
        }
    }

    // UC-12: return to chapter reading view
    private void returnToChapter() {
        resultsTable.clearSelection();
        resultsModel.setRowCount(0);
        displayedResult = null;
        if (frame != null) {
            frame.setVisible(false);
        }
        if (businessFacade != null) {
            businessFacade.clearExerciseResult();
        }
        if (onReturnToChapter != null) {
            onReturnToChapter.run();
        }
    }

    JTextArea getLearnerAnswerArea() { return learnerAnswer; }
    JTextArea getModelAnswerArea() { return modelAnswer; }
    JLabel getDetailScoreLabel() { return score; }

    // Getters for programmatic testing
    public JTable getResultsTable() { return resultsTable; }
    public DefaultTableModel getResultsModel() { return resultsModel; }
    public JLabel getOverallScoreLabel() { return overallScoreLabel; }
    public String getChapterTitle() { return chapterTitleLabel.getText(); }
    public JLabel getSummaryLabel() { return summaryLabel; }
    public JButton getReturnButton() { return btnReturnToChapter; }

    @Override
    public void update(Observable subject) {
        if (frame != null && frame.isVisible()) {
            showLatestResult();
        }
    }
}
