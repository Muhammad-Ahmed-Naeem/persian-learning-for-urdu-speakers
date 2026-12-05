package com.persianlearning.presentation.view;

import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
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
import javax.swing.SwingWorker;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.business.state.ScreenContext;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.dto.ChapterComponent;
import com.persianlearning.dto.ComponentType;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;
import com.persianlearning.presentation.view.ChapterContentController;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ChapterContentView implements Observer {

    private RemoteAdminSession remote;

    void setRemoteSession(RemoteAdminSession session) {
        this.remote = session;
    }

    private IBusinessFacade businessFacade;
    private ChapterContentController controller;
    private JFrame frame;
    private JPanel mainPanel;
    private JLabel chapterLabel;
    private DefaultListModel<String> listModel;
    private JList<String> componentList;
    private JTextArea contentArea;
    private JLabel statusLabel;
    private JButton saveButton;
    private JButton removeButton;
    private JButton closeButton;
    private JComboBox<Chapter> chapterChooser;
    private boolean suppressChapterChoice;
    private final ScreenContext contentState = new ScreenContext();

    private List<ChapterComponent> currentComponents;
    private String selectedComponentId;
    private String chapterId;
    private String chapterTitle;
    private Runnable onBack;
    private Runnable onWorkspaceClose;
    private JPanel chooserRow;
    private int loadVersion;
    private String pendingSaveMessage;

    public ChapterContentView() {
        initUI();
    }

    private void initUI() {
        mainPanel = new JPanel(new BorderLayout(0, 0));
        mainPanel.setBackground(AppTheme.BG_PAGE);

        closeButton = AppTheme.backButton();
        closeButton.setName("content.close");
        closeButton.addActionListener(e -> closeEditor());
        chapterLabel = new JLabel("No chapter selected");
        chapterLabel.setFont(AppTheme.FONT_TITLE);
        chapterLabel.setForeground(AppTheme.ACCENT);
        JPanel topBar = AppTheme.adminHeader(chapterLabel, null, closeButton);

        chapterChooser = new JComboBox<Chapter>();
        chapterChooser.setName("content.chapterChooser");
        chapterChooser.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(
                    javax.swing.JList<?> source, Object value, int index, boolean selected, boolean focused) {
                javax.swing.JLabel label = (javax.swing.JLabel) super.getListCellRendererComponent(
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
        chooserRow.setBackground(AppTheme.BG_PAGE);
        chooserRow.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        chooserRow.add(AppTheme.captionLabel("Chapter"), BorderLayout.WEST);
        chooserRow.add(chapterChooser, BorderLayout.CENTER);

        JPanel north = new JPanel(new BorderLayout());
        north.setOpaque(false);
        north.add(topBar, BorderLayout.NORTH);
        north.add(chooserRow, BorderLayout.SOUTH);
        mainPanel.add(north, BorderLayout.NORTH);

        
        listModel = new DefaultListModel<>();
        componentList = new JList<>(listModel);
        componentList.setName("content.componentList");
        AppTheme.styleList(componentList);
        componentList.setFixedCellHeight(38);
        componentList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        componentList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int index = componentList.getSelectedIndex();
                if (index >= 0 && currentComponents != null && index < currentComponents.size()) {
                    ChapterComponent selected = currentComponents.get(index);
                    selectedComponentId = selected.getComponentId();
                    if (selected.getType() == ComponentType.GLOSSARY) {
                        contentArea.setText("");
                        contentState.glossary();
                        statusLabel.setText("Open the Glossary tab to edit these words.");
                    } else {
                        contentArea.setText(selected.getContent() == null ? "" : selected.getContent());
                        contentState.select(index, currentComponents.size());
                        boolean hasContent = selected.getContent() != null && !selected.getContent().trim().isEmpty();
                        contentState.child(hasContent ? 0 : -1, hasContent ? 1 : 0);
                        statusLabel.setText("Select a component and edit its content.");
                    }
                    applyContentState();
                } else {
                    selectedComponentId = null;
                    contentArea.setText("");
                    contentState.clear();
                    applyContentState();
                }
            }
        });

        JScrollPane listScroll = new JScrollPane(componentList);
        AppTheme.styleScrollPane(listScroll);
        listScroll.setPreferredSize(new java.awt.Dimension(210, 0));

        contentArea = new JTextArea();
        contentArea.setName("content.editor");
        contentArea.setFont(AppTheme.FONT_RTL);
        contentArea.setForeground(AppTheme.TEXT_PRIMARY);
        contentArea.setBackground(AppTheme.BG_INPUT);
        contentArea.setCaretColor(AppTheme.ACCENT);
        contentArea.setLineWrap(true);
        contentArea.setWrapStyleWord(true);
        contentArea.setEnabled(false);
        contentArea.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JScrollPane contentScroll = new JScrollPane(contentArea);
        AppTheme.styleScrollPane(contentScroll);

        JPanel centerPanel = new JPanel(new BorderLayout(12, 0));
        centerPanel.setOpaque(false);
        centerPanel.setBorder(BorderFactory.createEmptyBorder(14, 16, 0, 16));

        JPanel listWrapper = new JPanel(new BorderLayout(0, 6));
        listWrapper.setOpaque(false);
        listWrapper.add(AppTheme.captionLabel("COMPONENTS"), BorderLayout.NORTH);
        listWrapper.add(listScroll, BorderLayout.CENTER);

        JPanel editorWrapper = new JPanel(new BorderLayout(0, 6));
        editorWrapper.setOpaque(false);
        editorWrapper.add(AppTheme.captionLabel("CONTENT"), BorderLayout.NORTH);
        editorWrapper.add(contentScroll, BorderLayout.CENTER);

        centerPanel.add(listWrapper,  BorderLayout.WEST);
        centerPanel.add(editorWrapper, BorderLayout.CENTER);
        mainPanel.add(centerPanel, BorderLayout.CENTER);

        
        statusLabel = new JLabel("Select a component to edit its content.");
        statusLabel.setName("content.status");
        statusLabel.setFont(AppTheme.FONT_SMALL);
        statusLabel.setForeground(AppTheme.TEXT_SECONDARY);

        saveButton   = AppTheme.primaryButton("Save Content");
        removeButton = AppTheme.dangerButton("Remove Content");
        saveButton.setName("content.save");
        removeButton.setName("content.remove");
        contentState.clear();
        applyContentState();

        saveButton.addActionListener(e -> {
            if (remote != null) {
                String id = selectedComponentId;
                String draft = contentArea.getText();
                if (id != null) saveRemoteContent(service -> service.saveContent(id, draft));
                return;
            }
            if (businessFacade != null && selectedComponentId != null) {
                ValidationResult result = businessFacade.saveContent(selectedComponentId, contentArea.getText());
                if (result.isValid()) {
                    pendingSaveMessage = "Content saved successfully.";
                } else {
                    statusLabel.setText(result.getMessage());
                }
            } else if (controller != null && selectedComponentId != null) {
                controller.saveContent(selectedComponentId, contentArea.getText());
            }
        });
        removeButton.addActionListener(e -> {
            if (selectedComponentId == null) return;
            String componentId = selectedComponentId;
            String name = getLabel(currentComponents.get(componentList.getSelectedIndex()).getType());
            String[] options = {"Remove Content", "Cancel"};
            int choice = JOptionPane.showOptionDialog(mainPanel, "Remove saved content from " + name + "?",
                    "Remove Content", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE,
                    null, options, options[1]);
            if (choice != 0 || !componentId.equals(selectedComponentId)) return;
            if (remote != null) {
                saveRemoteContent(service -> service.removeContent(componentId));
                return;
            }

            if (businessFacade != null) {
                ValidationResult result = businessFacade.removeContent(componentId);
                if (result.isValid()) {
                    pendingSaveMessage = "Content removed.";
                } else {
                    statusLabel.setText(result.getMessage());
                }
            } else if (controller != null) {
                controller.removeContent(componentId);
            }
        });

        JPanel footerButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footerButtons.setOpaque(false);
        footerButtons.add(removeButton);
        footerButtons.add(saveButton);

        JPanel footer = new JPanel(new BorderLayout(0, 8));
        footer.setBackground(AppTheme.BG_PAGE);
        footer.setBorder(BorderFactory.createEmptyBorder(10, 16, 14, 16));
        footer.add(statusLabel,    BorderLayout.NORTH);
        footer.add(footerButtons,  BorderLayout.SOUTH);
        mainPanel.add(footer, BorderLayout.SOUTH);

        if (!GraphicsEnvironment.isHeadless()) {
            frame = new JFrame("Manage Instructional Content - Persian Learning App");
            frame.setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
            frame.setSize(860, 580);
            frame.setLocationRelativeTo(null);
            frame.setContentPane(mainPanel);
        }
    }

    public void setBusinessFacade(IBusinessFacade businessFacade) {
        this.businessFacade = businessFacade;
    }

    /**
     * @deprecated Retained for backward compatibility with legacy tests.
     * In the unified 3-layered architecture, use {@link #setBusinessFacade(IBusinessFacade)}.
     */
    @Deprecated
    public void setController(ChapterContentController controller) {
        this.controller = controller;
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    void openInWorkspace(ChapterDTO chapter, Runnable onClose) {
        onWorkspaceClose = onClose;
        chooserRow.setVisible(false);
        openForChapter(chapter.getChapterId(), chapter.getTitle());
    }

    private boolean hasUnsavedChanges() {
        int index = componentList.getSelectedIndex();
        if (index < 0 || !contentArea.isEnabled()) return false;
        String saved = currentComponents.get(index).getContent();
        return !contentArea.getText().equals(saved == null ? "" : saved);
    }

    boolean switchWorkspaceChapter(ChapterDTO next) {
        if (hasUnsavedChanges() && !confirmDiscardChanges()) return false;
        openForChapter(next.getChapterId(), next.getTitle());
        return true;
    }

    protected boolean confirmDiscardChanges() {
        if (java.awt.GraphicsEnvironment.isHeadless()) return false;
        Object[] choices = {"Discard changes", "Cancel"};
        return JOptionPane.showOptionDialog(mainPanel, "Discard unsaved content changes?",
                "Unsaved changes", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE,
                null, choices, choices[1]) == 0;
    }

    void closeEditor() {
        if (onWorkspaceClose != null) {
            if (hasUnsavedChanges() && !confirmDiscardChanges()) return;
            pendingSaveMessage = null;
            loadVersion++;
            chapterId = null;
            chapterTitle = null;
            displayConfiguredComponents(Collections.emptyList());
            chapterLabel.setText("No chapter selected");
            statusLabel.setText("Select a chapter to edit its content.");
            chapterChooser.setSelectedIndex(-1);
            chooserRow.setVisible(true);
            Runnable close = onWorkspaceClose;
            onWorkspaceClose = null;
            close.run();
        } else {
            if (frame != null) frame.setVisible(false);
            if (onBack != null) onBack.run();
        }
    }

    public void showView() {
        if (frame != null && onWorkspaceClose == null) {
            if (mainPanel.getParent() != frame.getLayeredPane()) frame.setContentPane(mainPanel);
            frame.setVisible(true);
            frame.toFront();
        }
    }

    public void openForChapter(String id, String title) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Chapter ID is required.");
        }

        pendingSaveMessage = null;
        this.chapterId = id.trim();
        this.chapterTitle = title;

        String displayTitle;
        if (title == null || title.trim().isEmpty()) {
            displayTitle = "Chapter Content";
        } else {
            displayTitle = title;
        }
        chapterLabel.setText(displayTitle);

        displayConfiguredComponents(Collections.emptyList());
        statusLabel.setText("Loading components...");
        showView();
        if (remote == null && businessFacade == null && controller == null) {
            statusLabel.setText("Business facade is not connected.");
            return;
        }
        loadComponents(null);
    }

    public void displayConfiguredComponents(List<ChapterComponent> components) {
    	if (components == null) {
    	    this.currentComponents = Collections.emptyList();
    	} else {
    	    this.currentComponents = new ArrayList<>(components);
    	}
        listModel.clear();
        selectedComponentId = null;
        contentArea.setText("");
        contentState.clear();
        applyContentState();
     // list k message ko update karna hai
        for (ChapterComponent c : currentComponents) {
            String suffix = " (empty)";
            
            if (c.getContent() != null && !c.getContent().trim().isEmpty()) {
                suffix = " (done)";
            }
            
            String label = getLabel(c.getType()) + suffix;
            listModel.addElement(label);
        }

        // similarly , update status based on whether there are components or not
        if (currentComponents.isEmpty()) {
            statusLabel.setText("No components configured. Configure structure of chapter first.");
        } else {
            statusLabel.setText("Select a component to edit its content.");
        }
    }

    private void applyContentState() {
        contentArea.setEnabled(contentState.fieldsEnabled());
        saveButton.setEnabled(contentState.canEdit());
        removeButton.setEnabled(contentState.canRemoveChild());
    }

    public void displayMessage(String message) {
        statusLabel.setText(message);

        loadComponents(message);
    }

    private void saveRemoteContent(com.persianlearning.client.RemoteTaskRunner.Operation<ValidationResult> command) {
        String chapter = chapterId;
        remote.save(command, service -> service.getConfiguredComponentDTOs(chapter),
                rows -> displayConfiguredComponents(RemoteAdminSession.components(rows)), null, rows -> {
                    String id = selectedComponentId;
                    String draft = contentArea.getText();
                    displayConfiguredComponents(RemoteAdminSession.components(rows));
                    for (int i = 0; i < currentComponents.size(); i++) {
                        if (currentComponents.get(i).getComponentId().equals(id)) {
                            componentList.setSelectedIndex(i);
                            break;
                        }
                    }
                    contentArea.setText(draft);
                });
    }

    private void loadComponents(String message) {
        final int version = ++loadVersion;
        final String requestedId = chapterId;
        if (remote != null) {
            remote.read(service -> service.getConfiguredComponentDTOs(requestedId),
                    rows -> displayConfiguredComponents(RemoteAdminSession.components(rows)), statusLabel::setText);
            return;
        }
        if ((remote == null && businessFacade == null && controller == null) || chapterId == null) {
            return;
        }

        new SwingWorker<List<ChapterComponent>, Void>() {
            @Override
            protected List<ChapterComponent> doInBackground() {
                if (businessFacade != null) {
                    return businessFacade.getConfiguredComponents(requestedId);
                }
                return controller.loadConfiguredComponents(requestedId);
            }

            @Override
            protected void done() {
                if (version != loadVersion || !requestedId.equals(chapterId)) return;
                try {
                    displayConfiguredComponents(get());
                    if (message != null) statusLabel.setText(message);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    statusLabel.setText("Refresh was interrupted.");
                } catch (ExecutionException exception) {
                    statusLabel.setText(
                            message == null ? "Could not load chapter content." : message + " Refresh failed; reopen the chapter to reload it."
                    );
                }
            }
        }.execute();
    }

    public void setVisible(boolean visible) {
        if (frame != null) {
            frame.setVisible(visible);
            if (visible) {
                frame.toFront();
            }
        }
    }

    JPanel getContentPanel() {
        return mainPanel;
    }

    private static String getLabel(ComponentType type) {
        if (type == ComponentType.LEARNING_OBJECTIVES) 
        	return "Learning Objectives";
        if (type == ComponentType.PERSIAN_DIALOGUE) 
        	return "Persian Dialogue";
        if (type == ComponentType.PERSIAN_READING) 
        	return "Persian Reading";
        if (type == ComponentType.URDU_EXPLANATION) 
        	return "Urdu Explanation";
        if (type == ComponentType.GRAMMAR_NOTE) 
        	return "Grammar Note";
        if (type == ComponentType.EXAMPLES) 
        	return "Examples";
        if (type == ComponentType.GLOSSARY) 
        	return "Glossary";
        return type.name();
    }

    @Override
    public void update(Observable subject) {
        javax.swing.SwingUtilities.invokeLater(() -> {
            if (subject instanceof ChapterBO) {
                applyChapterNotice((ChapterBO) subject);
                return;
            }
            if (chapterId != null && businessFacade != null) {
                String message = pendingSaveMessage;
                pendingSaveMessage = null;
                loadComponents(message);
            }
        });
    }

    private void applyChapterNotice(ChapterBO source) {
        List<Chapter> chapters = source.currentChapters();
        String keep = chapterId;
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
            chapterTitle = match.getTitle();
            chapterLabel.setText(match.getTitle());
        } else if (keep != null) {
            chapterId = null;
            chapterTitle = null;
            pendingSaveMessage = null;
            loadVersion++;
            displayConfiguredComponents(Collections.emptyList());
            chapterLabel.setText("No chapter selected");
            contentState.clear();
            applyContentState();
            statusLabel.setText("The selected chapter was removed.");
        }
        suppressChapterChoice = false;
    }
}
