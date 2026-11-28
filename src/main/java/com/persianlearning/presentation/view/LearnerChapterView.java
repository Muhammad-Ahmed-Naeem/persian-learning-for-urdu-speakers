package com.persianlearning.presentation.view;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.business.state.ScreenContext;
import com.persianlearning.dto.Chapter;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

import java.awt.BorderLayout;
import java.awt.ComponentOrientation;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;
import java.util.concurrent.ExecutionException;

// UC-10 View: Browse, Select, and Read a Chapter UI Skeleton
public class LearnerChapterView implements Observer {

    private static final String SELECT_CHAPTER = "براہ کرم مطالعہ کے لیے سبق منتخب کریں";
    private static final String LOAD_ERROR = "اسباق لوڈ نہیں ہو سکے۔ دوبارہ کوشش کریں۔";

    private IBusinessFacade businessFacade;
    private JFrame frame;
    private JPanel mainPanel;

    private DefaultListModel<Chapter> chaptersModel;
    private JList<Chapter> chaptersList;

    private JLabel selectedChapterLabel;
    private JPanel readingContentPanel;
    private JScrollPane readingScrollPane;

    private DefaultTableModel glossaryModel;
    private JTable glossaryTable;

    private JButton btnProceedToExercise;
    private JButton btnBack;
    private JLabel statusLabel;

    private String selectedChapterId;
    private String selectedChapterTitle;
    private Runnable onBack;
    private Runnable onProceedToExercise;
    private boolean portalOpen;
    private SwingWorker<List<Chapter>, Void> chapterLoader;

    private final ScreenContext screenState = new ScreenContext();

    public LearnerChapterView() {
        initUI();
    }

    public void setBusinessFacade(IBusinessFacade businessFacade) {
        this.businessFacade = businessFacade;
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    public void setOnProceedToExercise(Runnable onProceedToExercise) {
        this.onProceedToExercise = onProceedToExercise;
    }

    private void initUI() {
        mainPanel = new JPanel(new BorderLayout(0, 10));
        mainPanel.setBackground(AppTheme.BG_PAGE);
        mainPanel.setBorder(AppTheme.cardPadding());

        // Header
        JPanel headerPanel = new JPanel(new BorderLayout(12, 0));
        headerPanel.setBackground(AppTheme.ACCENT_LIGHT);
        headerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, AppTheme.ACCENT),
                BorderFactory.createEmptyBorder(10, 16, 10, 16)
        ));

        btnBack = AppTheme.secondaryButton("← واپسی (صفحہ انتخاب)");
        btnBack.addActionListener(e -> goBack());

        JLabel titleLabel = AppTheme.headingLabel("مطالعہ اسباق (شعبہ زبان آموز)");
        titleLabel.setForeground(AppTheme.ACCENT);
        selectedChapterLabel = AppTheme.captionLabel("سبق پڑھنے کے لیے بائیں جانب فہرست میں سے انتخاب کریں");

        JPanel titleBlock = new JPanel(new GridLayout(2, 1, 0, 2));
        titleBlock.setOpaque(false);
        titleBlock.add(titleLabel);
        titleBlock.add(selectedChapterLabel);

        headerPanel.add(btnBack, BorderLayout.WEST);
        headerPanel.add(titleBlock, BorderLayout.CENTER);
        mainPanel.add(headerPanel, BorderLayout.NORTH);

        // Center Split: Left Chapter List, Right Reading and Glossary
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setResizeWeight(0.28);
        splitPane.setOpaque(false);
        splitPane.setBorder(null);

        // Left: Available Chapters
        JPanel leftPanel = new JPanel(new BorderLayout(0, 8));
        leftPanel.setOpaque(false);
        leftPanel.setBorder(BorderFactory.createCompoundBorder(
                AppTheme.panelBorder(),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));

        JLabel leftHeader = AppTheme.subheadingLabel("فہرست اسباق (دستیاب اسباق)");
        leftPanel.add(leftHeader, BorderLayout.NORTH);

        chaptersModel = new DefaultListModel<>();
        chaptersList = new JList<>(chaptersModel);
        if (AppTheme.FONT_RTL != null) {
            chaptersList.setFont(AppTheme.FONT_RTL);
        } else {
            chaptersList.setFont(AppTheme.FONT_BODY);
        }
        chaptersList.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        chaptersList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        chaptersList.setCellRenderer((list, value, index, isSelected, cellHasFocus) -> {
            JLabel label = new JLabel();
            if (value != null) {
                label.setText((index + 1) + ". " + value.getTitle());
            }
            if (AppTheme.FONT_RTL != null) {
                label.setFont(AppTheme.FONT_RTL);
            } else {
                label.setFont(AppTheme.FONT_BODY);
            }
            label.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
            label.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
            if (isSelected) {
                label.setBackground(AppTheme.ACCENT);
                label.setForeground(java.awt.Color.WHITE);
                label.setOpaque(true);
            }
            return label;
        });

        chaptersList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onChapterSelected();
            }
        });

        JScrollPane chaptersScroll = new JScrollPane(chaptersList);
        leftPanel.add(chaptersScroll, BorderLayout.CENTER);
        splitPane.setLeftComponent(leftPanel);

        // Right: Reading and Content
        JPanel rightPanel = new JPanel(new BorderLayout(0, 10));
        rightPanel.setOpaque(false);
        rightPanel.setBorder(BorderFactory.createCompoundBorder(
                AppTheme.panelBorder(),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)
        ));

        readingContentPanel = new JPanel();
        readingContentPanel.setLayout(new BoxLayout(readingContentPanel, BoxLayout.Y_AXIS));
        readingContentPanel.setOpaque(false);

        readingScrollPane = new JScrollPane(readingContentPanel);
        readingScrollPane.setBorder(null);
        readingScrollPane.setOpaque(false);
        readingScrollPane.getViewport().setOpaque(false);
        rightPanel.add(readingScrollPane, BorderLayout.CENTER);

        // Glossary panel below reading content
        JPanel glossaryPanel = new JPanel(new BorderLayout(0, 4));
        glossaryPanel.setOpaque(false);
        glossaryPanel.setBorder(BorderFactory.createTitledBorder("فرہنگ و لغت (واژگان سبق)"));

        glossaryModel = new DefaultTableModel(new String[]{"فارسی واژہ (Persian Word)", "اردو معنی (Urdu Meaning)"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        glossaryTable = new JTable(glossaryModel);
        glossaryTable.setFont(AppTheme.FONT_RTL);
        glossaryTable.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        glossaryTable.setRowHeight(24);
        JScrollPane glossaryScroll = new JScrollPane(glossaryTable);
        glossaryScroll.setPreferredSize(new Dimension(400, 110));
        glossaryPanel.add(glossaryScroll, BorderLayout.CENTER);

        rightPanel.add(glossaryPanel, BorderLayout.SOUTH);
        splitPane.setRightComponent(rightPanel);
        mainPanel.add(splitPane, BorderLayout.CENTER);

        // Bottom Action Bar
        JPanel bottomBar = new JPanel(new BorderLayout());
        bottomBar.setOpaque(false);

        statusLabel = AppTheme.captionLabel(SELECT_CHAPTER);
        bottomBar.add(statusLabel, BorderLayout.WEST);

        btnProceedToExercise = AppTheme.primaryButton("مشق حل کریں (Proceed to Exercises) ←");
        if (AppTheme.FONT_RTL != null) {
            btnProceedToExercise.setFont(AppTheme.FONT_RTL.deriveFont(java.awt.Font.BOLD, 13f));
        } else {
            btnProceedToExercise.setFont(AppTheme.FONT_BODY);
        }
        btnProceedToExercise.setEnabled(false);
        btnProceedToExercise.addActionListener(e -> proceedToExercises());

        bottomBar.add(btnProceedToExercise, BorderLayout.EAST);
        mainPanel.add(bottomBar, BorderLayout.SOUTH);

        if (!GraphicsEnvironment.isHeadless()) {
            frame = new JFrame("فارسی کی پہلی کتاب - مطالعہ اسباق (Learner Portal)");
            frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            frame.setSize(980, 680);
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

    public void showPortal() {
        setVisible(true);
        loadChapters();
    }

    public void setVisible(boolean visible) {
        portalOpen = visible;
        if (!visible) {
            cancelChapterLoad();
        }
        if (frame != null) {
            frame.setVisible(visible);
        }
    }

    public void loadChapters() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::loadChapters);
            return;
        }
        cancelChapterLoad();
        IBusinessFacade facade = businessFacade;
        if (facade == null) {
            statusLabel.setText(LOAD_ERROR);
            return;
        }

        statusLabel.setText("اسباق لوڈ ہو رہے ہیں…");
        chapterLoader = new SwingWorker<List<Chapter>, Void>() {
            @Override
            protected List<Chapter> doInBackground() {
                return facade.getLearnerChapters();
            }

            @Override
            protected void done() {
                if (chapterLoader != this) {
                    return;
                }
                chapterLoader = null;
                try {
                    displayChapters(get());
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    statusLabel.setText(LOAD_ERROR);
                } catch (ExecutionException failure) {
                    statusLabel.setText(LOAD_ERROR);
                }
            }
        };
        chapterLoader.execute();
    }

    private void displayChapters(List<Chapter> chapters) {
        Chapter previousSelection = chaptersList.getSelectedValue();
        chaptersModel.clear();
        for (Chapter chapter : chapters) {
            chaptersModel.addElement(chapter);
            if (previousSelection != null && previousSelection.getChapterId().equals(chapter.getChapterId())) {
                chaptersList.setSelectedIndex(chaptersModel.size() - 1);
            }
        }
        if (chaptersModel.isEmpty()) {
            statusLabel.setText("ابھی کوئی سبق دستیاب نہیں ہے۔");
        } else {
            statusLabel.setText(SELECT_CHAPTER);
        }
    }

    private void cancelChapterLoad() {
        SwingWorker<List<Chapter>, Void> previous = chapterLoader;
        chapterLoader = null;
        if (previous != null) {
            previous.cancel(true);
        }
    }

    // UC-10: prototype for selecting a chapter and loading its components
    private void onChapterSelected() {
        // TODO: UC-10 get selected chapter from list
        // Call loadChapterContent and loadChapterGlossary
        // Verify businessFacade.canAttemptExercise before enabling btnProceedToExercise
    }

    // UC-10: prototype to display chapter components in configured order
    public void loadChapterContent(String chapterId) {
        // TODO: UC-10 render instructional components in orderIndex order with RTL support
    }

    // UC-10: prototype to populate chapter glossary table
    public void loadChapterGlossary(String chapterId) {
        // TODO: UC-10 populate glossaryModel with glossary entries from businessFacade
    }

    // UC-10: prototype to navigate from reading view to exercise attempt
    public void proceedToExercises() {
        // TODO: UC-10 execute onProceedToExercise callback
        if (selectedChapterId != null && onProceedToExercise != null) {
            onProceedToExercise.run();
        }
    }

    private void goBack() {
        setVisible(false);
        if (onBack != null) {
            onBack.run();
        }
    }

    // Getters for tests
    public JList<Chapter> getChaptersList() { return chaptersList; }
    public DefaultListModel<Chapter> getChaptersModel() { return chaptersModel; }
    public JTable getGlossaryTable() { return glossaryTable; }
    public DefaultTableModel getGlossaryModel() { return glossaryModel; }
    public JButton getProceedButton() { return btnProceedToExercise; }
    public JLabel getStatusLabel() { return statusLabel; }
    public String getSelectedChapterId() { return selectedChapterId; }
    public String getSelectedChapterTitle() { return selectedChapterTitle; }

    @Override
    public void update(Observable subject) {
        SwingUtilities.invokeLater(() -> {
            if (portalOpen) {
                loadChapters();
            }
        });
    }
}
