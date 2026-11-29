package com.persianlearning.presentation.view;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.business.state.StructureContext;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.dto.ChapterComponent;
import com.persianlearning.dto.ComponentType;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;
import com.persianlearning.presentation.view.ChapterStructureController;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;

public class ChapterStructureView implements Observer {
    private IBusinessFacade businessFacade;
    private ChapterStructureController controller;
    private JFrame frame;
    private JPanel editorPanel;
    private JLabel chapterLabel;
    private JLabel draftLabel;
    private JLabel selectedLabel;
    private JTextArea statusArea;
    private DefaultListModel<ComponentType> availableModel;
    private DefaultListModel<ComponentType> selectedModel;
    private JList<ComponentType> availableList;
    private JList<ComponentType> selectedList;
    private JButton addButton;
    private JButton removeButton;
    private JButton upButton;
    private JButton downButton;
    private JButton saveButton;
    private JButton reloadButton;
    private JButton cancelButton;
    private JComboBox<Chapter> chapterChooser;
    private final List<Chapter> knownChapters = new ArrayList<Chapter>();
    private boolean suppressChapterChoice;
    private final StructureContext structureState = new StructureContext();

    private final List<ComponentType> supportedTypes = new ArrayList<>();
    private final List<ComponentType> baselineTypes = new ArrayList<>();
    private final Map<ComponentType, Boolean> savedContent = new EnumMap<>(ComponentType.class);
    private String chapterId;
    private boolean loaded;
    private boolean busy;
    private boolean selectingChapter;
    private boolean hasSavedStructure;
    private Runnable onBack;
    private Runnable onWorkspaceClose;

    public void setBusinessFacade(IBusinessFacade businessFacade) {
        runOnEdt(() -> {
            this.businessFacade = Objects.requireNonNull(businessFacade, "Business facade is required.");
            if (editorPanel != null) {
                updateControls();
            }
        });
    }

    /**
     * @deprecated Retained for backward compatibility with legacy tests.
     * In the unified 3-layered architecture, use {@link #setBusinessFacade(IBusinessFacade)}.
     */
    @Deprecated
    public void setController(ChapterStructureController controller) {
        runOnEdt(() -> {
            this.controller = Objects.requireNonNull(controller, "Structure controller is required.");
            if (editorPanel != null) {
                updateControls();
            }
        });
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    /** Opens this view. The chapter list already arrived through the observer. */
    public void openChapterSelection() {
        runOnEdt(() -> {
            ensureEditor();
            showWindow();
            if (knownChapters.isEmpty()) {
                setStatus("No chapters yet. Create one in Manage Chapters.");
            }
        });
    }

    void openInWorkspace(ChapterDTO chapter, Runnable onClose) {
        onWorkspaceClose = onClose;
        chapterChooser.setVisible(false);
        openForChapter(chapter.getChapterId(), chapter.getTitle());
    }

    boolean switchWorkspaceChapter(ChapterDTO chapter) {
        openForChapter(chapter.getChapterId(), chapter.getTitle());
        return chapter.getChapterId().equals(chapterId);
    }

    public void openForChapter(String id) {
        openForChapter(id, "Selected chapter");
    }

    public void openForChapter(String id, String title) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Chapter ID is required.");
        }
        runOnEdt(() -> {
            ensureEditor();
            if (businessFacade == null && controller == null) {
                throw new IllegalStateException("Connect the business facade before opening the editor.");
            }
            if (busy || selectingChapter) {
                setStatus("Please wait for the current operation to finish.");
                return;
            }
            String nextId = id.trim();
            String chapterTitle;
            if (title == null || title.trim().isEmpty()) {
                chapterTitle = "Selected chapter";
            } else {
                chapterTitle = title;
            }

            if (nextId.equals(chapterId) && loaded) {
                chapterLabel.setText(chapterTitle);
                showWindow();
                return;
            }
            if (isDirty() && !confirmDiscardChanges()) {
                return;
            }
            if (!nextId.equals(chapterId)) {
                selectedModel.clear();
                baselineTypes.clear();
                savedContent.clear();
                hasSavedStructure = false;
            }
            chapterId = nextId;
            chapterLabel.setText(chapterTitle);
            showWindow();
            loadChapter();
        });
    }

    public void displaySupportedComponents(List<ComponentType> types) {
        List<ComponentType> snapshot = new ArrayList<>(
                Objects.requireNonNull(types, "Supported types are required."));
        runOnEdt(() -> {
            ensureEditor();
            supportedTypes.clear();
            supportedTypes.addAll(snapshot);
            refreshAvailable();
            updateControls();
        });
    }

    public void displayStructure(List<ChapterComponent> components) {
        List<ChapterComponent> snapshot = new ArrayList<>(
                Objects.requireNonNull(components, "Structure is required."));
        runOnEdt(() -> {
            ensureEditor();
            selectedModel.clear();
            baselineTypes.clear();
            savedContent.clear();
            for (ChapterComponent component : snapshot) {
                selectedModel.addElement(component.getType());
                baselineTypes.add(component.getType());
                String content = component.getContent();
                savedContent.put(component.getType(), content != null && !content.trim().isEmpty());
            }
            hasSavedStructure = !snapshot.isEmpty();
            boolean glossaryMissing = !draftTypes().contains(ComponentType.GLOSSARY);
            if (glossaryMissing) {
                selectedModel.addElement(ComponentType.GLOSSARY);
            }
            if (!hasSavedStructure) {
                // Glossary abhi sirf draft mein hai; the database changes after Save.
                baselineTypes.add(ComponentType.GLOSSARY);
            }
            loaded = true;
            selectedList.setSelectedIndex(0);
            refreshAvailable();
            if (!hasSavedStructure) {
                setStatus("No structure saved yet. Glossary is selected for your first save.");
            } else if (glossaryMissing) {
                setStatus("Glossary was added to the draft. Save to update this chapter.");
            } else {
                setStatus("Structure loaded.");
            }
            updateControls();
        });
    }

    public void displayMessage(String message) {
        runOnEdt(() -> {
            ensureEditor();
            if (message == null) {
                setStatus("");
            } else {
                setStatus(message);
            }
        });
    }

    // Panel alag rakha hai; tests can use it without a window.
    JPanel getEditorPanel() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("Access the editor panel on the Swing event thread.");
        }
        ensureEditor();
        return editorPanel;
    }

    protected boolean confirmDiscardChanges() {
        if (GraphicsEnvironment.isHeadless()) return false;
        Object[] choices = {"Discard changes", "Cancel"};
        return JOptionPane.showOptionDialog(editorPanel, "Discard your unsaved structure changes?",
                "Unsaved changes", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE,
                null, choices, choices[1]) == 0;
    }

    protected boolean confirmContentRemoval(ComponentType type) {
        return !GraphicsEnvironment.isHeadless() && JOptionPane.showConfirmDialog(editorPanel,
                "Removing " + componentName(type) + " will delete its saved instructional content when you save. Continue?",
                "Remove component", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    // Protected rakha hai so tests can control the dialog response.
    protected boolean confirmChapterSelection(JPanel selectionPanel) {
        return !GraphicsEnvironment.isHeadless() && JOptionPane.showOptionDialog(frame, selectionPanel,
                "Select Chapter - UC-02", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE,
                null, new Object[] {"Open", "Cancel"}, "Open") == 0;
    }

    private Chapter chooseChapter(List<Chapter> choices) {
        JComboBox<Chapter> chapters = new JComboBox<>(choices.toArray(new Chapter[0]));
        chapters.setName("structure.chapterChoice");
        chapters.setFont(new Font("SansSerif", Font.PLAIN, 14));
        chapters.setPreferredSize(new Dimension(560, 34));
        chapters.setMaximumRowCount(10);
        Map<String, Integer> titleCounts = new HashMap<>();
        for (Chapter chapter : choices) {
            titleCounts.put(chapter.getTitle(), titleCounts.getOrDefault(chapter.getTitle(), 0) + 1);
        }
        chapters.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> source, Object value, int index, boolean selected, boolean focused) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        source, value, index, selected, focused);
                label.putClientProperty("html.disable", Boolean.TRUE);
                if (value instanceof Chapter) {
                    Chapter chapter = (Chapter) value;
                    String title = chapter.getTitle();
                    String displayTitle;
                    if (title == null || title.trim().isEmpty()) {
                        displayTitle = "Untitled chapter";
                    } else {
                        displayTitle = title;
                    }

                    if (titleCounts.getOrDefault(title, 0) > 1) {
                        displayTitle = displayTitle + " (" + chapter.getChapterId() + ")";
                    }
                    label.setText(displayTitle);
                }
                return label;
            }
        });
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setName("structure.chapterSelection");
        JLabel label = new JLabel("Select an existing chapter to configure its structure:");
        label.setLabelFor(chapters);
        panel.add(label, BorderLayout.NORTH);
        panel.add(chapters, BorderLayout.CENTER);
        if (confirmChapterSelection(panel)) {
            return (Chapter) chapters.getSelectedItem();
        } else {
            return null;
        }
    }

    private void showSelectionMessage(String message) {
        displayMessage(message);
        if (!GraphicsEnvironment.isHeadless()) {
            JOptionPane.showMessageDialog(frame, message, "Chapter Selection", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void ensureEditor() {
        if (editorPanel != null) {
            return;
        }

        editorPanel = new JPanel(new BorderLayout(14, 16));
        editorPanel.setBackground(AppTheme.BG_PAGE);
        editorPanel.setPreferredSize(new Dimension(900, 560));
 
        JPanel heading = new JPanel(new BorderLayout(0, 0));
        heading.setBackground(AppTheme.ACCENT_LIGHT);
        heading.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 2, 0, AppTheme.ACCENT),
            BorderFactory.createEmptyBorder(12, 20, 12, 20)
        ));

        JPanel headingText = new JPanel(new GridLayout(4, 1, 0, 4));
        headingText.setOpaque(false);

        JLabel titleLbl = new JLabel("Configure Chapter Structure");
        titleLbl.setFont(AppTheme.FONT_TITLE);
        titleLbl.setForeground(AppTheme.ACCENT);

        chapterLabel = new JLabel("Select a chapter");
        chapterLabel.setName("structure.chapter");
        chapterLabel.setFont(AppTheme.FONT_SUBTITLE);
        chapterLabel.setForeground(AppTheme.TEXT_SECONDARY);

        JLabel hintLbl = new JLabel("Choose each component once and arrange its order. Every chapter needs a glossary.");
        hintLbl.setFont(AppTheme.FONT_SMALL);
        hintLbl.setForeground(AppTheme.TEXT_SECONDARY);

        headingText.add(titleLbl);
        headingText.add(chapterLabel);
        chapterChooser = new JComboBox<Chapter>();
        chapterChooser.setName("structure.chapterChooser");
        chapterChooser.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> source, Object value, int index, boolean selected, boolean focused) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        source, value, index, selected, focused);
                if (value instanceof Chapter) {
                    label.setText(((Chapter) value).getTitle());
                }
                return label;
            }
        });
        chapterChooser.addActionListener(event -> chooseNotifiedChapter());
        headingText.add(chapterChooser);
        headingText.add(hintLbl);

        cancelButton = AppTheme.backButton();
        cancelButton.setName("structure.cancel");
        JPanel backSlot = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        backSlot.setOpaque(false);
        backSlot.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 16));
        backSlot.add(cancelButton);

        heading.add(backSlot, BorderLayout.WEST);
        heading.add(headingText, BorderLayout.CENTER);
        editorPanel.add(heading, BorderLayout.NORTH);

        
        availableModel = new DefaultListModel<>();
        selectedModel  = new DefaultListModel<>();

        availableList = componentList(availableModel, "structure.available", false);
        AppTheme.styleList(availableList);

        selectedList  = componentList(selectedModel,  "structure.selected",  true);
        AppTheme.styleList(selectedList);

       
        addButton    = AppTheme.secondaryButton("Add to Structure");
        addButton.setName("structure.add");

        removeButton = AppTheme.secondaryButton("Remove");
        removeButton.setName("structure.remove");

        upButton     = AppTheme.secondaryButton("Move Up");
        upButton.setName("structure.up");

        downButton   = AppTheme.secondaryButton("Move Down");
        downButton.setName("structure.down");

        saveButton   = AppTheme.primaryButton("Save Structure");
        saveButton.setName("structure.save");

        reloadButton = AppTheme.secondaryButton("Reload");
        reloadButton.setName("structure.reload");

        
        JScrollPane availableScroll = new JScrollPane(availableList);
        AppTheme.styleScrollPane(availableScroll);

        JScrollPane selectedScroll = new JScrollPane(selectedList);
        AppTheme.styleScrollPane(selectedScroll);

       
        JPanel availablePanel = new JPanel(new BorderLayout(0, 8));
        availablePanel.setOpaque(false);

        JLabel availableLbl = new JLabel("AVAILABLE COMPONENTS");
        availableLbl.setFont(AppTheme.FONT_SMALL);
        availableLbl.setForeground(AppTheme.TEXT_SECONDARY);
        availablePanel.add(availableLbl, BorderLayout.NORTH);
        availablePanel.add(availableScroll, BorderLayout.CENTER);

        JPanel addActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
        addActions.setOpaque(false);
        addActions.add(addButton);
        availablePanel.add(addActions, BorderLayout.SOUTH);

       
        JPanel selectedPanel = new JPanel(new BorderLayout(0, 8));
        selectedPanel.setOpaque(false);

        selectedLabel = new JLabel("SELECTED COMPONENTS");
        selectedLabel.setFont(AppTheme.FONT_SMALL);
        selectedLabel.setForeground(AppTheme.TEXT_SECONDARY);
        selectedPanel.add(selectedLabel, BorderLayout.NORTH);
        selectedPanel.add(selectedScroll, BorderLayout.CENTER);

        JPanel editActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        editActions.setOpaque(false);
        editActions.add(removeButton);
        editActions.add(upButton);
        editActions.add(downButton);
        selectedPanel.add(editActions, BorderLayout.SOUTH);

        JPanel lists = new JPanel(new GridLayout(1, 2, 18, 0));
        lists.setOpaque(false);
        lists.setBorder(BorderFactory.createEmptyBorder(14, 20, 0, 20));
        lists.add(availablePanel);
        lists.add(selectedPanel);
        editorPanel.add(lists, BorderLayout.CENTER);

        
        JPanel footer = new JPanel(new BorderLayout(0, 8));
        footer.setBackground(AppTheme.BG_PAGE);
        footer.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, AppTheme.BORDER_LIGHT),
            BorderFactory.createEmptyBorder(10, 20, 14, 20)
        ));

        draftLabel = new JLabel("No chapter loaded");
        draftLabel.setName("structure.draft");
        draftLabel.setFont(AppTheme.FONT_SMALL);
        draftLabel.setForeground(AppTheme.TEXT_SECONDARY);
        footer.add(draftLabel, BorderLayout.NORTH);

        statusArea = new JTextArea(2, 30);
        statusArea.setName("structure.status");
        statusArea.setEditable(false);
        statusArea.setLineWrap(true);
        statusArea.setWrapStyleWord(true);
        statusArea.setFont(AppTheme.FONT_SMALL);
        statusArea.setForeground(AppTheme.TEXT_SECONDARY);
        statusArea.setBackground(AppTheme.BG_PAGE);
        statusArea.setOpaque(false);
        footer.add(statusArea, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(reloadButton);
        actions.add(saveButton);
        footer.add(actions, BorderLayout.SOUTH);

        editorPanel.add(footer, BorderLayout.SOUTH);

        // Events yahan connect karo; buttons and lists use these listeners.
        availableList.addListSelectionListener(event -> updateControls());
        selectedList.addListSelectionListener(event -> updateControls());
        addButton.addActionListener(event -> addSelectedType());
        removeButton.addActionListener(event -> removeSelectedType());
        upButton.addActionListener(event -> moveSelectedType(-1));
        downButton.addActionListener(event -> moveSelectedType(1));
        reloadButton.addActionListener(event -> {
            if (!busy && !selectingChapter && (!isDirty() || confirmDiscardChanges())) {
                loadChapter();
            }
        });
        saveButton.addActionListener(event -> saveDraft());
        cancelButton.addActionListener(event -> closeEditor());
        updateControls();
    }

    private JList<ComponentType> componentList(
            DefaultListModel<ComponentType> model, String name, boolean ordered) {
        JList<ComponentType> list = new JList<>(model);
        list.setName(name);
        list.setFont(new Font("SansSerif", Font.PLAIN, 14));
        list.setFixedCellHeight(34);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> source, Object value, int index, boolean selected, boolean focused) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        source, value, index, selected, focused);
                ComponentType type = (ComponentType) value;
                label.setOpaque(true);
                String componentText = componentName(type);
                if (ordered) {
                    componentText = (index + 1) + ". " + componentText;
                }
                if (ordered && type == ComponentType.GLOSSARY) {
                    componentText = componentText + " (required)";
                }
                label.setText(componentText);
                label.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
                if (selected) {
                    label.setBackground(AppTheme.SELECTION_BG);
                    label.setForeground(AppTheme.SELECTION_FG);
                } else {
                    label.setBackground(AppTheme.BG_LIST);
                    label.setForeground(AppTheme.TEXT_PRIMARY);
                }
                return label;
            }
        });
        return list;
    }

    private JButton button(String label, String name) {
        JButton btn = AppTheme.secondaryButton(label);
        btn.setName(name);
        return btn;
    }

    private void showWindow() {
        if (onWorkspaceClose != null || GraphicsEnvironment.isHeadless()) {
            return;
        }
        if (frame == null) {
            frame = new JFrame("Chapter Structure - Persian Learning App");
            frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            frame.setContentPane(editorPanel);
            frame.getRootPane().setDefaultButton(saveButton);
            frame.setMinimumSize(new Dimension(800, 500));
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent event) {
                    closeEditor();
                }
            });
        }
        if (editorPanel.getParent() != frame.getLayeredPane()) frame.setContentPane(editorPanel);
        frame.setVisible(true);
        frame.toFront();
    }

    private void loadChapter() {
        if (chapterId == null || (businessFacade == null && controller == null) || busy || selectingChapter) {
            return;
        }
        loaded = false;
        String id = chapterId;
        IBusinessFacade activeFacade = businessFacade;
        ChapterStructureController activeController = controller;
        runTask("Loading chapter structure...", () -> {
            if (activeFacade != null) {
                try {
                    List<ComponentType> supported = activeFacade.getSupportedComponents();
                    List<ChapterComponent> structure = activeFacade.getStructure(id);
                    displaySupportedComponents(supported);
                    displayStructure(structure);
                } catch (IllegalArgumentException e) {
                    displayMessage(e.getMessage());
                } catch (Exception e) {
                    displayMessage("Could not load the chapter structure. Please try again.");
                }
            } else {
                activeController.showSupportedComponents();
                activeController.loadStructure(id);
            }
        });
    }

    private void saveDraft() {
        if (!loaded || busy || selectingChapter || chapterId == null || (businessFacade == null && controller == null)) {
            return;
        }
        String id = chapterId;
        List<ComponentType> requested = draftTypes();
        IBusinessFacade activeFacade = businessFacade;
        ChapterStructureController activeController = controller;
        runTask("Saving chapter structure...", () -> {
            if (activeFacade != null) {
                ValidationResult result;
                try {
                    result = activeFacade.configureStructure(id, requested);
                } catch (Exception e) {
                    displayMessage("Could not confirm whether the structure was saved. "
                            + "Reload the chapter before trying again.");
                    return;
                }
                if (!result.isValid()) {
                    displayMessage(result.getMessage());
                    return;
                }

                List<ChapterComponent> savedStructure;
                try {
                    savedStructure = activeFacade.getStructure(id);
                } catch (Exception e) {
                    displayMessage("Chapter structure saved, but it could not be reloaded. "
                            + "Reopen the chapter to refresh the view.");
                    return;
                }
                displayStructure(savedStructure);
                displayMessage("Chapter structure saved successfully.");
            } else {
                activeController.saveStructure(id, requested);
            }
        });
    }

    private void runTask(String message, Runnable action) {
        busy = true;
        setStatus(message);
        updateControls();
        // Database ka kaam background mein - keep the UI responsive.
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                action.run();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    setStatus("The operation was interrupted. Reload the chapter before continuing.");
                } catch (ExecutionException | CancellationException e) {
                    setStatus("The operation could not be completed. Reload the chapter before continuing.");
                } finally {
                    busy = false;
                    updateControls();
                }
            }
        }.execute();
    }

    private void addSelectedType() {
        ComponentType type = availableList.getSelectedValue();
        if (!loaded || busy || selectingChapter || type == null || draftTypes().contains(type)) {
            return;
        }
        selectedModel.addElement(type);
        selectedList.setSelectedIndex(selectedModel.size() - 1);
        draftChanged();
    }

    private void removeSelectedType() {
        int index = selectedList.getSelectedIndex();
        if (!loaded || busy || selectingChapter || index < 0) {
            return;
        }
        ComponentType type = selectedModel.get(index);
        if (type == ComponentType.GLOSSARY) {
            return;
        }
        if (Boolean.TRUE.equals(savedContent.get(type)) && !confirmContentRemoval(type)) {
            return;
        }
        selectedModel.remove(index);
        selectedList.setSelectedIndex(Math.min(index, selectedModel.size() - 1));
        draftChanged();
    }

    private void moveSelectedType(int offset) {
        int index = selectedList.getSelectedIndex();
        int destination = index + offset;
        if (!loaded || busy || selectingChapter || index < 0
                || destination < 0 || destination >= selectedModel.size()) {
            return;
        }
        ComponentType type = selectedModel.get(index);
        selectedModel.set(index, selectedModel.get(destination));
        selectedModel.set(destination, type);
        selectedList.setSelectedIndex(destination);
        draftChanged();
    }

    private void draftChanged() {
        refreshAvailable();
        selectedList.repaint();
        if (isDirty()) {
            setStatus("Unsaved changes. Save to apply this structure.");
        } else {
            setStatus("Structure unchanged.");
        }
        updateControls();
    }

    private void refreshAvailable() {
        List<ComponentType> selected = draftTypes();
        availableModel.clear();
        for (ComponentType type : supportedTypes) {
            if (!selected.contains(type)) {
                availableModel.addElement(type);
            }
        }
        if (!availableModel.isEmpty()) {
            availableList.setSelectedIndex(0);
        }
    }

    private List<ComponentType> draftTypes() {
        return Collections.list(selectedModel.elements());
    }

    private boolean isDirty() {
        return !draftTypes().equals(baselineTypes);
    }

    private void updateControls() {
        boolean editable = loaded && !busy && !selectingChapter && chapterId != null && (businessFacade != null || controller != null);
        boolean reload = !busy && !selectingChapter && chapterId != null && (businessFacade != null || controller != null);
        boolean cancel = !busy && !selectingChapter;
        if (editable) {
            structureState.editable();
        } else {
            structureState.locked();
        }
        if (reload) {
            structureState.allowReload();
        } else {
            structureState.blockReload();
        }
        if (cancel) {
            structureState.allowCancel();
        } else {
            structureState.blockCancel();
        }
        int index = selectedList.getSelectedIndex();
        boolean glossary = index >= 0 && selectedModel.get(index) == ComponentType.GLOSSARY;
        availableList.setEnabled(structureState.listsEnabled());
        selectedList.setEnabled(structureState.listsEnabled());
        addButton.setEnabled(structureState.canAdd(availableList.getSelectedIndex() >= 0));
        removeButton.setEnabled(structureState.canRemove(index >= 0, glossary));
        upButton.setEnabled(structureState.canMoveUp(index));
        downButton.setEnabled(structureState.canMoveDown(index, selectedModel.size()));
        saveButton.setEnabled(structureState.canSave(!hasSavedStructure || isDirty()));
        reloadButton.setEnabled(structureState.canReload());
        cancelButton.setEnabled(structureState.canCancel());
        selectedLabel.setText("Selected components (" + selectedModel.size() + ")");

        String draftStatus;
        if (!loaded) {
            if (busy) {
                draftStatus = "Working...";
            } else {
                draftStatus = "Structure not loaded";
            }
        } else if (isDirty()) {
            draftStatus = "Unsaved changes";
        } else if (hasSavedStructure) {
            draftStatus = "Saved structure";
        } else {
            draftStatus = "Not saved yet";
        }
        draftLabel.setText(draftStatus);
    }

    void closeEditor() {
        if (busy || selectingChapter) {
            setStatus("Please wait for the current operation to finish.");
            return;
        }
        if (isDirty() && !confirmDiscardChanges()) {
            return;
        }
        selectedModel.clear();
        for (ComponentType type : baselineTypes) {
            selectedModel.addElement(type);
        }
        chapterId = null;
        loaded = false;
        chapterLabel.setText("Select a chapter");
        refreshAvailable();
        updateControls();
        if (frame != null) {
            frame.setVisible(false);
        }
        if (onWorkspaceClose != null) {
            Runnable returnToOverview = onWorkspaceClose;
            onWorkspaceClose = null;
            chapterChooser.setVisible(true);
            returnToOverview.run();
        } else if (onBack != null) {
            onBack.run();
        }
    }

    private void setStatus(String message) {
        statusArea.setText(message);
        statusArea.setCaretPosition(0);
    }

    private static String componentName(ComponentType type) {
        switch (type) {
            case LEARNING_OBJECTIVES:
                return "Learning Objectives";
            case PERSIAN_DIALOGUE:
                return "Persian Dialogue";
            case PERSIAN_READING:
                return "Persian Reading";
            case URDU_EXPLANATION:
                return "Urdu Explanation";
            case GRAMMAR_NOTE:
                return "Grammar Note";
            case EXAMPLES:
                return "Examples";
            case GLOSSARY:
                return "Glossary";
            default:
                throw new IllegalArgumentException("Unsupported component type");
        }
    }

    // UI thread par chalao - keep Swing updates safe.
    private static void runOnEdt(Runnable action) {
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
            return;
        }
        try {
            SwingUtilities.invokeAndWait(action);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while updating the structure view.", e);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException) {
                throw (RuntimeException) cause;
            }
            if (cause instanceof Error) {
                throw (Error) cause;
            }
            throw new IllegalStateException("Unable to update the structure view.", cause);
        }
    }

    private void chooseNotifiedChapter() {
        if (suppressChapterChoice || chapterChooser == null) {
            return;
        }
        Chapter selected = (Chapter) chapterChooser.getSelectedItem();
        if (selected == null) {
            return;
        }
        openForChapter(selected.getChapterId(), selected.getTitle());
    }

    private void applyChapterNotice(ChapterBO source) {
        ensureEditor();
        knownChapters.clear();
        knownChapters.addAll(source.currentChapters());
        String keep = chapterId;
        suppressChapterChoice = true;
        chapterChooser.removeAllItems();
        Chapter match = null;
        for (int i = 0; i < knownChapters.size(); i++) {
            Chapter chapter = knownChapters.get(i);
            chapterChooser.addItem(chapter);
            if (keep != null && keep.equals(chapter.getChapterId())) {
                match = chapter;
            }
        }
        if (match != null) {
            chapterChooser.setSelectedItem(match);
            chapterLabel.setText(match.getTitle());
        } else if (keep != null) {
            chapterId = null;
            loaded = false;
            selectedModel.clear();
            baselineTypes.clear();
            chapterLabel.setText("Select a chapter");
            setStatus("The selected chapter was removed.");
        }
        suppressChapterChoice = false;
    }

    @Override
    public void update(Observable subject) {
        javax.swing.SwingUtilities.invokeLater(() -> {
            if (subject instanceof ChapterBO) {
                applyChapterNotice((ChapterBO) subject);
                return;
            }
            loadChapter();
        });
    }
}
