package com.persianlearning.presentation.view;

import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.model.ExerciseType;
import com.persianlearning.model.SentenceCompletionQuestion;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static com.persianlearning.presentation.view.NavigationTestSupport.click;
import static com.persianlearning.presentation.view.NavigationTestSupport.named;
import static com.persianlearning.presentation.view.NavigationTestSupport.onEdt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SentenceCompletionViewOrderTest {

    private static final String CHAPTER = "chapter-1";
    private static final String FIRST = "first";
    private static final String SECOND = "second";
    private static final String PROMPT = "جملہ مکمل کریں";
    private static final String SENTENCE = "من ___ می‌خورم.";

    private final OrderFacade facade = new OrderFacade();
    private SentenceCompletionView view;

    @BeforeEach
    void openChapter() throws Exception {
        view = onEdt(() -> {
            SentenceCompletionView screen = new SentenceCompletionView();
            screen.setBusinessFacade(facade);
            screen.openForChapter(CHAPTER, "کھانا");
            return screen;
        });
        await(() -> questions().getModel().getSize() == 2);
    }

    @AfterEach
    void closeView() throws Exception {
        facade.releaseMove.countDown();
        onEdt(() -> {
            view.setVisible(false);
            return null;
        });
    }

    @Test
    void movesQuestionBothWaysAndRestoresItsSelectionAfterReload() throws Exception {
        assertFalse(onEdt(() -> button("moveUp").isEnabled()));
        assertFalse(onEdt(() -> button("moveDown").isEnabled()));

        selectFirstQuestion();
        assertFalse(onEdt(() -> button("moveUp").isEnabled()));
        press("moveUp");
        assertEquals(0, facade.moves.get());

        press("moveDown");
        await(() -> selectedIndexWithAction(1, "moveUp"));
        assertEquals(Arrays.asList(SECOND, FIRST), onEdt(this::questionIds));
        assertEquals("Question order saved.", onEdt(this::status));
        assertFalse(onEdt(() -> button("moveDown").isEnabled()));
        assertEquals(CHAPTER, facade.chapter);
        assertEquals(FIRST, facade.question);
        assertEquals(1, facade.direction);
        assertFalse(facade.movedOnEventThread);

        press("moveUp");
        await(() -> selectedIndexWithAction(0, "moveDown"));
        assertEquals(Arrays.asList(FIRST, SECOND), onEdt(this::questionIds));
        assertEquals(-1, facade.direction);
        assertEquals(3, facade.listReads.get());
    }

    @Test
    void failedMoveKeepsPreviousOrderAndShowsTheBusinessMessage() throws Exception {
        facade.moveResult = ValidationResult.error("order", "Select Reload to check the list.");
        selectFirstQuestion();

        press("moveDown");
        await(() -> status().equals("Select Reload to check the list."));

        assertEquals(Arrays.asList(FIRST, SECOND), onEdt(this::questionIds));
        assertEquals(0, onEdt(() -> questions().getSelectedIndex()).intValue());
        assertEquals(1, facade.listReads.get());
    }

    @Test
    void successfulMoveStillReportsSuccessWhenReloadFails() throws Exception {
        facade.failReload = true;
        selectFirstQuestion();

        press("moveDown");
        await(() -> status().equals("Question order saved. Select Reload to refresh the list."));

        assertEquals(1, facade.moves.get());
        assertEquals(2, facade.listReads.get());
    }

    @Test
    void disablesOtherChangesUntilTheMoveFinishes() throws Exception {
        facade.blockMove = true;
        selectFirstQuestion();
        press("moveDown");
        try {
            assertTrue(facade.moveStarted.await(5, TimeUnit.SECONDS));
            assertFalse(onEdt(() -> button("moveDown").isEnabled()));
            assertFalse(onEdt(() -> button("delete").isEnabled()));
            assertFalse(onEdt(() -> button("reload").isEnabled()));
            press("moveDown");
            assertEquals(1, facade.moves.get());
        } finally {
            facade.releaseMove.countDown();
        }
        await(() -> selectedIndexWithAction(1, "moveUp"));
    }

    private void selectFirstQuestion() throws Exception {
        onEdt(() -> {
            questions().setSelectedIndex(0);
            return null;
        });
        await(() -> button("moveDown").isEnabled());
    }

    private boolean selectedIndexWithAction(int index, String action) {
        return questions().getSelectedIndex() == index && button(action).isEnabled();
    }

    private List<String> questionIds() {
        return Arrays.asList(((QuestionDTO) questions().getModel().getElementAt(0)).getQuestionId(),
                ((QuestionDTO) questions().getModel().getElementAt(1)).getQuestionId());
    }

    private void press(String name) throws Exception {
        click(view.getContentPanel(), "sentenceCompletion." + name);
    }

    private JButton button(String name) {
        return component(name, JButton.class);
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

    private static class OrderFacade extends BusinessFacade {
        private final AtomicInteger listReads = new AtomicInteger();
        private final AtomicInteger moves = new AtomicInteger();
        private final CountDownLatch moveStarted = new CountDownLatch(1);
        private final CountDownLatch releaseMove = new CountDownLatch(1);
        private volatile boolean swapped;
        private volatile boolean failReload;
        private volatile boolean blockMove;
        private volatile boolean movedOnEventThread;
        private volatile String chapter;
        private volatile String question;
        private volatile int direction;
        private volatile ValidationResult moveResult = ValidationResult.ok();

        private OrderFacade() {
            super(null, null, null, null);
        }

        @Override
        public List<QuestionDTO> getSentenceCompletionQuestions(String chapterId) {
            listReads.incrementAndGet();
            if (failReload && swapped) {
                throw new DataAccessException("Could not load questions.", new SQLException("Test cause"));
            }
            if (swapped) {
                return Arrays.asList(row(SECOND, 1), row(FIRST, 4));
            }
            return Arrays.asList(row(FIRST, 1), row(SECOND, 4));
        }

        @Override
        public SentenceCompletionQuestion getSentenceCompletionQuestion(String questionId) {
            return new SentenceCompletionQuestion(questionId, CHAPTER, PROMPT, 1, SENTENCE, "نان");
        }

        @Override
        public ValidationResult moveSentenceCompletionQuestion(String chapterId, String questionId, int offset) {
            movedOnEventThread = SwingUtilities.isEventDispatchThread();
            chapter = chapterId;
            question = questionId;
            direction = offset;
            moves.incrementAndGet();
            moveStarted.countDown();
            if (blockMove) {
                try {
                    if (!releaseMove.await(5, TimeUnit.SECONDS)) {
                        throw new AssertionError("The test did not release the move.");
                    }
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError(interrupted);
                }
            }
            if (moveResult.isValid()) {
                swapped = offset == 1;
            }
            return moveResult;
        }

        private QuestionDTO row(String id, int position) {
            QuestionDTO row = new QuestionDTO(id, CHAPTER, ExerciseType.SENTENCE_COMPLETION, PROMPT, position);
            row.setIncompleteSentence(SENTENCE);
            return row;
        }
    }
}
