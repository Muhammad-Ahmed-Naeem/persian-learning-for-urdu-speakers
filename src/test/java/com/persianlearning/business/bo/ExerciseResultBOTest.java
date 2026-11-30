package com.persianlearning.business.bo;

import java.util.Arrays;
import java.util.List;

import com.persianlearning.business.exception.IncompleteResultException;
import com.persianlearning.business.exception.InvalidScoreException;
import com.persianlearning.business.exception.ResultNotAvailableException;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.QuestionResultDTO;
import com.persianlearning.dto.QuestionStatus;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExerciseResultBOTest {

    @Test
    void preparesOverallScoreQuestionScoresAndPreservedAnswers() {
        // Arrange
        RecordingStore store = new RecordingStore();
        ExerciseResultBO bo = new ExerciseResultBO(store);
        ExerciseResultDTO result = mixedResult();

        // Act
        bo.setResult(result);
        String summary = bo.getFormattedSummary(bo.getLatestResult());
        List<String[]> rows = bo.buildFeedbackRows(bo.getLatestResult());

        // Assert
        assertSame(result, bo.getLatestResult());
        assertEquals(51.1, bo.getLatestResult().getOverallScore());
        assertEquals("51.1", ExerciseResultBO.formatDisplayScore(bo.getLatestResult().getOverallScore()));
        assertEquals("کل سوالات: ۵ | حل شدہ: ۴ | غیر حل شدہ: ۱", summary);
        String[] numbers = {"۱", "۲", "۳", "۴", "۵"};
        for (int i = 0; i < numbers.length; i++) {
            assertEquals(numbers[i], rows.get(i)[0]);
        }
        assertEquals("سلام", rows.get(0)[2]);
        assertEquals("آب", rows.get(0)[3]);
        assertEquals("آب", rows.get(0)[4]);
        assertEquals("100.0", rows.get(0)[5]);
        assertEquals("درست", rows.get(0)[6]);
        assertEquals("غلط", rows.get(1)[6]);
        assertEquals("نان", rows.get(1)[3]);
        assertEquals("", rows.get(2)[3]);
        assertEquals("صبح بخیر", rows.get(2)[4]);
        assertEquals("غیر حل شدہ", rows.get(2)[6]);
        assertEquals("میں اسکول جاتا ہوں", rows.get(3)[3]);
        assertEquals("میں اسکول جاتا ہوں", rows.get(3)[4]);
        assertEquals("75.5", rows.get(3)[5]);
        assertEquals("مشابہت", rows.get(3)[6]);
        assertEquals("الفاظ اور ان کی ترتیب ملنے پر نمبر ملے۔", rows.get(3)[7]);
        assertEquals("حروف میں جتنا کم فرق ہو، اتنے زیادہ نمبر ملتے ہیں۔", rows.get(4)[7]);
        assertEquals("کتاب", rows.get(4)[2]);
        assertEquals(0, store.writes);
        assertEquals(0, store.reads);
    }

    @Test
    void roundsOnlyTheDisplayedScore() {
        // Arrange
        double stored = 0.05;

        // Act
        String shown = ExerciseResultBO.formatDisplayScore(stored);

        // Assert
        assertEquals(0.05, stored, 0.0);
        assertEquals("0.1", shown);
        assertEquals("0.0", ExerciseResultBO.formatDisplayScore(0.0));
        assertEquals("100.0", ExerciseResultBO.formatDisplayScore(100.0));
    }

    @Test
    void missingResultIsRejectedAndNothingIsStored() {
        // Arrange
        ExerciseResultBO bo = new ExerciseResultBO(null);

        // Act
        ResultNotAvailableException error = assertThrows(ResultNotAvailableException.class, () -> bo.setResult(null));

        // Assert
        assertNull(bo.getLatestResult());
        assertTrue(error.getMessage().contains("Submit the exercise"));
        assertEquals("result", error.getField());
    }

    @Test
    void inconsistentResultDoesNotReplaceTheCompletedResult() {
        // Arrange
        ExerciseResultBO bo = new ExerciseResultBO(null);
        ExerciseResultDTO completed = mixedResult();
        bo.setResult(completed);
        ExerciseResultDTO broken = mixedResult();
        broken.setTotalQuestions(2);

        // Act
        IncompleteResultException error = assertThrows(IncompleteResultException.class, () -> bo.setResult(broken));

        // Assert
        assertSame(completed, bo.getLatestResult());
        assertTrue(error.getMessage().contains("Submit the exercise again"));
    }

    @Test
    void scoreOutsideZeroToOneHundredIsRejected() {
        // Arrange
        ExerciseResultBO bo = new ExerciseResultBO(null);
        ExerciseResultDTO result = mixedResult();
        result.getQuestionResults().get(0).setScore(101.0);
        result.setOverallScore(56.075);

        // Act
        InvalidScoreException error = assertThrows(InvalidScoreException.class, () -> bo.setResult(result));

        // Assert
        assertNull(bo.getLatestResult());
        assertEquals("score", error.getField());
        assertTrue(error.getMessage().contains("0 to 100"));
    }

    @Test
    void clearingTheResultDropsItFromMemory() {
        // Arrange
        ExerciseResultBO bo = new ExerciseResultBO(null);
        bo.setResult(mixedResult());

        // Act
        bo.clearResult();

        // Assert
        assertNull(bo.getLatestResult());
    }

    private static ExerciseResultDTO mixedResult() {
        List<QuestionResultDTO> questions = Arrays.asList(
                new QuestionResultDTO("q1", ExerciseType.MULTIPLE_CHOICE, "سلام", 1,
                        "آب", "آب", 100.0, QuestionStatus.CORRECT, null),
                new QuestionResultDTO("q2", ExerciseType.SENTENCE_COMPLETION, "جملہ", 2,
                        "نان", "آب", 0.0, QuestionStatus.INCORRECT, null),
                new QuestionResultDTO("q3", ExerciseType.VOCABULARY_MATCHING, "جوڑی", 3,
                        "", "صبح بخیر", 0.0, QuestionStatus.UNANSWERED, null),
                new QuestionResultDTO("q4", ExerciseType.TRANSLATION, "ترجمہ", 4,
                        "میں اسکول جاتا ہوں", "میں اسکول جاتا ہوں", 75.5, QuestionStatus.SIMILARITY_BASED, "BLEU"),
                new QuestionResultDTO("q5", ExerciseType.PERSIAN_TYPING, "کتاب", 5,
                        "کتاب", "کتاب", 80.0, QuestionStatus.SIMILARITY_BASED, "LEVENSHTEIN"));
        double overall = (100.0 + 0.0 + 0.0 + 75.5 + 80.0) / 5.0;
        return new ExerciseResultDTO("chapter-1", "سبق اول", overall, 5, 4, 1, questions);
    }

    private static class RecordingStore extends InMemoryDALFacade {
        private int writes;
        private int reads;

        @Override
        public void saveResultSummary(ExerciseResultDTO result) {
            writes++;
            super.saveResultSummary(result);
        }

        @Override
        public ExerciseResultDTO getLatestResultByChapter(String chapterId) {
            reads++;
            return super.getLatestResultByChapter(chapterId);
        }
    }
}
