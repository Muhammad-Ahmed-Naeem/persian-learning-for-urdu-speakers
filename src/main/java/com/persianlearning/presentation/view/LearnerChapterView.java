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
import javax.swing.BoxLayout;
import javax.swing.AbstractAction;
import javax.swing.KeyStroke;
import javax.swing.DefaultListCellRenderer;
import javax.swing.ImageIcon;
import javax.swing.Scrollable;
import java.awt.CardLayout;
import java.awt.Rectangle;
import java.awt.Graphics;
import java.awt.Image;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JTable;
import javax.swing.JTextPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import com.persianlearning.client.ClientAttemptSession;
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
import java.awt.FlowLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Future;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import com.persianlearning.client.RemoteTaskRunner;
import com.persianlearning.client.ConnectionStatusPanel;
import com.persianlearning.client.ClientGateway;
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

    private RemoteTaskRunner remoteTasks;
    private static final String STALE_LIST = "فہرست تازہ نہیں ہو سکی۔ دکھائے گئے اسباق پرانے ہو سکتے ہیں۔";
    private IBusinessFacade businessFacade;
    private JFrame frame;
    private JPanel mainPanel;

    private DefaultListModel<Chapter> chaptersModel;
    private JList<Chapter> chaptersList;
    private JLabel chapterListStatusLabel;
    private final CardLayout libraryCards = new CardLayout();
    private final JPanel libraryRows = new JPanel(libraryCards);
    private final JLabel libraryNotice = statusLabel(" ");

    private JLabel selectedChapterLabel;
    private JTextPane readingPane;
    private JTextPane followingSections;
    private JPanel sections;
    private JPanel glossaryPanel;
    private JPanel bookGlossary;
    private JButton readingMode;
    private boolean continuousReading;
    private JScrollPane pageScroll;
    private final java.util.List<java.awt.Component> bookPages = new java.util.ArrayList<>();
    private int currentSpreadIndex = 0;
    private BookSpreadPanel bookSpreadPanel;
    private JPanel leftBookSlot;
    private JPanel rightBookSlot;
    private JLabel bookPageIndicator;
    private JButton btnBookPrev;
    private JButton btnBookNext;
    private final CardLayout readerCards = new CardLayout();
    private final JPanel readerBody = new JPanel(readerCards);
    private final CardLayout pages = new CardLayout();
    private final JPanel pageContainer = new JPanel(pages);
    private JButton openChapter;
    private JButton retryChapterList;
    private final JButton refreshLibrary = AppTheme.secondaryButton("فہرست تازہ کریں");
    private boolean reading;
    private static final String LIBRARY = "library";
    private static final String READER = "reader";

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
    @FunctionalInterface
    public interface ExerciseLoader {
        Runnable load(String chapterId, String chapterTitle);
    }

    private ExerciseLoader onProceedToExercise;
    private ExerciseAttemptView remoteExercise;
    private ConnectionStatusPanel connection;
    private JPanel connectionHeader;
    private boolean startingExercise;
    private boolean exerciseAvailable;
    private long selectionVersion;
    private boolean portalOpen;
    private boolean refreshingChapterList;
    private static final class ReadRequest {
        Future<?> task;

        void cancel() {
            if (task != null) task.cancel(true);
        }
    }

    private ReadRequest chapterLoader;
    private ReadRequest readingLoader;
    private ReadRequest glossaryLoader;
    private ReadRequest exerciseAvailabilityLoader;

    public LearnerChapterView() {
        initUI();
    }

    public void openRemoteLibrary(ClientGateway gateway) {
        if (remoteTasks != null) {
            showAllChapters();
            return;
        }
        openRemoteLibrary(gateway, new ExerciseAttemptView());
    }

    void openRemoteLibrary(ClientGateway gateway, ExerciseAttemptView exercise) {
        openRemoteLibrary(gateway, exercise, new ExerciseResultView());
    }

    void openRemoteLibrary(ClientGateway gateway, ExerciseAttemptView exercise, ExerciseResultView results) {
        remoteExercise = exercise;
        results.setOnReturnToChapter(this::showSelectedChapter);
        results.setOnAllChapters(this::showAllChapters);
        exercise.setOnBackToChapter(this::showSelectedChapter);
        exercise.setOnAllChapters(this::showAllChapters);
        connection = new ConnectionStatusPanel(gateway, () -> {
            if (portalOpen) loadChapters();
        }, true);
        exercise.setRemoteSubmission(connection, results);
        remoteTasks = connection.getTasks();
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(((BorderLayout) mainPanel.getLayout()).getLayoutComponent(BorderLayout.NORTH), BorderLayout.CENTER);
        connectionHeader = top;
        mainPanel.add(top, BorderLayout.NORTH);
        showPage(false);
        setVisible(true);
        connection.connect();
    }

    private <T> Future<?> read(Callable<T> local, RemoteTaskRunner.LearnerOperation<T> remote,
                          Consumer<T> success, Consumer<Exception> failure) {
        if (remoteTasks != null) return remoteTasks.readLesson(remote, success, failure);
        return RemoteTaskRunner.background(local, success, failure);
    }

    public void setBusinessFacade(IBusinessFacade businessFacade) {
        this.businessFacade = businessFacade;
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    public void setOnProceedToExercise(ExerciseLoader onProceedToExercise) {
        this.onProceedToExercise = onProceedToExercise;
    }

    private void initUI() {
        mainPanel = new JPanel(new BorderLayout(0, 10));
        mainPanel.setBackground(AppTheme.BG_PAGE);
        mainPanel.setBorder(AppTheme.cardPadding());

        JLabel brand = AppTheme.headingLabel("فارسی کی پہلی کتاب");
        brand.setHorizontalAlignment(SwingConstants.RIGHT);
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(AppTheme.ACCENT);
        header.add(brand, BorderLayout.EAST);
        brand.setForeground(AppTheme.BG_PANEL);
        JLabel room = AppTheme.subheadingLabel("مطالعہ گاہ");
        room.setForeground(AppTheme.FOCUS_HAZE);
        header.add(room, BorderLayout.WEST);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.BORDER_LIGHT),
                BorderFactory.createEmptyBorder(4, 20, 8, 20)));
        mainPanel.add(header, BorderLayout.NORTH);

        java.net.URL resource = LearnerChapterView.class.getResource("/images/chapter-courtyard.jpg");
        Image artwork = resource == null ? null : new ImageIcon(resource).getImage();
        pageContainer.add(buildLibrary(artwork), LIBRARY);
        pageContainer.add(buildReader(artwork), READER);
        mainPanel.add(pageContainer, BorderLayout.CENTER);

        chapterListStatusLabel = statusLabel(SELECT_CHAPTER);
        chapterListStatusLabel.addPropertyChangeListener("text", e -> updateLibraryNotice());
        exerciseStatusLabel = statusLabel(" ");
        JPanel notices = new JPanel(new BorderLayout());
        notices.setOpaque(false);
        notices.add(chapterListStatusLabel, BorderLayout.NORTH);
        notices.add(exerciseStatusLabel, BorderLayout.SOUTH);
        btnBack = AppTheme.secondaryButton("بند کریں");
        btnBack.addActionListener(e -> goBack());
        openChapter = AppTheme.primaryButton("سبق کھولیں");
        openChapter.addActionListener(e -> openSelectedChapter());
        openChapter.setEnabled(false);
        btnProceedToExercise = AppTheme.primaryButton("مشق شروع کریں");
        btnProceedToExercise.setEnabled(false);
        btnProceedToExercise.addActionListener(e -> proceedToExercises());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        retryChapterList = AppTheme.secondaryButton("فہرست دوبارہ لوڈ کریں");
        retryChapterList.setName("learner.retryChapterList");
        retryChapterList.setVisible(false);
        retryChapterList.addActionListener(e -> loadChapters());
        actions.add(retryChapterList);
        actions.add(openChapter);
        actions.add(btnProceedToExercise);
        JPanel footer = new JPanel(new BorderLayout(10, 6));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, AppTheme.BORDER_LIGHT),
                BorderFactory.createEmptyBorder(10, 0, 0, 0)));
        footer.add(notices, BorderLayout.NORTH);
        footer.add(actions, BorderLayout.EAST);
        footer.add(btnBack, BorderLayout.WEST);
        mainPanel.add(footer, BorderLayout.SOUTH);
        showPage(false);

        if (!GraphicsEnvironment.isHeadless()) {
            frame = new JFrame("فارسی کی پہلی کتاب - مطالعہ اسباق (Learner Portal)");
            frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            frame.setSize(1240, 800);
            frame.setLocationRelativeTo(null);
            frame.setContentPane(mainPanel);
            frame.addWindowFocusListener(new WindowAdapter() {
                private boolean previouslyFocused;
                @Override public void windowGainedFocus(WindowEvent event) {
                    if (previouslyFocused && portalOpen && !reading && chapterLoader == null
                            && remoteTasks != null && remoteTasks.isConnected()) loadChapters();
                    previouslyFocused = true;
                }
            });
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    goBack();
                }
            });
        }
    }

    private static JLabel statusLabel(String text) {
        JLabel label = AppTheme.captionLabel(text);
        label.setHorizontalAlignment(SwingConstants.RIGHT);
        label.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        return label;
    }

    private JPanel buildLibrary(Image artwork) {
        chaptersModel = new DefaultListModel<>();
        chaptersList = new JList<>(chaptersModel);
        AppTheme.styleList(chaptersList);
        chaptersList.setFont(AppTheme.FONT_RTL.deriveFont(23f));
        chaptersList.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        chaptersList.setFixedCellHeight(68);
        chaptersList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        chaptersList.getAccessibleContext().setAccessibleName("اسباق کی فہرست");
        chaptersList.setCellRenderer(new DefaultListCellRenderer() {
            @Override public java.awt.Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean selected, boolean focused) {
                Chapter chapter = (Chapter) value;
                super.getListCellRendererComponent(list, chapter.getTitle(), index, selected, focused);
                setHorizontalAlignment(SwingConstants.RIGHT);
                setIconTextGap(16);
                setIcon(new ChapterNumber(index + 1, selected));
                setFont(AppTheme.FONT_URDU_READING);
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, selected ? 4 : 0,
                                selected ? AppTheme.ACCENT : AppTheme.BORDER_LIGHT),
                        BorderFactory.createEmptyBorder(3, 16, 3, 16)));
                return this;
            }
        });
        chaptersList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !refreshingChapterList) onChapterSelected();
        });
        chaptersList.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "openChapter");
        chaptersList.getActionMap().put("openChapter", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) { openSelectedChapter(); }
        });
        chaptersList.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int index = chaptersList.locationToIndex(e.getPoint());
                if (SwingUtilities.isLeftMouseButton(e) && e.getClickCount() == 2 && index >= 0
                        && chaptersList.getCellBounds(index, index).contains(e.getPoint())) openSelectedChapter();
            }
        });
        JPanel list = new JPanel(new BorderLayout(0, 12));
        list.setBackground(AppTheme.BG_PANEL);
        list.setBorder(BorderFactory.createEmptyBorder(12, 20, 16, 20));
        JLabel title = AppTheme.headingLabel("اسباق کی فہرست");
        title.setHorizontalAlignment(SwingConstants.RIGHT);
        JPanel listHeader = new JPanel(new BorderLayout(12, 0));
        listHeader.setOpaque(false);
        refreshLibrary.setName("learner.refreshLibrary");
        refreshLibrary.addActionListener(event -> loadChapters());
        listHeader.add(refreshLibrary, BorderLayout.WEST);
        listHeader.add(title, BorderLayout.CENTER);
        list.add(listHeader, BorderLayout.NORTH);
        JScrollPane chaptersScroll = new JScrollPane(chaptersList,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        AppTheme.styleScrollPane(chaptersScroll);
        libraryNotice.setHorizontalAlignment(JLabel.CENTER);
        libraryNotice.setFont(AppTheme.FONT_URDU_READING);
        libraryRows.setOpaque(false);
        libraryRows.add(chaptersScroll, "chapters");
        libraryRows.add(libraryNotice, "notice");
        list.add(libraryRows, BorderLayout.CENTER);
        return illustratedPage(list, artwork);
    }

    private static final class ChapterNumber implements javax.swing.Icon {
        private final String number;
        private final boolean selected;

        ChapterNumber(int index, boolean selected) {
            number = String.format(java.util.Locale.forLanguageTag("fa"), "%02d", index);
            this.selected = selected;
        }

        public int getIconWidth() { return 44; }
        public int getIconHeight() { return 40; }

        public void paintIcon(java.awt.Component c, Graphics g, int x, int y) {
            java.awt.Graphics2D ink = (java.awt.Graphics2D) g.create();
            ink.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                    java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            ink.setColor(selected ? AppTheme.ACCENT : AppTheme.ACCENT_LIGHT);
            ink.fillRoundRect(x, y, 44, 40, 10, 10);
            ink.setFont(AppTheme.FONT_RTL.deriveFont(19f));
            ink.setColor(selected ? AppTheme.BG_PANEL : AppTheme.ACCENT);
            java.awt.FontMetrics metrics = ink.getFontMetrics();
            ink.drawString(number, x + (44 - metrics.stringWidth(number)) / 2,
                    y + (40 - metrics.getHeight()) / 2 + metrics.getAscent());
            ink.dispose();
        }
    }

    private static JPanel illustratedPage(JPanel content, Image artwork) {
        JPanel page = new JPanel(new java.awt.GridBagLayout());
        page.setOpaque(false);
        JPanel cover = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (artwork == null) return;
                double scale = Math.max((double)getWidth() / artwork.getWidth(this),
                        (double)getHeight() / artwork.getHeight(this));
                int w = (int)Math.ceil(artwork.getWidth(this) * scale);
                int h = (int)Math.ceil(artwork.getHeight(this) * scale);
                g.drawImage(artwork, (getWidth()-w)/2, (getHeight()-h)/2, w, h, this);
            }
        };
        cover.setBackground(AppTheme.ACCENT);
        java.awt.GridBagConstraints cell = new java.awt.GridBagConstraints();
        cell.fill = java.awt.GridBagConstraints.BOTH;
        cell.weighty = 1;
        cell.weightx = 0.36;
        cell.insets = new java.awt.Insets(0, 0, 0, 22);
        page.add(cover, cell);
        cell.weightx = 0.64;
        cell.insets = new java.awt.Insets(0, 0, 0, 0);
        content.setPreferredSize(new Dimension(1, 1));
        content.setMinimumSize(new Dimension(1, 1));
        page.add(content, cell);
        page.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent event) {
                cover.setVisible(page.getWidth() >= 680);
            }
        });
        return page;
    }

    private static JTextPane readingText() {
        // Use the bundled Font object directly; it need not be installed on the lab computer.
        StyledDocument document = new javax.swing.text.DefaultStyledDocument() {
            @Override public java.awt.Font getFont(javax.swing.text.AttributeSet attributes) {
                if (AppTheme.FONT_URDU_READING.equals(attributes.getAttribute(java.awt.font.TextAttribute.FONT))) {
                    return AppTheme.FONT_URDU_READING;
                }
                return super.getFont(attributes);
            }
        };
        JTextPane text = new JTextPane(document);
        text.setEditable(false);
        text.setOpaque(false);
        text.setFont(AppTheme.FONT_RTL.deriveFont(21f));
        text.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        text.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        text.setForeground(AppTheme.TEXT_PRIMARY);
        text.getAccessibleContext().setAccessibleName("سبق کا مطالعہ مواد");
        return text;
    }

    private static final class ReadingPage extends JPanel implements Scrollable {
        ReadingPage() { setLayout(new BoxLayout(this, BoxLayout.Y_AXIS)); setOpaque(false); }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int axis, int direction) { return 24; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int axis, int direction) { return Math.max(24, r.height-24); }
    }

    private JPanel buildReader(Image artwork) {
        JPanel reader = new JPanel(new BorderLayout(0, 10));
        reader.setOpaque(false);

        selectedChapterLabel = AppTheme.headingLabel("منتخب سبق");
        selectedChapterLabel.setHorizontalAlignment(JLabel.RIGHT);
        bookPageIndicator = AppTheme.captionLabel("صفحہ ۱");
        bookPageIndicator.setHorizontalAlignment(JLabel.LEFT);

        JPanel titleBar = new JPanel(new BorderLayout(12, 0));
        titleBar.setOpaque(false);
        titleBar.add(selectedChapterLabel, BorderLayout.EAST);
        JPanel readingTools = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
        readingTools.setOpaque(false);
        readingMode = AppTheme.secondaryButton("مسلسل مطالعہ");
        readingMode.addActionListener(e -> {
            continuousReading = !continuousReading;
            updateReaderBody();
        });
        readingTools.add(readingMode);
        readingTools.add(bookPageIndicator);
        titleBar.add(readingTools, BorderLayout.WEST);
        reader.add(titleBar, BorderLayout.NORTH);

        readingPane = readingText();
        followingSections = readingText();
        followingSections.setVisible(false);
        readingStatusLabel = statusLabel(" ");
        glossaryModel = new DefaultTableModel(new String[]{"فارسی لفظ", "اردو معنی"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        glossaryTable = new JTable(glossaryModel);
        glossaryStatusLabel = statusLabel(" ");
        glossaryPanel = glossarySection(glossaryTable, glossaryStatusLabel);
        JLabel bookStatus = statusLabel(" ");
        glossaryStatusLabel.addPropertyChangeListener("text", e -> bookStatus.setText(glossaryStatusLabel.getText()));
        bookGlossary = glossarySection(new JTable(glossaryModel), bookStatus);
        sections = new ReadingPage();
        sections.setBackground(AppTheme.BG_PANEL);
        sections.setOpaque(true);
        sections.setBorder(BorderFactory.createEmptyBorder(16, 26, 20, 26));
        sections.add(readingPane);
        sections.add(glossaryPanel);
        sections.add(followingSections);
        pageScroll = new JScrollPane(sections, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        pageScroll.getViewport().setBackground(AppTheme.BG_PAGE);
        pageScroll.setBorder(null);
        AppTheme.applySlimScrollBars(pageScroll);

        // Two-page RTL open book spread: Right page = first, Left page = next.
        // Click left page to flip forward, click right page to flip backward.
        leftBookSlot = createBookPageSlot(true);
        rightBookSlot = createBookPageSlot(false);
        bookSpreadPanel = new BookSpreadPanel(leftBookSlot, rightBookSlot);

        JPanel bookControls = new JPanel(new BorderLayout(8, 0));
        bookControls.setOpaque(false);
        JLabel flipHint = AppTheme.captionLabel("صفحہ پلٹنے کے لیے بائیں (آگے) یا دائیں (پیچھے) صفحے پر کلک کریں");
        flipHint.setHorizontalAlignment(SwingConstants.CENTER);
        btnBookNext = AppTheme.secondaryButton(" اگلا صفحہ");
        btnBookNext.addActionListener(e -> flipForward());
        btnBookPrev = AppTheme.secondaryButton("پچھلا صفحہ ");
        btnBookPrev.addActionListener(e -> flipBackward());
        bookControls.add(btnBookNext, BorderLayout.WEST);
        bookControls.add(flipHint, BorderLayout.CENTER);
        bookControls.add(btnBookPrev, BorderLayout.EAST);

        JPanel bookContainer = new JPanel(new BorderLayout(0, 8));
        bookContainer.setOpaque(false);
        bookContainer.add(bookSpreadPanel, BorderLayout.CENTER);
        bookContainer.add(bookControls, BorderLayout.SOUTH);

        JLabel loading = statusLabel("سبق کے تمام حصے لوڈ ہو رہے ہیں…");
        loading.setName("reader.loading");
        loading.setHorizontalAlignment(SwingConstants.CENTER);
        readerBody.setOpaque(false);
        readerBody.add(bookContainer, "book");
        readerBody.add(pageScroll, "continuous");
        readerBody.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent event) {
                updateReaderBody();
            }
        });
        readerBody.add(loading, "loading");
        reader.add(readerBody, BorderLayout.CENTER);
        showReadingMessage(SELECT_CHAPTER);
        return reader;
    }

    private JPanel glossarySection(JTable table, JLabel status) {
        JPanel section = new JPanel(new BorderLayout(0, 6));
        section.setOpaque(false);
        JLabel heading = AppTheme.subheadingLabel("فرہنگ");
        heading.setHorizontalAlignment(JLabel.RIGHT);
        section.add(heading, BorderLayout.NORTH);
        AppTheme.styleTable(table);
        table.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        table.getAccessibleContext().setAccessibleName("سبق کی فرہنگ");
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer();
        renderer.setHorizontalAlignment(JLabel.RIGHT);
        table.setDefaultRenderer(Object.class, renderer);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setPreferredSize(new Dimension(160, 160));
        AppTheme.styleScrollPane(scroll);
        section.add(scroll, BorderLayout.CENTER);
        section.add(status, BorderLayout.SOUTH);
        return section;
    }

    private JPanel createBookPageSlot(boolean isLeftPage) {
        JPanel slot = new JPanel(new BorderLayout());
        slot.setBackground(AppTheme.BG_PANEL);
        slot.setBorder(BorderFactory.createEmptyBorder(22, 28, 22, 28));
        installPageFlipClick(slot, isLeftPage);
        return slot;
    }

    private void installPageFlipClick(java.awt.Component comp, boolean isLeftPage) {
        comp.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        comp.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (isLeftPage) {
                    flipForward();
                } else {
                    flipBackward();
                }
            }
        });
    }

    private void flipForward() {
        if ((currentSpreadIndex + 1) * 2 < bookPages.size()) {
            java.awt.image.BufferedImage oldLeft = captureSlot(leftBookSlot);
            java.awt.image.BufferedImage oldRight = captureSlot(rightBookSlot);
            currentSpreadIndex++;
            renderBookSpread();
            bookSpreadPanel.doLayout();
            leftBookSlot.doLayout();
            rightBookSlot.doLayout();
            java.awt.image.BufferedImage newLeft = captureSlot(leftBookSlot);
            java.awt.image.BufferedImage newRight = captureSlot(rightBookSlot);
            bookSpreadPanel.animateFlip(true, oldLeft, oldRight, newLeft, newRight);
        }
    }

    private void flipBackward() {
        if (currentSpreadIndex > 0) {
            java.awt.image.BufferedImage oldLeft = captureSlot(leftBookSlot);
            java.awt.image.BufferedImage oldRight = captureSlot(rightBookSlot);
            currentSpreadIndex--;
            renderBookSpread();
            bookSpreadPanel.doLayout();
            leftBookSlot.doLayout();
            rightBookSlot.doLayout();
            java.awt.image.BufferedImage newLeft = captureSlot(leftBookSlot);
            java.awt.image.BufferedImage newRight = captureSlot(rightBookSlot);
            bookSpreadPanel.animateFlip(false, oldLeft, oldRight, newLeft, newRight);
        }
    }

    private static java.awt.image.BufferedImage captureSlot(JPanel slot) {
        if (GraphicsEnvironment.isHeadless() || slot == null || slot.getWidth() <= 0 || slot.getHeight() <= 0) {
            return null;
        }
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(
                slot.getWidth(), slot.getHeight(), java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g2 = img.createGraphics();
        slot.paint(g2);
        g2.dispose();
        return img;
    }

    private void renderBookSpread() {
        leftBookSlot.removeAll();
        rightBookSlot.removeAll();

        int rightIdx = currentSpreadIndex * 2;
        int leftIdx = rightIdx + 1;

        if (rightIdx < bookPages.size()) {
            java.awt.Component rightComp = bookPages.get(rightIdx);
            installRecursivePageClick(rightComp, false);
            rightBookSlot.add(rightComp, BorderLayout.CENTER);
        }
        if (leftIdx < bookPages.size()) {
            java.awt.Component leftComp = bookPages.get(leftIdx);
            installRecursivePageClick(leftComp, true);
            leftBookSlot.add(leftComp, BorderLayout.CENTER);
        } else {
            JLabel endMark = AppTheme.captionLabel("اختتامِ سبق");
            endMark.setHorizontalAlignment(SwingConstants.CENTER);
            installPageFlipClick(endMark, true);
            leftBookSlot.add(endMark, BorderLayout.CENTER);
        }

        int totalPages = Math.max(1, bookPages.size());
        int rightPageNum = Math.min(totalPages, rightIdx + 1);
        int leftPageNum = leftIdx < totalPages ? leftIdx + 1 : rightPageNum;
        String range = (leftPageNum > rightPageNum)
                ? ("صفحہ " + rightPageNum + "–" + leftPageNum + " از " + totalPages)
                : ("صفحہ " + rightPageNum + " از " + totalPages);
        if (bookPageIndicator != null) {
            bookPageIndicator.setText(range);
        }
        if (btnBookPrev != null) {
            btnBookPrev.setEnabled(currentSpreadIndex > 0);
        }
        if (btnBookNext != null) {
            btnBookNext.setEnabled((currentSpreadIndex + 1) * 2 < bookPages.size());
        }
        leftBookSlot.revalidate();
        leftBookSlot.repaint();
        rightBookSlot.revalidate();
        rightBookSlot.repaint();
    }

    private void installRecursivePageClick(java.awt.Component comp, boolean isLeftPage) {
        if (comp instanceof JTable) {
            return;
        }
        if (comp.getMouseListeners().length == 0 || comp instanceof JTextPane || comp instanceof JPanel || comp instanceof JLabel) {
            // Avoid stacking duplicate listeners on re-render
            for (java.awt.event.MouseListener ml : comp.getMouseListeners()) {
                if (ml instanceof PageFlipListener) {
                    return;
                }
            }
            comp.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            comp.addMouseListener(new PageFlipListener(isLeftPage));
        }
        if (comp instanceof java.awt.Container) {
            for (java.awt.Component child : ((java.awt.Container) comp).getComponents()) {
                installRecursivePageClick(child, isLeftPage);
            }
        }
    }

    private final class PageFlipListener extends MouseAdapter {
        private final boolean isLeftPage;

        PageFlipListener(boolean isLeftPage) {
            this.isLeftPage = isLeftPage;
        }

        @Override
        public void mouseClicked(MouseEvent e) {
            if (isLeftPage) {
                flipForward();
            } else {
                flipBackward();
            }
        }
    }

    private static final class BookSpreadPanel extends JPanel {
        private float flipProgress = 0f;
        private boolean flipForwardDir = true;
        private javax.swing.Timer flipTimer;
        private java.awt.image.BufferedImage oldLeftImg;
        private java.awt.image.BufferedImage oldRightImg;
        private java.awt.image.BufferedImage newLeftImg;
        private java.awt.image.BufferedImage newRightImg;

        BookSpreadPanel(JPanel leftSlot, JPanel rightSlot) {
            super(new java.awt.GridLayout(1, 2, 0, 0));
            setBorder(BorderFactory.createLineBorder(AppTheme.ACCENT, 2));
            setBackground(AppTheme.BG_PANEL);
            add(leftSlot);
            add(rightSlot);
        }

        void animateFlip(boolean forward,
                         java.awt.image.BufferedImage oldLeft,
                         java.awt.image.BufferedImage oldRight,
                         java.awt.image.BufferedImage newLeft,
                         java.awt.image.BufferedImage newRight) {
            if (GraphicsEnvironment.isHeadless() || oldLeft == null || oldRight == null || newLeft == null || newRight == null) {
                return;
            }
            if (flipTimer != null && flipTimer.isRunning()) {
                flipTimer.stop();
            }
            this.flipForwardDir = forward;
            this.oldLeftImg = oldLeft;
            this.oldRightImg = oldRight;
            this.newLeftImg = newLeft;
            this.newRightImg = newRight;
            this.flipProgress = 0.02f;
            flipTimer = new javax.swing.Timer(16, e -> {
                flipProgress += 0.045f;
                if (flipProgress >= 1f) {
                    flipProgress = 0f;
                    oldLeftImg = null;
                    oldRightImg = null;
                    newLeftImg = null;
                    newRightImg = null;
                    ((javax.swing.Timer) e.getSource()).stop();
                }
                repaint();
            });
            flipTimer.start();
        }

        @Override
        protected void paintChildren(Graphics g) {
            super.paintChildren(g);
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                    java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int w = getWidth();
            int h = getHeight();
            int midX = w / 2;

            // Flexible curved paper-bend page-turn animation using sliced vertical strips + smoothstep easing
            if (flipProgress > 0f && flipProgress < 1f && oldLeftImg != null) {
                double t = flipProgress * flipProgress * (3.0 - 2.0 * flipProgress);
                int halfW = Math.max(1, midX);
                if (flipForwardDir) {
                    g2.drawImage(newLeftImg, 0, 0, midX, h, null);
                    g2.drawImage(oldRightImg, midX, 0, w - midX, h, null);

                    if (t < 0.5) {
                        double angle = t * Math.PI;
                        int leafW = Math.max(4, (int) Math.round(halfW * Math.cos(angle)));
                        drawCurvedPageLeaf(g2, oldLeftImg, midX, leafW, h, angle, true, true, w);
                    } else {
                        double angle = (1.0 - t) * Math.PI;
                        int leafW = Math.max(4, (int) Math.round((w - midX) * Math.cos(angle)));
                        drawCurvedPageLeaf(g2, newRightImg, midX, leafW, h, angle, false, false, w);
                    }
                } else {
                    g2.drawImage(oldLeftImg, 0, 0, midX, h, null);
                    g2.drawImage(newRightImg, midX, 0, w - midX, h, null);

                    if (t < 0.5) {
                        double angle = t * Math.PI;
                        int leafW = Math.max(4, (int) Math.round((w - midX) * Math.cos(angle)));
                        drawCurvedPageLeaf(g2, oldRightImg, midX, leafW, h, angle, false, true, w);
                    } else {
                        double angle = (1.0 - t) * Math.PI;
                        int leafW = Math.max(4, (int) Math.round(halfW * Math.cos(angle)));
                        drawCurvedPageLeaf(g2, newLeftImg, midX, leafW, h, angle, true, false, w);
                    }
                }
            }

            // Crisp visible center book spine line + subtle inner crease shadow
            java.awt.GradientPaint leftShadow = new java.awt.GradientPaint(
                    midX - 14, 0, new java.awt.Color(0x17, 0x3C, 0x37, 0),
                    midX, 0, new java.awt.Color(0x17, 0x3C, 0x37, 26));
            g2.setPaint(leftShadow);
            g2.fillRect(midX - 14, 0, 14, h);

            java.awt.GradientPaint rightShadow = new java.awt.GradientPaint(
                    midX, 0, new java.awt.Color(0x17, 0x3C, 0x37, 22),
                    midX + 14, 0, new java.awt.Color(0x17, 0x3C, 0x37, 0));
            g2.setPaint(rightShadow);
            g2.fillRect(midX, 0, 14, h);

            g2.setColor(AppTheme.ACCENT);
            g2.setStroke(new java.awt.BasicStroke(2f));
            g2.drawLine(midX, 0, midX, h);
            g2.dispose();
        }

        private static void drawCurvedPageLeaf(java.awt.Graphics2D g2,
                                               java.awt.image.BufferedImage img,
                                               int midX,
                                               int leafW,
                                               int h,
                                               double angle,
                                               boolean onLeftSide,
                                               boolean lifting,
                                               int totalW) {
            int strips = 24;
            int imgW = img.getWidth();
            int imgH = img.getHeight();
            double liftAmp = Math.sin(angle);

            // Soft drop shadow cast underneath the outer edge of the turning page
            int shadowW = (int) (36 * liftAmp) + 8;
            int shadowAlpha = (int) (80 * liftAmp);
            if (onLeftSide) {
                int outerX = midX - leafW;
                int sx = Math.max(0, outerX - shadowW);
                g2.setPaint(new java.awt.GradientPaint(
                        sx, 0, new java.awt.Color(0, 0, 0, 0),
                        outerX, 0, new java.awt.Color(0x18, 0x24, 0x20, shadowAlpha)));
                g2.fillRect(sx, 0, outerX - sx, h);
            } else {
                int outerX = midX + leafW;
                int sxEnd = Math.min(totalW, outerX + shadowW);
                g2.setPaint(new java.awt.GradientPaint(
                        outerX, 0, new java.awt.Color(0x18, 0x24, 0x20, shadowAlpha),
                        sxEnd, 0, new java.awt.Color(0, 0, 0, 0)));
                g2.fillRect(outerX, 0, sxEnd - outerX, h);
            }

            // Draw page in vertical strips with curved paper arch & subtle specular fold highlight
            for (int s = 0; s < strips; s++) {
                double f0 = (double) s / strips;        // 0 = spine, 1 = outer edge
                double f1 = (double) (s + 1) / strips;
                double curve0 = Math.sin(f0 * Math.PI * 0.5);
                double curve1 = Math.sin(f1 * Math.PI * 0.5);

                // Vertical lift/arch as the outer edge rises off the book
                int arch = (int) Math.round(16 * liftAmp * curve0);
                int dstY0 = Math.max(0, arch / 3);
                int dstY1 = Math.min(h, h - arch);

                int dx0, dx1, sx0, sx1;
                if (onLeftSide) {
                    dx1 = midX - (int) Math.round(leafW * f0);
                    dx0 = midX - (int) Math.round(leafW * f1);
                    sx1 = imgW - (int) Math.round(imgW * f0);
                    sx0 = imgW - (int) Math.round(imgW * f1);
                } else {
                    dx0 = midX + (int) Math.round(leafW * f0);
                    dx1 = midX + (int) Math.round(leafW * f1);
                    sx0 = (int) Math.round(imgW * f0);
                    sx1 = (int) Math.round(imgW * f1);
                }

                if (dx1 > dx0 && sx1 > sx0) {
                    g2.drawImage(img, dx0, dstY0, dx1, dstY1, sx0, 0, sx1, imgH, null);

                    // Paper curl shading: bright highlight near the bend crest, warm shadow near spine
                    double bend = Math.sin(f0 * Math.PI);
                    int alpha = (int) ((lifting ? 42 : 30) * liftAmp * (1.0 - bend * 0.5));
                    g2.setColor(lifting
                            ? new java.awt.Color(0xD4, 0xC8, 0xB0, Math.max(0, alpha))
                            : new java.awt.Color(0xFF, 0xFD, 0xF7, Math.max(0, alpha)));
                    g2.fillRect(dx0, dstY0, dx1 - dx0, dstY1 - dstY0);
                }
            }

            // Crisp curved outer paper edge
            int outerX = onLeftSide ? (midX - leafW) : (midX + leafW);
            int outerArch = (int) Math.round(16 * liftAmp);
            g2.setColor(new java.awt.Color(0x8C, 0x84, 0x74, 135));
            g2.drawLine(outerX, outerArch / 3, outerX, h - outerArch);
        }
    }

    private void updateReaderBody() {
        boolean wide = readerBody.getWidth() >= 900 && readerBody.getHeight() >= 290;
        boolean book = wide && !continuousReading;
        readingMode.setVisible(wide);
        readingMode.setText(book ? "مسلسل مطالعہ" : "کتابی منظر");
        bookPageIndicator.setVisible(book);
        String mode = book ? "book" : "continuous";
        readerCards.show(readerBody, readingLoader != null || glossaryLoader != null ? "loading" : mode);
    }

    private void openSelectedChapter() {
        if (selectedChapterId == null) return;
        showPage(true);
        readingPane.requestFocusInWindow();
    }

    private void showPage(boolean reader) {
        reading = reader;
        pages.show(pageContainer, reader ? READER : LIBRARY);
        openChapter.setVisible(!reader);
        btnProceedToExercise.setVisible(reader);
        btnBack.setText(reader ? "اسباق کی فہرست پر واپس جائیں" : "بند کریں");
        exerciseStatusLabel.setVisible(reader);
        updateLibraryNotice();
    }

    public void showSelectedChapter() {
        showPage(selectedChapterId != null);
        showPortal();
    }

    public void showAllChapters() {
        showPage(false);
        showPortal();
    }

    public void showPortal() {
        setVisible(true);
        loadChapters();
    }

    public void setVisible(boolean visible) {
        portalOpen = visible;
        if (visible && connection != null && connection.getParent() != connectionHeader) {
            connectionHeader.add(connection, BorderLayout.SOUTH);
            connectionHeader.revalidate();
            connectionHeader.repaint();
        }
        if (!visible) {
            cancelChapterLoad();
            cancelGlossaryLoad();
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
        if (facade == null && remoteTasks == null) {
            chapterListStatusLabel.setText(LOAD_ERROR);
            return;
        }

        refreshLibrary.setEnabled(false);
        retryChapterList.setVisible(false);
        chapterListStatusLabel.setText("اسباق لوڈ ہو رہے ہیں…");
        ReadRequest request = new ReadRequest();
        chapterLoader = request;
        request.task = read(() -> facade.getLearnerChapters(), r -> r.getLearnerChapters().stream().map(c -> new Chapter(c.getChapterId(), c.getTitle())).collect(Collectors.toList()), value -> {
            if (chapterLoader != request) return;
            chapterLoader = null;
            refreshLibrary.setEnabled(true);
            displayChapters(value);
        }, error -> {
            if (chapterLoader != request) return;
            chapterLoader = null;
            refreshLibrary.setEnabled(true);
            retryChapterList.setVisible(remoteTasks != null && remoteTasks.isConnected());
            chapterListStatusLabel.setText(remoteTasks == null || chaptersModel.isEmpty() ? LOAD_ERROR : STALE_LIST);
        });
    }

    private void updateLibraryNotice() {
        boolean empty = chaptersModel.isEmpty();
        String message = chapterListStatusLabel.getText();
        libraryNotice.setText(message);
        libraryCards.show(libraryRows, empty ? "notice" : "chapters");
        boolean listProblem = LOAD_ERROR.equals(message) || STALE_LIST.equals(message);
        chapterListStatusLabel.setVisible(reading ? listProblem : !empty && (listProblem || selectedChapterId == null));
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
        if (chapterLoader != null) chapterLoader.cancel();
        chapterLoader = null;
    }

    private void onChapterSelected() {
        Chapter chapter = chaptersList.getSelectedValue();
        openChapter.setEnabled(chapter != null);
        if (chapter == null) {
            showPage(false);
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
        updateLibraryNotice();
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
        if (facade == null && remoteTasks == null) {
            showReadingStatus(READING_ERROR);
            return;
        }

        showReadingStatus(READING_LOAD);
        ReadRequest request = new ReadRequest();
        readingLoader = request;
        updateReaderBody();
        request.task = read(() -> facade.getLearnerChapterComponents(chapterId), r -> r.getLearnerChapterComponents(chapterId).stream()
                .map(c -> new ChapterComponent(c.getComponentId(), c.getChapterId(), c.getType(), c.getOrderIndex(), c.getContent()))
                .collect(Collectors.toList()), value -> {
            if (readingLoader != request) return;
            readingLoader = null;
            try {
                displayReadingComponents(value);
            } catch (BadLocationException error) {
                showReadingStatus(READING_ERROR);
            }
            updateReaderBody();
        }, error -> {
            if (readingLoader != request) return;
            readingLoader = null;
            showReadingStatus(READING_ERROR);
            updateReaderBody();
        });
    }

    private void cancelReadingLoad() {
        if (readingLoader != null) readingLoader.cancel();
        readingLoader = null;
        updateReaderBody();
    }

    private void displayReadingComponents(List<ChapterComponent> components) throws BadLocationException {
        readingPane.setText("");
        followingSections.setText("");
        readingPane.getDocument().putProperty(javax.swing.text.DefaultEditorKit.EndOfLineStringProperty, "\n");
        followingSections.getDocument().putProperty(javax.swing.text.DefaultEditorKit.EndOfLineStringProperty, "\n");
        JTextPane target = readingPane;
        boolean hasReading = false;
        SimpleAttributeSet heading = new SimpleAttributeSet();
        StyleConstants.setBold(heading, true);
        StyleConstants.setForeground(heading, AppTheme.ACCENT);

        SimpleAttributeSet urdu = new SimpleAttributeSet();
        urdu.addAttribute(java.awt.font.TextAttribute.FONT, AppTheme.FONT_URDU_READING);

        bookPages.clear();
        currentSpreadIndex = 0;

        for (ChapterComponent component : components) {
            if (component.getType() == ComponentType.GLOSSARY) {
                target = followingSections;
                bookPages.add(bookGlossary);
                continue;
            }
            hasReading = true;
            StyledDocument document = target.getStyledDocument();
            String content = component.getContent();
            if (content == null || content.trim().isEmpty()) {
                content = NO_SECTION_TEXT;
            }
            document.insertString(document.getLength(), componentHeading(component.getType()) + "\n", heading);
            document.insertString(document.getLength(), content + "\n\n",
                    component.getType() == ComponentType.URDU_EXPLANATION ? urdu : null);

            bookPages.addAll(createPaginatedSectionPages(componentHeading(component.getType()), content));
        }

        if (!bookPages.contains(bookGlossary)) {
            bookPages.add(bookGlossary);
        }

        if (!hasReading) {
            showReadingStatus(NO_READING);
        } else {
            readingPane.setVisible(readingPane.getDocument().getLength() > 0);
            followingSections.setVisible(followingSections.getDocument().getLength() > 0);
            alignReadingText(readingPane);
            alignReadingText(followingSections);
            renderBookSpread();
            readingStatusLabel.setText("سبق کا مواد دستیاب ہے۔");
        }
    }

    private java.util.List<java.awt.Component> createPaginatedSectionPages(String headingText, String bodyText) {
        java.util.List<java.awt.Component> result = new java.util.ArrayList<>();
        // Split long content across consecutive book pages at word boundaries (no inner scrollbars!)
        java.util.List<String> chunks = splitIntoPageChunks(bodyText, 420);
        for (int i = 0; i < chunks.size(); i++) {
            String pageHeading = (i == 0) ? headingText : (headingText + " (جاری)");
            result.add(createSingleBookPage(pageHeading, chunks.get(i)));
        }
        return result;
    }

    private static java.util.List<String> splitIntoPageChunks(String text, int maxCharsPerPage) {
        java.util.List<String> chunks = new java.util.ArrayList<>();
        if (text == null || text.trim().isEmpty()) {
            chunks.add("");
            return chunks;
        }
        String remaining = text.trim();
        while (remaining.length() > maxCharsPerPage) {
            int splitAt = remaining.lastIndexOf('\n', maxCharsPerPage);
            if (splitAt < maxCharsPerPage / 3) {
                splitAt = remaining.lastIndexOf(' ', maxCharsPerPage);
            }
            if (splitAt <= 0) {
                splitAt = maxCharsPerPage;
            }
            chunks.add(remaining.substring(0, splitAt).trim());
            remaining = remaining.substring(splitAt).trim();
        }
        if (!remaining.isEmpty()) {
            chunks.add(remaining);
        }
        return chunks;
    }

    private java.awt.Component createSingleBookPage(String headingText, String bodyText) {
        JPanel page = new JPanel(new BorderLayout(0, 12));
        page.setOpaque(false);
        JLabel h = AppTheme.subheadingLabel(headingText);
        h.setForeground(AppTheme.ACCENT);
        h.setHorizontalAlignment(SwingConstants.RIGHT);
        page.add(h, BorderLayout.NORTH);

        JTextPane pane = readingText();
        pane.setFocusable(true);
        try {
            SimpleAttributeSet attr = new SimpleAttributeSet();
            attr.addAttribute(java.awt.font.TextAttribute.FONT, AppTheme.FONT_URDU_READING);
            pane.getStyledDocument().insertString(0, bodyText, attr);
            alignReadingText(pane);
        } catch (BadLocationException ignored) {
            pane.setText(bodyText);
        }
        JScrollPane textScroll = new JScrollPane(pane, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        AppTheme.styleScrollPane(textScroll);
        page.add(textScroll, BorderLayout.CENTER);
        return page;
    }

    private void showReadingStatus(String message) {
        showReadingMessage(message);
        readingStatusLabel.setText(message);
    }

    private void showReadingMessage(String message) {
        followingSections.setVisible(false);
        followingSections.setText("");
        readingPane.setVisible(true);
        readingPane.setText(message);
        alignReadingText(readingPane);
        bookPages.clear();
        currentSpreadIndex = 0;
        JTextPane msgPane = readingText();
        msgPane.setText(message);
        alignReadingText(msgPane);
        bookPages.add(msgPane);
        if (bookSpreadPanel != null) {
            renderBookSpread();
        }
    }

    private static void alignReadingText(JTextPane pane) {
        SimpleAttributeSet attributes = new SimpleAttributeSet();
        StyleConstants.setAlignment(attributes, StyleConstants.ALIGN_RIGHT);
        StyledDocument document = pane.getStyledDocument();
        document.setParagraphAttributes(0, document.getLength(), attributes, false);
        pane.setCaretPosition(0);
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
        if (facade == null && remoteTasks == null) {
            glossaryStatusLabel.setText(GLOSSARY_ERROR);
            return;
        }

        glossaryStatusLabel.setText(GLOSSARY_LOADING);
        ReadRequest request = new ReadRequest();
        glossaryLoader = request;
        updateReaderBody();
        request.task = read(() -> facade.getLearnerChapterGlossary(chapterId), r -> r.getLearnerChapterGlossary(chapterId).stream()
                .map(e -> new GlossaryEntry(e.getEntryId(), e.getChapterId(), e.getPersianWord(), e.getUrduMeaning()))
                .collect(Collectors.toList()), value -> {
            if (glossaryLoader != request) return;
            glossaryLoader = null;
            for (GlossaryEntry entry : value) {
                glossaryModel.addRow(new Object[]{entry.getPersianWord(), entry.getUrduMeaning()});
            }
            glossaryStatusLabel.setText(value.isEmpty() ? GLOSSARY_EMPTY : " ");
            updateReaderBody();
        }, error -> {
            if (glossaryLoader != request) return;
            glossaryLoader = null;
            glossaryStatusLabel.setText(GLOSSARY_ERROR);
            updateReaderBody();
        });
    }

    private void cancelGlossaryLoad() {
        if (glossaryLoader != null) glossaryLoader.cancel();
        glossaryLoader = null;
        updateReaderBody();
    }

    private void checkExerciseAvailability(String chapterId) {
        resetExerciseAvailability();
        if (!portalOpen || chapterId == null) {
            return;
        }
        IBusinessFacade facade = businessFacade;
        if (facade == null && remoteTasks == null) {
            exerciseStatusLabel.setText(EXERCISE_ERROR);
            return;
        }

        exerciseStatusLabel.setText(EXERCISE_LOADING);
        ReadRequest request = new ReadRequest();
        exerciseAvailabilityLoader = request;
        request.task = read(() -> facade.canAttemptExercise(chapterId), r -> r.canAttemptExercise(chapterId), value -> {
            if (exerciseAvailabilityLoader != request) return;
            exerciseAvailabilityLoader = null;
            exerciseAvailable = value;
            exerciseStatusLabel.setText(value ? " " : EXERCISE_UNAVAILABLE);
            btnProceedToExercise.setEnabled(value && !startingExercise);
        }, error -> {
            if (exerciseAvailabilityLoader != request) return;
            exerciseAvailabilityLoader = null;
            exerciseStatusLabel.setText(EXERCISE_ERROR);
        });
    }

    private void resetExerciseAvailability() {
        selectionVersion++;
        exerciseAvailable = false;
        if (exerciseAvailabilityLoader != null) exerciseAvailabilityLoader.cancel();
        exerciseAvailabilityLoader = null;
        btnProceedToExercise.setEnabled(false);
        exerciseStatusLabel.setText(" ");
    }

    public void proceedToExercises() {
        if (!portalOpen || !btnProceedToExercise.isEnabled() || selectedChapterId == null
                || (remoteExercise == null && onProceedToExercise == null)) {
            return;
        }
        final String chapterId = selectedChapterId;
        final String title = selectedChapterTitle;
        final long version = selectionVersion;
        startingExercise = true;
        btnProceedToExercise.setEnabled(false);
        exerciseStatusLabel.setText("مشق کے سوالات لوڈ ہو رہے ہیں…");
        read(() -> onProceedToExercise.load(chapterId, title), service -> {
            ClientAttemptSession session = new ClientAttemptSession(chapterId, service.getExercisePresentation(chapterId));
            return (Runnable) () -> remoteExercise.openClientAttempt(session);
        }, open -> {
            startingExercise = false;
            if (version != selectionVersion || !portalOpen) {
                btnProceedToExercise.setEnabled(portalOpen && exerciseAvailable);
                return;
            }
            try {
                open.run();
                setVisible(false);
            } catch (RuntimeException failure) {
                exerciseStartFailed(version, failure);
            }
        }, failure -> exerciseStartFailed(version, failure));
    }

    private void exerciseStartFailed(long version, Exception failure) {
        startingExercise = false;
        btnProceedToExercise.setEnabled(portalOpen && exerciseAvailable);
        if (version == selectionVersion && portalOpen) {
            LOGGER.log(Level.WARNING, "Could not open the selected chapter exercise.", failure);
            exerciseStatusLabel.setText(EXERCISE_START_ERROR);
        }
    }

    private void goBack() {
        if (reading) {
            if (startingExercise) checkExerciseAvailability(selectedChapterId);
            showPage(false);
            chaptersList.requestFocusInWindow();
            return;
        }
        setVisible(false);
        if (onBack != null) {
            onBack.run();
        }
    }

    JTextPane getFollowingSections() { return followingSections; }
    JButton getOpenChapterButton() { return openChapter; }
    JButton getBackButton() { return btnBack; }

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
