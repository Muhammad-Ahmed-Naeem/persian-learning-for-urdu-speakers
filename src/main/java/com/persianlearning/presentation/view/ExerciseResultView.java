package com.persianlearning.presentation.view;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JSplitPane;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import com.persianlearning.contract.mapper.ExerciseFeedbackMapper;
import com.persianlearning.business.exception.IncompleteResultException;
import com.persianlearning.business.exception.InvalidScoreException;
import com.persianlearning.business.exception.ResultNotAvailableException;
import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

import java.util.List;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.CardLayout;
import com.persianlearning.dto.QuestionStatus;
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

    private static final String RESULT_DISPLAY_ERROR = "نتیجہ دکھانے میں مسئلہ پیش آیا۔ دوبارہ کوشش کریں۔";
    private static final Color CORRECT_BACKGROUND = new Color(0xD5F5E3);
    private static final Color INCORRECT_BACKGROUND = new Color(0xFADBD8);
    private static final Color PARTIAL_BACKGROUND = new Color(0xFFE2C2);
    private static final Color UNANSWERED_BACKGROUND = new Color(0xEBDCE6);

    private IBusinessFacade businessFacade;
    private JFrame frame;
    private JPanel mainPanel;

    private JLabel chapterTitleLabel;
    private JLabel overallScoreLabel;
    private final JProgressBar scoreMeter = new JProgressBar(0, 1000);
    private JLabel summaryLabel;

    private JTable resultsTable;
    private DefaultTableModel resultsModel;

    private JButton btnReturnToChapter;
    private Runnable onReturnToChapter;
    private Runnable onAllChapters;
    private JButton btnAllChapters;

    private final JTextArea prompt = readingArea("سوال");
    private final JTextArea learnerAnswer = readingArea("آپ کا جواب");
    private final CardLayout answerLayout = new CardLayout();
    private final JPanel answerCards = new JPanel(answerLayout);
    private final JLabel unansweredHint = AppTheme.subheadingLabel("جواب نہیں دیا گیا");
    private final JTextArea modelAnswer = readingArea("نمونہ جواب");
    private final JLabel status = AppTheme.subheadingLabel("نتیجہ");
    private final JLabel score = AppTheme.subheadingLabel("اسکور");
    private final JLabel method = AppTheme.captionLabel("طریقہ");
    private final JButton details = AppTheme.secondaryButton("تفصیلات");
    private ExerciseResultDTO displayedResult;

    public ExerciseResultView() {
        initUI();
    }

    public void setBusinessFacade(IBusinessFacade businessFacade) {
        this.businessFacade = businessFacade;
    }

    public void setOnAllChapters(Runnable action) {
        onAllChapters = action;
    }

    public void setOnReturnToChapter(Runnable onReturnToChapter) {
        this.onReturnToChapter = onReturnToChapter;
    }

    private void initUI() {
        mainPanel = new JPanel(new BorderLayout(0, 14));
        mainPanel.setBackground(AppTheme.BG_PAGE);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        JPanel header = AppTheme.bindingHeader();
        header.setBackground(AppTheme.ACCENT);
        header.setBorder(BorderFactory.createEmptyBorder(10, 22, 12, 22));
        chapterTitleLabel = AppTheme.headingLabel("مشق کا نتیجہ");
        chapterTitleLabel.setHorizontalAlignment(JLabel.RIGHT);
        summaryLabel = AppTheme.captionLabel("کل سوالات");
        chapterTitleLabel.setForeground(AppTheme.BG_PANEL);
        summaryLabel.setForeground(AppTheme.FOCUS_HAZE);
        summaryLabel.setHorizontalAlignment(JLabel.RIGHT);
        JPanel chapter = new JPanel(new BorderLayout());
        chapter.setOpaque(false);
        chapter.add(chapterTitleLabel, BorderLayout.CENTER);
        chapter.add(summaryLabel, BorderLayout.SOUTH);
        overallScoreLabel = new JLabel("۰٪");
        overallScoreLabel.setFont(new Font(Font.SERIF, Font.PLAIN, 48));
        overallScoreLabel.setForeground(AppTheme.BG_PANEL);
        JPanel overall = new JPanel(new BorderLayout());
        overall.setOpaque(false);
        overall.add(overallScoreLabel, BorderLayout.CENTER);
        scoreMeter.setUI(new javax.swing.plaf.basic.BasicProgressBarUI() {
            @Override protected int getCellSpacing() { return 0; }
        });
        scoreMeter.setBorder(BorderFactory.createEmptyBorder());
        scoreMeter.setPreferredSize(new Dimension(120, 5));
        scoreMeter.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        scoreMeter.setBackground(AppTheme.BORDER_LIGHT);
        scoreMeter.setForeground(AppTheme.FOCUS_HAZE);
        scoreMeter.getAccessibleContext().setAccessibleName("مجموعی اسکور");
        scoreMeter.setVisible(false);
        JPanel scoreFooter = new JPanel(new BorderLayout(0, 2));
        scoreFooter.setOpaque(false);
        scoreFooter.add(scoreMeter, BorderLayout.NORTH);
        JLabel scoreCaption = AppTheme.captionLabel("مجموعی اسکور");
        scoreCaption.setForeground(AppTheme.BG_PANEL);
        scoreFooter.add(scoreCaption, BorderLayout.SOUTH);
        overall.add(scoreFooter, BorderLayout.SOUTH);
        header.add(overall, BorderLayout.WEST);
        header.add(chapter, BorderLayout.CENTER);
        mainPanel.add(header, BorderLayout.NORTH);

        String[] columns = new String[]{
                "نمبر", "قسم", "سوال", "آپ کا جواب", "نمونہ جواب", "اسکور", "حیثیت", "تفصیلات"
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
        resultsTable.setRowHeight(Math.max(46, resultsTable.getFontMetrics(resultsTable.getFont()).getHeight() + 8));
        resultsTable.getTableHeader().setFont(AppTheme.FONT_RTL.deriveFont(Font.BOLD));
        resultsTable.getTableHeader().setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        resultsTable.getTableHeader().setDefaultRenderer(new javax.swing.table.DefaultTableCellRenderer() {
            @Override public java.awt.Component getTableCellRendererComponent(JTable table, Object value,
                    boolean selected, boolean focused, int row, int column) {
                super.getTableCellRendererComponent(table, value, selected, focused, row, column);
                setFont(table.getTableHeader().getFont());
                setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
                setHorizontalAlignment(column == 1 ? JLabel.RIGHT : JLabel.CENTER);
                setBackground(AppTheme.ACCENT_LIGHT);
                setForeground(AppTheme.ACCENT);
                setBorder(BorderFactory.createEmptyBorder(5, 6, 5, 6));
                return this;
            }
        });
        useTabTraversal(resultsTable);
        resultsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        resultsTable.getTableHeader().setReorderingAllowed(false);
        // The index shows number, type and score. The detail panel uses the full model.
        for (int column : new int[]{7, 6, 4, 3, 2}) {
            resultsTable.removeColumn(resultsTable.getColumnModel().getColumn(column));
        }
        int indexWidth = configureIndexColumns();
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
        JScrollPane questions = new JScrollPane(resultsTable,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        questions.getViewport().setBackground(AppTheme.BG_PANEL);
        AppTheme.applySlimScrollBars(questions);
        index.add(questions, BorderLayout.CENTER);
        index.setMinimumSize(new Dimension(indexWidth + 36, 100));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, index, feedbackPanel());
        split.setDividerLocation(Math.max(290, index.getMinimumSize().width));
        split.setBorder(null);
        split.setContinuousLayout(true);
        mainPanel.add(split, BorderLayout.CENTER);
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, AppTheme.BORDER_LIGHT));
        btnReturnToChapter = AppTheme.primaryButton("اسی سبق پر واپس جائیں");
        btnReturnToChapter.addActionListener(e -> leaveResult(onReturnToChapter));
        btnAllChapters = AppTheme.secondaryButton("تمام اسباق");
        btnAllChapters.addActionListener(e -> leaveResult(onAllChapters));
        footer.add(btnAllChapters);
        footer.add(btnReturnToChapter);
        mainPanel.add(footer, BorderLayout.SOUTH);

        if (!GraphicsEnvironment.isHeadless()) {
            frame = AppTheme.frame("فارسی کی پہلی کتاب - نتائج مشق (Exercise Results)");
            frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            frame.setMinimumSize(new Dimension(720, 480));
            frame.setSize(1180, 760);
            frame.setLocationRelativeTo(null);
            frame.setContentPane(mainPanel);
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    leaveResult(onReturnToChapter);
                }
            });
        }
    }

    private int configureIndexColumns() {
        java.awt.FontMetrics body = resultsTable.getFontMetrics(resultsTable.getFont());
        java.awt.FontMetrics header = resultsTable.getTableHeader().getFontMetrics(
                resultsTable.getTableHeader().getFont());
        int[] bodyWidths = {body.stringWidth("۹۹"), body.stringWidth("کثیر الانتخاب"),
                body.stringWidth("۱۰۰٪")};
        int total = 0;
        for (int index = 0; index < bodyWidths.length; index++) {
            javax.swing.table.TableColumn column = resultsTable.getColumnModel().getColumn(index);
            int minimum = Math.max(header.stringWidth(column.getHeaderValue().toString()), bodyWidths[index]) + 16;
            column.setMinWidth(minimum);
            column.setPreferredWidth(minimum + (index == 1 ? 22 : 2));
            final int alignment = index == 1 ? JLabel.RIGHT : JLabel.CENTER;
            column.setCellRenderer(new javax.swing.table.DefaultTableCellRenderer() {
                @Override public java.awt.Component getTableCellRendererComponent(JTable table, Object value,
                        boolean selected, boolean focused, int row, int column) {
                    super.getTableCellRendererComponent(table, value, selected, focused, row, column);
                    setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
                    setHorizontalAlignment(alignment);
                    return this;
                }
            });
            total += minimum;
        }
        return total;
    }

    // Arrow keys browse rows or text; Tab moves to the next control.
    private static void useTabTraversal(javax.swing.JComponent component) {
        java.awt.KeyboardFocusManager manager = java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager();
        for (int direction : new int[]{java.awt.KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS,
                java.awt.KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS}) {
            component.setFocusTraversalKeys(direction, manager.getDefaultFocusTraversalKeys(direction));
        }
    }

    private static JTextArea readingArea(String caption) {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        useTabTraversal(area);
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
        status.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
        status.setHorizontalAlignment(JLabel.RIGHT);
        score.setHorizontalAlignment(JLabel.RIGHT);
        method.setHorizontalAlignment(JLabel.RIGHT);
        meta.add(status, BorderLayout.WEST);
        JPanel values = new JPanel(new BorderLayout(0, 2));
        values.setOpaque(false);
        values.add(score, BorderLayout.NORTH);
        values.add(method, BorderLayout.SOUTH);
        method.setVisible(false);
        details.setVisible(false);
        details.addActionListener(e -> setDetailsOpen(!method.isVisible()));
        meta.add(details, BorderLayout.EAST);
        meta.add(values, BorderLayout.SOUTH);
        panel.add(meta, BorderLayout.NORTH);
        JPanel sections = new JPanel(new GridLayout(2, 1, 0, 10));
        GridLayout comparisonLayout = new GridLayout(1, 2, 12, 8);
        JPanel comparison = new JPanel(comparisonLayout);
        comparison.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        comparison.setOpaque(false);
        comparison.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent event) {
                int rows = comparison.getWidth() < 520 ? 2 : 1;
                if (rows != comparisonLayout.getRows()) {
                    comparisonLayout.setRows(rows);
                    comparison.revalidate();
                }
            }
        });
        sections.setOpaque(false);
        for (JTextArea area : new JTextArea[]{prompt, learnerAnswer, modelAnswer}) {
            JPanel block = new JPanel(new BorderLayout(0, 4));
            block.setBackground(AppTheme.BG_PANEL);
            block.setBorder(BorderFactory.createCompoundBorder(AppTheme.panelBorder(),
                    BorderFactory.createEmptyBorder(4, 10, 5, 10)));
            JLabel caption = AppTheme.subheadingLabel(area.getAccessibleContext().getAccessibleName());
            caption.setHorizontalAlignment(JLabel.RIGHT);
            caption.setLabelFor(area);
            caption.setForeground(AppTheme.ACCENT);
            caption.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.BORDER_LIGHT));
            block.add(caption, BorderLayout.NORTH);
            JScrollPane scroll = new JScrollPane(area, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                    JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            scroll.setBorder(BorderFactory.createEmptyBorder());
            AppTheme.applySlimScrollBars(scroll);
            block.add(scroll, BorderLayout.CENTER);
            if (area == learnerAnswer) {
                unansweredHint.setForeground(new Color(0x654459));
                unansweredHint.setBackground(UNANSWERED_BACKGROUND);
                unansweredHint.setOpaque(true);
                unansweredHint.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
                JPanel hintPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
                hintPanel.setOpaque(false);
                hintPanel.add(unansweredHint);
                answerCards.setOpaque(false);
                answerCards.add(block, "answer");
                answerCards.add(hintPanel, "unanswered");
                comparison.add(answerCards);
            } else if (area == modelAnswer) {
                comparison.add(block);
            } else {
                sections.add(block);
            }
        }
        sections.add(comparison);
        panel.add(sections, BorderLayout.CENTER);
        return panel;
    }

    private void setDetailsOpen(boolean open) {
        method.setVisible(open);
        details.setText(open ? "تفصیلات بند کریں" : "تفصیلات");
    }

    private void showSelection() {
        setDetailsOpen(false);
        int selected = resultsTable.getSelectedRow();
        if (selected < 0) {
            prompt.setText("");
            learnerAnswer.setText("");
            answerLayout.show(answerCards, "answer");
            modelAnswer.setText("");
            status.setText("");
            status.setOpaque(false);
            score.setText("");
            details.setVisible(false);
            return;
        }
        int row = resultsTable.convertRowIndexToModel(selected);
        setReadingText(prompt, row, 2);
        setReadingText(learnerAnswer, row, 3);
        setReadingText(modelAnswer, row, 4);
        status.setText((String) resultsModel.getValueAt(row, 6));
        QuestionStatus selectedStatus = displayedResult.getQuestionResults().get(row).getStatus();
        answerLayout.show(answerCards, selectedStatus == QuestionStatus.UNANSWERED ? "unanswered" : "answer");
        updateStatusBackground(selectedStatus);
        ExerciseType type = displayedResult.getQuestionResults().get(row).getExerciseType();
        String percent = (String) resultsModel.getValueAt(row, 5);
        boolean translation = type == ExerciseType.TRANSLATION;
        boolean similarity = translation || type == ExerciseType.PERSIAN_TYPING;
        details.setVisible(similarity);
        if (similarity) {
            score.setText((translation ? "ترجمے کی مماثلت: " : "لکھائی کی مماثلت: ") + percent);
            method.setText((String) resultsModel.getValueAt(row, 7));
        } else {
            score.setText("اسکور: " + percent);
        }
    }

    private void updateStatusBackground(QuestionStatus questionStatus) {
        switch (questionStatus) {
            case CORRECT: status.setBackground(CORRECT_BACKGROUND); break;
            case INCORRECT: status.setBackground(INCORRECT_BACKGROUND); break;
            case PARTIALLY_CORRECT: status.setBackground(PARTIAL_BACKGROUND); break;
            case UNANSWERED: status.setBackground(UNANSWERED_BACKGROUND); break;
            default:
                status.setOpaque(false);
                return;
        }
        status.setOpaque(true);
    }

    private static String urduPercent(String formatted) {
        StringBuilder text = new StringBuilder();
        if (formatted.endsWith(".0")) {
            formatted = formatted.substring(0, formatted.length() - 2);
        }
        for (char c : formatted.toCharArray()) {
            int index = "0123456789.%".indexOf(c);
            text.append(index < 0 ? c : "۰۱۲۳۴۵۶۷۸۹٫٪".charAt(index));
        }
        return text.append('٪').toString();
    }

    private void setReadingText(JTextArea area, int row, int column) {
        area.setText((String) resultsModel.getValueAt(row, column));
        area.setCaretPosition(0);
    }

    // UC-12: fetch the completed result and open the result window
    public void showLatestResult() {
        try {
            if (businessFacade == null) {
                showResultError(RESULT_DISPLAY_ERROR);
                return;
            }
            displayResult(businessFacade.getLatestExerciseResult());
            if (frame != null && !frame.isVisible()) {
                frame.setVisible(true);
                resultsTable.requestFocusInWindow();
            }
        } catch (ResultNotAvailableException ex) {
            showResultError("نتیجہ دیکھنے کے لیے پہلے مشق جمع کریں۔");
        } catch (IncompleteResultException | InvalidScoreException ex) {
            showResultError(RESULT_DISPLAY_ERROR);
        }
    }

    public void setVisible(boolean visible) {
        if (frame != null) {
            frame.setVisible(visible);
        }
    }

    // UC-12: fill the banner and table only after the result is complete
    public void displayResult(ExerciseResultDTO result) {
        ExerciseFeedbackMapper presenter = new ExerciseFeedbackMapper();
        String summary = presenter.getFormattedSummary(result);
        List<String[]> rows = presenter.mapResult(result);

        int previousRow = displayedResult == result ? resultsTable.getSelectedRow() : 0;
        resultsTable.clearSelection();
        displayedResult = result;
        chapterTitleLabel.setText("مشق کا نتیجہ");
        if (result.getChapterTitle() != null && result.getChapterTitle().trim().length() > 0) {
            chapterTitleLabel.setText(result.getChapterTitle());
        }
        summaryLabel.setText(summary);
        String formattedScore = ExerciseFeedbackMapper.formatDisplayScore(result.getOverallScore());
        overallScoreLabel.setText(urduPercent(formattedScore));
        scoreMeter.setValue((int) Math.round(Double.parseDouble(formattedScore) * 10));
        scoreMeter.getAccessibleContext().setAccessibleDescription(overallScoreLabel.getText());
        scoreMeter.setVisible(true);

        resultsModel.setRowCount(0);
        for (String[] row : rows) {
            row[5] = urduPercent(row[5]);
            resultsModel.addRow(row);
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
        overallScoreLabel.setText("۰٪");
        scoreMeter.setVisible(false);
        summaryLabel.setText(message);
        if (frame != null) {
            JOptionPane.showMessageDialog(frame, message, "نتائج دستیاب نہیں", JOptionPane.WARNING_MESSAGE);
            frame.setVisible(false);
        }
    }

    private void leaveResult(Runnable destination) {
        resultsTable.clearSelection();
        resultsModel.setRowCount(0);
        displayedResult = null;
        if (frame != null) {
            frame.setVisible(false);
        }
        if (businessFacade != null) {
            businessFacade.clearExerciseResult();
        }
        if (destination != null) {
            destination.run();
        }
    }

    JLabel getUnansweredHint() { return unansweredHint; }
    JTextArea getLearnerAnswerArea() { return learnerAnswer; }
    JTextArea getModelAnswerArea() { return modelAnswer; }
    JButton getDetailsButton() { return details; }
    JLabel getMethodLabel() { return method; }
    JProgressBar getScoreMeter() { return scoreMeter; }
    JLabel getStatusLabel() { return status; }
    JLabel getDetailScoreLabel() { return score; }

    // Getters for programmatic testing
    public JTable getResultsTable() { return resultsTable; }
    public DefaultTableModel getResultsModel() { return resultsModel; }
    public JLabel getOverallScoreLabel() { return overallScoreLabel; }
    public String getChapterTitle() { return chapterTitleLabel.getText(); }
    public JLabel getSummaryLabel() { return summaryLabel; }
    JButton getAllChaptersButton() { return btnAllChapters; }
    public JButton getReturnButton() { return btnReturnToChapter; }

    @Override
    public void update(Observable subject) {
        if (!javax.swing.SwingUtilities.isEventDispatchThread()) {
            javax.swing.SwingUtilities.invokeLater(() -> update(subject));
            return;
        }
        if (frame != null && frame.isVisible()) {
            showLatestResult();
        }
    }
}
