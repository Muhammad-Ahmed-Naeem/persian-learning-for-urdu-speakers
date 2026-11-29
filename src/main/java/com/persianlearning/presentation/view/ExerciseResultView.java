package com.persianlearning.presentation.view;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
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
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.text.DecimalFormat;

// UC-12 View: View Results and Corrective Feedback UI Skeleton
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

    private final DecimalFormat scoreFormat = new DecimalFormat("0.0");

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

        // Header Panel: Score Banner
        JPanel headerPanel = new JPanel(new BorderLayout(12, 0));
        headerPanel.setBackground(AppTheme.ACCENT_LIGHT);
        headerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, AppTheme.ACCENT),
                BorderFactory.createEmptyBorder(12, 18, 12, 18)
        ));

        chapterTitleLabel = AppTheme.headingLabel("نتائج ارزیابی مشق (Evaluation Results)");
        chapterTitleLabel.setForeground(AppTheme.ACCENT);
        chapterTitleLabel.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

        summaryLabel = AppTheme.captionLabel("کل سوالات: ۰ | حل شدہ: ۰ | غیر حل شدہ: ۰");
        summaryLabel.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

        JPanel headerLeft = new JPanel(new GridLayout(2, 1, 0, 2));
        headerLeft.setOpaque(false);
        headerLeft.add(chapterTitleLabel);
        headerLeft.add(summaryLabel);

        // Overall Score Display
        overallScoreLabel = new JLabel("0.0%");
        overallScoreLabel.setFont(new Font("Segoe UI", Font.BOLD, 28));
        overallScoreLabel.setForeground(AppTheme.ACCENT);

        JPanel scoreBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        scoreBox.setOpaque(false);
        JLabel lblScoreTitle = AppTheme.subheadingLabel("مجموعی اسکور (Overall Score): ");
        scoreBox.add(lblScoreTitle);
        scoreBox.add(overallScoreLabel);

        headerPanel.add(headerLeft, BorderLayout.CENTER);
        headerPanel.add(scoreBox, BorderLayout.EAST);
        mainPanel.add(headerPanel, BorderLayout.NORTH);

        // Center Table: Per-Question Corrective Feedback
        JPanel centerPanel = new JPanel(new BorderLayout(0, 8));
        centerPanel.setOpaque(false);
        centerPanel.setBorder(BorderFactory.createCompoundBorder(
                AppTheme.panelBorder(),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));

        JLabel tableHeader = AppTheme.subheadingLabel("تفصیلی بازخورد و رہنمائی (Corrective Feedback)");
        centerPanel.add(tableHeader, BorderLayout.NORTH);

        String[] columns = new String[]{
                "#", "مشق کی قسم (Type)", "سوال / عبارت (Prompt)", "آپ کا جواب (Your Answer)", "صحیح جواب (Model Answer)", "اسکور (Score)", "حیثیت (Status)", "تفصیلات (Details)"
        };
        resultsModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        resultsTable = new JTable(resultsModel);
        if (AppTheme.FONT_RTL != null) {
            resultsTable.setFont(AppTheme.FONT_RTL);
        } else {
            resultsTable.setFont(AppTheme.FONT_BODY);
        }
        resultsTable.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        resultsTable.setRowHeight(30);

        resultsTable.getColumnModel().getColumn(0).setPreferredWidth(35);
        resultsTable.getColumnModel().getColumn(1).setPreferredWidth(125);
        resultsTable.getColumnModel().getColumn(2).setPreferredWidth(160);
        resultsTable.getColumnModel().getColumn(3).setPreferredWidth(140);
        resultsTable.getColumnModel().getColumn(4).setPreferredWidth(140);
        resultsTable.getColumnModel().getColumn(5).setPreferredWidth(60);
        resultsTable.getColumnModel().getColumn(6).setPreferredWidth(90);
        resultsTable.getColumnModel().getColumn(7).setPreferredWidth(170);

        JScrollPane scrollPane = new JScrollPane(resultsTable);
        centerPanel.add(scrollPane, BorderLayout.CENTER);
        mainPanel.add(centerPanel, BorderLayout.CENTER);

        // Bottom Action Bar
        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        bottomBar.setOpaque(false);

        btnReturnToChapter = AppTheme.primaryButton("واپس مطالعہ سبق پر جائیں (Return to Chapter) ←");
        if (AppTheme.FONT_RTL != null) {
            btnReturnToChapter.setFont(AppTheme.FONT_RTL.deriveFont(Font.BOLD, 13f));
        } else {
            btnReturnToChapter.setFont(AppTheme.FONT_BODY);
        }
        btnReturnToChapter.addActionListener(e -> returnToChapter());
        bottomBar.add(btnReturnToChapter);

        mainPanel.add(bottomBar, BorderLayout.SOUTH);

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

        if (result.getChapterTitle() != null && result.getChapterTitle().trim().length() > 0) {
            chapterTitleLabel.setText(result.getChapterTitle());
        }
        summaryLabel.setText(summary);
        overallScoreLabel.setText(ExerciseResultBO.formatDisplayScore(result.getOverallScore()) + "%");

        resultsModel.setRowCount(0);
        for (int i = 0; i < rows.size(); i++) {
            resultsModel.addRow(rows.get(i));
        }
    }

    private void showResultError(String message) {
        resultsModel.setRowCount(0);
        overallScoreLabel.setText("0.0%");
        summaryLabel.setText(message);
        if (frame != null) {
            JOptionPane.showMessageDialog(frame, message, "نتائج دستیاب نہیں", JOptionPane.WARNING_MESSAGE);
            frame.setVisible(false);
        }
    }

    // UC-12: prototype to return to chapter reading view
    private void returnToChapter() {
        // TODO: UC-12 clear result and trigger onReturnToChapter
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
