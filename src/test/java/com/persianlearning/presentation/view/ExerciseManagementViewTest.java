package com.persianlearning.presentation.view;

import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.model.ExerciseType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JCheckBox;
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
            return null;
        });
    }

    @Test
    void updatesLaunchersForEachSelectedChapter() throws Exception {
        onEdt(() -> {
            manager.openForChapter("chapter-1", "Chapter 1");
            assertTrue(button("openMcq").isEnabled());
            assertTrue(button("openTranslation").isEnabled());
            assertFalse(button("openMatching").isEnabled());
            assertFalse(button("openSentenceCompletion").isEnabled());
            button("openSentenceCompletion").doClick(0);
            assertNull(sentenceView.openedChapter);

            manager.openForChapter("chapter-2", "Chapter 2");
            assertFalse(button("openMcq").isEnabled());
            assertFalse(button("openTranslation").isEnabled());
            assertTrue(button("openMatching").isEnabled());
            assertTrue(button("openSentenceCompletion").isEnabled());
            button("openSentenceCompletion").doClick(0);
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
            assertFalse(button("openSentenceCompletion").isEnabled());

            facade.saveSucceeds = false;
            button("saveConfiguration").doClick(0);
            assertFalse(button("openSentenceCompletion").isEnabled());
            assertTrue(setting.isSelected());

            facade.saveSucceeds = true;
            button("saveConfiguration").doClick(0);
            assertTrue(button("openSentenceCompletion").isEnabled());

            setting.setSelected(false);
            assertTrue(button("openSentenceCompletion").isEnabled());
            button("saveConfiguration").doClick(0);
            assertFalse(button("openSentenceCompletion").isEnabled());
            assertTrue(button("openMcq").isEnabled());
            return null;
        });
    }

    @Test
    void clearsPreviousLaunchersWhenChapterConfigurationCannotLoad() throws Exception {
        onEdt(() -> {
            manager.openForChapter("chapter-2", "Chapter 2");
            assertTrue(button("openSentenceCompletion").isEnabled());

            facade.loadFails = true;
            manager.openForChapter("chapter-1", "Chapter 1");
            assertFalse(button("openSentenceCompletion").isEnabled());
            assertFalse(button("openMatching").isEnabled());
            return null;
        });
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
