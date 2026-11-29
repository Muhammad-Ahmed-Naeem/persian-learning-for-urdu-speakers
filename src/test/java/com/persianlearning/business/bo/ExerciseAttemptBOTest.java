package com.persianlearning.business.bo;

import com.persianlearning.business.exception.ChapterNotFoundException;
import com.persianlearning.business.exception.EmptyAttemptException;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.*;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for ExerciseAttemptBO (UC-11 - Attempt Session Management).
 * Covers startAttempt, response preservation, unanswered detection,
 * cancel/confirm submission, and full lifecycle using custom in-memory stubs.
 */
public class ExerciseAttemptBOTest {

    private InMemoryDALFacade dalFacade;
    private EvaluationBO evaluationBO;
    private ExerciseAttemptBO attemptBO;

    private static final String CH_ID = "attempt-ch-1";
    private static final String CH_TITLE = "فصل اول: آزمون";

    @BeforeEach
    public void setUp() {
        dalFacade = new InMemoryDALFacade();
        dalFacade.addChapter(new Chapter(CH_ID, CH_TITLE));
        dalFacade.saveConfiguredTypes(CH_ID, Arrays.asList(ExerciseType.MULTIPLE_CHOICE, ExerciseType.TRANSLATION));
        evaluationBO = new EvaluationBO(dalFacade);
        attemptBO = new ExerciseAttemptBO(dalFacade, evaluationBO);
    }

    @AfterEach
    public void tearDown() {
        dalFacade.reset();
        dalFacade = null;
        evaluationBO = null;
        attemptBO = null;
    }

    // ==========================================
    // 1. startAttempt Tests (FR-EA-01, BR-06)
    // ==========================================

    @Test
    @DisplayName("BR-01: Starting attempt for non-existent chapter throws ChapterNotFoundException")
    public void testStartAttemptNonExistentChapter() {
        assertThrows(ChapterNotFoundException.class, () -> attemptBO.startAttempt("non-existent"));
        assertThrows(ChapterNotFoundException.class, () -> attemptBO.startAttempt(null));
        assertThrows(ChapterNotFoundException.class, () -> attemptBO.startAttempt("   "));
    }

    @Test
    @DisplayName("BR-06: Chapter without configured questions throws EmptyAttemptException")
    public void testStartAttemptChapterWithoutQuestions() {
        assertThrows(EmptyAttemptException.class, () -> attemptBO.startAttempt(CH_ID));
    }

    @Test
    public void disablingAllTypesAfterEligibilityCheckPreventsStartingAnAttempt() {
        dalFacade.addQuestion(new Question("q1", CH_ID, ExerciseType.TRANSLATION, "ترجمہ", 1));
        assertTrue(dalFacade.hasConfiguredQuestions(CH_ID));

        dalFacade.deleteConfigByChapterId(CH_ID);

        assertThrows(EmptyAttemptException.class, () -> attemptBO.startAttempt(CH_ID));
        assertNull(attemptBO.getActiveAttempt());
    }

    @Test
    public void propagatesConfiguredQuestionReadFailure() {
        DataAccessException failure = new DataAccessException("Configured question read failed.", null);
        InMemoryDALFacade failingStorage = new InMemoryDALFacade() {
            @Override
            public List<Question> loadConfiguredQuestionsForAttempt(String chapterId) {
                throw failure;
            }
        };
        failingStorage.addChapter(new Chapter(CH_ID, CH_TITLE));
        ExerciseAttemptBO attempts = new ExerciseAttemptBO(failingStorage, evaluationBO);

        assertSame(failure, assertThrows(DataAccessException.class, () -> attempts.startAttempt(CH_ID)));
        assertNull(attempts.getActiveAttempt());
    }

    @Test
    @DisplayName("FR-EA-01 & FR-EA-02: startAttempt loads questions in configured order")
    public void testStartAttemptSuccess() {
        Question q1 = new Question("q1", CH_ID, ExerciseType.MULTIPLE_CHOICE, "سوال ۱", 2);
        Question q2 = new Question("q2", CH_ID, ExerciseType.TRANSLATION, "سوال ۲", 1);
        dalFacade.addQuestion(q1);
        dalFacade.addQuestion(q2);
        dalFacade.addQuestion(new Question("disabled", CH_ID, ExerciseType.VOCABULARY_MATCHING, "ملائیں", 0));
        dalFacade.addQuestion(new Question("other-chapter", "another-chapter", ExerciseType.TRANSLATION, "ترجمہ", 0));

        ActiveAttemptDTO attempt = attemptBO.startAttempt(CH_ID);
        assertNotNull(attempt);
        assertEquals(CH_ID, attempt.getChapterId());
        assertEquals(2, attempt.getQuestions().size());

        // order sorted: q2 (order 1) comes before q1 (order 2)
        assertEquals("q2", attempt.getQuestions().get(0).getQuestionId());
        assertEquals("q1", attempt.getQuestions().get(1).getQuestionId());
    }

    // ==========================================
    // 2. Response Preservation (FR-EA-06, BR-14)
    // ==========================================

    @Test
    @DisplayName("FR-EA-06: recordResponse preserves learner answer in active session")
    public void testRecordResponsePreserved() {
        Question q1 = new Question("q1", CH_ID, ExerciseType.TRANSLATION, "ترجمہ", 1);
        dalFacade.addQuestion(q1);
        attemptBO.startAttempt(CH_ID);

        LearnerResponseDTO resp = new LearnerResponseDTO("q1", ExerciseType.TRANSLATION);
        resp.setTypedAnswer("میرا جواب");
        attemptBO.recordResponse("q1", resp);

        LearnerResponseDTO retrieved = attemptBO.getResponse("q1");
        assertNotNull(retrieved);
        assertEquals("میرا جواب", retrieved.getTypedAnswer());
    }

    @Test
    @DisplayName("FR-EA-09: hasUnansweredQuestions identifies uncompleted questions")
    public void testUnansweredQuestionsDetection() {
        Question q1 = new Question("q1", CH_ID, ExerciseType.MULTIPLE_CHOICE, "Q1", 1);
        Question q2 = new Question("q2", CH_ID, ExerciseType.TRANSLATION, "Q2", 2);
        dalFacade.addQuestion(q1);
        dalFacade.addQuestion(q2);
        attemptBO.startAttempt(CH_ID);

        assertTrue(attemptBO.hasUnansweredQuestions());
        List<String> unans = attemptBO.getUnansweredQuestionIds();
        assertEquals(2, unans.size());

        // answer q1
        LearnerResponseDTO r1 = new LearnerResponseDTO("q1", ExerciseType.MULTIPLE_CHOICE);
        r1.setSelectedOptionId("opt-1");
        attemptBO.recordResponse("q1", r1);

        assertEquals(1, attemptBO.getUnansweredQuestionIds().size());
        assertEquals("q2", attemptBO.getUnansweredQuestionIds().get(0));
    }

    // ========================================================
    // 3. Submission Confirmation & Cancellation (FR-EA-08, 10)
    // ========================================================

    @Test
    @DisplayName("FR-EA-10 & BR-14: Cancel submission preserves active attempt responses")
    public void testCancelSubmissionPreservesResponses() {
        Question q1 = new Question("q1", CH_ID, ExerciseType.TRANSLATION, "ترجمہ", 1);
        dalFacade.addQuestion(q1);
        attemptBO.startAttempt(CH_ID);

        LearnerResponseDTO resp = new LearnerResponseDTO("q1", ExerciseType.TRANSLATION);
        resp.setTypedAnswer("پاسخ");
        attemptBO.recordResponse("q1", resp);

        attemptBO.requestSubmission();
        assertTrue(attemptBO.getActiveAttempt().isSubmissionConfirmed());

        // Cancel
        attemptBO.cancelSubmission();
        assertFalse(attemptBO.getActiveAttempt().isSubmissionConfirmed());
        assertEquals("پاسخ", attemptBO.getResponse("q1").getTypedAnswer());
    }

    @Test
    @DisplayName("FR-EA-07 & FR-EA-13: confirmAndSubmit evaluates and returns ExerciseResultDTO")
    public void testConfirmAndSubmitSuccess() {
        Question q1 = new Question("q1", CH_ID, ExerciseType.MULTIPLE_CHOICE, "سوال", 1);
        dalFacade.addQuestion(q1);
        dalFacade.addOption(new McqOption("o1", "q1", "درست", true, 0));

        attemptBO.startAttempt(CH_ID);
        LearnerResponseDTO r1 = new LearnerResponseDTO("q1", ExerciseType.MULTIPLE_CHOICE);
        r1.setSelectedOptionId("o1");
        attemptBO.recordResponse("q1", r1);

        ExerciseResultDTO result = attemptBO.confirmAndSubmit();
        assertNotNull(result);
        assertEquals(100.0, result.getOverallScore(), 0.001);
        assertNotNull(attemptBO.getLatestResult());

        // active session cleared post submission
        assertNull(attemptBO.getActiveAttempt());
    }
}
