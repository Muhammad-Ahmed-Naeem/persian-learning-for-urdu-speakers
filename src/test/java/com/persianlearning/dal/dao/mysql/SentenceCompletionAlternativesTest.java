package com.persianlearning.dal.dao.mysql;

import com.persianlearning.business.bo.EvaluationBO;
import com.persianlearning.business.bo.ExerciseAttemptBO;
import com.persianlearning.business.exception.EvaluationException;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dal.facade.DALFacade;
import com.persianlearning.dto.AlternativeCompletion;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.LearnerResponseDTO;
import com.persianlearning.dto.QuestionStatus;
import com.persianlearning.dto.SentenceCompletionQuestion;
import com.persianlearning.stubs.InMemoryDALFacade;
import java.util.Collections;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SentenceCompletionAlternativesTest {
    private static final String CHAPTER_ID = "chapter-1";
    private static final String QUESTION_ID = "completion-1";

    private final SavedQuestionStorage questionStorage = new SavedQuestionStorage();
    private ExerciseAttemptBO attempts;

    @BeforeEach
    void startAttempt() {
        questionStorage.addChapter(new Chapter(CHAPTER_ID, "سبق"));
        questionStorage.addQuestion(new SentenceCompletionQuestion(QUESTION_ID, CHAPTER_ID,
                "خالی جگہ بھریں", 1, "من هر روز ___ می‌نوشم.", "آب"));
        questionStorage.saveConfiguredTypes(CHAPTER_ID, Collections.singletonList(ExerciseType.SENTENCE_COMPLETION));

        AlternativeAnswerMySQLDAO alternatives = new AlternativeAnswerMySQLDAO(questionStorage);
        DALFacade storage = new DALFacade(questionStorage, null, null, questionStorage, null, null,
                alternatives, questionStorage);
        attempts = new ExerciseAttemptBO(storage, new EvaluationBO(storage));
        attempts.startAttempt(CHAPTER_ID);

        LearnerResponseDTO response = new LearnerResponseDTO(QUESTION_ID, ExerciseType.SENTENCE_COMPLETION);
        response.setTypedAnswer("چای");
        attempts.recordResponse(QUESTION_ID, response);
    }

    @Test
    void savedAlternativeScoresFullCreditThroughTheProductionAlternativesReader() {
        ExerciseResultDTO result = attempts.confirmAndSubmit();

        assertEquals(100.0, result.getOverallScore(), 0.001);
        assertEquals(QuestionStatus.CORRECT, result.getQuestionResults().get(0).getStatus());
        assertEquals("آب", result.getQuestionResults().get(0).getModelAnswer());
    }

    @Test
    void failedAlternativeReadLeavesTheAttemptAvailableWithoutPublishingAResult() {
        questionStorage.failRead = true;

        assertThrows(EvaluationException.class, () -> attempts.confirmAndSubmit());
        assertNull(attempts.getLatestResult());
        assertNotNull(attempts.getActiveAttempt());
        assertEquals("چای", attempts.getResponse(QUESTION_ID).getTypedAnswer());
    }

    private static class SavedQuestionStorage extends InMemoryDALFacade {
        private boolean failRead;

        @Override
        public SentenceCompletionQuestion getSentenceCompletionById(String questionId) {
            if (failRead) {
                throw new DataAccessException("Sentence-completion read failed.", null);
            }
            assertEquals(QUESTION_ID, questionId);
            SentenceCompletionQuestion saved = new SentenceCompletionQuestion(QUESTION_ID, CHAPTER_ID,
                    "خالی جگہ بھریں", 1, "من هر روز ___ می‌نوشم.", "آب");
            saved.getAlternatives().add(new AlternativeCompletion("completion-alt-1", QUESTION_ID, "چای", 0));
            return saved;
        }
    }
}
