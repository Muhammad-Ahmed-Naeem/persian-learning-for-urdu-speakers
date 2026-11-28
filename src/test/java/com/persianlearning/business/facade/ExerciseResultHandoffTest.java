package com.persianlearning.business.facade;

import java.util.Arrays;
import java.util.List;

import com.persianlearning.business.bo.ExerciseAttemptBO;
import com.persianlearning.business.bo.ExerciseResultBO;
import com.persianlearning.business.exception.EvaluationException;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.QuestionResultDTO;
import com.persianlearning.dto.QuestionStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ExerciseResultHandoffTest {

    @Test
    void publishesTheCompletedResultForUc12AndClearsItOnRequest() {
        ExerciseResultDTO completedResult = sampleResult();
        IBusinessFacade facade = facadeFor(new CompletedAttempt(completedResult));

        assertNull(facade.getLatestExerciseResult());
        assertSame(completedResult, facade.confirmAndSubmitExercise());
        assertSame(completedResult, facade.getLatestExerciseResult());

        facade.clearExerciseResult();
        assertNull(facade.getLatestExerciseResult());
    }

    @Test
    void evaluationFailureLeavesNoCompletedResult() {
        IBusinessFacade facade = facadeFor(new ExerciseAttemptBO(null, null) {
            @Override
            public ExerciseResultDTO confirmAndSubmit() {
                throw new EvaluationException("Could not evaluate this attempt.");
            }
        });

        assertThrows(EvaluationException.class, facade::confirmAndSubmitExercise);
        assertNull(facade.getLatestExerciseResult());
    }

    @Test
    void preservesUnroundedScoresAndFeedbackStatusesForUc12() {
        IBusinessFacade facade = facadeFor(new CompletedAttempt(sampleResult()));
        facade.confirmAndSubmitExercise();

        ExerciseResultDTO result = facade.getLatestExerciseResult();
        assertEquals(43.875, result.getOverallScore());
        assertEquals(1, result.getUnansweredCount());
        List<QuestionResultDTO> questions = result.getQuestionResults();
        assertEquals(QuestionStatus.CORRECT, questions.get(0).getStatus());
        assertEquals(QuestionStatus.INCORRECT, questions.get(1).getStatus());
        assertEquals(QuestionStatus.UNANSWERED, questions.get(2).getStatus());
        QuestionResultDTO similarity = questions.get(3);
        assertEquals(QuestionStatus.SIMILARITY_BASED, similarity.getStatus());
        assertEquals("BLEU", similarity.getSimilarityType());
        assertEquals(75.5, similarity.getScore());
    }

    private static IBusinessFacade facadeFor(ExerciseAttemptBO attempt) {
        return new BusinessFacade(null, null, null, null, null, null, null, null, null,
                null, null, attempt, new ExerciseResultBO(null));
    }

    static ExerciseResultDTO sampleResult() {
        List<QuestionResultDTO> questions = Arrays.asList(
                new QuestionResultDTO("q1", ExerciseType.MULTIPLE_CHOICE, "Pick the correct word", 1,
                        "آب", "آب", 100.0, QuestionStatus.CORRECT, null),
                new QuestionResultDTO("q2", ExerciseType.SENTENCE_COMPLETION, "Complete the sentence", 2,
                        "نان", "آب", 0.0, QuestionStatus.INCORRECT, null),
                new QuestionResultDTO("q3", ExerciseType.PERSIAN_TYPING, "Type the model phrase", 3,
                        "", "صبح بخیر", 0.0, QuestionStatus.UNANSWERED, null),
                new QuestionResultDTO("q4", ExerciseType.TRANSLATION, "Translate to Urdu", 4,
                        "میں جاتا ہوں", "میں اسکول جاتا ہوں", 75.5, QuestionStatus.SIMILARITY_BASED, "BLEU"));
        return new ExerciseResultDTO("chapter-1", "سبق اول", 43.875, 4, 3, 1, questions);
    }

    private static class CompletedAttempt extends ExerciseAttemptBO {
        private final ExerciseResultDTO result;

        CompletedAttempt(ExerciseResultDTO result) {
            super(null, null);
            this.result = result;
        }

        @Override
        public ExerciseResultDTO confirmAndSubmit() {
            return result;
        }
    }
}
