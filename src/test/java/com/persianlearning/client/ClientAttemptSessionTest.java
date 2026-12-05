package com.persianlearning.client;

import com.persianlearning.dto.ExercisePresentationDTO;
import com.persianlearning.dto.ExerciseQuestionDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.McqChoiceDTO;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.QuestionResultDTO;
import com.persianlearning.dto.QuestionStatus;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ClientAttemptSessionTest {
    private ExerciseQuestionDTO question(ExerciseType type) {
        return new ExerciseQuestionDTO("q", "chapter", type, "Prompt", 1);
    }

    private void assertRejected(ExerciseQuestionDTO question) {
        ExercisePresentationDTO presentation = new ExercisePresentationDTO("chapter", "Title",
                Collections.singletonList(question));
        assertThrows(IllegalArgumentException.class, () -> new ClientAttemptSession("chapter", presentation));
    }

    @Test void validatesScoresStatusesAndCountsBeforeDisplayingResults() {
        ClientAttemptSession session = new ClientAttemptSession("chapter", new ExercisePresentationDTO(
                "chapter", "Title", Collections.singletonList(question(ExerciseType.PERSIAN_TYPING))));
        QuestionResultDTO row = new QuestionResultDTO("q", ExerciseType.PERSIAN_TYPING, "Prompt", 1,
                "", "word", 0, QuestionStatus.UNANSWERED, null);
        ExerciseResultDTO result = new ExerciseResultDTO("chapter", "Title", 0.0, 1, 0, 1,
                Collections.singletonList(row));
        assertTrue(session.matchesResult(result));
        result.setAnsweredCount(1);
        result.setUnansweredCount(0);
        assertFalse(session.matchesResult(result));
        row.setStatus(null);
        assertFalse(session.matchesResult(result));
        row.setStatus(QuestionStatus.CORRECT);
        row.setScore(100);
        result.setOverallScore(100);
        assertTrue(session.matchesResult(result));
        result.setTotalQuestions(2);
        assertFalse(session.matchesResult(result));
        result.setTotalQuestions(1);
        for (double value : new double[]{Double.NaN, Double.POSITIVE_INFINITY, -1, 101}) {
            row.setScore(value);
            assertFalse(session.matchesResult(result));
            row.setScore(100);
            result.setOverallScore(value);
            assertFalse(session.matchesResult(result));
            result.setOverallScore(100);
        }
    }

    @Test void rejectsWrongChapterAndMissingPrompt() {
        ExerciseQuestionDTO q = question(ExerciseType.PERSIAN_TYPING);
        q.setChapterId("different");
        assertRejected(q);
        q.setChapterId("chapter");
        q.setPrompt(" ");
        assertRejected(q);
    }

    @Test void rejectsAmbiguousAndIncompleteMcqOptions() {
        ExerciseQuestionDTO q = question(ExerciseType.MULTIPLE_CHOICE);
        McqChoiceDTO first = new McqChoiceDTO("a", "First", 1);
        q.setMcqChoices(Arrays.asList(first, new McqChoiceDTO("a", "Second", 2)));
        assertRejected(q);
        q.setMcqChoices(Arrays.asList(first, null));
        assertRejected(q);
        q.setMcqChoices(Arrays.asList(first, new McqChoiceDTO("b", "", 2)));
        assertRejected(q);
    }

    @Test void rejectsMissingOrAmbiguousMatchingChoices() {
        ExerciseQuestionDTO q = question(ExerciseType.VOCABULARY_MATCHING);
        q.setMatchingLeftItems(Arrays.asList("A", "B"));
        q.setMatchingRightChoices(Collections.singletonList("X"));
        assertRejected(q);
        q.setMatchingRightChoices(Arrays.asList("X", "X"));
        assertRejected(q);
        q.setMatchingRightChoices(Arrays.asList("X", " "));
        assertRejected(q);
    }

    @Test void rejectsMissingSourceForCompletionAndTranslation() {
        assertRejected(question(ExerciseType.SENTENCE_COMPLETION));
        assertRejected(question(ExerciseType.TRANSLATION));
    }
}
