package com.persianlearning.client;

import com.persianlearning.dto.ExercisePresentationDTO;
import com.persianlearning.dto.ExerciseQuestionDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.McqChoiceDTO;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ClientAttemptSessionTest {
    private ExerciseQuestionDTO question(ExerciseType type) {
        return new ExerciseQuestionDTO("q", "chapter", type, "Prompt", 1);
    }

    private void assertRejected(ExerciseQuestionDTO question) {
        ExercisePresentationDTO presentation = new ExercisePresentationDTO("chapter", "Title",
                Collections.singletonList(question));
        assertThrows(IllegalArgumentException.class, () -> new ClientAttemptSession("chapter", presentation));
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
