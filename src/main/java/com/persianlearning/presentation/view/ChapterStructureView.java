package com.persianlearning.presentation.view;

import com.persianlearning.model.Chapter;
import com.persianlearning.model.ChapterComponent;
import com.persianlearning.model.ComponentType;
import com.persianlearning.presentation.controller.ChapterStructureController;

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

public class ChapterStructureView {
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

    private final List<ComponentType> supportedTypes = new ArrayList<>();
    private final List<ComponentType> baselineTypes = new ArrayList<>();
    private final Map<ComponentType, Boolean> savedContent = new EnumMap<>(ComponentType.class);
    private String chapterId;
    private boolean loaded;
    private boolean busy;
    private boolean selectingChapter;
    private boolean hasSavedStructure;

    public void setController(ChapterStructureController controller) {
        runOnEdt(() -> {
            this.controller = Objects.requireNonNull(controller, "Structure controller is required.");
            if (editorPanel != null) {
                updateControls();
            }
        });
    }

<<<<<<< Updated upstream
    /** Below Function will load chapter choices in the background, also it checks which chapter will be open */
=======
    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    /** Chapters background mein load karo, then show the selection dialog. */
>>>>>>> Stashed changes
    public void openChapterSelection() {
        runOnEdt(() -> {
            ensureEditor();
            if (controller == null) {
                throw new IllegalStateException("Connect the structure controller before selecting a chapter.");
            }
            if (selectingChapter) {
                return;
            }
            if (busy) {
                setStatus("Please wait for the current operation to finish.");
                return;
            }
            selectingChapter = true;
            String previousStatus = statusArea.getText();
            setStatus("Loading available chapters...");
            updateControls();
            ChapterStructureController activeController = controller;
            new SwingWorker<List<Chapter>, Void>() {
                @Override
                protected List<Chapter> doInBackground() {
                    List<Chapter> choices = new ArrayList<>();
                    for (Chapter chapter : activeController.getAvailableChapters()) {
                        if (chapter == null || chapter.getChapterId() == null
                                || chapter.getChapterId().trim().isEmpty()) {
                            throw new IllegalStateException("The chapter lookup returned an invalid chapter.");
                        }
                        choices.add(new Chapter(chapter.getChapterId(), chapter.getTitle()));
                    }
                    return choices;
                }

                @Override
                protected void done() {
                    Chapter selected = null;
                    try {
                        List<Chapter> choices = get();
                        if (choices.isEmpty()) {
                            showSelectionMessage("No chapters found. Create a chapter in Manage Chapters (UC-01).");
                        } else {
                            setStatus(previousStatus);
                            selected = chooseChapter(choices);
                            setStatus(previousStatus);
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        showSelectionMessage("Chapter selection was interrupted. Open UC-02 to try again.");
                    } catch (ExecutionException | CancellationException e) {
                        showSelectionMessage("Could not load chapters. Open UC-02 to try again.");
                    } finally {
                        selectingChapter = false;
                        updateControls();
                    }
<<<<<<< Updated upstream
                    // Guard hatao - editor loading can now start.
=======
                    // Selection flag reset hai; the editor can start loading now.
>>>>>>> Stashed changes
                    if (selected != null) {
                        openForChapter(selected.getChapterId(), selected.getTitle());
                    }
                }
            }.execute();
        });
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
            if (controller == null) {
                throw new IllegalStateException("Connect the structure controller before opening the editor.");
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
<<<<<<< Updated upstream
                // Sirf draft banao - no database write yet.
=======
                // Glossary abhi sirf draft mein hai; the database changes after Save.
>>>>>>> Stashed changes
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

<<<<<<< Updated upstream
    // Panel alag rakho - tests can run without a window.
=======
    // Panel alag rakha hai; tests can use it without a window.
>>>>>>> Stashed changes
    JPanel getEditorPanel() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("Access the editor panel on the Swing event thread.");
        }
        ensureEditor();
        return editorPanel;
    }

    protected boolean confirmDiscardChanges() {
        return !GraphicsEnvironment.isHeadless() && JOptionPane.showConfirmDialog(frame,
                "Discard your unsaved structure changes?", "Unsaved changes",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    protected boolean confirmContentRemoval(ComponentType type) {
        return !GraphicsEnvironment.isHeadless() && JOptionPane.showConfirmDialog(frame,
                "Removing " + componentName(type) + " will delete its saved instructional content when you save. Continue?",
                "Remove component", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

<<<<<<< Updated upstream
    // Test mein response do - the real combobox still runs.
=======
    // Protected rakha hai so tests can control the dialog response.
>>>>>>> Stashed changes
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
        editorPanel.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));
        editorPanel.setPreferredSize(new Dimension(860, 520));

        JPanel heading = new JPanel(new GridLayout(3, 1, 0, 5));
        JLabel title = new JLabel("Configure Chapter Structure");
        title.setFont(new Font("SansSerif", Font.BOLD, 20));
        chapterLabel = new JLabel("Select a chapter");
        chapterLabel.setName("structure.chapter");
        chapterLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        heading.add(title);
        heading.add(chapterLabel);
        heading.add(new JLabel("Choose each component once and arrange its order. Every chapter needs a glossary."));
        editorPanel.add(heading, BorderLayout.NORTH);

        availableModel = new DefaultListModel<>();
        selectedModel = new DefaultListModel<>();
        availableList = componentList(availableModel, "structure.available", false);
        selectedList = componentList(selectedModel, "structure.selected", true);
        addButton = button("Add to Structure", "structure.add");
        removeButton = button("Remove", "structure.remove");
        upButton = button("Move Up", "structure.up");
        downButton = button("Move Down", "structure.down");
        saveButton = button("Save Structure", "structure.save");
        reloadButton = button("Reload", "structure.reload");
        cancelButton = button("Cancel", "structure.cancel");

        JPanel lists = new JPanel(new GridLayout(1, 2, 18, 0));
        JPanel available = new JPanel(new BorderLayout(0, 8));
        available.add(new JLabel("Available components"), BorderLayout.NORTH);
        available.add(new JScrollPane(availableList), BorderLayout.CENTER);
        JPanel addActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        addActions.add(addButton);
        available.add(addActions, BorderLayout.SOUTH);
        JPanel selected = new JPanel(new BorderLayout(0, 8));
        selectedLabel = new JLabel("Selected components");
        selected.add(selectedLabel, BorderLayout.NORTH);
        selected.add(new JScrollPane(selectedList), BorderLayout.CENTER);
        JPanel editActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        editActions.add(removeButton);
        editActions.add(upButton);
        editActions.add(downButton);
        selected.add(editActions, BorderLayout.SOUTH);
        lists.add(available);
        lists.add(selected);
        editorPanel.add(lists, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(0, 8));
        draftLabel = new JLabel("No chapter loaded");
        draftLabel.setName("structure.draft");
        footer.add(draftLabel, BorderLayout.NORTH);
        statusArea = new JTextArea(2, 30);
        statusArea.setName("structure.status");
        statusArea.setEditable(false);
        statusArea.setLineWrap(true);
        statusArea.setWrapStyleWord(true);
        statusArea.setFont(new Font("SansSerif", Font.PLAIN, 13));
        statusArea.setOpaque(false);
        footer.add(statusArea, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(reloadButton);
        actions.add(saveButton);
        actions.add(cancelButton);
        footer.add(actions, BorderLayout.SOUTH);
        editorPanel.add(footer, BorderLayout.SOUTH);

<<<<<<< Updated upstream
=======
        // Events yahan connect karo; buttons and lists use these listeners.
>>>>>>> Stashed changes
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
                String componentText = componentName(type);
                if (ordered) {
                    componentText = (index + 1) + ". " + componentText;
                }
                if (ordered && type == ComponentType.GLOSSARY) {
                    componentText = componentText + " (required)";
                }
                label.setText(componentText);
                label.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
                return label;
            }
        });
        return list;
    }

    private JButton button(String label, String name) {
        JButton button = new JButton(label);
        button.setName(name);
        return button;
    }

    private void showWindow() {
        if (GraphicsEnvironment.isHeadless()) {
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
        frame.setVisible(true);
        frame.toFront();
    }

    private void loadChapter() {
        if (chapterId == null || controller == null || busy || selectingChapter) {
            return;
        }
        loaded = false;
        String id = chapterId;
        ChapterStructureController activeController = controller;
        runTask("Loading chapter structure...", () -> {
            activeController.showSupportedComponents();
            activeController.loadStructure(id);
        });
    }

    private void saveDraft() {
        if (!loaded || busy || selectingChapter || chapterId == null || controller == null) {
            return;
        }
        String id = chapterId;
        List<ComponentType> requested = draftTypes();
        ChapterStructureController activeController = controller;
        runTask("Saving chapter structure...", () -> activeController.saveStructure(id, requested));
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
        boolean editable = loaded && !busy && !selectingChapter && chapterId != null && controller != null;
        int index = selectedList.getSelectedIndex();
        availableList.setEnabled(editable);
        selectedList.setEnabled(editable);
        addButton.setEnabled(editable && availableList.getSelectedIndex() >= 0);
        removeButton.setEnabled(editable && index >= 0 && selectedModel.get(index) != ComponentType.GLOSSARY);
        upButton.setEnabled(editable && index > 0);
        downButton.setEnabled(editable && index >= 0 && index < selectedModel.size() - 1);
        saveButton.setEnabled(editable && (!hasSavedStructure || isDirty()));
        reloadButton.setEnabled(!busy && !selectingChapter && chapterId != null && controller != null);
        cancelButton.setEnabled(!busy && !selectingChapter);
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

    private void closeEditor() {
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
}
