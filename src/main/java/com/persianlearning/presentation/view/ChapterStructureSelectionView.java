package com.persianlearning.presentation.view;

import com.persianlearning.model.Chapter;
import com.persianlearning.presentation.controller.ChapterStructureSelectionController;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;

/** UC-02 selects existing chapters; chapter creation and editing remain in UC-01. */
public class ChapterStructureSelectionView {
    private final ChapterStructureView structureView;
    private final JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
    private final DefaultListModel<String> listModel = new DefaultListModel<>();
    private final JList<String> chapterList = new JList<>(listModel);
    private final JButton refreshButton = new JButton("Refresh");
    private final JButton configureButton = new JButton("Configure Structure");
    private final JLabel status = new JLabel("Open UC-02 to load existing chapters.");
    private final java.util.ArrayList<Chapter> chapters = new java.util.ArrayList<>();
    private ChapterStructureSelectionController controller;
    private JFrame frame;
    private boolean loading;

    public ChapterStructureSelectionView(ChapterStructureView structureView) {
        this.structureView = Objects.requireNonNull(structureView, "structureView");
        mainPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        JLabel heading = new JLabel("Select a chapter to configure its structure");
        heading.setFont(new Font("SansSerif", Font.BOLD, 16));
        mainPanel.add(heading, BorderLayout.NORTH);

        chapterList.setName("selection.list");
        chapterList.setFont(new Font("SansSerif", Font.PLAIN, 14));
        chapterList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        chapterList.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) { updateActions(); }
        });
        mainPanel.add(new JScrollPane(chapterList), BorderLayout.CENTER);

        status.setName("selection.status");
        refreshButton.setName("selection.refresh");
        configureButton.setName("selection.configure");
        JButton closeButton = new JButton("Close");
        closeButton.setName("selection.close");
        refreshButton.addActionListener(event -> refreshChapters());
        configureButton.addActionListener(event -> openSelectedChapter());
        closeButton.addActionListener(event -> setVisible(false));

        JPanel footer = new JPanel(new BorderLayout(5, 5));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        actions.add(refreshButton);
        actions.add(configureButton);
        actions.add(closeButton);
        footer.add(status, BorderLayout.NORTH);
        footer.add(actions, BorderLayout.SOUTH);
        mainPanel.add(footer, BorderLayout.SOUTH);
        if (!GraphicsEnvironment.isHeadless()) {
            frame = new JFrame("Configure Chapter Structure - Select Chapter (UC-02)");
            frame.setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
            frame.setSize(640, 450);
            frame.setMinimumSize(new java.awt.Dimension(600, 350));
            frame.setLocationRelativeTo(null);
            frame.setContentPane(mainPanel);
        }
        updateActions();
    }

    public void setController(ChapterStructureSelectionController controller) {
        this.controller = Objects.requireNonNull(controller, "controller");
        updateActions();
    }

    public void openForSelection() {
        setVisible(true);
        refreshChapters();
    }

    private void refreshChapters() {
        if (loading || controller == null) { return; }
        loading = true;
        chapterList.clearSelection();
        listModel.clear();
        chapters.clear();
        status.setText("Loading chapters...");
        updateActions();
        final ChapterStructureSelectionController activeController = controller;
        new SwingWorker<List<Chapter>, Void>() {
            @Override protected List<Chapter> doInBackground() {
                return activeController.loadChapters();
            }

            @Override protected void done() {
                try {
                    for (Chapter chapter : get()) {
                        // Snapshot identity/title so UC-01 edits cannot change a loaded selection.
                        chapters.add(new Chapter(chapter.getChapterId(), chapter.getTitle()));
                        listModel.addElement(chapter.getTitle());
                    }
                    status.setText(chapters.isEmpty()
                            ? "No chapters found. Create a chapter in Manage Chapters (UC-01)."
                            : "Select an existing chapter, then choose Configure Structure.");
                } catch (InterruptedException failure) {
                    Thread.currentThread().interrupt();
                    showLoadFailure();
                } catch (ExecutionException | RuntimeException failure) {
                    showLoadFailure();
                } finally {
                    loading = false;
                    updateActions();
                }
            }
        }.execute();
    }

    private void showLoadFailure() {
        chapterList.clearSelection();
        chapters.clear();
        listModel.clear();
        status.setText("Could not load chapters. Choose Refresh to try again.");
    }

    private void updateActions() {
        chapterList.setEnabled(!loading);
        refreshButton.setEnabled(controller != null && !loading);
        int index = chapterList.getSelectedIndex();
        configureButton.setEnabled(!loading && index >= 0 && index < chapters.size());
    }

    private void openSelectedChapter() {
        int index = chapterList.getSelectedIndex();
        if (!loading && index >= 0 && index < chapters.size()) {
            Chapter chapter = chapters.get(index);
            structureView.openForChapter(chapter.getChapterId(), chapter.getTitle());
        }
    }

    public void setVisible(boolean visible) {
        if (frame != null) {
            frame.setVisible(visible);
            if (visible) { frame.toFront(); }
        }
    }

    JPanel getSelectionPanel() {
        return mainPanel;
    }
}
