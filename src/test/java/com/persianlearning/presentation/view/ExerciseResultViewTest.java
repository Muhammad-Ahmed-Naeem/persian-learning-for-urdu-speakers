package com.persianlearning.presentation.view;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import com.persianlearning.business.bo.ExerciseResultBO;
import com.persianlearning.business.exception.IncompleteResultException;
import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.QuestionResultDTO;
import com.persianlearning.dto.QuestionStatus;
import org.junit.jupiter.api.Test;

import static com.persianlearning.presentation.view.NavigationTestSupport.onEdt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExerciseResultViewTest {

    @Test
    void showsRoundedOverallScoreAndCorrectiveFeedbackRows() throws Exception {
        // Arrange
        ExerciseResultView view = onEdt(ExerciseResultView::new);
        ExerciseResultDTO result = sampleResult();

        // Act
        onEdt(() -> {
            view.displayResult(result);
            return null;
        });

        // Assert
        assertEquals("43.9%", onEdt(() -> view.getOverallScoreLabel().getText()));
        assertEquals("کل سوالات: ۴ | حل شدہ: ۳ | غیر حل شدہ: ۱", onEdt(() -> view.getSummaryLabel().getText()));
        assertEquals("سبق اول", onEdt(() -> view.getChapterTitle()));
        assertEquals(4, onEdt(() -> view.getResultsModel().getRowCount()));
        assertEquals("آب", onEdt(() -> view.getResultsModel().getValueAt(0, 3)));
        assertEquals("آب", onEdt(() -> view.getResultsModel().getValueAt(0, 4)));
        assertEquals("درست", onEdt(() -> view.getResultsModel().getValueAt(0, 6)));
        assertEquals("غلط", onEdt(() -> view.getResultsModel().getValueAt(1, 6)));
        assertEquals("غیر حل شدہ", onEdt(() -> view.getResultsModel().getValueAt(2, 6)));
        assertEquals("جواب نہیں دیا گیا", onEdt(() -> view.getResultsModel().getValueAt(2, 3)));
        assertEquals("متنی مشابہت (BLEU): 75.5", onEdt(() -> view.getResultsModel().getValueAt(3, 7)));
        assertEquals(43.875, result.getOverallScore());
    }

    @Test
    void missingResultLeavesTheTableEmptyAndExplainsWhatToDo() throws Exception {
        // Arrange
        ExerciseResultBO results = new ExerciseResultBO(null);
        ExerciseResultView view = viewFor(results);

        // Act
        onEdt(() -> {
            view.showLatestResult();
            return null;
        });

        // Assert
        assertEquals(0, onEdt(() -> view.getResultsModel().getRowCount()));
        assertTrue(onEdt(() -> view.getSummaryLabel().getText().contains("Submit the exercise")));
        assertNull(results.getLatestResult());
    }

    @Test
    void inconsistentResultIsNotShownAsComplete() throws Exception {
        // Arrange
        ExerciseResultView view = onEdt(ExerciseResultView::new);
        ExerciseResultDTO broken = sampleResult();
        broken.setUnansweredCount(0);

        // Act
        IncompleteResultException error = assertThrows(IncompleteResultException.class,
                () -> view.displayResult(broken));

        // Assert
        assertEquals(0, onEdt(() -> view.getResultsModel().getRowCount()));
        assertTrue(error.getMessage().contains("Submit the exercise again"));
    }

    @Test
    void returnButtonClearsTheResultAndCallsTheChapterNavigation() throws Exception {
        // Arrange
        ExerciseResultBO results = new ExerciseResultBO(null);
        results.setResult(sampleResult());
        ExerciseResultView view = viewFor(results);
        AtomicInteger returns = new AtomicInteger();
        onEdt(() -> {
            view.setOnReturnToChapter(returns::incrementAndGet);
            view.displayResult(results.getLatestResult());
            return null;
        });

        // Act
        onEdt(() -> {
            view.getReturnButton().doClick();
            return null;
        });

        // Assert
        assertNull(results.getLatestResult());
        assertEquals(1, returns.get());
    }

    @Test
    void selectedFeedbackWrapsLongAnswersAndLabelsSkippedSimilarityQuestions() throws Exception {
        ExerciseResultDTO result = sampleResult();
        String longAnswer = String.join(" ", java.util.Collections.nCopies(80, "من فارسی می‌آموزم."));
        result.getQuestionResults().get(3).setLearnerAnswer(longAnswer);
        onEdt(() -> {
            ExerciseResultView view = new ExerciseResultView();
            view.displayResult(result);
            view.getResultsTable().setRowSelectionInterval(3, 3);
            assertEquals(longAnswer, view.getLearnerAnswerArea().getText());
            assertTrue(view.getLearnerAnswerArea().getWrapStyleWord());
            assertTrue(view.getLearnerAnswerArea().getLineWrap());
            assertEquals(0, view.getLearnerAnswerArea().getCaretPosition());
            view.getResultsTable().setRowSelectionInterval(2, 2);
            assertEquals("جواب نہیں دیا گیا", view.getLearnerAnswerArea().getText());
            assertEquals("صبح بخیر", view.getModelAnswerArea().getText());
            assertTrue(view.getDetailScoreLabel().getText().contains("(Levenshtein): 0.0"));
            result.getQuestionResults().get(2).setExerciseType(ExerciseType.TRANSLATION);
            view.displayResult(result);
            assertEquals(2, view.getResultsTable().getSelectedRow());
            assertTrue(view.getDetailScoreLabel().getText().contains("(BLEU): 0.0"));
            return null;
        });
    }

    private static ExerciseResultView viewFor(ExerciseResultBO results) throws Exception {
        BusinessFacade facade = new BusinessFacade(null, null, null, null, null, null, null,
                null, null, null, null, null, results);
        return onEdt(() -> {
            ExerciseResultView view = new ExerciseResultView();
            view.setBusinessFacade(facade);
            return view;
        });
    }

    private static ExerciseResultDTO sampleResult() {
        List<QuestionResultDTO> questions = Arrays.asList(
                new QuestionResultDTO("q1", ExerciseType.MULTIPLE_CHOICE, "Pick the correct word", 1,
                        "آب", "آب", 100.0, QuestionStatus.CORRECT, null),
                new QuestionResultDTO("q2", ExerciseType.SENTENCE_COMPLETION, "Complete the sentence", 2,
                        "نان", "آب", 0.0, QuestionStatus.INCORRECT, null),
                new QuestionResultDTO("q3", ExerciseType.PERSIAN_TYPING, "Type the model phrase", 3,
                        "", "صبح بخیر", 0.0, QuestionStatus.UNANSWERED, null),
                new QuestionResultDTO("q4", ExerciseType.TRANSLATION, "Translate to Urdu", 4,
                        "میں اسکول جاتا ہوں", "میں اسکول جاتا ہوں", 75.5, QuestionStatus.SIMILARITY_BASED, "BLEU"));
        return new ExerciseResultDTO("chapter-1", "سبق اول", 43.875, 4, 3, 1, questions);
    }
}
