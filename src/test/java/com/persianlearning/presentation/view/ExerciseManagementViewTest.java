package com.persianlearning.presentation.view;

import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dto.ExerciseType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JTabbedPane;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.persianlearning.presentation.view.NavigationTestSupport.named;
import static com.persianlearning.presentation.view.NavigationTestSupport.onEdt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExerciseManagementViewTest {

    private final ConfigurationStub facade = new ConfigurationStub();
    private ExerciseManagementView manager;
    private SentenceCompletionViewStub sentenceView;

    @BeforeEach
    void buildView() throws Exception {
        onEdt(() -> {
            manager = new ExerciseManagementView();
            manager.setBusinessFacade(facade);
            sentenceView = new SentenceCompletionViewStub();
            manager.setSentenceCompletionView(sentenceView);
            manager.setMcqView(new McqView());
            manager.setVocabularyMatchingView(new VocabularyMatchingView());
            manager.setTranslationView(new TranslationView());
            manager.setPersianTypingView(new PersianTypingView());
            return null;
        });
    }

    @Test
    void updatesLaunchersForEachSelectedChapter() throws Exception {
        onEdt(() -> {
            manager.openForChapter("chapter-1", "Chapter 1");
            assertTrue(sections(manager).isEnabledAt(ExerciseType.MULTIPLE_CHOICE.ordinal() + 1));
            assertTrue(sections(manager).isEnabledAt(ExerciseType.TRANSLATION.ordinal() + 1));
            assertFalse(sections(manager).isEnabledAt(ExerciseType.VOCABULARY_MATCHING.ordinal() + 1));
            assertFalse(sections(manager).isEnabledAt(ExerciseType.SENTENCE_COMPLETION.ordinal() + 1));
            assertNull(sentenceView.openedChapter);

            manager.openForChapter("chapter-2", "Chapter 2");
            assertFalse(sections(manager).isEnabledAt(ExerciseType.MULTIPLE_CHOICE.ordinal() + 1));
            assertFalse(sections(manager).isEnabledAt(ExerciseType.TRANSLATION.ordinal() + 1));
            assertTrue(sections(manager).isEnabledAt(ExerciseType.VOCABULARY_MATCHING.ordinal() + 1));
            assertTrue(sections(manager).isEnabledAt(ExerciseType.SENTENCE_COMPLETION.ordinal() + 1));
            sections(manager).setSelectedIndex(ExerciseType.SENTENCE_COMPLETION.ordinal() + 1);
            assertEquals("chapter-2", sentenceView.openedChapter);
            return null;
        });
    }

    @Test
    void changesLauncherOnlyAfterConfigurationSavesSuccessfully() throws Exception {
        onEdt(() -> {
            manager.openForChapter("chapter-1", "Chapter 1");
            JCheckBox setting = named(manager.getContentPanel(), "exercises.enableSentenceCompletion", JCheckBox.class);
            setting.setSelected(true);
            assertFalse(sections(manager).isEnabledAt(ExerciseType.SENTENCE_COMPLETION.ordinal() + 1));

            facade.saveSucceeds = false;
            button("saveConfiguration").doClick(0);
            assertFalse(sections(manager).isEnabledAt(ExerciseType.SENTENCE_COMPLETION.ordinal() + 1));
            assertTrue(setting.isSelected());

            facade.saveSucceeds = true;
            button("saveConfiguration").doClick(0);
            assertTrue(sections(manager).isEnabledAt(ExerciseType.SENTENCE_COMPLETION.ordinal() + 1));

            setting.setSelected(false);
            assertTrue(sections(manager).isEnabledAt(ExerciseType.SENTENCE_COMPLETION.ordinal() + 1));
            button("saveConfiguration").doClick(0);
            assertFalse(sections(manager).isEnabledAt(ExerciseType.SENTENCE_COMPLETION.ordinal() + 1));
            assertTrue(sections(manager).isEnabledAt(ExerciseType.MULTIPLE_CHOICE.ordinal() + 1));
            return null;
        });
    }

    @Test
    void clearsPreviousLaunchersWhenChapterConfigurationCannotLoad() throws Exception {
        onEdt(() -> {
            manager.openForChapter("chapter-2", "Chapter 2");
            assertTrue(sections(manager).isEnabledAt(ExerciseType.SENTENCE_COMPLETION.ordinal() + 1));

            facade.loadFails = true;
            manager.openForChapter("chapter-1", "Chapter 1");
            assertFalse(sections(manager).isEnabledAt(ExerciseType.SENTENCE_COMPLETION.ordinal() + 1));
            assertFalse(sections(manager).isEnabledAt(ExerciseType.VOCABULARY_MATCHING.ordinal() + 1));
            return null;
        });
    }

    @Test
    void workspaceReturnsFromQuestionEditorToSameChapterAndProtectsDraft() throws Exception {
        onEdt(() -> {
            ExerciseManagementView editor = new ExerciseManagementView() {
                @Override protected boolean confirmDiscardChanges() { return false; }
            };
            editor.setBusinessFacade(facade);
            editor.setSentenceCompletionView(sentenceView);
            ChapterView chapters = new ChapterView();
            AdminView dashboard = new AdminView();
            dashboard.setExerciseManagementView(editor);
            dashboard.setChapterView(chapters);
            chapters.displayChapterList(Arrays.asList(
                    new com.persianlearning.dto.ChapterDTO("chapter-1", "Same title"),
                    new com.persianlearning.dto.ChapterDTO("chapter-2", "Same title")));
            javax.swing.JPanel panel = chapters.getChapterPanel();
            javax.swing.JTabbedPane tabs = named(panel, "chapter.tabs", javax.swing.JTabbedPane.class);
            int exercises = tabs.indexOfTab("Exercises");
            assertFalse(tabs.isEnabledAt(exercises));
            dashboard.openChapterView();
            named(panel, "chapter.list", javax.swing.JList.class).setSelectedIndex(1);
            tabs.setSelectedIndex(exercises);
            javax.swing.JComboBox<?> chooser = named(panel, "exercises.chapterChooser", javax.swing.JComboBox.class);
            assertFalse(chooser.getParent().getParent().isVisible());
            sections(editor).setSelectedIndex(ExerciseType.SENTENCE_COMPLETION.ordinal() + 1);
            assertEquals("chapter-2", sentenceView.openedChapter);
            java.awt.Window workspace = javax.swing.SwingUtilities.getWindowAncestor(panel);
            assertTrue(javax.swing.SwingUtilities.isDescendingFrom(sentenceView.getContentPanel(), sections(editor).getSelectedComponent()));
            sections(editor).setSelectedIndex(0);
            if (workspace != null) assertTrue(workspace.isVisible());
            assertEquals(exercises, tabs.getSelectedIndex());
            JCheckBox setting = named(panel, "exercises.enableSentenceCompletion", JCheckBox.class);
            setting.setSelected(false);
            tabs.setSelectedIndex(0);
            assertEquals(exercises, tabs.getSelectedIndex());
            setting.setSelected(true);
            named(panel, "exercises.back", JButton.class).doClick(0);
            assertEquals(0, tabs.getSelectedIndex());
            assertEquals(1, named(panel, "chapter.list", javax.swing.JList.class).getSelectedIndex());
            chapters.setVisible(false);
            dashboard.openExerciseManagementView();
            assertTrue(chooser.getParent().isVisible());
            assertEquals(-1, chooser.getSelectedIndex());
            assertFalse(sections(editor).isEnabledAt(ExerciseType.SENTENCE_COMPLETION.ordinal() + 1));
            editor.setVisible(false);
            return null;
        });
    }

    @Test
    void switchingChaptersChecksDraftsAcrossOpenedTabsBeforeChangingSelection() throws Exception {
        onEdt(() -> {
            java.util.concurrent.atomic.AtomicInteger prompts = new java.util.concurrent.atomic.AtomicInteger();
            ExerciseManagementView editor = new ExerciseManagementView() {
                @Override protected boolean confirmDiscardChanges() { return prompts.incrementAndGet() % 2 == 0; }
            };
            editor.setBusinessFacade(facade);
            TranslationView translation = new TranslationView();
            editor.setTranslationView(translation);
            editor.setSentenceCompletionView(sentenceView);
            ChapterView chapters = new ChapterView();
            chapters.setExerciseEditor(editor);
            chapters.displayChapterList(Arrays.asList(
                    new com.persianlearning.dto.ChapterDTO("chapter-1", "Same title"),
                    new com.persianlearning.dto.ChapterDTO("chapter-2", "Same title")));
            javax.swing.JPanel panel = chapters.getChapterPanel();
            javax.swing.JList<?> list = named(panel, "chapter.list", javax.swing.JList.class);
            list.setSelectedIndex(0);
            JTabbedPane outer = named(panel, "chapter.tabs", JTabbedPane.class);
            outer.setSelectedIndex(outer.indexOfTab("Exercises"));
            assertTrue(list.isEnabled() && list.isVisible());
            JTabbedPane inner = sections(editor);
            int tab = ExerciseType.TRANSLATION.ordinal() + 1;
            inner.setSelectedIndex(tab);
            translation.getNewAltField().setText("Pending alternative");
            list.setSelectedIndex(1);
            assertEquals(0, list.getSelectedIndex());
            assertEquals(tab, inner.getSelectedIndex());
            assertEquals("Pending alternative", translation.getNewAltField().getText());
            inner.setSelectedIndex(0);
            list.setSelectedIndex(1);
            assertEquals(2, prompts.get());
            assertEquals(1, list.getSelectedIndex());
            assertFalse(inner.isEnabledAt(tab));

            inner.setSelectedIndex(ExerciseType.SENTENCE_COMPLETION.ordinal() + 1);
            JCheckBox setting = named(panel, "exercises.enableSentenceCompletion", JCheckBox.class);
            setting.setSelected(false);
            list.setSelectedIndex(0);
            assertEquals(1, list.getSelectedIndex());
            assertFalse(setting.isSelected());
            assertEquals(ExerciseType.SENTENCE_COMPLETION.ordinal() + 1, inner.getSelectedIndex());
            list.setSelectedIndex(0);
            assertEquals(4, prompts.get());
            assertEquals(0, inner.getSelectedIndex());
            inner.setSelectedIndex(tab);
            assertEquals("", translation.getNewAltField().getText());
            return null;
        });
    }

    @Test
    void settingsDraftSurvivesFailedReadAndExplicitRetry() throws Exception {
        onEdt(() -> {
            manager.openForChapter("chapter-1", "Chapter 1");
            JCheckBox completion = named(manager.getContentPanel(), "exercises.enableSentenceCompletion", JCheckBox.class);
            completion.doClick(0);
            facade.loadFails = true;
            manager.openForChapter("chapter-1", "Chapter 1");
            assertTrue(completion.isSelected());
            assertFalse(button("saveConfiguration").isEnabled());
            assertTrue(named(manager.getContentPanel(), "exercises.configurationStatus", javax.swing.JLabel.class)
                    .getText().contains("out of date"));
            facade.loadFails = false;
            button("retryConfiguration").doClick(0);
            assertTrue(completion.isSelected());
            assertFalse(sections(manager).isEnabledAt(ExerciseType.SENTENCE_COMPLETION.ordinal() + 1));
            button("saveConfiguration").doClick(0);
            assertTrue(sections(manager).isEnabledAt(ExerciseType.SENTENCE_COMPLETION.ordinal() + 1));
            return null;
        });
    }

    private JTabbedPane sections(ExerciseManagementView view) {
        return named(view.getContentPanel(), "exercises.tabs", JTabbedPane.class);
    }

    private JButton button(String name) {
        return named(manager.getContentPanel(), "exercises." + name, JButton.class);
    }

    private static class ConfigurationStub extends BusinessFacade {
        private boolean saveSucceeds = true;
        private boolean loadFails;

        ConfigurationStub() {
            super(null, null, null, null);
        }

        @Override
        public List<ExerciseType> getConfiguredExerciseTypes(String chapterId) {
            if (loadFails) {
                throw new IllegalStateException("Test configuration read failure");
            }
            if ("chapter-1".equals(chapterId)) {
                return Arrays.asList(ExerciseType.MULTIPLE_CHOICE, ExerciseType.TRANSLATION);
            }
            if ("chapter-2".equals(chapterId)) {
                return Arrays.asList(ExerciseType.VOCABULARY_MATCHING, ExerciseType.SENTENCE_COMPLETION);
            }
            return Collections.emptyList();
        }

        @Override
        public ValidationResult saveConfiguredExerciseTypes(String chapterId, List<ExerciseType> types) {
            if (saveSucceeds) {
                return ValidationResult.ok();
            }
            return ValidationResult.error("general", "Test save failure");
        }
    }

    private static class SentenceCompletionViewStub extends SentenceCompletionView {
        private String openedChapter;

        @Override
        public void openForChapter(String chapterId, String chapterTitle) {
            openedChapter = chapterId;
        }
    }
}
