package com.persianlearning.presentation.view;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JEditorPane;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterComponent;
import com.persianlearning.dto.ComponentType;
import com.persianlearning.dto.GlossaryEntry;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

import java.awt.BorderLayout;
import java.awt.ComponentOrientation;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;

// UC-10 View: Browse, select, and read a chapter
public class LearnerChapterView implements Observer {

    private static final Logger LOGGER = Logger.getLogger(LearnerChapterView.class.getName());
    private static final String SELECT_CHAPTER = "براہ کرم مطالعہ کے لیے سبق منتخب کریں";
    private static final String NO_CHAPTERS = "ابھی کوئی سبق دستیاب نہیں ہے۔";
    private static final String LOAD_ERROR = "اسباق لوڈ نہیں ہو سکے۔ دوبارہ کوشش کریں۔";
    private static final String READING_LOAD = "سبق کا مواد لوڈ ہو رہا ہے…";
    private static final String READING_ERROR = "سبق کا مواد لوڈ نہیں ہو سکا۔ دوبارہ کوشش کریں۔";
    private static final String NO_READING = "اس سبق کا مطالعہ مواد ابھی دستیاب نہیں ہے۔";
    private static final String NO_SECTION_TEXT = "اس حصے کا مواد ابھی دستیاب نہیں ہے۔";
    private static final String GLOSSARY_LOADING = "فرہنگ لوڈ ہو رہی ہے…";
    private static final String GLOSSARY_EMPTY = "اس سبق کی فرہنگ میں ابھی کوئی لفظ دستیاب نہیں ہے۔";
    private static final String GLOSSARY_ERROR = "فرہنگ لوڈ نہیں ہو سکی۔ دوبارہ کوشش کریں۔";
    private static final String EXERCISE_LOADING = "مشق کی دستیابی جانچی جا رہی ہے…";
    private static final String EXERCISE_UNAVAILABLE = "اس سبق کی مشق ابھی دستیاب نہیں ہے۔";
    private static final String EXERCISE_ERROR = "مشق کی دستیابی معلوم نہیں ہو سکی۔ دوبارہ کوشش کریں۔";
    private static final String EXERCISE_START_ERROR = "مشق شروع نہیں ہو سکی۔ دوبارہ کوشش کریں۔";

    private IBusinessFacade businessFacade;
    private JFrame frame;
    private JPanel mainPanel;

    private DefaultListModel<Chapter> chaptersModel;
    private JList<Chapter> chaptersList;
    private JLabel chapterListStatusLabel;

    private JLabel selectedChapterLabel;
    private JTextPane readingPane;

    private DefaultTableModel glossaryModel;
    private JTable glossaryTable;
    private JLabel glossaryStatusLabel;

    private JButton btnProceedToExercise;
    private JButton btnBack;
    private JLabel readingStatusLabel;
    private JLabel exerciseStatusLabel;

    private String selectedChapterId;
    private String selectedChapterTitle;
    private Runnable onBack;
    private Runnable onProceedToExercise;
    private boolean portalOpen;
    private boolean refreshingChapterList;
    private SwingWorker<List<Chapter>, Void> chapterLoader;
    private SwingWorker<List<ChapterComponent>, Void> readingLoader;
    private SwingWorker<List<GlossaryEntry>, Void> glossaryLoader;
    private SwingWorker<Boolean, Void> exerciseAvailabilityLoader;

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
        selectedChapterLabel = AppTheme.captionLabel(SELECT_CHAPTER);
        selectedChapterLabel.setFont(AppTheme.FONT_RTL);
        selectedChapterLabel.setHorizontalAlignment(JLabel.RIGHT);
        selectedChapterLabel.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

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
            if (!e.getValueIsAdjusting() && !refreshingChapterList) {
                onChapterSelected();
            }
        });

        JScrollPane chaptersScroll = new JScrollPane(chaptersList);
        leftPanel.add(chaptersScroll, BorderLayout.CENTER);
        chapterListStatusLabel = AppTheme.captionLabel(SELECT_CHAPTER);
        chapterListStatusLabel.setFont(AppTheme.FONT_RTL.deriveFont(13f));
        chapterListStatusLabel.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        chapterListStatusLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        leftPanel.add(chapterListStatusLabel, BorderLayout.SOUTH);
        splitPane.setLeftComponent(leftPanel);

        // Right: Reading and Content
        JPanel rightPanel = new JPanel(new BorderLayout(0, 10));
        rightPanel.setOpaque(false);
        rightPanel.setBorder(BorderFactory.createCompoundBorder(
                AppTheme.panelBorder(),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)
        ));

        readingPane = new JTextPane() {
            @Override
            public boolean getScrollableTracksViewportWidth() {
                return true;
            }
        };
        readingPane.setEditable(false);
        readingPane.setOpaque(false);
        readingPane.setFont(AppTheme.FONT_RTL.deriveFont(16f));
        readingPane.setForeground(AppTheme.TEXT_PRIMARY);
        readingPane.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        readingPane.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        readingPane.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        readingPane.getAccessibleContext().setAccessibleName("سبق کا مطالعہ مواد");
        showReadingMessage(SELECT_CHAPTER);

        JScrollPane readingScrollPane = new JScrollPane(readingPane);
        readingScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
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
        glossaryTable.getAccessibleContext().setAccessibleName("سبق کی فرہنگ");
        DefaultTableCellRenderer glossaryCell = new DefaultTableCellRenderer();
        glossaryCell.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        glossaryCell.setHorizontalAlignment(SwingConstants.RIGHT);
        glossaryTable.setDefaultRenderer(Object.class, glossaryCell);

        JScrollPane glossaryScroll = new JScrollPane(glossaryTable);
        glossaryScroll.setPreferredSize(new Dimension(400, 110));
        glossaryPanel.add(glossaryScroll, BorderLayout.CENTER);

        glossaryStatusLabel = AppTheme.captionLabel(" ");
        glossaryStatusLabel.setFont(AppTheme.FONT_RTL.deriveFont(13f));
        glossaryStatusLabel.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        glossaryStatusLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        glossaryPanel.add(glossaryStatusLabel, BorderLayout.SOUTH);

        rightPanel.add(glossaryPanel, BorderLayout.SOUTH);
        splitPane.setRightComponent(rightPanel);
        mainPanel.add(splitPane, BorderLayout.CENTER);

        // Bottom Action Bar
        JPanel bottomBar = new JPanel(new BorderLayout(8, 4));
        bottomBar.setOpaque(false);

        readingStatusLabel = AppTheme.captionLabel(" ");
        bottomBar.add(readingStatusLabel, BorderLayout.WEST);

        btnProceedToExercise = AppTheme.primaryButton("مشق حل کریں (Proceed to Exercises) ←");
        if (AppTheme.FONT_RTL != null) {
            btnProceedToExercise.setFont(AppTheme.FONT_RTL.deriveFont(java.awt.Font.BOLD, 13f));
        } else {
            btnProceedToExercise.setFont(AppTheme.FONT_BODY);
        }
        btnProceedToExercise.setEnabled(false);
        btnProceedToExercise.addActionListener(e -> proceedToExercises());

        bottomBar.add(btnProceedToExercise, BorderLayout.EAST);
        exerciseStatusLabel = AppTheme.captionLabel(" ");
        exerciseStatusLabel.setFont(AppTheme.FONT_RTL.deriveFont(13f));
        exerciseStatusLabel.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        exerciseStatusLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        bottomBar.add(exerciseStatusLabel, BorderLayout.SOUTH);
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
            cancelReadingLoad();
            resetExerciseAvailability();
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
        resetExerciseAvailability();
        IBusinessFacade facade = businessFacade;
        if (facade == null) {
            chapterListStatusLabel.setText(LOAD_ERROR);
            return;
        }

        chapterListStatusLabel.setText("اسباق لوڈ ہو رہے ہیں…");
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
                    chapterListStatusLabel.setText(LOAD_ERROR);
                } catch (ExecutionException failure) {
                    chapterListStatusLabel.setText(LOAD_ERROR);
                }
            }
        };
        chapterLoader.execute();
    }

    private void displayChapters(List<Chapter> chapters) {
        Chapter previousSelection = chaptersList.getSelectedValue();
        int restoredIndex = -1;
        refreshingChapterList = true;
        try {
            chaptersModel.clear();
            for (Chapter chapter : chapters) {
                chaptersModel.addElement(chapter);
                if (previousSelection != null && previousSelection.getChapterId().equals(chapter.getChapterId())) {
                    restoredIndex = chaptersModel.size() - 1;
                }
            }
            chaptersList.setSelectedIndex(restoredIndex);
        } finally {
            refreshingChapterList = false;
        }
        onChapterSelected();
        if (chapters.isEmpty()) {
            chapterListStatusLabel.setText(NO_CHAPTERS);
        } else {
            chapterListStatusLabel.setText(SELECT_CHAPTER);
        }
    }

    private void cancelChapterLoad() {
        SwingWorker<List<Chapter>, Void> previous = chapterLoader;
        chapterLoader = null;
        if (previous != null) {
            previous.cancel(true);
        }
    }

    private void onChapterSelected() {
        Chapter chapter = chaptersList.getSelectedValue();
        if (chapter == null) {
            cancelReadingLoad();
            cancelGlossaryLoad();
            resetExerciseAvailability();
            glossaryModel.setRowCount(0);
            glossaryStatusLabel.setText(" ");
            selectedChapterId = null;
            selectedChapterTitle = null;
            selectedChapterLabel.setText(SELECT_CHAPTER);
            String message = chaptersModel.isEmpty() ? NO_CHAPTERS : SELECT_CHAPTER;
            showReadingMessage(message);
            readingStatusLabel.setText(" ");
            return;
        }

        selectedChapterId = chapter.getChapterId();
        selectedChapterTitle = chapter.getTitle();
        selectedChapterLabel.setText(selectedChapterTitle);
        checkExerciseAvailability(selectedChapterId);
        loadChapterContent(selectedChapterId);
        loadChapterGlossary(selectedChapterId);
    }

    public void loadChapterContent(String chapterId) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> loadChapterContent(chapterId));
            return;
        }
        if (chapterId == null || !chapterId.equals(selectedChapterId)) {
            return;
        }
        cancelReadingLoad();
        IBusinessFacade facade = businessFacade;
        if (facade == null) {
            showReadingStatus(READING_ERROR);
            return;
        }

        showReadingStatus(READING_LOAD);
        readingLoader = new SwingWorker<List<ChapterComponent>, Void>() {
            @Override
            protected List<ChapterComponent> doInBackground() {
                return facade.getLearnerChapterComponents(chapterId);
            }

            @Override
            protected void done() {
                if (readingLoader != this || !chapterId.equals(selectedChapterId)) {
                    return;
                }
                readingLoader = null;
                try {
                    displayReadingComponents(get());
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    showReadingStatus(READING_ERROR);
                } catch (ExecutionException | BadLocationException failure) {
                    showReadingStatus(READING_ERROR);
                }
            }
        };
        readingLoader.execute();
    }

    private void cancelReadingLoad() {
        SwingWorker<List<ChapterComponent>, Void> previous = readingLoader;
        readingLoader = null;
        if (previous != null) {
            previous.cancel(true);
        }
    }

    private void displayReadingComponents(List<ChapterComponent> components) throws BadLocationException {
        readingPane.setText("");
        StyledDocument document = readingPane.getStyledDocument();
        SimpleAttributeSet heading = new SimpleAttributeSet();
        StyleConstants.setBold(heading, true);
        StyleConstants.setForeground(heading, AppTheme.ACCENT);

        for (ChapterComponent component : components) {
            if (component.getType() == ComponentType.GLOSSARY) {
                continue;
            }
            String content = component.getContent();
            if (content == null || content.trim().isEmpty()) {
                content = NO_SECTION_TEXT;
            }
            document.insertString(document.getLength(), componentHeading(component.getType()) + "\n", heading);
            document.insertString(document.getLength(), content + "\n\n", null);
        }

        if (document.getLength() == 0) {
            showReadingStatus(NO_READING);
        } else {
            alignReadingText();
            readingStatusLabel.setText("سبق کا مواد دستیاب ہے۔");
        }
    }

    private void showReadingStatus(String message) {
        showReadingMessage(message);
        readingStatusLabel.setText(message);
    }

    private void showReadingMessage(String message) {
        readingPane.setText(message);
        alignReadingText();
    }

    private void alignReadingText() {
        SimpleAttributeSet attributes = new SimpleAttributeSet();
        StyleConstants.setAlignment(attributes, StyleConstants.ALIGN_RIGHT);
        StyledDocument document = readingPane.getStyledDocument();
        document.setParagraphAttributes(0, document.getLength(), attributes, false);
        readingPane.setCaretPosition(0);
    }

    private static String componentHeading(ComponentType type) {
        switch (type) {
            case LEARNING_OBJECTIVES:
                return "سبق کے مقاصد";
            case PERSIAN_DIALOGUE:
                return "فارسی مکالمہ";
            case PERSIAN_READING:
                return "فارسی متن";
            case URDU_EXPLANATION:
                return "اردو وضاحت";
            case GRAMMAR_NOTE:
                return "قواعد";
            case EXAMPLES:
                return "مثالیں";
            default:
                return "سبق کا مواد";
        }
    }

    public void loadChapterGlossary(String chapterId) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> loadChapterGlossary(chapterId));
            return;
        }
        if (chapterId == null || !chapterId.equals(selectedChapterId)) {
            return;
        }

        cancelGlossaryLoad();
        glossaryModel.setRowCount(0);
        IBusinessFacade facade = businessFacade;
        if (facade == null) {
            glossaryStatusLabel.setText(GLOSSARY_ERROR);
            return;
        }

        glossaryStatusLabel.setText(GLOSSARY_LOADING);
        glossaryLoader = new SwingWorker<List<GlossaryEntry>, Void>() {
            @Override
            protected List<GlossaryEntry> doInBackground() {
                return facade.getLearnerChapterGlossary(chapterId);
            }

            @Override
            protected void done() {
                if (glossaryLoader != this || !chapterId.equals(selectedChapterId)) {
                    return;
                }
                glossaryLoader = null;
                try {
                    List<GlossaryEntry> entries = get();
                    for (GlossaryEntry entry : entries) {
                        glossaryModel.addRow(new Object[]{entry.getPersianWord(), entry.getUrduMeaning()});
                    }
                    if (entries.isEmpty()) {
                        glossaryStatusLabel.setText(GLOSSARY_EMPTY);
                    } else {
                        glossaryStatusLabel.setText(" ");
                    }
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    glossaryStatusLabel.setText(GLOSSARY_ERROR);
                } catch (ExecutionException failure) {
                    glossaryStatusLabel.setText(GLOSSARY_ERROR);
                }
            }
        };
        glossaryLoader.execute();
    }

    private void cancelGlossaryLoad() {
        SwingWorker<List<GlossaryEntry>, Void> previous = glossaryLoader;
        glossaryLoader = null;
        if (previous != null) {
            previous.cancel(true);
        }
    }

    private void checkExerciseAvailability(String chapterId) {
        resetExerciseAvailability();
        if (!portalOpen || chapterId == null) {
            return;
        }
        IBusinessFacade facade = businessFacade;
        if (facade == null) {
            exerciseStatusLabel.setText(EXERCISE_ERROR);
            return;
        }

        exerciseStatusLabel.setText(EXERCISE_LOADING);
        exerciseAvailabilityLoader = new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                return facade.canAttemptExercise(chapterId);
            }

            @Override
            protected void done() {
                if (exerciseAvailabilityLoader != this || !portalOpen || !chapterId.equals(selectedChapterId)) {
                    return;
                }
                exerciseAvailabilityLoader = null;
                try {
                    if (get()) {
                        exerciseStatusLabel.setText(" ");
                        btnProceedToExercise.setEnabled(true);
                    } else {
                        exerciseStatusLabel.setText(EXERCISE_UNAVAILABLE);
                    }
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    exerciseStatusLabel.setText(EXERCISE_ERROR);
                } catch (ExecutionException failure) {
                    exerciseStatusLabel.setText(EXERCISE_ERROR);
                }
            }
        };
        exerciseAvailabilityLoader.execute();
    }

    private void resetExerciseAvailability() {
        SwingWorker<Boolean, Void> previous = exerciseAvailabilityLoader;
        exerciseAvailabilityLoader = null;
        if (previous != null) {
            previous.cancel(true);
        }
        btnProceedToExercise.setEnabled(false);
        exerciseStatusLabel.setText(" ");
    }

    public void proceedToExercises() {
        if (!portalOpen || !btnProceedToExercise.isEnabled() || selectedChapterId == null
                || onProceedToExercise == null) {
            return;
        }
        try {
            onProceedToExercise.run();
        } catch (RuntimeException failure) {
            LOGGER.log(Level.WARNING, "Could not open the selected chapter exercise.", failure);
            exerciseStatusLabel.setText(EXERCISE_START_ERROR);
            return;
        }
        setVisible(false);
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
    JLabel getGlossaryStatusLabel() { return glossaryStatusLabel; }
    public JButton getProceedButton() { return btnProceedToExercise; }
    JLabel getExerciseStatusLabel() { return exerciseStatusLabel; }
    public JLabel getStatusLabel() { return chapterListStatusLabel; }
    JLabel getReadingStatusLabel() { return readingStatusLabel; }
    JTextPane getReadingPane() { return readingPane; }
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
