package com.persianlearning.presentation.view;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.KeyboardFocusManager;
import java.awt.Component;
import java.awt.Rectangle;
import java.beans.PropertyChangeListener;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.ListSelectionModel;

import com.persianlearning.patterns.observer.ChapterSnapshot;
import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.business.state.ScreenContext;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ChapterView implements Observer {

    private RemoteAdminSession remote;

    void setRemoteSession(RemoteAdminSession session) {
        this.remote = session;
    }

    private IBusinessFacade businessFacade;
    private ChapterActions controller;

    private JFrame frame;
    private JPanel mainPanel;
    private int chapterListWidth = 250;
    private DefaultListModel<String> listModel;
    private JList<String> chapterList;
    private JTextField titleField;
    private JLabel chapterHeading;
    private String bannerTitle = "Chapter overview";
    private static final AppTheme.Symbol[] EDITOR_ICONS = {
        AppTheme.Symbol.LIST, AppTheme.Symbol.DOCUMENT, AppTheme.Symbol.BOOK, AppTheme.Symbol.CHECKLIST
    };
    private final JButton[] editorLinks = new JButton[4];
    private final JTabbedPane tabs = new JTabbedPane();
    private final JPanel structureTab = new JPanel(new BorderLayout());
    private ChapterStructureView structureEditor;
    private boolean structureOpen;
    private boolean syncingChapterList;
    private final JPanel contentTab = new JPanel(new BorderLayout());
    private ChapterContentView contentEditor;
    private boolean contentOpen;
    private final JPanel glossaryTab = new JPanel(new BorderLayout());
    private GlossaryView glossaryEditor;
    private boolean glossaryOpen;
    private final JPanel exercisesTab = new JPanel(new BorderLayout());
    private ExerciseManagementView exerciseEditor;
    private boolean exercisesOpen;
    private List<ChapterDTO> currentChapters;
    private JLabel chaptersLabel;
    private final JLabel remoteStatus = AppTheme.captionLabel("");
    private final JLabel titleError = AppTheme.captionLabel("");
    private JButton refreshButton;
    private int titleRevision;
    private String selectedChapterId;
    private Runnable onBack;
    private JButton createButton;
    private JButton renameButton;
    private JButton deleteButton;
    private final ScreenContext chapterState = new ScreenContext();

    public ChapterView() {
        initUI();
    }

    private void initUI() {
        mainPanel = new JPanel(new BorderLayout(0, 0));
        mainPanel.setBackground(AppTheme.BG_PAGE);
        JButton backBtn = AppTheme.backButton();
        backBtn.addActionListener(e -> leaveWorkspace());
        JLabel title = AppTheme.headingLabel("Teacher workspace");
        title.setForeground(AppTheme.ACCENT);
        JPanel topBar = AppTheme.adminHeader(title, null, backBtn);
        topBar.setBackground(AppTheme.ACCENT);
        topBar.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        title.setForeground(AppTheme.TEXT_ON_ACCENT);
        backBtn.setText("Close");
        titleField = AppTheme.styledTextField();
        titleField.setName("chapter.title");
        titleField.setFont(AppTheme.FONT_RTL);
        titleField.setHorizontalAlignment(javax.swing.JTextField.RIGHT);
        titleField.setComponentOrientation(java.awt.ComponentOrientation.RIGHT_TO_LEFT);

        createButton  = AppTheme.primaryButton("Create Chapter");
        renameButton  = AppTheme.secondaryButton("Rename");
        deleteButton  = AppTheme.dangerButton("Delete");
        applyChapterState();
        refreshButton = AppTheme.secondaryButton("Refresh chapters");
        AppTheme.withIcon(refreshButton, AppTheme.Symbol.REFRESH);
        refreshButton.setBorder(BorderFactory.createEmptyBorder(9, 9, 9, 9));
        refreshButton.setName("chapter.refresh");
        refreshButton.setVisible(false);
        refreshButton.addActionListener(e -> { if (remote != null) refreshRemoteChapters(); });

        AppTheme.withIcon(createButton, AppTheme.Symbol.ADD);
        createButton.setName("chapter.create");
        AppTheme.withIcon(renameButton, AppTheme.Symbol.EDIT);
        renameButton.setName("chapter.rename");
        AppTheme.withIcon(deleteButton, AppTheme.Symbol.TRASH);
        deleteButton.setName("chapter.delete");

        createButton.addActionListener(e -> {
            clearTitleError();
            if (remote != null) {
                String draftTitle = titleField.getText();
                remote.save(service -> service.createChapter(draftTitle), service -> service.getAllChapters(), rows -> {
                    displayChapterList(rows);
                    titleField.setText("");
                }, this::chapterRefreshFailed, this::displayChapterList, this::showChapterRejection);
                return;
            }
            if (businessFacade != null) {
                ValidationResult result = businessFacade.createChapter(titleField.getText());
                if (result.isValid()) {
                    displayMessage("Chapter created successfully.");
                    titleField.setText("");
                } else {
                    showChapterRejection(result);
                }
            } else if (controller != null) {
                controller.createChapter(titleField.getText());
            }
        });

        renameButton.addActionListener(e -> {
            clearTitleError();
            if (remote != null) {
                String id = selectedChapterId;
                String draftTitle = titleField.getText();
                int expectedVersion = titleRevision;
                if (id != null) remote.save(service -> service.renameChapter(id, draftTitle, expectedVersion),
                        service -> service.getAllChapters(), rows -> displayChapterList(rows, true), this::chapterRefreshFailed,
                        rows -> displayChapterList(rows, true), this::showChapterRejection);
                return;
            }
            if (businessFacade != null) {
                if (selectedChapterId != null) {
                    ValidationResult result = businessFacade.renameChapter(selectedChapterId, titleField.getText());
                    if (result.isValid()) {
                        displayMessage("Chapter renamed successfully.");
                    } else {
                        showChapterRejection(result);
                    }
                } else {
                    displayMessage("Please select a chapter from the list to rename.");
                }
            } else if (controller != null) {
                if (selectedChapterId != null) controller.renameChapter(selectedChapterId, titleField.getText());
                else displayMessage("Please select a chapter from the list to rename.");
            }
        });

        deleteButton.addActionListener(e -> {
            if (remote != null) {
                String id = selectedChapterId;
                if (id != null) remote.read(service -> service.getDeleteWarning(id), this::displayDeleteWarning);
                return;
            }
            if (businessFacade != null) {
                if (selectedChapterId != null) {
                    String warning = businessFacade.getDeleteWarning(selectedChapterId);
                    displayDeleteWarning(warning);
                } else {
                    displayMessage("Please select a chapter to delete.");
                }
            } else if (controller != null) {
                if (selectedChapterId != null) controller.requestDelete(selectedChapterId);
                else displayMessage("Please select a chapter to delete.");
            }
        });

        JPanel inputPanel = new JPanel(new BorderLayout(8, 8));
        inputPanel.setOpaque(false);
        inputPanel.setBorder(BorderFactory.createEmptyBorder(16, 16, 8, 16));
        JLabel fieldLabel = AppTheme.captionLabel("Chapter title");
        fieldLabel.setLabelFor(titleField);
        inputPanel.add(fieldLabel, BorderLayout.NORTH);
        JPanel titleInput = new JPanel(new BorderLayout(0, 5));
        titleInput.setOpaque(false);
        titleError.setName("chapter.titleError");
        titleError.setForeground(AppTheme.ERROR);
        titleError.setIcon(AppTheme.icon(AppTheme.Symbol.ALERT));
        titleError.setVisible(false);
        titleInput.add(titleField, BorderLayout.NORTH);
        titleInput.add(titleError, BorderLayout.CENTER);
        inputPanel.add(titleInput, BorderLayout.CENTER);
        titleField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent event) { clearTitleError(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent event) { clearTitleError(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent event) { clearTitleError(); }
        });

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionPanel.setOpaque(false);
        actionPanel.add(renameButton);
        actionPanel.add(deleteButton);
        actionPanel.add(createButton);
        inputPanel.add(actionPanel, BorderLayout.SOUTH);

        // Chapters list
        listModel = new DefaultListModel<>();
        chapterList = new JList<String>(listModel) {
            @Override public boolean getScrollableTracksViewportWidth() { return true; }

            @Override public String getToolTipText(java.awt.event.MouseEvent event) {
                int index = locationToIndex(event.getPoint());
                return index >= 0 && getCellBounds(index, index).contains(event.getPoint())
                        ? getModel().getElementAt(index) : null;
            }
        };
        chapterList.setName("chapter.list");
        AppTheme.styleList(chapterList);
        chapterList.setFixedCellHeight(-1);
        chapterList.setFont(AppTheme.FONT_RTL.deriveFont(19f));
        chapterList.setCellRenderer(new ChapterTitleCell());
        chapterList.setToolTipText("");
        chapterList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        chapterList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !syncingChapterList) {
                int index = chapterList.getSelectedIndex();
                if (!canSwitchTo(index)) {
                    syncingChapterList = true;
                    try {
                        chapterList.setSelectedIndex(indexOfChapter(selectedChapterId));
                    } finally {
                        syncingChapterList = false;
                    }
                    return;
                }
                showChapterSelection(index);
            }
        });

        JScrollPane listScroll = new JScrollPane(chapterList,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        AppTheme.styleScrollPane(listScroll);
        listScroll.getViewport().addChangeListener(e -> {
            int width = listScroll.getViewport().getExtentSize().width;
            if (width > 0 && width != chapterList.getFixedCellWidth()) chapterList.setFixedCellWidth(width);
        });

        JPanel centerPanel = new JPanel(new BorderLayout(0, 8));
        centerPanel.setBackground(AppTheme.BG_PANEL);
        centerPanel.setBorder(BorderFactory.createEmptyBorder(16, 14, 14, 14));
        chaptersLabel = AppTheme.captionLabel("All chapters");
        chaptersLabel.setIcon(AppTheme.icon(AppTheme.Symbol.BOOK));
        chaptersLabel.setName("chapter.listHeading");
        chaptersLabel.setLabelFor(chapterList);
        chaptersLabel.setDisplayedMnemonic('L');
        centerPanel.add(chaptersLabel, BorderLayout.NORTH);
        centerPanel.add(listScroll, BorderLayout.CENTER);
        centerPanel.add(refreshButton, BorderLayout.SOUTH);

        chapterList.getAccessibleContext().setAccessibleName("Chapters");
        centerPanel.setPreferredSize(new Dimension(205, 320));
        centerPanel.setMinimumSize(new Dimension(130, 160));

        chapterHeading = AppTheme.headingLabel("Chapter overview");
        chapterHeading.setFont(AppTheme.FONT_RTL.deriveFont(java.awt.Font.BOLD, 29f));
        chapterHeading.setForeground(AppTheme.TEXT_ON_ACCENT);
        chapterHeading.setBorder(BorderFactory.createEmptyBorder(12, 16, 8, 16));
        JPanel overview = new JPanel(new BorderLayout());
        overview.setBackground(AppTheme.BG_PANEL);
        JPanel editor = new JPanel(new BorderLayout(0, 12));
        editor.setBackground(AppTheme.BG_PANEL);
        editor.add(inputPanel, BorderLayout.NORTH);
        editor.add(buildEditorLinks(), BorderLayout.CENTER);
        JScrollPane overviewScroll = new JScrollPane(editor);
        AppTheme.styleScrollPane(overviewScroll);
        overview.add(overviewScroll, BorderLayout.CENTER);
        tabs.setName("chapter.tabs");
        AppTheme.styleWorkspaceTabs(tabs, true);
        tabs.addTab("Overview", overview);
        tabs.addTab("Structure", structureTab);
        tabs.addTab("Content", contentTab);
        tabs.addTab("Glossary", glossaryTab);
        tabs.addTab("Exercises", exercisesTab);
        AppTheme.tabIcon(tabs, 0, AppTheme.Symbol.HOME);
        for (int i = 0; i < EDITOR_ICONS.length; i++) AppTheme.tabIcon(tabs, i + 1, EDITOR_ICONS[i]);
        tabs.setMnemonicAt(0, 'O');
        tabs.setMnemonicAt(1, 'S');
        tabs.setMnemonicAt(2, 'C');
        tabs.setMnemonicAt(3, 'G');
        tabs.setMnemonicAt(4, 'E');
        tabs.getAccessibleContext().setAccessibleName("Chapter workspace sections");
        tabs.setEnabledAt(4, false);
        tabs.setEnabledAt(3, false);
        tabs.setEnabledAt(2, false);
        tabs.setEnabledAt(1, false);
        tabs.addChangeListener(e -> changeTab());
        JPanel detail = new JPanel(new BorderLayout());
        detail.setOpaque(false);
        JPanel workspaceHeader = new JPanel(new BorderLayout());
        workspaceHeader.setOpaque(false);
        workspaceHeader.add(chapterBanner(), BorderLayout.NORTH);
        remoteStatus.setName("admin.remoteStatus");
        workspaceHeader.add(remoteStatus, BorderLayout.SOUTH);
        reportWorkspaceStatus("", false);
        detail.add(workspaceHeader, BorderLayout.NORTH);
        detail.add(tabs, BorderLayout.CENTER);
        JSplitPane workspace = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, centerPanel, detail);
        workspace.setBorder(BorderFactory.createEmptyBorder(12, 8, 12, 16));
        workspace.setResizeWeight(0.0);
        workspace.setContinuousLayout(true);
        workspace.setBackground(AppTheme.BG_PAGE);
        workspace.setDividerSize(10);
        int dividerSize = workspace.getDividerSize();
        JButton toggleList = AppTheme.secondaryButton("Hide chapter list");
        AppTheme.withIcon(toggleList, AppTheme.Symbol.SIDEBAR);
        toggleList.setName("chapter.toggleList");
        toggleList.addActionListener(e -> {
            if (workspace.getLeftComponent() != null) {
                if (workspace.getDividerLocation() > 0) chapterListWidth = workspace.getDividerLocation();
                workspace.setLeftComponent(null);
                workspace.setDividerSize(0);
                toggleList.setText("Show chapter list");
            } else {
                workspace.setLeftComponent(centerPanel);
                workspace.setDividerSize(dividerSize);
                workspace.setDividerLocation(Math.min(chapterListWidth, Math.max(130, workspace.getWidth() / 2)));
                toggleList.setText("Hide chapter list");
            }
        });
        JPanel toggleSlot = new JPanel(new java.awt.GridBagLayout());
        toggleSlot.setOpaque(false);
        toggleSlot.add(toggleList);
        topBar.add(toggleSlot, BorderLayout.EAST);
        mainPanel.add(topBar, BorderLayout.NORTH);
        mainPanel.add(workspace, BorderLayout.CENTER);

        if (!GraphicsEnvironment.isHeadless()) {
            frame = AppTheme.frame("Manage Chapters - Persian Learning App");
            frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            frame.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override public void windowClosing(java.awt.event.WindowEvent event) {
                    leaveWorkspace();
                }
            });
            frame.setMinimumSize(new Dimension(760, 440));
            frame.setSize(1240, 800);
            frame.setLocationRelativeTo(null);
            frame.setContentPane(mainPanel);
        }
    }

    private void showChapterRejection(ValidationResult result) {
        if ("title".equals(result.getField())) {
            reportWorkspaceStatus("", false);
            String message = titleField.getText().trim().isEmpty() ? "Enter a chapter title." : result.getMessage();
            titleError.setText(message);
            titleError.setVisible(true);
            titleField.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(AppTheme.ERROR),
                    BorderFactory.createEmptyBorder(4, 8, 4, 8)));
            titleField.getAccessibleContext().setAccessibleDescription(message);
            titleField.requestFocusInWindow();
        } else {
            reportWorkspaceStatus(result.getMessage(), true);
        }
    }

    private void clearTitleError() {
        if (!titleError.isVisible()) return;
        titleError.setVisible(false);
        titleError.setText("");
        titleField.setBorder(AppTheme.inputBorder());
        titleField.getAccessibleContext().setAccessibleDescription(null);
    }

    private void reportWorkspaceStatus(String message, boolean error) {
        remoteStatus.setText(message);
        remoteStatus.setForeground(error ? AppTheme.ERROR : AppTheme.TEXT_SECONDARY);
        remoteStatus.setOpaque(error);
        remoteStatus.setBackground(error ? AppTheme.ERROR_BG : AppTheme.BG_PAGE);
        remoteStatus.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        remoteStatus.setToolTipText(error ? message : null);
        remoteStatus.setVisible(message != null && !message.isEmpty());
    }

    private static final class ChapterTitleCell extends javax.swing.DefaultListCellRenderer {
        private static final int PADDING = 10;
        private final List<java.awt.font.TextLayout> lines = new ArrayList<>();
        private boolean leftToRight;
        private int cellWidth;

        @Override public Component getListCellRendererComponent(JList<?> list, Object value,
                int index, boolean selected, boolean focused) {
            super.getListCellRendererComponent(list, value, index, selected, focused);
            setForeground(selected ? AppTheme.SELECTION_FG : AppTheme.TEXT_PRIMARY);
            setBackground(selected ? AppTheme.SELECTION_BG : AppTheme.BG_LIST);
            setBorder(focused ? BorderFactory.createLineBorder(AppTheme.BORDER_FOCUS)
                    : BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.BORDER_LIGHT));

            String title = getText();
            cellWidth = list.getFixedCellWidth() > 0 ? list.getFixedCellWidth() : 178;
            lines.clear();
            float height = getFontMetrics(getFont()).getHeight();
            if (!title.isEmpty()) {
                leftToRight = new java.text.Bidi(title, java.text.Bidi.DIRECTION_DEFAULT_RIGHT_TO_LEFT)
                        .baseIsLeftToRight();
                java.text.AttributedString text = new java.text.AttributedString(title);
                text.addAttribute(java.awt.font.TextAttribute.FONT, getFont());
                text.addAttribute(java.awt.font.TextAttribute.RUN_DIRECTION,
                        leftToRight ? java.awt.font.TextAttribute.RUN_DIRECTION_LTR
                                : java.awt.font.TextAttribute.RUN_DIRECTION_RTL);
                java.text.AttributedCharacterIterator characters = text.getIterator();
                java.awt.font.LineBreakMeasurer measurer = new java.awt.font.LineBreakMeasurer(
                        characters, getFontMetrics(getFont()).getFontRenderContext());
                height = 0;
                while (measurer.getPosition() < characters.getEndIndex()) {
                    java.awt.font.TextLayout line = measurer.nextLayout(Math.max(1, cellWidth - PADDING * 2));
                    lines.add(line);
                    height += line.getAscent() + line.getDescent() + line.getLeading();
                }
            }
            setPreferredSize(new Dimension(cellWidth, (int) Math.ceil(height) + PADDING * 2));
            return this;
        }

        @Override protected void paintComponent(java.awt.Graphics graphics) {
            java.awt.Graphics2D g = (java.awt.Graphics2D) graphics.create();
            g.setColor(getBackground());
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(getForeground());
            float baseline = PADDING;
            for (java.awt.font.TextLayout line : lines) {
                baseline += line.getAscent();
                float x = leftToRight ? PADDING : getWidth() - PADDING - line.getAdvance();
                line.draw(g, x, baseline);
                baseline += line.getDescent() + line.getLeading();
            }
            g.dispose();
        }
    }

    private JPanel chapterBanner() {
        java.net.URL cover = getClass().getResource("/images/chapter-courtyard.jpg");
        java.awt.Image art = cover == null ? null : new javax.swing.ImageIcon(cover).getImage();
        JPanel banner = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(java.awt.Graphics graphics) {
                super.paintComponent(graphics);
                java.awt.Graphics2D g = (java.awt.Graphics2D) graphics.create();
                int w = getWidth(), h = getHeight();
                if (art != null) {
                    int width = Math.max(w / 2, h * art.getWidth(this) / art.getHeight(this));
                    int height = width * art.getHeight(this) / art.getWidth(this);
                    g.drawImage(art, w - width, (h - height) / 2, width, height, this);
                }
                g.setPaint(new java.awt.GradientPaint(w * .51f, 0, AppTheme.ACCENT,
                        w * .85f, 0, new java.awt.Color(32, 57, 84, 30)));
                g.fillRect(0, 0, w, h);
                g.dispose();
            }
        };
        banner.setBackground(AppTheme.ACCENT);
        banner.setBorder(BorderFactory.createEmptyBorder(15, 22, 18, 22));
        chapterHeading.setBorder(null);
        chapterHeading.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent event) {
                fitBannerTitle();
            }
        });
        JLabel label = AppTheme.captionLabel("Chapter workspace");
        label.setForeground(AppTheme.FOCUS_HAZE);
        banner.add(label, BorderLayout.NORTH);
        banner.add(chapterHeading, BorderLayout.CENTER);
        return banner;
    }

    private void fitBannerTitle() {
        String visible = bannerTitle;
        int width = chapterHeading.getWidth();
        java.awt.FontMetrics metrics = chapterHeading.getFontMetrics(chapterHeading.getFont());
        if (width > 0 && metrics.stringWidth(bannerTitle) > width) {
            java.text.BreakIterator boundaries = java.text.BreakIterator.getCharacterInstance();
            boundaries.setText(bannerTitle);
            int end = boundaries.last();
            do {
                end = boundaries.previous();
                visible = bannerTitle.substring(0, end) + "…";
            } while (end > 0 && metrics.stringWidth(visible) > width);
        }
        chapterHeading.setText(visible);
        chapterHeading.setToolTipText(visible.equals(bannerTitle) ? null : bannerTitle);
    }

    private JPanel buildEditorLinks() {
        JPanel links = new JPanel(new java.awt.GridLayout(2, 2, 12, 12));
        links.setOpaque(false);
        String[] names = {"Arrange sections", "Edit lesson text", "Manage vocabulary", "Prepare exercises"};
        for (int i = 0; i < names.length; i++) {
            final int tab = i + 1;
            JButton link = AppTheme.secondaryButton(names[i]);
            link.setIcon(AppTheme.tileIcon(EDITOR_ICONS[i]));
            link.setHorizontalAlignment(javax.swing.SwingConstants.LEADING);
            link.setIconTextGap(14);
            link.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 12));
            link.setEnabled(false);
            link.addActionListener(e -> tabs.setSelectedIndex(tab));
            editorLinks[i] = link;
            links.add(link);
        }
        JPanel section = new JPanel(new BorderLayout());
        section.setOpaque(false);
        section.setBorder(BorderFactory.createEmptyBorder(4, 16, 16, 16));
        section.add(links, BorderLayout.NORTH);
        return section;
    }

    private boolean canSwitchTo(int index) {
        boolean editorOpen = structureOpen || contentOpen || glossaryOpen || exercisesOpen;
        if (index < 0 && editorOpen) return false;
        ChapterDTO next = index < 0 ? null : currentChapters.get(index);
        if (next != null && next.getChapterId().equals(selectedChapterId)) return true;

        if (hasTitleDraft() && !confirmDiscardTitleChanges()) return false;
        if (!editorOpen) return true;
        if (exercisesOpen) return exerciseEditor.switchWorkspaceChapter(next);
        if (contentOpen) return contentEditor.switchWorkspaceChapter(next);
        if (glossaryOpen) return glossaryEditor.switchWorkspaceChapter(next);
        return structureEditor.switchWorkspaceChapter(next);
    }

    private boolean hasTitleDraft() {
        int index = indexOfChapter(selectedChapterId);
        return index >= 0 && !titleField.getText().equals(currentChapters.get(index).getTitle());
    }

    protected boolean confirmDiscardTitleChanges() {
        if (GraphicsEnvironment.isHeadless()) return false;
        Object[] options = {"Discard changes", "Cancel"};
        return JOptionPane.showOptionDialog(mainPanel, "Discard your unsaved chapter title?",
                "Unsaved chapter title", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE,
                null, options, options[1]) == 0;
    }

    private int indexOfChapter(String id) {
        if (id != null && currentChapters != null) {
            for (int i = 0; i < currentChapters.size(); i++) {
                if (id.equals(currentChapters.get(i).getChapterId())) return i;
            }
        }
        return -1;
    }

    private void showChapterSelection(int index) {
        if (index >= 0) {
            ChapterDTO chapter = currentChapters.get(index);
            selectedChapterId = chapter.getChapterId();
            titleRevision = chapter.getVersion();
            bannerTitle = chapter.getTitle();
            fitBannerTitle();
            titleField.setText(chapter.getTitle());
            chapterState.select(index, currentChapters.size());
        } else {
            selectedChapterId = null;
            titleField.setText("");
            bannerTitle = "Chapter overview";
            fitBannerTitle();
            chapterState.clear();
        }
        applyChapterState();
    }

    public void openRemoteWorkspace(com.persianlearning.client.ClientGateway gateway) {
        if (remote != null) {
            setVisible(true);
            refreshRemoteChapters();
            return;
        }
        com.persianlearning.client.ConnectionStatusPanel connection =
                new com.persianlearning.client.ConnectionStatusPanel(gateway,
                        this::refreshRemoteChapters);
        refreshButton.setVisible(true);
        mainPanel.add(connection, BorderLayout.SOUTH);
        setRemoteSession(new RemoteAdminSession(connection.getTasks(), locked -> {
            if (frame != null) frame.setEnabled(!locked);
        }, this::reportWorkspaceStatus));
        ChapterStructureView structure = new ChapterStructureView();
        ChapterContentView content = new ChapterContentView();
        GlossaryView glossary = new GlossaryView();
        structure.setRemoteSession(remote);
        content.setRemoteSession(remote);
        glossary.setRemoteSession(remote);
        setStructureEditor(structure);
        setContentEditor(content);
        setGlossaryEditor(glossary);
        com.persianlearning.client.RmiExerciseAuthoringFacade authoring =
                new com.persianlearning.client.RmiExerciseAuthoringFacade(connection.getTasks(),
                        locked -> { if (frame != null) frame.setEnabled(!locked); }, remoteStatus::setText);
        ExerciseManagementView exercises = new ExerciseManagementView();
        exercises.setBusinessFacade(authoring);
        McqView mcq = new McqView();
        mcq.setBusinessFacade(authoring);
        exercises.setMcqView(mcq);
        VocabularyMatchingView vocabularyMatching = new VocabularyMatchingView();
        vocabularyMatching.setBusinessFacade(authoring);
        exercises.setVocabularyMatchingView(vocabularyMatching);
        SentenceCompletionView sentenceCompletion = new SentenceCompletionView();
        sentenceCompletion.setBusinessFacade(authoring);
        exercises.setSentenceCompletionView(sentenceCompletion);
        TranslationView translation = new TranslationView();
        translation.setBusinessFacade(authoring);
        exercises.setTranslationView(translation);
        PersianTypingView persianTyping = new PersianTypingView();
        persianTyping.setBusinessFacade(authoring);
        exercises.setPersianTypingView(persianTyping);
        setExerciseEditor(exercises);
        setVisible(true);
        connection.connect();
    }

    public void setStructureEditor(ChapterStructureView editor) {
        structureEditor = editor;
        applyChapterState();
    }

    public void setContentEditor(ChapterContentView editor) {
        contentEditor = editor;
        applyChapterState();
    }

    public void setGlossaryEditor(GlossaryView editor) {
        glossaryEditor = editor;
        applyChapterState();
    }

    public void setExerciseEditor(ExerciseManagementView editor) {
        exerciseEditor = editor;
        applyChapterState();
    }

    private void changeTab() {
        java.awt.Component target = tabs.getSelectedComponent();
        if (structureOpen && target != structureTab) {
            structureEditor.closeEditor();
            if (structureOpen) {
                tabs.setSelectedComponent(structureTab);
                return;
            }
        }
        if (contentOpen && target != contentTab) {
            contentEditor.closeEditor();
            if (contentOpen) {
                tabs.setSelectedComponent(contentTab);
                return;
            }
        }
        if (glossaryOpen && target != glossaryTab) {
            glossaryEditor.goBack();
            if (glossaryOpen) {
                tabs.setSelectedComponent(glossaryTab);
                return;
            }
        }
        if (exercisesOpen && target != exercisesTab) {
            exerciseEditor.goBack();
            if (exercisesOpen) {
                tabs.setSelectedComponent(exercisesTab);
                return;
            }
        }
        if (structureOpen || contentOpen || glossaryOpen || exercisesOpen || tabs.getSelectedIndex() == 0) return;
        int index = chapterList.getSelectedIndex();
        if (index < 0) {
            tabs.setSelectedIndex(0);
            return;
        }
        ChapterDTO chapter = currentChapters.get(index);
        if (target == structureTab) {
            structureOpen = true;
            structureTab.add(scrollableEditor(structureEditor.getEditorPanel()), BorderLayout.CENTER);
            structureEditor.openInWorkspace(chapter, () -> finishTab(structureTab));
        } else if (target == contentTab) {
            contentOpen = true;
            contentTab.add(contentEditor.getContentPanel(), BorderLayout.CENTER);
            contentEditor.openInWorkspace(chapter, () -> finishTab(contentTab));
        } else if (target == glossaryTab) {
            glossaryOpen = true;
            glossaryTab.add(glossaryEditor.getGlossaryPanel(), BorderLayout.CENTER);
            glossaryEditor.openInWorkspace(chapter, () -> finishTab(glossaryTab));
        } else if (target == exercisesTab) {
            exercisesOpen = true;
            exercisesTab.add(exerciseEditor.getContentPanel(), BorderLayout.CENTER);
            exerciseEditor.openInWorkspace(chapter, () -> finishTab(exercisesTab));
        }
    }

    static JScrollPane scrollableEditor(JPanel editor) {
        JPanel viewportHost = new ViewportFillingPanel(editor);
        JScrollPane scroll = new JScrollPane(viewportHost,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(AppTheme.BG_PAGE);
        AppTheme.applySlimScrollBars(scroll);
        KeyboardFocusManager keyboard = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        PropertyChangeListener revealFocus = event -> {
            Component focus = (Component) event.getNewValue();
            if (focus == null || !SwingUtilities.isDescendingFrom(focus, editor)) return;
            Rectangle bounds = SwingUtilities.convertRectangle(focus.getParent(), focus.getBounds(), editor);
            editor.scrollRectToVisible(bounds);
        };
        scroll.addHierarchyListener(event -> {
            if ((event.getChangeFlags() & java.awt.event.HierarchyEvent.DISPLAYABILITY_CHANGED) == 0) return;
            if (scroll.isDisplayable()) keyboard.addPropertyChangeListener("focusOwner", revealFocus);
            else keyboard.removePropertyChangeListener("focusOwner", revealFocus);
        });
        return scroll;
    }

    private static final class ViewportFillingPanel extends JPanel implements javax.swing.Scrollable {
        private final JPanel content;

        ViewportFillingPanel(JPanel content) {
            super(new BorderLayout());
            setOpaque(false);
            this.content = content;
            add(content, BorderLayout.CENTER);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 24;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(24, visibleRect.height - 24);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() == null || getParent().getHeight() >= content.getMinimumSize().height;
        }
    }

    private void finishTab(JPanel tab) {
        if (tab == structureTab) structureOpen = false;
        if (tab == contentTab) contentOpen = false;
        if (tab == glossaryTab) glossaryOpen = false;
        if (tab == exercisesTab) exercisesOpen = false;
        tab.removeAll();
        chapterList.setEnabled(true);
        if (tabs.getSelectedComponent() == tab) tabs.setSelectedIndex(0);
        applyChapterState();
    }

    private void leaveWorkspace() {
        if (structureOpen) structureEditor.closeEditor();
        if (contentOpen) contentEditor.closeEditor();
        if (glossaryOpen) glossaryEditor.goBack();
        if (exercisesOpen) exerciseEditor.goBack();
        if (structureOpen || contentOpen || glossaryOpen || exercisesOpen) return;
        if (frame != null) frame.setVisible(false);
        if (onBack != null) onBack.run();
    }

    private void applyChapterState() {
        if (tabs.getTabCount() > 4) {
            tabs.setEnabledAt(4, exercisesOpen || (exerciseEditor != null && selectedChapterId != null));
            tabs.setEnabledAt(3, glossaryOpen || (glossaryEditor != null && selectedChapterId != null));
            tabs.setEnabledAt(2, contentOpen || (contentEditor != null && selectedChapterId != null));
            tabs.setEnabledAt(1, structureOpen || (structureEditor != null && selectedChapterId != null));
            for (int i = 0; i < editorLinks.length; i++) editorLinks[i].setEnabled(tabs.isEnabledAt(i + 1));
        }
        if (createButton != null) {
            createButton.setEnabled(chapterState.canCreate());
        }
        if (renameButton != null) {
            renameButton.setEnabled(chapterState.canEdit());
        }
        if (deleteButton != null) {
            deleteButton.setEnabled(chapterState.canDelete());
        }
    }

    public void setBusinessFacade(IBusinessFacade businessFacade) {
        this.businessFacade = businessFacade;
    }

    public void setController(ChapterActions controller) {
        this.controller = controller;
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    JPanel getChapterPanel() {
        return mainPanel;
    }

    // Pull-style Observer update method
    @Override
    public void update(Observable subject) {
        if (subject instanceof ChapterSnapshot) {
            displayChapterList(((ChapterSnapshot) subject).currentChapterDTOs());
        }
    }

    // Display list using ChapterDTO (Presentation Layer decouples from Chapter domain model)
    private void refreshRemoteChapters() {
        remote.read(service -> service.getAllChapters(), rows -> {
            displayChapterList(rows);
            reportWorkspaceStatus("Chapter list refreshed.", false);
        }, reason -> {
            chapterRefreshFailed(reason);
            reportWorkspaceStatus("Could not load chapters. " + reason, true);
        });
    }

    private void chapterRefreshFailed(String reason) {
        chaptersLabel.setText(currentChapters == null ? "Chapters unavailable" : "Chapters (possibly out of date)");
        chaptersLabel.setForeground(AppTheme.ERROR);
        chaptersLabel.setToolTipText(reason);
    }

    public void displayChapterList(List<ChapterDTO> chapters) {
        displayChapterList(chapters, false);
    }

    private void displayChapterList(List<ChapterDTO> chapters, boolean useLatestRevision) {
        int previousRevision = titleRevision;
        chaptersLabel.setText("All chapters");
        chaptersLabel.setForeground(AppTheme.TEXT_SECONDARY);
        chaptersLabel.setToolTipText(null);
        String previousId = selectedChapterId;
        String draft = titleField.getText();
        boolean editingTitle = hasTitleDraft();
        syncingChapterList = true;
        try {
            currentChapters = chapters == null ? Collections.emptyList() : new ArrayList<>(chapters);
            listModel.clear();
            for (ChapterDTO chapter : currentChapters) listModel.addElement(chapter.getTitle());
            int index = indexOfChapter(previousId);
            chapterList.setSelectedIndex(index);
            showChapterSelection(index);
            if (editingTitle && index >= 0 && !useLatestRevision) titleRevision = previousRevision;
            if ((editingTitle && index >= 0) || previousId == null) titleField.setText(draft);
        } finally {
            syncingChapterList = false;
        }
    }

    // Overload for backward compatibility with domain models if needed
    public void displayModelChapterList(List<Chapter> chapters) {
        List<ChapterDTO> dtos = new ArrayList<>();
        if (chapters != null) {
            for (Chapter c : chapters) {
                if (c != null) dtos.add(new ChapterDTO(c.getChapterId(), c.getTitle()));
            }
        }
        displayChapterList(dtos);
    }

    public void displayChapter(ChapterDTO chapter) {
        if (chapter != null) {
            int selectedIndex = indexOfChapter(chapter.getChapterId());
            if (chapter.getChapterId().equals(selectedChapterId) && hasTitleDraft()) return;
            chapterList.setSelectedIndex(selectedIndex);
            if (selectedIndex >= 0 && !chapter.getChapterId().equals(selectedChapterId)) return;
            if (selectedIndex < 0 && (structureOpen || contentOpen || glossaryOpen || exercisesOpen || hasTitleDraft())) return;
            this.selectedChapterId = chapter.getChapterId();
            titleField.setText(chapter.getTitle());
        }
    }

    public void displayChapter(Chapter chapter) {
        if (chapter != null) {
            displayChapter(new ChapterDTO(chapter.getChapterId(), chapter.getTitle()));
        }
    }

    public void displayDeleteWarning(String message) {
        int choice = JOptionPane.showConfirmDialog(
                frame,
                message,
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        boolean confirmed = (choice == JOptionPane.YES_OPTION);
        if (remote != null) {
            String id = selectedChapterId;
            if (confirmed && id != null) remote.save(service -> service.deleteChapter(id, true),
                    service -> service.getAllChapters(), this::displayChapterList, this::chapterRefreshFailed, this::displayChapterList);
            return;
        }
        if (businessFacade != null && selectedChapterId != null) {
            ValidationResult result = businessFacade.deleteChapter(selectedChapterId, confirmed);
            if (result.isValid()) {
                displayMessage("Chapter deleted successfully.");
            } else {
                displayMessage(result.getMessage());
            }
        } else if (controller != null && selectedChapterId != null) {
            controller.confirmDelete(selectedChapterId, confirmed);
        }
    }

    public void displayMessage(String message) {
        JOptionPane.showMessageDialog(frame, message);
    }

    public void setVisible(boolean visible) {
        if (frame != null) {
            frame.setVisible(visible);
            if (visible) {
                frame.toFront();
            }
        }
    }
}
