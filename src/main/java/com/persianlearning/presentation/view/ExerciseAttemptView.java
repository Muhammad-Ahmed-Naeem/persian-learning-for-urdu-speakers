package com.persianlearning.presentation.view;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.DefaultListModel;
import javax.swing.JList;
import javax.swing.ListSelectionModel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import java.util.concurrent.ExecutionException;


import com.persianlearning.business.exception.EmptyAttemptException;
import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.dto.ActiveAttemptDTO;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.LearnerResponseDTO;
import com.persianlearning.client.ClientAttemptSession;
import com.persianlearning.client.ConnectionStatusPanel;
import com.persianlearning.contract.RemoteAccessException;
import com.persianlearning.dto.ExerciseSubmissionDTO;
import com.persianlearning.dto.ExerciseQuestionDTO;
import com.persianlearning.dto.McqChoiceDTO;
import com.persianlearning.dto.MatchingPairDTO;
import com.persianlearning.dto.McqOptionDTO;
import com.persianlearning.dto.Question;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GraphicsEnvironment;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

// UC-11 View: Attempt a Chapter Exercise UI
public class ExerciseAttemptView {

    private static final Logger LOGGER = Logger.getLogger(ExerciseAttemptView.class.getName());
    private static final String SUBMISSION_ERROR = "مشق کا نتیجہ تیار نہیں ہو سکا۔ دوبارہ کوشش کریں۔";

    private IBusinessFacade businessFacade;
    private JFrame frame;
    private JPanel mainPanel;

    private JLabel chapterTitleLabel;
    private static final java.util.Locale URDU_NUMBERS = java.util.Locale.forLanguageTag("ur-u-nu-arabext");
    private JLabel questionIndexLabel;
    private JLabel questionTypeLabel;
    private JTextArea promptArea;

    private CardLayout inputCardLayout;
    private JPanel inputCardPanel;

    // Sub-input panels for each question type
    // 1. MCQ
    private JPanel mcqPanel;
    private ButtonGroup mcqGroup;
    private List<JRadioButton> mcqRadioButtons;

    // 2. Matching
    private JPanel matchingPanel;
    private List<String> currentLeftItems;
    private ClientAttemptSession clientAttempt;
    private static final String UNKNOWN_SUBMISSION =
            "پچھلی کوشش کی تصدیق نہیں ہو سکی۔ آپ کے جواب محفوظ ہیں۔";
    private static final String SUBMISSION_NOT_SENT =
            "جوابات بھیجے نہیں جا سکے۔ دوبارہ رابطہ قائم کریں اور پھر مشق جمع کریں۔";
    private String submissionNotice = "";
    private ConnectionStatusPanel connection;
    private ExerciseResultView remoteResults;
    private JPanel footer;
    private List<JComboBox<String>> matchingCombos;

    // 3. Sentence Completion
    private JPanel completionPanel;
    private JTextArea incompleteSentenceArea;
    private JTextField completionTextField;

    // 4. Translation
    private JPanel translationPanel;
    private JTextArea translationSourceArea;
    private JTextField translationTextField;

    // 5. Persian Typing
    private JPanel typingPanel;
    private JTextField typingTextField;

    // Navigation buttons
    private JButton btnPrev;
    private JButton btnNext;
    private JButton btnSubmit;
    private JButton btnCancel;
    private JLabel statusLabel;

    private List<Question> currentQuestions;
    private int currentQuestionIndex;

    private Runnable onBackToChapter;
    private Runnable onAllChapters;
    private JButton btnAllChapters;
    private Runnable onSubmissionSuccess;
    private boolean interactionBusy;
    private final Map<Integer, Runnable> preparedQuestions = new HashMap<>();

    private final DefaultListModel<Question> questionModel = new DefaultListModel<>();
    private final JList<Question> questionList = new JList<>(questionModel);
    private final ActiveIndexRenderer indexRenderer = new ActiveIndexRenderer();
    private ActiveAttemptDTO attemptForIndex;

    public ExerciseAttemptView() {
        initUI();
    }

    public void setBusinessFacade(IBusinessFacade businessFacade) {
        this.businessFacade = businessFacade;
    }

    public void setOnAllChapters(Runnable action) {
        onAllChapters = action;
    }

    public void setOnBackToChapter(Runnable onBackToChapter) {
        this.onBackToChapter = onBackToChapter;
    }

    public void setOnSubmissionSuccess(Runnable onSubmissionSuccess) {
        this.onSubmissionSuccess = onSubmissionSuccess;
    }

    private void initUI() {
        mainPanel = new JPanel(new BorderLayout(10, 6));
        mainPanel.setBackground(AppTheme.BG_PAGE);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        JPanel header = AppTheme.bindingHeader();
        header.setBorder(BorderFactory.createEmptyBorder(3, 16, 5, 16));
        mainPanel.add(header, BorderLayout.NORTH);

        JPanel centerPanel = new JPanel(new BorderLayout(0, 5));
        centerPanel.setBackground(AppTheme.BG_PANEL);
        centerPanel.setBorder(BorderFactory.createCompoundBorder(AppTheme.panelBorder(),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)));
        chapterTitleLabel = AppTheme.headingLabel("مشق");
        chapterTitleLabel.setHorizontalAlignment(JLabel.RIGHT);
        chapterTitleLabel.setForeground(AppTheme.TEXT_ON_ACCENT);
        questionIndexLabel = AppTheme.captionLabel("");
        questionIndexLabel.setVisible(false);
        questionIndexLabel.setHorizontalAlignment(JLabel.RIGHT);
        questionTypeLabel = AppTheme.subheadingLabel("سوال");
        questionTypeLabel.setFont(AppTheme.FONT_RTL.deriveFont(java.awt.Font.BOLD, 21f));
        questionTypeLabel.setHorizontalAlignment(JLabel.RIGHT);

        header.add(chapterTitleLabel, BorderLayout.CENTER);
        JPanel questionHeaderBox = new JPanel(new BorderLayout(8, 4));
        questionHeaderBox.setOpaque(false);
        questionHeaderBox.add(questionTypeLabel, BorderLayout.EAST);
        questionHeaderBox.add(questionIndexLabel, BorderLayout.WEST);
        promptArea = readingArea("سوال", 3);
        promptArea.setName("exercise.prompt");
        promptArea.setFont(AppTheme.FONT_RTL.deriveFont(21f));
        questionHeaderBox.add(scrollText(promptArea), BorderLayout.SOUTH);
        centerPanel.add(questionHeaderBox, BorderLayout.NORTH);

        // Card layout container for different question type inputs
        inputCardLayout = new CardLayout();
        inputCardPanel = new JPanel(inputCardLayout);
        inputCardPanel.setOpaque(false);

        initMcqPanel();
        initMatchingPanel();
        initCompletionPanel();
        initTranslationPanel();
        initTypingPanel();

        inputCardPanel.add(answerScroll(mcqPanel), ExerciseType.MULTIPLE_CHOICE.name());
        inputCardPanel.add(matchingPanel, ExerciseType.VOCABULARY_MATCHING.name());
        inputCardPanel.add(completionPanel, ExerciseType.SENTENCE_COMPLETION.name());
        inputCardPanel.add(translationPanel, ExerciseType.TRANSLATION.name());
        inputCardPanel.add(typingPanel, ExerciseType.PERSIAN_TYPING.name());

        centerPanel.add(inputCardPanel, BorderLayout.CENTER);
        mainPanel.add(buildQuestionIndex(), BorderLayout.WEST);
        mainPanel.add(centerPanel, BorderLayout.CENTER);

        footer = new JPanel(new BorderLayout(10, 4));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, AppTheme.BORDER_LIGHT));
        statusLabel = AppTheme.captionLabel("");
        statusLabel.setHorizontalAlignment(JLabel.RIGHT);
        footer.add(statusLabel, BorderLayout.NORTH);
        JPanel nav = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        nav.setOpaque(false);
        btnSubmit = AppTheme.primaryButton("مشق جمع کریں");
        btnSubmit.addActionListener(e -> promptSubmitConfirmation());
        btnNext = AppTheme.secondaryButton("اگلا سوال");
        btnNext.addActionListener(e -> navigateNext());
        btnPrev = AppTheme.secondaryButton("پچھلا سوال");
        btnPrev.addActionListener(e -> navigatePrevious());
        nav.add(btnSubmit);
        nav.add(btnNext);
        nav.add(btnPrev);
        footer.add(nav, BorderLayout.WEST);
        btnCancel = AppTheme.secondaryButton("سبق پر واپس جائیں");
        btnCancel.addActionListener(e -> exitExercise(onBackToChapter));
        btnAllChapters = AppTheme.secondaryButton("تمام اسباق");
        btnAllChapters.addActionListener(e -> exitExercise(onAllChapters));
        JPanel destinations = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        destinations.setOpaque(false);
        destinations.add(btnAllChapters);
        destinations.add(btnCancel);
        header.add(destinations, BorderLayout.WEST);
        mainPanel.add(footer, BorderLayout.SOUTH);

        if (!GraphicsEnvironment.isHeadless()) {
            frame = AppTheme.frame("مشق حل کریں - Persian Language Learning");
            frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    exitExercise(onBackToChapter);
                }
            });
            frame.setContentPane(mainPanel);
            frame.setFocusTraversalPolicy(new javax.swing.LayoutFocusTraversalPolicy() {
                @Override
                protected boolean accept(Component component) {
                    // Tab visits the group once. Arrow keys still reach every answer.
                    if (component instanceof JRadioButton && component.getParent() == mcqPanel) {
                        JRadioButton option = (JRadioButton) component;
                        boolean tabStop = option.isSelected()
                                || (mcqGroup.getSelection() == null && option == mcqRadioButtons.get(0));
                        // LayoutFocusTraversalPolicy otherwise accepts only the first radio in a group.
                        return tabStop && option.isShowing() && option.isEnabled() && option.isFocusable();
                    }
                    return super.accept(component);
                }
            });
            frame.setMinimumSize(new Dimension(720, 480));
            frame.setSize(1220, 780);
            frame.setLocationRelativeTo(null);
        }
    }

    private JPanel buildQuestionIndex() {
        JPanel index = new JPanel(new BorderLayout(0, 10));
        index.setBorder(BorderFactory.createEmptyBorder(8, 6, 8, 6));
        index.setBackground(AppTheme.ACCENT);
        JLabel heading = AppTheme.subheadingLabel("سوالات");
        heading.setForeground(AppTheme.TEXT_ON_ACCENT);
        heading.setHorizontalAlignment(JLabel.RIGHT);
        index.add(heading, BorderLayout.NORTH);
        questionList.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        questionList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        questionList.setBackground(AppTheme.ACCENT);
        questionList.setCellRenderer(indexRenderer);
        int labelHeight = Math.max(indexRenderer.title.getFontMetrics(indexRenderer.title.getFont()).getHeight(),
                indexRenderer.state.getFontMetrics(indexRenderer.state.getFont()).getHeight());
        questionList.setFixedCellHeight(Math.max(62, 2 * labelHeight + 10));
        questionList.getAccessibleContext().setAccessibleName("سوالات");
        questionList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) navigateTo(questionList.getSelectedIndex());
        });
        JScrollPane scroll = new JScrollPane(questionList,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        AppTheme.applySlimScrollBars(scroll);
        scroll.setPreferredSize(new Dimension(180, 200));
        index.add(scroll, BorderLayout.CENTER);
        return index;
    }

    private final class ActiveIndexRenderer extends JPanel implements javax.swing.ListCellRenderer<Question> {
        private final JLabel title = new JLabel("", JLabel.RIGHT);
        private final JLabel state = new JLabel("", JLabel.RIGHT);

        ActiveIndexRenderer() {
            super(new GridLayout(2, 1));
            title.setFont(AppTheme.FONT_RTL.deriveFont(java.awt.Font.BOLD));
            state.setFont(AppTheme.FONT_RTL.deriveFont(14f));
            title.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
            add(title);
            add(state);
        }

        @Override public Component getListCellRendererComponent(JList<? extends Question> list, Question q,
                int index, boolean selected, boolean focus) {
            LearnerResponseDTO response = clientAttempt == null ? attemptForIndex.getResponseFor(q.getQuestionId())
                    : clientAttempt.getResponse(q.getQuestionId());
            title.setText(String.format(URDU_NUMBERS, "%d   %s", index + 1, typeLabel(q.getExerciseType())));
            state.setText(response != null && response.isAnswered() ? "حل شدہ" : "جواب باقی");
            if (selected) state.setText("موجودہ سوال");
            setBackground(selected ? AppTheme.SELECTION_BG : AppTheme.ACCENT);
            title.setForeground(selected ? AppTheme.TEXT_PRIMARY : AppTheme.TEXT_ON_ACCENT);
            state.setForeground(selected ? AppTheme.TEXT_SECONDARY : AppTheme.TEXT_ON_ACCENT);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(focus ? AppTheme.BORDER_FOCUS : getBackground()),
                    BorderFactory.createEmptyBorder(2, 8, 2, 8)));
            return this;
        }
    }

    private static String typeLabel(ExerciseType type) {
        switch (type) {
            case MULTIPLE_CHOICE: return "کثیر الانتخاب";
            case VOCABULARY_MATCHING: return "جوڑی ملانا";
            case SENTENCE_COMPLETION: return "جملہ مکمل کریں";
            case TRANSLATION: return "ترجمہ";
            case PERSIAN_TYPING: return "فارسی ٹائپنگ";
            default: throw new IllegalArgumentException("Unknown exercise type: " + type);
        }
    }

    private static JTextArea readingArea(String name, int rows) {
        JTextArea area = new JTextArea(rows, 18);
        area.setEditable(false);
        area.setMargin(new java.awt.Insets(4, 8, 5, 8));
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(AppTheme.FONT_RTL);
        area.setBackground(AppTheme.BG_PANEL);
        area.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        area.getAccessibleContext().setAccessibleName(name);
        return area;
    }

    private static JScrollPane scrollText(JTextArea area) {
        JScrollPane scroll = new JScrollPane(area, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        AppTheme.applySlimScrollBars(scroll);
        return scroll;
    }

    private void initMcqPanel() {
        mcqPanel = new JPanel();
        mcqPanel.setLayout(new java.awt.GridBagLayout());
        mcqPanel.setBackground(AppTheme.BG_PANEL);
        mcqPanel.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent event) {
                sizeChoices();
            }
        });
        mcqRadioButtons = new ArrayList<>();
    }

    private static JScrollPane answerScroll(JPanel answers) {
        JPanel aligned = new JPanel();
        aligned.setLayout(new BoxLayout(aligned, BoxLayout.LINE_AXIS));
        aligned.setOpaque(false);
        aligned.add(Box.createHorizontalGlue());
        aligned.add(answers);

        JPanel surface = new JPanel(new BorderLayout()) {
            @Override public Dimension getPreferredSize() {
                Dimension size = super.getPreferredSize();
                return new Dimension(0, size.height);
            }
        };
        surface.setBackground(AppTheme.BG_PANEL);
        surface.setBorder(BorderFactory.createEmptyBorder(10, 0, 12, 0));
        surface.add(aligned, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(surface, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        AppTheme.styleScrollPane(scroll);
        return scroll;
    }

    private void showMultipleChoice(List<McqChoiceDTO> options, LearnerResponseDTO savedResponse) {
        mcqPanel.removeAll();
        mcqRadioButtons.clear();
        mcqGroup = new ButtonGroup();

        int width = 244;
        for (McqChoiceDTO option : options) {
            ChoiceButton choice = new ChoiceButton(option.getOptionText());
            choice.setFocusTraversalKeysEnabled(true);
            choice.setFocusPainted(false);
            choice.setBorderPainted(true);
            choice.setFont(AppTheme.FONT_RTL.deriveFont(19f));
            choice.setForeground(AppTheme.TEXT_PRIMARY);
            choice.setOpaque(true);
            choice.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
            choice.putClientProperty("optionId", option.getOptionId());
            choice.addItemListener(event -> styleChoice(choice));
            choice.addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent event) {
                    styleChoice(choice);
                    choice.scrollRectToVisible(new java.awt.Rectangle(choice.getSize()));
                }

                @Override public void focusLost(FocusEvent event) {
                    styleChoice(choice);
                }
            });
            styleChoice(choice);
            mcqGroup.add(choice);
            if (savedResponse != null && option.getOptionId().equals(savedResponse.getSelectedOptionId())) {
                choice.setSelected(true);
            }
            width = Math.max(width, choice.getPreferredSize().width + 24);
            mcqRadioButtons.add(choice);
            java.awt.GridBagConstraints row = new java.awt.GridBagConstraints();
            row.gridx = 0;
            row.gridy = mcqRadioButtons.size() - 1;
            row.weightx = 1;
            row.fill = java.awt.GridBagConstraints.HORIZONTAL;
            row.insets = new java.awt.Insets(row.gridy == 0 ? 0 : 7, 0, 0, 0);
            mcqPanel.add(choice, row);
        }

        mcqPanel.setMinimumSize(new Dimension(0, 0));
        mcqPanel.setMaximumSize(new Dimension(Math.min(width, 560), Integer.MAX_VALUE));
        sizeChoices();
        mcqPanel.revalidate();
        mcqPanel.repaint();
    }

    private static void styleChoice(JRadioButton choice) {
        java.awt.Color frameColor = choice.hasFocus() ? AppTheme.BORDER_FOCUS
                : choice.isSelected() ? AppTheme.ACCENT : AppTheme.BORDER_LIGHT;
        choice.setBackground(choice.isSelected() ? AppTheme.SELECTION_BG : AppTheme.BG_PANEL);
        choice.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(frameColor, choice.hasFocus() ? 2 : 1, true),
                BorderFactory.createEmptyBorder(choice.hasFocus() ? 7 : 8, choice.hasFocus() ? 13 : 14,
                        choice.hasFocus() ? 7 : 8, choice.hasFocus() ? 13 : 14)));
    }

    private void sizeChoices() {
        int limit = mcqPanel.getMaximumSize().width;
        int width = mcqPanel.getWidth() > 0 ? Math.min(mcqPanel.getWidth(), limit) : limit;
        for (JRadioButton choice : mcqRadioButtons) ((ChoiceButton) choice).wrapTo(width);
    }

    private static final class ChoiceButton extends JRadioButton {
        private static final int TEXT_INSETS = 56;
        private final List<java.awt.font.TextLayout> lines = new ArrayList<>();
        private int textHeight;

        ChoiceButton(String text) {
            super(text);
        }

        void wrapTo(int width) {
            lines.clear();
            textHeight = 0;
            for (String paragraph : getText().split("\\R", -1)) {
                java.text.AttributedString text = new java.text.AttributedString(paragraph.isEmpty() ? " " : paragraph);
                text.addAttribute(java.awt.font.TextAttribute.FONT, getFont());
                text.addAttribute(java.awt.font.TextAttribute.RUN_DIRECTION,
                        java.awt.font.TextAttribute.RUN_DIRECTION_RTL);
                java.text.AttributedCharacterIterator characters = text.getIterator();
                java.awt.font.LineBreakMeasurer measure = new java.awt.font.LineBreakMeasurer(
                        characters, getFontMetrics(getFont()).getFontRenderContext());
                float height = 0;
                while (measure.getPosition() < characters.getEndIndex()) {
                    java.awt.font.TextLayout line = measure.nextLayout(Math.max(1, width - TEXT_INSETS));
                    lines.add(line);
                    height += line.getAscent() + line.getDescent() + line.getLeading();
                }
                textHeight += (int) Math.ceil(height);
            }
            revalidate();
            repaint();
        }

        @Override public Dimension getPreferredSize() {
            java.awt.FontMetrics metrics = getFontMetrics(getFont());
            int width = 0;
            for (String line : getText().split("\\R", -1)) width = Math.max(width, metrics.stringWidth(line));
            return new Dimension(width + TEXT_INSETS, Math.max(42, textHeight + 18));
        }

        @Override public Dimension getMinimumSize() { return new Dimension(0, getPreferredSize().height); }

        @Override public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }

        @Override protected void paintComponent(java.awt.Graphics graphics) {
            java.awt.Graphics2D g = (java.awt.Graphics2D) graphics.create();
            g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(getBackground());
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
            int markerX = getWidth() - 31;
            int markerY = (getHeight() - 15) / 2;
            g.setColor(isSelected() ? AppTheme.ACCENT : AppTheme.TEXT_SECONDARY);
            if (isSelected()) {
                g.fillOval(markerX, markerY, 15, 15);
                g.setColor(AppTheme.TEXT_ON_ACCENT);
                g.fillOval(markerX + 5, markerY + 5, 5, 5);
            } else {
                g.drawOval(markerX, markerY, 15, 15);
            }
            g.setColor(AppTheme.TEXT_PRIMARY);
            float baseline = (getHeight() - textHeight) / 2f;
            for (java.awt.font.TextLayout line : lines) {
                baseline += line.getAscent();
                line.draw(g, getWidth() - 42 - line.getAdvance(), baseline);
                baseline += line.getDescent() + line.getLeading();
            }
            g.dispose();
        }
    }

    private void initMatchingPanel() {
        matchingPanel = new JPanel(new BorderLayout());
        matchingPanel.setOpaque(false);
        matchingCombos = new ArrayList<>();
    }

    private void showMatching(List<String> terms, List<String> meanings, LearnerResponseDTO savedResponse) {
        matchingCombos.clear();
        currentLeftItems = terms;
        matchingPanel.removeAll();

        JPanel grid = new JPanel(new GridLayout(0, 2, 12, 8));
        grid.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        grid.setOpaque(false);
        JPanel headings = new JPanel(new GridLayout(1, 2, 12, 0));
        headings.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        headings.setOpaque(false);
        headings.add(matchingHeading("فارسی"));
        headings.add(matchingHeading("اردو معنی"));
        List<String> options = new ArrayList<>();
        options.add("");
        options.addAll(meanings);
        for (String term : terms) {
            JLabel word = new JLabel(term, JLabel.RIGHT);
            word.setFont(AppTheme.FONT_RTL.deriveFont(19f));
            word.setForeground(AppTheme.TEXT_PRIMARY);
            word.setBackground(AppTheme.ACCENT_LIGHT);
            word.setOpaque(true);
            word.setToolTipText(term);
            word.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
            grid.add(word);

            JComboBox<String> combo = new JComboBox<>(options.toArray(new String[0]));
            AppTheme.styleComboBox(combo);
            combo.setMaximumRowCount(8);
            combo.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
            combo.getAccessibleContext().setAccessibleName(term);
            word.setLabelFor(combo);
            combo.setRenderer(new javax.swing.DefaultListCellRenderer() {
                @Override public Component getListCellRendererComponent(JList<?> list, Object value,
                        int index, boolean selected, boolean focused) {
                    JLabel item = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focused);
                    item.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
                    item.setHorizontalAlignment(JLabel.RIGHT);
                    item.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
                    boolean placeholder = value == null || "".equals(value);
                    item.setText(placeholder ? "معنی منتخب کریں" : value.toString());
                    if (!selected) item.setForeground(placeholder ? AppTheme.TEXT_SECONDARY : AppTheme.TEXT_PRIMARY);
                    return item;
                }
            });
            if (savedResponse != null && savedResponse.getMatchingPairs() != null) {
                String selected = savedResponse.getMatchingPairs().get(term);
                if (selected != null) combo.setSelectedItem(selected);
            }
            combo.addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent event) {
                    combo.scrollRectToVisible(new java.awt.Rectangle(combo.getSize()));
                }
            });
            matchingCombos.add(combo);
            grid.add(combo);
        }
        JPanel pairColumn = new JPanel(new BorderLayout(0, 8));
        pairColumn.setOpaque(false);
        pairColumn.setMinimumSize(new Dimension(0, 0));
        pairColumn.setMaximumSize(new Dimension(558, Integer.MAX_VALUE));
        pairColumn.add(headings, BorderLayout.NORTH);
        pairColumn.add(grid, BorderLayout.CENTER);
        matchingPanel.add(answerScroll(pairColumn), BorderLayout.CENTER);
        matchingPanel.revalidate();
        matchingPanel.repaint();
    }

    private static JLabel matchingHeading(String text) {
        JLabel heading = AppTheme.subheadingLabel(text);
        heading.setHorizontalAlignment(JLabel.RIGHT);
        heading.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.BORDER_LIGHT),
                BorderFactory.createEmptyBorder(0, 12, 0, 12)));
        return heading;
    }

    private static JTextField answerField() {
        JTextField field = AppTheme.styledTextField();
        field.setFont(AppTheme.FONT_RTL.deriveFont(22f));
        field.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        field.getAccessibleContext().setAccessibleName("آپ کا جواب");
        return field;
    }

    private JPanel textQuestion(JTextArea source, String sourceTitle, JTextField field) {
        JPanel form = new JPanel(new BorderLayout(0, 4));
        form.setOpaque(false);
        if (source != null) {
            JLabel label = AppTheme.subheadingLabel(sourceTitle);
            label.setHorizontalAlignment(JLabel.RIGHT);
            label.setLabelFor(source);
            form.add(label, BorderLayout.NORTH);
            form.add(scrollText(source), BorderLayout.CENTER);
        }
        JPanel answerRow = new JPanel(new BorderLayout(8, 0));
        answerRow.setOpaque(false);
        JLabel answer = AppTheme.subheadingLabel("آپ کا جواب");
        answer.setLabelFor(field);
        answerRow.add(answer, BorderLayout.EAST);
        answerRow.add(field, BorderLayout.CENTER);
        form.add(answerRow, source == null ? BorderLayout.NORTH : BorderLayout.SOUTH);
        JPanel content = new JPanel(new BorderLayout());
        content.setOpaque(false);
        content.add(form, BorderLayout.NORTH);
        return content;
    }

    private void initCompletionPanel() {
        incompleteSentenceArea = readingArea("ادھورا جملہ", 2);
        completionTextField = answerField();
        completionPanel = textQuestion(incompleteSentenceArea, "ادھورا جملہ", completionTextField);
    }

    private void initTranslationPanel() {
        translationSourceArea = readingArea("اصل عبارت", 2);
        translationTextField = answerField();
        translationPanel = textQuestion(translationSourceArea, "اصل عبارت", translationTextField);
    }

    private void initTypingPanel() {
        typingTextField = answerField();
        typingPanel = textQuestion(null, null, typingTextField);
    }

    // UC-11: start attempt and open exercise window
    public void startAttemptForChapter(String chapterId, String chapterTitle) {
        prepareAttemptForChapter(chapterId, chapterTitle).run();
    }

    // Load through the facade first. The returned action updates Swing on the event thread.
    public Runnable prepareAttemptForChapter(String chapterId, String chapterTitle) {
        if (businessFacade == null) {
            throw new IllegalStateException("The exercise business facade is unavailable.");
        }
        ActiveAttemptDTO attempt = businessFacade.startExerciseAttempt(chapterId);
        if (attempt == null) {
            throw new IllegalStateException("Starting the exercise returned no attempt.");
        }
        List<Question> questions = businessFacade.getActiveExerciseQuestions();
        if (questions == null || questions.isEmpty()) {
            throw new EmptyAttemptException("chapterId", "No configured questions are available for this chapter.");
        }

        Runnable renderFirst = prepareQuestion(questions.get(0));
        return () -> {
            clientAttempt = null;
            openAttempt(chapterTitle, attempt, questions, renderFirst);
        };
    }

    void setRemoteSubmission(ConnectionStatusPanel connection, ExerciseResultView results) {
        this.connection = connection;
        this.remoteResults = results;
    }

    void openClientAttempt(ClientAttemptSession session) {
        List<Question> questions = new ArrayList<>();
        for (ExerciseQuestionDTO item : session.getPresentation().getQuestions()) {
            Question question = new Question(item.getQuestionId(), item.getChapterId(), item.getExerciseType(),
                    item.getPrompt(), item.getDisplayOrder());
            question.setIncompleteSentence(item.getIncompleteSentence());
            question.setSourceText(item.getSourceText());
            questions.add(question);
        }
        if (connection != null) {
            footer.add(connection, BorderLayout.SOUTH);
            footer.revalidate();
        }
        clientAttempt = session;
        openAttempt(session.getPresentation().getChapterTitle(), null, questions, () -> showClientQuestion(0));
    }

    private void showClientQuestion(int index) {
        ExerciseQuestionDTO item = clientAttempt.getPresentation().getQuestions().get(index);
        renderQuestion(currentQuestions.get(index), clientAttempt.getResponse(item.getQuestionId()),
                item.getMcqChoices(), item.getMatchingLeftItems(), item.getMatchingRightChoices());
    }

    private void openAttempt(String chapterTitle, ActiveAttemptDTO attempt, List<Question> questions,
                             Runnable renderFirst) {
        submissionNotice = "";
        attemptForIndex = attempt;
        questionModel.clear();
        for (Question question : questions) questionModel.addElement(question);
        this.currentQuestions = questions;
        this.currentQuestionIndex = 0;
        questionList.setSelectedIndex(0);

        if (chapterTitleLabel != null) {
            chapterTitleLabel.setText("مشق: " + ((chapterTitle != null) ? chapterTitle : ""));
        }

        preparedQuestions.clear();
        preparedQuestions.put(0, renderFirst);
        setInteractionBusy(false);
        renderFirst.run();
        statusLabel.setText("");
        setVisible(true);
    }

    public void setVisible(boolean visible) {
        if (frame != null) {
            frame.setVisible(visible);
        }
    }

    // UC-11: FR-EA-06 preserve current answer in active attempt
    public void saveCurrentResponse() {
        if (currentQuestions == null || currentQuestions.isEmpty() || currentQuestionIndex < 0 || currentQuestionIndex >= currentQuestions.size()) {
            return;
        }

        Question q = currentQuestions.get(currentQuestionIndex);
        String qId = q.getQuestionId();
        ExerciseType type = q.getExerciseType();
        LearnerResponseDTO resp = new LearnerResponseDTO(qId, type);

        if (type == ExerciseType.MULTIPLE_CHOICE) {
            for (JRadioButton rb : mcqRadioButtons) {
                if (rb.isSelected()) {
                    resp.setSelectedOptionId((String) rb.getClientProperty("optionId"));
                    break;
                }
            }
        } else if (type == ExerciseType.VOCABULARY_MATCHING) {
            Map<String, String> pairs = new HashMap<>();
            if (matchingCombos != null && currentLeftItems != null) {
                for (int i = 0; i < currentLeftItems.size() && i < matchingCombos.size(); i++) {
                    String left = currentLeftItems.get(i);
                    String right = (String) matchingCombos.get(i).getSelectedItem();
                    if (right != null && !right.trim().isEmpty()) {
                        pairs.put(left, right);
                    }
                }
            }
            resp.setMatchingPairs(pairs);
        } else if (type == ExerciseType.SENTENCE_COMPLETION) {
            if (completionTextField != null) {
                resp.setTypedAnswer(completionTextField.getText());
            }
        } else if (type == ExerciseType.TRANSLATION) {
            if (translationTextField != null) {
                resp.setTypedAnswer(translationTextField.getText());
            }
        } else if (type == ExerciseType.PERSIAN_TYPING) {
            if (typingTextField != null) {
                resp.setTypedAnswer(typingTextField.getText());
            }
        }

        if (clientAttempt != null) {
            clientAttempt.record(resp);
        } else if (businessFacade != null) {
            businessFacade.recordLearnerResponse(qId, resp);
        }
    }

    private Runnable prepareQuestion(Question q) {
        ExerciseType type = q.getExerciseType();
        List<McqOptionDTO> options = type == ExerciseType.MULTIPLE_CHOICE
                ? businessFacade.getMcqOptions(q.getQuestionId()) : Collections.emptyList();
        List<MatchingPairDTO> pairs = type == ExerciseType.VOCABULARY_MATCHING
                ? businessFacade.getMatchingPairs(q.getQuestionId()) : Collections.emptyList();
        if ((type == ExerciseType.MULTIPLE_CHOICE && options.isEmpty())
                || (type == ExerciseType.VOCABULARY_MATCHING && pairs.isEmpty())) {
            throw new IllegalStateException("No choices available for question " + q.getQuestionId());
        }
        // Keep the choices, but restore the most recent answer each time the question opens.
        List<McqChoiceDTO> choices = new ArrayList<>();
        for (McqOptionDTO option : options) {
            choices.add(new McqChoiceDTO(option.getOptionId(), option.getOptionText(), option.getOrderIndex()));
        }
        List<String> left = new ArrayList<>();
        List<String> right = new ArrayList<>();
        for (MatchingPairDTO pair : pairs) {
            left.add(pair.getLeftItem());
            right.add(pair.getRightItem());
        }
        return () -> renderQuestion(q, businessFacade.getLearnerResponse(q.getQuestionId()), choices, left, right);
    }

    private void renderQuestion(Question q, LearnerResponseDTO savedResp,
                                List<McqChoiceDTO> options, List<String> leftItems, List<String> rightChoices) {
        int total = currentQuestions.size();
        ExerciseType type = q.getExerciseType();
        if (questionIndexLabel != null) {
            questionIndexLabel.setText(String.format(URDU_NUMBERS, "سوال %d از %d", currentQuestionIndex + 1, total));
            questionIndexLabel.setVisible(true);
        }
        if (questionTypeLabel != null) {
            questionTypeLabel.setText(typeLabel(type));
        }
        if (promptArea != null) {
            promptArea.setRows(type == ExerciseType.MULTIPLE_CHOICE || type == ExerciseType.VOCABULARY_MATCHING ? 2 : 3);
            promptArea.setText(q.getPrompt());
            promptArea.setCaretPosition(0);
        }

        // buttons enable / disable
        if (btnPrev != null) btnPrev.setEnabled(currentQuestionIndex > 0);
        if (btnNext != null) btnNext.setEnabled(currentQuestionIndex < total - 1);


        if (type == ExerciseType.MULTIPLE_CHOICE) {
            showMultipleChoice(options, savedResp);
            inputCardLayout.show(inputCardPanel, ExerciseType.MULTIPLE_CHOICE.name());
        } else if (type == ExerciseType.VOCABULARY_MATCHING) {
            showMatching(leftItems, rightChoices, savedResp);
            inputCardLayout.show(inputCardPanel, ExerciseType.VOCABULARY_MATCHING.name());
        } else if (type == ExerciseType.SENTENCE_COMPLETION) {
            incompleteSentenceArea.setText(q.getIncompleteSentence());
            incompleteSentenceArea.setCaretPosition(0);
            if (completionTextField != null) {
                completionTextField.setText((savedResp != null && savedResp.getTypedAnswer() != null) ? savedResp.getTypedAnswer() : "");
            }
            inputCardLayout.show(inputCardPanel, ExerciseType.SENTENCE_COMPLETION.name());
        } else if (type == ExerciseType.TRANSLATION) {
            if (translationSourceArea != null) {
                translationSourceArea.setText(q.getSourceText());
                translationSourceArea.setCaretPosition(0);
            }
            if (translationTextField != null) {
                translationTextField.setText((savedResp != null && savedResp.getTypedAnswer() != null) ? savedResp.getTypedAnswer() : "");
            }
            inputCardLayout.show(inputCardPanel, ExerciseType.TRANSLATION.name());
        } else if (type == ExerciseType.PERSIAN_TYPING) {
            if (typingTextField != null) {
                typingTextField.setText((savedResp != null && savedResp.getTypedAnswer() != null) ? savedResp.getTypedAnswer() : "");
            }
            inputCardLayout.show(inputCardPanel, ExerciseType.PERSIAN_TYPING.name());
        }
    }

    public void navigateNext() {
        navigateTo(currentQuestionIndex + 1);
    }

    public void navigatePrevious() {
        navigateTo(currentQuestionIndex - 1);
    }

    private void navigateTo(int index) {
        if (interactionBusy || currentQuestions == null || index < 0 || index >= currentQuestions.size()
                || index == currentQuestionIndex) return;
        saveCurrentResponse();
        if (clientAttempt != null) {
            showQuestion(index, () -> showClientQuestion(index));
            return;
        }
        Question target = currentQuestions.get(index);
        Runnable prepared = preparedQuestions.get(index);
        if (prepared != null) {
            showQuestion(index, prepared);
            return;
        }
        if (target.getExerciseType() != ExerciseType.MULTIPLE_CHOICE
                && target.getExerciseType() != ExerciseType.VOCABULARY_MATCHING) {
            showQuestion(index, prepareQuestion(target));
            return;
        }

        final ActiveAttemptDTO attempt = attemptForIndex;
        setInteractionBusy(true);
        questionList.setSelectedIndex(currentQuestionIndex);
        statusLabel.setText("سوال لوڈ ہو رہا ہے…");
        new SwingWorker<Runnable, Void>() {
            @Override
            protected Runnable doInBackground() {
                return prepareQuestion(target);
            }

            @Override
            protected void done() {
                if (attempt != attemptForIndex) return;
                setInteractionBusy(false);
                try {
                    showQuestion(index, get());
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    questionLoadFailed(interrupted);
                } catch (ExecutionException failure) {
                    questionLoadFailed(failure.getCause());
                }
            }
        }.execute();
    }

    private void showQuestion(int index, Runnable prepared) {
        preparedQuestions.put(index, prepared);
        currentQuestionIndex = index;
        questionList.setSelectedIndex(index);
        questionList.ensureIndexIsVisible(index);
        prepared.run();
        statusLabel.setText(submissionNotice);
    }

    private void questionLoadFailed(Throwable failure) {
        LOGGER.log(Level.WARNING, "Could not load exercise question choices.", failure);
        statusLabel.setText("سوال لوڈ نہیں ہو سکا۔ دوبارہ کوشش کریں۔");
    }

    // UC-11: FR-EA-08, FR-EA-09 submission confirmation and unanswered warning
    public void promptSubmitConfirmation() {
        if (interactionBusy || (businessFacade == null && clientAttempt == null)) {
            return;
        }
        saveCurrentResponse();
        List<Integer> unanswered;
        if (clientAttempt != null) {
            unanswered = clientAttempt.unansweredNumbers();
        } else {
            ActiveAttemptDTO attempt = businessFacade.getActiveExerciseAttempt();
            if (attempt == null) return;
            unanswered = attempt.getUnansweredQuestionNumbers();
        }
        String message = "کیا آپ مشق جمع کرنا چاہتے ہیں؟";
        int messageType = JOptionPane.QUESTION_MESSAGE;
        if (!unanswered.isEmpty()) {
            StringBuilder numbers = new StringBuilder();
            for (int i = 0; i < unanswered.size(); i++) {
                if (i > 0) numbers.append(i == unanswered.size() - 1 ? " اور " : "، ");
                numbers.append(String.format(URDU_NUMBERS, "%d", unanswered.get(i)));
            }
            String warning = unanswered.size() == 1
                    ? " کا جواب باقی ہے۔ اس کے لیے صفر نمبر ملیں گے۔"
                    : " کے جواب باقی ہیں۔ ان کے لیے صفر نمبر ملیں گے۔";
            message = "سوال " + numbers + warning + "\nکیا آپ پھر بھی مشق جمع کرنا چاہتے ہیں؟";
            messageType = JOptionPane.WARNING_MESSAGE;
        }

        int choice = showSubmissionConfirmation(message, messageType);
        if (choice == JOptionPane.YES_OPTION) {
            submitAttempt();
        } else if (clientAttempt == null) {
            businessFacade.cancelExerciseSubmission();
        }
    }

    int showSubmissionConfirmation(String message, int messageType) {
        Object content = message;
        if (messageType == JOptionPane.WARNING_MESSAGE) {
            JTextArea warning = new JTextArea(message, 5, 34);
            warning.setFont(AppTheme.FONT_RTL);
            warning.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
            warning.setLineWrap(true);
            warning.setWrapStyleWord(true);
            warning.setEditable(false);
            warning.setCaretPosition(0);
            content = new JScrollPane(warning, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                    JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        }
        String[] options = {"جمع کریں", "مشق جاری رکھیں"};
        return JOptionPane.showOptionDialog(frame, content, "مشق جمع کریں؟", JOptionPane.YES_NO_OPTION,
                messageType, null, options, options[1]);
    }

    private void submitAttempt() {
        setInteractionBusy(true);
        statusLabel.setText("آپ کے جوابات جانچے جا رہے ہیں…");
        if (clientAttempt != null) {
            ExerciseSubmissionDTO submission = clientAttempt.submission();
            connection.getTasks().submitLesson(service -> service.submitExercise(submission), result -> {
                try {
                    if (!clientAttempt.matchesResult(result)) {
                        throw new IllegalStateException("Result does not match the submitted exercise.");
                    }
                    remoteResults.displayResult(result);
                } catch (RuntimeException failure) {
                    submissionFailed(failure);
                    return;
                }
                setVisible(false);
                discardClientAttempt();
                remoteResults.setVisible(true);
            }, this::submissionFailed);
            return;
        }
        new SwingWorker<ExerciseResultDTO, Void>() {
            @Override
            protected ExerciseResultDTO doInBackground() {
                ExerciseResultDTO result = businessFacade.confirmAndSubmitExercise();
                if (result == null) {
                    throw new IllegalStateException("Submitting the exercise returned no result.");
                }
                return result;
            }

            @Override
            protected void done() {
                try {
                    get();
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    submissionFailed(interrupted);
                    return;
                } catch (ExecutionException failure) {
                    submissionFailed(failure.getCause());
                    return;
                }
                setVisible(false);
                setInteractionBusy(false);
                statusLabel.setText("");
                if (onSubmissionSuccess != null) onSubmissionSuccess.run();
            }
        }.execute();
    }

    private void submissionFailed(Throwable failure) {
        LOGGER.log(Level.WARNING, "Could not evaluate the submitted exercise.", failure);
        setInteractionBusy(false);
        if (clientAttempt == null) {
            statusLabel.setText(SUBMISSION_ERROR);
            return;
        }
        if (!UNKNOWN_SUBMISSION.equals(submissionNotice)) {
            if (failure instanceof RemoteAccessException) {
                submissionNotice = ((RemoteAccessException) failure).isOutcomeUnknown()
                        ? UNKNOWN_SUBMISSION : SUBMISSION_NOT_SENT;
            } else {
                submissionNotice = SUBMISSION_ERROR;
            }
        }
        statusLabel.setText(submissionNotice);
    }

    private void setInteractionBusy(boolean busy) {
        interactionBusy = busy;
        btnSubmit.setEnabled(!busy && (clientAttempt == null || connection != null));
        btnCancel.setEnabled(!busy);
        btnAllChapters.setEnabled(!busy);
        btnPrev.setEnabled(!busy && currentQuestionIndex > 0);
        btnNext.setEnabled(!busy && currentQuestionIndex + 1 < currentQuestions.size());
        questionList.setEnabled(!busy);
        completionTextField.setEditable(!busy);
        translationTextField.setEditable(!busy);
        typingTextField.setEditable(!busy);
        for (JRadioButton option : mcqRadioButtons) option.setEnabled(!busy);
        for (JComboBox<String> choice : matchingCombos) choice.setEnabled(!busy);
    }

    boolean confirmDiscardAnswers() {
        String[] options = {"مشق جاری رکھیں", "جوابات ترک کریں"};
        int choice = JOptionPane.showOptionDialog(frame,
                "مشق چھوڑنے سے آپ کے جوابات ضائع ہو جائیں گے۔", "مشق چھوڑ دیں؟",
                JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, options, options[0]);
        return choice == 1;
    }

    private void exitExercise(Runnable destination) {
        if (interactionBusy) return;
        saveCurrentResponse();
        boolean hasAnswers = clientAttempt != null ? clientAttempt.hasAnswers()
                : attemptForIndex != null && attemptForIndex.getUnansweredCount() < attemptForIndex.getTotalQuestions();
        if (hasAnswers && !confirmDiscardAnswers()) {
            return;
        }
        if (frame != null) {
            frame.setVisible(false);
        }
        if (clientAttempt != null) discardClientAttempt();
        if (destination != null) {
            destination.run();
        }
    }

    private void discardClientAttempt() {
        questionModel.clear();
        preparedQuestions.clear();
        currentQuestions = Collections.emptyList();
        clientAttempt = null;
    }

    JButton getAllChaptersButton() { return btnAllChapters; }
    JButton getBackButton() { return btnCancel; }
    JRadioButton getMcqOption(int index) { return mcqRadioButtons.get(index); }
    JList<Question> getQuestionList() { return questionList; }

    JLabel getQuestionIndexLabel() { return questionIndexLabel; }

    // Getters for tests
    public int getCurrentQuestionIndex() { return currentQuestionIndex; }
    public List<Question> getCurrentQuestions() { return currentQuestions; }
    JTextArea getTranslationSourceArea() { return translationSourceArea; }
    JTextArea getIncompleteSentenceArea() { return incompleteSentenceArea; }
    public JTextField getCompletionTextField() { return completionTextField; }
    public JTextField getTranslationTextField() { return translationTextField; }
    public JTextField getTypingTextField() { return typingTextField; }
    JComboBox<String> getMatchingCombo(int row) { return matchingCombos.get(row); }
    public JButton getPrevButton() { return btnPrev; }
    public JButton getNextButton() { return btnNext; }
    public JButton getSubmitButton() { return btnSubmit; }
    public JLabel getStatusLabel() { return statusLabel; }

}
