package com.persianlearning.presentation.view;

import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.model.AlternativeCompletion;
import com.persianlearning.model.ExerciseType;
import com.persianlearning.model.SentenceCompletionQuestion;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static com.persianlearning.presentation.view.NavigationTestSupport.click;
import static com.persianlearning.presentation.view.NavigationTestSupport.named;
import static com.persianlearning.presentation.view.NavigationTestSupport.onEdt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SentenceCompletionViewReadTest {

    private static final String CHAPTER_ID = "chapter-1";
    private static final String CHAPTER_TITLE = "کھانا";
    private static final String PROMPT = "جملہ مکمل کریں";
    private static final String FIRST_SENTENCE = "من ___ می‌خورم.";
    private static final String SECOND_SENTENCE = "مریم ___ می‌نوشد.";

    private final ReadFacade facade = new ReadFacade();
    private SentenceCompletionView view;

    @BeforeEach
    void createViewOnEventThread() throws Exception {
        view = onEdt(() -> {
            SentenceCompletionView screen = new SentenceCompletionView();
            screen.setBusinessFacade(facade);
            return screen;
        });
    }

    @AfterEach
    void closeViewOnEventThread() throws Exception {
        facade.allowFirstDetail.countDown();
        onEdt(() -> {
            view.setVisible(false);
            return null;
        });
    }

    @Test
    void openingChapterShowsTheSavedListAndSelectedDetails() throws Exception {
        openChapter(CHAPTER_ID, CHAPTER_TITLE);
        await(() -> questions().getModel().getSize() == 2);

        onEdt(() -> {
            assertEquals("Chapter: " + CHAPTER_TITLE, component("chapter", JLabel.class).getText());
            QuestionDTO first = (QuestionDTO) questions().getModel().getElementAt(0);
            QuestionDTO second = (QuestionDTO) questions().getModel().getElementAt(1);
            assertEquals("first", first.getQuestionId());
            assertEquals("second", second.getQuestionId());
            questions().setSelectedIndex(0);
            return null;
        });
        await(() -> "نان".equals(component("modelAnswer", JTextArea.class).getText()));

        onEdt(() -> {
            assertEquals(PROMPT, component("prompt", JTextArea.class).getText());
            JTextArea sentence = component("sentence", JTextArea.class);
            assertEquals(FIRST_SENTENCE, sentence.getText());
            assertFalse(sentence.isEditable());
            assertFalse(sentence.getComponentOrientation().isLeftToRight());
            JList<?> answers = component("alternatives", JList.class);
            assertEquals(2, answers.getModel().getSize());
            assertEquals("برنج", answers.getModel().getElementAt(0));
            assertEquals("سیب", answers.getModel().getElementAt(1));
            return null;
        });
        assertFalse(facade.readOnEventThread);
    }

    @Test
    void reloadRecoversFromAListFailureAndDistinguishesAnEmptyChapter() throws Exception {
        facade.failList = true;
        openChapter(CHAPTER_ID, CHAPTER_TITLE);
        await(() -> status().startsWith("Could not load questions"));
        assertEquals(0, onEdt(() -> questions().getModel().getSize()).intValue());

        facade.failList = false;
        click(view.getContentPanel(), "sentenceCompletion.reload");
        await(() -> questions().getModel().getSize() == 2);

        openChapter("empty", "Empty chapter");
        await(() -> status().startsWith("No sentence-completion questions"));
        assertEquals(0, onEdt(() -> questions().getModel().getSize()).intValue());
    }

    @Test
    void missingOrFailedDetailsClearThePreviousQuestion() throws Exception {
        openChapter(CHAPTER_ID, CHAPTER_TITLE);
        await(() -> questions().getModel().getSize() == 2);
        select(0);
        await(() -> "نان".equals(component("modelAnswer", JTextArea.class).getText()));

        facade.secondMissing = true;
        select(1);
        await(() -> status().startsWith("This question is no longer available"));
        assertEquals("", onEdt(() -> component("modelAnswer", JTextArea.class).getText()));
        assertEquals(0, onEdt(() -> component("alternatives", JList.class).getModel().getSize()).intValue());

        facade.firstDetailFails = true;
        select(0);
        await(() -> status().startsWith("Could not load question details"));
        assertEquals("", onEdt(() -> component("sentence", JTextArea.class).getText()));
    }

    @Test
    void aSlowPreviousSelectionCannotReplaceTheCurrentDetails() throws Exception {
        facade.blockFirstDetail = true;
        openChapter(CHAPTER_ID, CHAPTER_TITLE);
        await(() -> questions().getModel().getSize() == 2);
        select(0);
        try {
            assertTrue(facade.firstDetailStarted.await(5, TimeUnit.SECONDS));
            select(1);
            await(() -> "آب".equals(component("modelAnswer", JTextArea.class).getText()));
        } finally {
            facade.allowFirstDetail.countDown();
        }

        assertTrue(facade.firstDetailReturned.await(5, TimeUnit.SECONDS));
        assertEquals(SECOND_SENTENCE, onEdt(() -> component("sentence", JTextArea.class).getText()));
        assertEquals(0, onEdt(() -> component("alternatives", JList.class).getModel().getSize()).intValue());
    }

    private void openChapter(String id, String title) throws Exception {
        onEdt(() -> {
            view.openForChapter(id, title);
            return null;
        });
    }

    private void select(int index) throws Exception {
        onEdt(() -> {
            questions().setSelectedIndex(index);
            return null;
        });
    }

    private JList<?> questions() {
        return component("questions", JList.class);
    }

    private String status() {
        return component("status", JLabel.class).getText();
    }

    private <T extends Component> T component(String name, Class<T> type) {
        return named(view.getContentPanel(), "sentenceCompletion." + name, type);
    }

    private void await(Callable<Boolean> condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(6);
        while (!onEdt(condition)) {
            if (System.nanoTime() >= deadline) {
                throw new AssertionError("Timed out waiting for the view. Status: " + onEdt(this::status));
            }
            Thread.sleep(10);
        }
    }

    private static class ReadFacade extends BusinessFacade {

        private final CountDownLatch firstDetailStarted = new CountDownLatch(1);
        private final CountDownLatch allowFirstDetail = new CountDownLatch(1);
        private final CountDownLatch firstDetailReturned = new CountDownLatch(1);
        private volatile boolean failList;
        private volatile boolean secondMissing;
        private volatile boolean firstDetailFails;
        private volatile boolean blockFirstDetail;
        private volatile boolean readOnEventThread;

        private ReadFacade() {
            super(null, null, null, null);
        }

        @Override
        public List<QuestionDTO> getSentenceCompletionQuestions(String chapterId) {
            recordRead();
            if (failList) {
                throw new DataAccessException("Could not load questions.", new SQLException("Test cause"));
            }
            if (!CHAPTER_ID.equals(chapterId)) {
                return Collections.emptyList();
            }
            QuestionDTO first = new QuestionDTO("first", chapterId, ExerciseType.SENTENCE_COMPLETION, PROMPT, 1);
            first.setIncompleteSentence(FIRST_SENTENCE);
            QuestionDTO second = new QuestionDTO("second", chapterId, ExerciseType.SENTENCE_COMPLETION, PROMPT, 4);
            second.setIncompleteSentence(SECOND_SENTENCE);
            return Arrays.asList(first, second);
        }

        @Override
        public SentenceCompletionQuestion getSentenceCompletionQuestion(String questionId) {
            recordRead();
            if ("first".equals(questionId)) {
                if (firstDetailFails) {
                    throw new DataAccessException("Could not load details.", new SQLException("Test cause"));
                }
                if (blockFirstDetail) {
                    firstDetailStarted.countDown();
                    waitForRelease();
                }
                SentenceCompletionQuestion first = new SentenceCompletionQuestion(questionId, CHAPTER_ID,
                        PROMPT, 1, FIRST_SENTENCE, "نان");
                first.setAlternatives(Arrays.asList(new AlternativeCompletion("alt-1", questionId, "برنج", 1),
                        new AlternativeCompletion("alt-2", questionId, "سیب", 2)));
                firstDetailReturned.countDown();
                return first;
            }
            if (secondMissing) {
                return null;
            }
            return new SentenceCompletionQuestion(questionId, CHAPTER_ID, PROMPT, 4, SECOND_SENTENCE, "آب");
        }

        private void recordRead() {
            if (SwingUtilities.isEventDispatchThread()) {
                readOnEventThread = true;
            }
        }

        private void waitForRelease() {
            // JDBC ki tarah cancellation ke baad bhi purana read chalne do.
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(6);
            boolean interrupted = false;
            try {
                while (true) {
                    try {
                        if (!allowFirstDetail.await(deadline - System.nanoTime(), TimeUnit.NANOSECONDS)) {
                            throw new AssertionError("Previous detail read was never released.");
                        }
                        return;
                    } catch (InterruptedException ignored) {
                        interrupted = true;
                    }
                }
            } finally {
                if (interrupted) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }
}
