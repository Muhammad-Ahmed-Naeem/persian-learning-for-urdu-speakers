package com.persianlearning.presentation.view;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JTabbedPane;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.function.BiConsumer;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import com.persianlearning.patterns.observer.ChapterSnapshot;
import com.persianlearning.business.facade.ExerciseAuthoringFacade;
import com.persianlearning.business.state.TypeGate;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ExerciseManagementView implements Observer {

    private ExerciseAuthoringFacade businessFacade;
    private JFrame frame;
    private JPanel mainPanel;
    private JLabel currentChapterLabel;
    private JComboBox<Chapter> chapterChooser;
    private boolean suppressChapterChoice;

    // Checkboxes for chapter exercise configuration
    private JCheckBox mcqCheckBox;
    private JCheckBox matchingCheckBox;
    private JCheckBox sentenceCompletionCheckBox;
    private JCheckBox translationCheckBox;
    private JCheckBox persianTypingCheckBox;

    private final JTabbedPane sections = new JTabbedPane();
    private final EnumMap<ExerciseType, BiConsumer<String, String>> loaders = new EnumMap<>(ExerciseType.class);
    private final EnumSet<ExerciseType> opened = EnumSet.noneOf(ExerciseType.class);
    private final EnumMap<ExerciseType, java.util.function.BooleanSupplier> draftChecks = new EnumMap<>(ExerciseType.class);
    private SentenceCompletionView sentenceEditor;

    private String currentChapterId;
    private String currentChapterTitle;
    private Runnable onBack;
    private JPanel chooserRow;
    private JPanel header;
    private Runnable onWorkspaceClose;
    private final JButton saveConfigBtn = AppTheme.primaryButton("Save settings");
    private final JButton retryConfig = AppTheme.secondaryButton("Retry settings");
    private final JLabel configStatus = AppTheme.captionLabel("");
    private String loadedSettingsChapter;

    private List<ExerciseType> savedTypes = Collections.emptyList();

    public ExerciseManagementView() {
        initUI();
    }

    public void setBusinessFacade(ExerciseAuthoringFacade businessFacade) {
        this.businessFacade = businessFacade;
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    public void setMcqView(McqView mcqView) {
        registerEditor(ExerciseType.MULTIPLE_CHOICE, mcqView.getContentPanel(), mcqView::openForChapter, mcqView::hasUnsavedChanges);
        mcqView.setOnBack(() -> sections.setSelectedIndex(0));
    }

    public void setVocabularyMatchingView(VocabularyMatchingView matchingView) {
        registerEditor(ExerciseType.VOCABULARY_MATCHING, matchingView.getContentPanel(), matchingView::openForChapter, matchingView::hasUnsavedChanges);
        matchingView.setOnBack(() -> sections.setSelectedIndex(0));
    }

    public void setSentenceCompletionView(SentenceCompletionView sentenceCompletionView) {
        sentenceEditor = sentenceCompletionView;
        registerEditor(ExerciseType.SENTENCE_COMPLETION, sentenceCompletionView.getContentPanel(), sentenceCompletionView::openForChapter, sentenceCompletionView::hasUnsavedChanges);
        sentenceCompletionView.setOnBack(() -> sections.setSelectedIndex(0));
    }

    public void setTranslationView(TranslationView translationView) {
        registerEditor(ExerciseType.TRANSLATION, translationView.getContentPanel(), translationView::openForChapter, translationView::hasUnsavedChanges);
        translationView.setOnBack(() -> sections.setSelectedIndex(0));
    }

    public void setPersianTypingView(PersianTypingView persianTypingView) {
        registerEditor(ExerciseType.PERSIAN_TYPING, persianTypingView.getContentPanel(), persianTypingView::openForChapter, persianTypingView::hasUnsavedChanges);
        persianTypingView.setOnBack(() -> sections.setSelectedIndex(0));
    }

    private void registerEditor(ExerciseType type, JPanel panel, BiConsumer<String, String> load,
                                java.util.function.BooleanSupplier hasDraft) {
        int index = type.ordinal() + 1;
        sections.setComponentAt(index, ChapterView.scrollableEditor(panel));
        loaders.put(type, load);
        draftChecks.put(type, hasDraft);
        opened.remove(type);
        sections.setEnabledAt(index, savedTypes.contains(type));
    }

    private void openSelectedEditor() {
        int index = sections.getSelectedIndex();
        if (index <= 0 || currentChapterId == null || !sections.isEnabledAt(index)) return;
        ExerciseType type = ExerciseType.values()[index - 1];
        if (opened.add(type)) loaders.get(type).accept(currentChapterId, currentChapterTitle);
    }

    private void initUI() {
        mainPanel = new JPanel(new BorderLayout(0, 4));
        mainPanel.setBackground(AppTheme.BG_PAGE);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(2, 4, 4, 4));

        // Header bar
        JButton backButton = AppTheme.backButton();
        backButton.setName("exercises.back");
        backButton.addActionListener(e -> goBack());
        currentChapterLabel = AppTheme.captionLabel("No chapter selected");
        JPanel headerPanel = AppTheme.adminHeader(AppTheme.headingLabel("Chapter Exercises Management"), currentChapterLabel, backButton);

        chapterChooser = new JComboBox<Chapter>();
        chapterChooser.setName("exercises.chapterChooser");
        chapterChooser.setRenderer(new DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(
                    javax.swing.JList<?> source, Object value, int index, boolean selected, boolean focused) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        source, value, index, selected, focused);
                if (value instanceof Chapter) {
                    label.setText(((Chapter) value).getTitle());
                }
                return label;
            }
        });
        chapterChooser.addActionListener(event -> {
            if (suppressChapterChoice) {
                return;
            }
            Chapter selected = (Chapter) chapterChooser.getSelectedItem();
            if (selected != null) {
                openForChapter(selected.getChapterId(), selected.getTitle());
            }
        });
        chooserRow = new JPanel(new BorderLayout(8, 0));
        chooserRow.setOpaque(false);
        chooserRow.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        chooserRow.add(AppTheme.captionLabel("Chapter"), BorderLayout.WEST);
        chooserRow.add(chapterChooser, BorderLayout.CENTER);

        header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(headerPanel, BorderLayout.NORTH);
        header.add(chooserRow, BorderLayout.SOUTH);
        mainPanel.add(header, BorderLayout.NORTH);

        // Center: Exercise type configuration + launchers
        JPanel centerPanel = new JPanel(new BorderLayout(0, 4));
        centerPanel.setOpaque(false);

        JPanel configBox = new JPanel(new BorderLayout(0, 14));
        configBox.setBackground(AppTheme.BG_PANEL);
        configBox.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        configBox.add(AppTheme.subheadingLabel("Active exercise types"), BorderLayout.NORTH);

        JPanel checkGrid = new JPanel(new GridLayout(0, 2, 10, 10));
        checkGrid.setOpaque(false);

        mcqCheckBox = AppTheme.settingCheckBox("Multiple choice");
        matchingCheckBox = AppTheme.settingCheckBox("Vocabulary matching");
        sentenceCompletionCheckBox = AppTheme.settingCheckBox("Sentence completion");
        sentenceCompletionCheckBox.setName("exercises.enableSentenceCompletion");
        translationCheckBox = AppTheme.settingCheckBox("Translation");
        persianTypingCheckBox = AppTheme.settingCheckBox("Persian typing");
        persianTypingCheckBox.setName("exercises.enablePersianTyping");

        checkGrid.add(mcqCheckBox);
        checkGrid.add(matchingCheckBox);
        checkGrid.add(sentenceCompletionCheckBox);
        checkGrid.add(translationCheckBox);
        checkGrid.add(persianTypingCheckBox);

        setSettingsEditable(false);
        saveConfigBtn.setName("exercises.saveConfiguration");
        saveConfigBtn.addActionListener(e -> saveConfiguration());

        JPanel configBottom = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        configBottom.setOpaque(false);
        AppTheme.withIcon(saveConfigBtn, AppTheme.Symbol.CHECK);
        retryConfig.setName("exercises.retryConfiguration");
        retryConfig.addActionListener(e -> loadConfiguration());
        retryConfig.setVisible(false);
        configBottom.add(retryConfig);
        configBottom.add(saveConfigBtn);
        configStatus.setName("exercises.configurationStatus");
        configStatus.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));
        JPanel feedback = new JPanel(new BorderLayout(8, 4));
        feedback.setOpaque(false);
        feedback.add(configStatus, BorderLayout.CENTER);
        feedback.add(configBottom, BorderLayout.EAST);
        configBox.add(checkGrid, BorderLayout.CENTER);
        configBox.add(feedback, BorderLayout.SOUTH);
        centerPanel.add(configBox, BorderLayout.NORTH);
        sections.setName("exercises.tabs");
        sections.getAccessibleContext().setAccessibleName("Exercise editors");
        AppTheme.styleWorkspaceTabs(sections);
        sections.addTab("Settings", centerPanel);
        AppTheme.tabIcon(sections, 0, AppTheme.Symbol.SETTINGS);
        String[] labels = {"MCQ", "Matching", "Completion", "Translation", "Typing"};
        AppTheme.Symbol[] icons = {AppTheme.Symbol.CHECKLIST, AppTheme.Symbol.LINK, AppTheme.Symbol.TEXT,
                AppTheme.Symbol.TRANSLATE, AppTheme.Symbol.KEYBOARD};
        for (ExerciseType type : ExerciseType.values()) {
            int index = type.ordinal();
            sections.addTab(labels[index], new JPanel());
            AppTheme.tabIcon(sections, index + 1, icons[index]);
            sections.setToolTipTextAt(type.ordinal() + 1, type.getDisplayName());
        }
        sections.addChangeListener(event -> openSelectedEditor());
        applySavedConfiguration(Collections.emptyList());
        mainPanel.add(sections, BorderLayout.CENTER);

        if (!GraphicsEnvironment.isHeadless()) {
            frame = AppTheme.frame("Manage Chapter Exercises - Persian Learning App");
            frame.setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
            frame.setSize(740, 680);
            frame.setMinimumSize(new Dimension(640, 620));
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

    void openInWorkspace(ChapterDTO chapter, Runnable onClose) {
        onWorkspaceClose = onClose;
        header.setVisible(false);
        openForChapter(chapter.getChapterId(), chapter.getTitle());
    }

    public void openForChapter(String chapterId, String chapterTitle) {
        sections.setSelectedIndex(0);
        opened.clear();
        this.currentChapterId = chapterId;
        this.currentChapterTitle = chapterTitle;

        if (currentChapterLabel != null) {
            if (chapterTitle == null) {
                currentChapterLabel.setText("Selected Chapter: " + chapterId);
            } else {
                currentChapterLabel.setText("Selected Chapter: " + chapterTitle);
            }
        }

        loadConfiguration();

        if (onWorkspaceClose == null) setVisible(true);
    }

    public void setVisible(boolean visible) {
        if (onWorkspaceClose != null) {
            java.awt.Window workspace = javax.swing.SwingUtilities.getWindowAncestor(mainPanel);
            if (workspace != null) workspace.setVisible(visible);
        } else if (frame != null) {
            if (visible && mainPanel.getParent() != frame.getLayeredPane()) frame.setContentPane(mainPanel);
            frame.setVisible(visible);
        }
    }

    private void loadConfiguration() {
        boolean cached = currentChapterId != null && currentChapterId.equals(loadedSettingsChapter);
        if (!cached) {
            loadedSettingsChapter = null;
            applySavedConfiguration(Collections.emptyList());
        }
        List<ExerciseType> draft = selectedTypes();
        List<ExerciseType> baseline = savedTypes;
        setSettingsEditable(false);
        retryConfig.setVisible(false);
        configStatus.setText("");
        if (businessFacade == null || currentChapterId == null) return;

        List<ExerciseType> activeTypes;
        try {
            activeTypes = businessFacade.getConfiguredExerciseTypes(currentChapterId);
            if (activeTypes == null) throw new IllegalStateException("Missing exercise configuration.");
        } catch (RuntimeException failure) {
            configStatus.setForeground(AppTheme.ERROR);
            configStatus.setText(cached ? "Settings may be out of date. Your edits have been kept."
                    : "Exercise settings could not be loaded.");
            retryConfig.setVisible(true);
            return;
        }
        applySavedConfiguration(activeTypes);
        loadedSettingsChapter = currentChapterId;
        // Reapply only the boxes the administrator changed, keeping fresh values for the others.
        if (cached) {
            for (ExerciseType type : ExerciseType.values()) {
                if (draft.contains(type) != baseline.contains(type)) {
                    settingFor(type).setSelected(draft.contains(type));
                }
            }
        }
        setSettingsEditable(true);
    }

    private JCheckBox settingFor(ExerciseType type) {
        switch (type) {
            case MULTIPLE_CHOICE: return mcqCheckBox;
            case VOCABULARY_MATCHING: return matchingCheckBox;
            case SENTENCE_COMPLETION: return sentenceCompletionCheckBox;
            case TRANSLATION: return translationCheckBox;
            case PERSIAN_TYPING: return persianTypingCheckBox;
            default: throw new IllegalArgumentException("Unknown exercise type: " + type);
        }
    }

    private void setSettingsEditable(boolean editable) {
        for (ExerciseType type : ExerciseType.values()) settingFor(type).setEnabled(editable);
        saveConfigBtn.setEnabled(editable);
    }

    private void applySavedConfiguration(List<ExerciseType> activeTypes) {
        if (activeTypes == null) {
            activeTypes = Collections.emptyList();
        }

        savedTypes = new ArrayList<>(activeTypes);
        // Buttons sirf save ki hui settings se enable hon.
        for (ExerciseType type : ExerciseType.values()) {
            settingFor(type).setSelected(activeTypes.contains(type));
            int index = type.ordinal() + 1;
            boolean enabled = loaders.containsKey(type) && typeGate(activeTypes.contains(type)).allowsOpen();
            if (!enabled) {
                if (sections.getSelectedIndex() == index) sections.setSelectedIndex(0);
                opened.remove(type);
            }
            sections.setEnabledAt(index, enabled);
        }
    }

    private List<ExerciseType> selectedTypes() {
        List<ExerciseType> types = new ArrayList<>();
        if (mcqCheckBox.isSelected()) types.add(ExerciseType.MULTIPLE_CHOICE);
        if (matchingCheckBox.isSelected()) types.add(ExerciseType.VOCABULARY_MATCHING);
        if (sentenceCompletionCheckBox.isSelected()) types.add(ExerciseType.SENTENCE_COMPLETION);
        if (translationCheckBox.isSelected()) types.add(ExerciseType.TRANSLATION);
        if (persianTypingCheckBox.isSelected()) types.add(ExerciseType.PERSIAN_TYPING);
        return types;
    }

    private void saveConfiguration() {
        if (!saveConfigBtn.isEnabled() || businessFacade == null || currentChapterId == null) {
            return;
        }
        List<ExerciseType> types = selectedTypes();
        ValidationResult result = businessFacade.saveConfiguredExerciseTypes(currentChapterId, types);
        if (result != null && result.isValid()) {
            applySavedConfiguration(types);
            configStatus.setForeground(AppTheme.SUCCESS);
            configStatus.setText("Exercise settings saved.");
        } else {
            String error = "Failed to save configuration";
            if (result != null) {
                if ("version".equals(result.getField())) loadConfiguration();
                error = result.getMessage();
            }
            configStatus.setForeground(AppTheme.ERROR);
            configStatus.setText(error);
        }
    }

    private TypeGate typeGate(boolean selected) {
        if (selected) {
            return TypeGate.open();
        }
        return TypeGate.closed();
    }

    JPanel getContentPanel() {
        return mainPanel;
    }

    protected boolean confirmDiscardChanges() {
        if (GraphicsEnvironment.isHeadless()) return false;
        Object[] choices = {"Discard changes", "Cancel"};
        return JOptionPane.showOptionDialog(mainPanel, "Discard unsaved exercise settings or question edits?",
                "Unsaved changes", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE,
                null, choices, choices[1]) == 0;
    }

    private boolean canLeaveChapter() {
        if (sentenceEditor != null && sentenceEditor.questionChangeInProgress()) return false;
        List<ExerciseType> draft = selectedTypes();
        if (!draft.containsAll(savedTypes) || !savedTypes.containsAll(draft)) return confirmDiscardChanges();
        for (ExerciseType type : opened) {
            if (draftChecks.get(type).getAsBoolean()) return confirmDiscardChanges();
        }
        return true;
    }

    boolean switchWorkspaceChapter(ChapterDTO chapter) {
        if (!canLeaveChapter()) return false;
        int tab = sections.getSelectedIndex();
        openForChapter(chapter.getChapterId(), chapter.getTitle());
        if (sections.isEnabledAt(tab)) sections.setSelectedIndex(tab);
        return true;
    }

    void goBack() {
        if (onWorkspaceClose != null) {
            if (!canLeaveChapter()) return;
            sections.setSelectedIndex(0);
            opened.clear();
            loadedSettingsChapter = null;
            setSettingsEditable(false);
            retryConfig.setVisible(false);
            configStatus.setText("");
            currentChapterId = null;
            currentChapterTitle = null;
            chapterChooser.setSelectedIndex(-1);
            currentChapterLabel.setText("No chapter selected");
            applySavedConfiguration(Collections.emptyList());
            header.setVisible(true);
            Runnable close = onWorkspaceClose;
            onWorkspaceClose = null;
            close.run();
            return;
        }
        if (frame != null) {
            frame.setVisible(false);
        }
        if (onBack != null) {
            onBack.run();
        }
    }

    @Override
    public void update(Observable subject) {
        javax.swing.SwingUtilities.invokeLater(() -> {
            if (subject instanceof ChapterSnapshot) {
                applyChapterNotice((ChapterSnapshot) subject);
                return;
            }
            if (currentChapterId != null) {
                loadConfiguration();
            }
        });
    }

    private void applyChapterNotice(ChapterSnapshot source) {
        java.util.List<Chapter> chapters = source.currentChapters();
        String keep = currentChapterId;
        suppressChapterChoice = true;
        chapterChooser.removeAllItems();
        Chapter match = null;
        for (int i = 0; i < chapters.size(); i++) {
            Chapter chapter = chapters.get(i);
            chapterChooser.addItem(chapter);
            if (keep != null && keep.equals(chapter.getChapterId())) {
                match = chapter;
            }
        }
        if (match != null) {
            chapterChooser.setSelectedItem(match);
            currentChapterTitle = match.getTitle();
            if (currentChapterLabel != null) {
                currentChapterLabel.setText("Selected Chapter: " + match.getTitle());
            }
        } else {
            chapterChooser.setSelectedIndex(-1);
            sections.setSelectedIndex(0);
            opened.clear();
            loadedSettingsChapter = null;
            setSettingsEditable(false);
            retryConfig.setVisible(false);
            configStatus.setText("");
            currentChapterId = null;
            currentChapterTitle = null;
            if (currentChapterLabel != null) {
                currentChapterLabel.setText("No chapter selected");
            }
            applySavedConfiguration(Collections.emptyList());
        }
        suppressChapterChoice = false;
    }
}
