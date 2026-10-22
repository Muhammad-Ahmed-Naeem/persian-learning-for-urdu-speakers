package com.persianlearning.presentation.view;

import com.persianlearning.model.ChapterComponent;
import com.persianlearning.model.ComponentType;
import com.persianlearning.presentation.controller.ChapterContentController;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ChapterContentView {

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

    private List<ChapterComponent> currentComponents;
    private String selectedComponentId;
    private String chapterId;
    private String chapterTitle;

    public ChapterContentView() {
        initUI();
    }

    private void initUI() {
        mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        chapterLabel = new JLabel("No chapter selected");
        chapterLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        mainPanel.add(chapterLabel, BorderLayout.NORTH);

        // Left — component list
        listModel = new DefaultListModel<>();
        componentList = new JList<>(listModel);
        componentList.setName("content.componentList");
        componentList.setFont(new Font("SansSerif", Font.PLAIN, 13));
        componentList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        componentList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int index = componentList.getSelectedIndex();
                if (index >= 0 && currentComponents != null && index < currentComponents.size()) {
                    ChapterComponent selected = currentComponents.get(index);
                    selectedComponentId = selected.getComponentId();
                    if (selected.getType() == ComponentType.GLOSSARY) {
                        contentArea.setText("");
                        contentArea.setEnabled(false);
                        saveButton.setEnabled(false);
                        removeButton.setEnabled(false);
                        statusLabel.setText("Glossary content is managed in UC-04.");
                    } else {
                        contentArea.setEnabled(true);
                        if (selected.getContent() == null) {
                            contentArea.setText("");
                        } else {
                            contentArea.setText(selected.getContent());
                        }
                        saveButton.setEnabled(true);
                        removeButton.setEnabled(
                            selected.getContent() != null
                            && !selected.getContent().trim().isEmpty());
                        statusLabel.setText("Select a component and edit its content.");
                    }
                } else {
                    selectedComponentId = null;
                    contentArea.setText("");
                    contentArea.setEnabled(false);
                    saveButton.setEnabled(false);
                    removeButton.setEnabled(false);
                }
            }
        });

        JScrollPane listScroll = new JScrollPane(componentList);
        listScroll.setPreferredSize(new java.awt.Dimension(200, 0));

        // Right — content editor
        contentArea = new JTextArea();
        contentArea.setName("content.editor");
        contentArea.setFont(new Font("SansSerif", Font.PLAIN, 13));
        contentArea.setLineWrap(true);
        contentArea.setWrapStyleWord(true);
        contentArea.setEnabled(false);
        JScrollPane contentScroll = new JScrollPane(contentArea);

        JPanel centerPanel = new JPanel(new BorderLayout(10, 0));
        centerPanel.add(listScroll, BorderLayout.WEST);
        centerPanel.add(contentScroll, BorderLayout.CENTER);
        mainPanel.add(centerPanel, BorderLayout.CENTER);

        // Bottom — status and buttons
        statusLabel = new JLabel("Select a component to edit its content.");
        statusLabel.setName("content.status");

        saveButton = new JButton("Save Content");
        saveButton.setName("content.save");
        saveButton.setEnabled(false);

        removeButton = new JButton("Remove Content");
        removeButton.setName("content.remove");
        removeButton.setEnabled(false);

        closeButton = new JButton("Close");
        closeButton.setName("content.close");

        saveButton.addActionListener(e -> {
            if (controller != null && selectedComponentId != null) {
                String content = contentArea.getText();
                controller.saveContent(selectedComponentId, content);
            }
        });

        removeButton.addActionListener(e -> {
            if (controller != null && selectedComponentId != null) {
                int choice = JOptionPane.showConfirmDialog(frame,
                    "Remove content for this component?",
                    "Confirm Remove", JOptionPane.YES_NO_OPTION);
                if (choice == JOptionPane.YES_OPTION) {
                    controller.removeContent(selectedComponentId);
                }
            }
        });

        closeButton.addActionListener(e -> {
            if (frame != null) {
                frame.setVisible(false);
            }
        });

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttonPanel.add(removeButton);
        buttonPanel.add(saveButton);
        buttonPanel.add(closeButton);

        JPanel footer = new JPanel(new BorderLayout(0, 5));
        footer.add(statusLabel, BorderLayout.NORTH);
        footer.add(buttonPanel, BorderLayout.SOUTH);
        mainPanel.add(footer, BorderLayout.SOUTH);

        if (!GraphicsEnvironment.isHeadless()) {
            frame = new JFrame("Manage Instructional Content  Persian Learning App");
            frame.setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
            frame.setSize(750, 500);
            frame.setLocationRelativeTo(null);
            frame.setContentPane(mainPanel);
        }
    }

    public void setController(ChapterContentController controller) {
        this.controller = controller;
    }

    public void openForChapter(String id, String title) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Chapter ID is required.");
        }

        this.chapterId = id.trim();
        this.chapterTitle = title;

        String displayTitle;
        if (title == null || title.trim().isEmpty()) {
            displayTitle = "Chapter Content";
        } else {
            displayTitle = title;
        }
        chapterLabel.setText(displayTitle);

        contentArea.setText("");
        contentArea.setEnabled(false);
        selectedComponentId = null;
        saveButton.setEnabled(false);
        removeButton.setEnabled(false);
        statusLabel.setText("Loading components...");

        if (frame != null) {
            frame.setVisible(true);
            frame.toFront();
        }

        if (controller == null) {
            statusLabel.setText("Content controller is not connected.");
            return;
        }

        new SwingWorker<List<ChapterComponent>, Void>() {
            @Override
            protected List<ChapterComponent> doInBackground() {
                return controller.loadConfiguredComponents(chapterId);
            }

            @Override
            protected void done() {
                try {
                    displayConfiguredComponents(get());
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    displayMessage("Loading content was interrupted.");
                } catch (ExecutionException exception) {
                    displayMessage("Could not load chapter content.");
                }
            }
        }.execute();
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
        contentArea.setEnabled(false);
        saveButton.setEnabled(false);
        removeButton.setEnabled(false);
     // list k message ko update karna hai
        for (ChapterComponent c : currentComponents) {
            String suffix = " (empty)";
            
            if (c.getContent() != null && !c.getContent().trim().isEmpty()) {
                suffix = " ✓";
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

    public void displayMessage(String message) {
        statusLabel.setText(message);

        if (controller == null || chapterId == null) {
            return;
        }

        new SwingWorker<List<ChapterComponent>, Void>() {
            @Override
            protected List<ChapterComponent> doInBackground() {
                return controller.loadConfiguredComponents(chapterId);
            }

            @Override
            protected void done() {
                try {
                    displayConfiguredComponents(get());
                    statusLabel.setText(message);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    statusLabel.setText("Refresh was interrupted.");
                } catch (ExecutionException exception) {
                    statusLabel.setText(
                            message + " Refresh failed; reopen the chapter to reload it."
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
}