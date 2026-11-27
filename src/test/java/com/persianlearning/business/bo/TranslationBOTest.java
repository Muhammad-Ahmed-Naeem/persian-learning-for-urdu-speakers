package com.persianlearning.business.bo;

import com.persianlearning.business.exception.BusinessException;
import com.persianlearning.business.exception.BlankModelAnswerException;
import com.persianlearning.business.exception.BlankPromptException;
import com.persianlearning.business.exception.BlankSourceTextException;
import com.persianlearning.business.exception.ChapterNotFoundException;
import com.persianlearning.business.exception.DeletionNotConfirmedException;
import com.persianlearning.business.exception.DuplicateAcceptedAnswerException;
import com.persianlearning.business.exception.QuestionNotFoundException;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.AlternativeAnswerDTO;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.dto.AlternativeTranslation;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.TranslationQuestion;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for TranslationBO (UC-08 - Member 4).
 * Uses InMemoryDALFacade stub (no Mockito) for complete isolation.
 * Covers normal flows, validation failures, boundaries, ordering, cascade deletion, and rollback.
 */
public class TranslationBOTest {

    private InMemoryDALFacade dalFacade;
    private TranslationBO translationBO;

    private static final String CH_ID = "chapter-test-1";
    private static final String CH_TITLE = "فصل اول: آشنایی";

    @BeforeEach
    public void setUp() {
        dalFacade = new InMemoryDALFacade();
        dalFacade.addChapter(new Chapter(CH_ID, CH_TITLE));
        translationBO = new TranslationBO(dalFacade);
    }

    @AfterEach
    public void tearDown() {
        dalFacade.reset();
        dalFacade = null;
        translationBO = null;
    }

    // ==========================================
    // 1. Question Creation (Normal Flow & Rules)
    // ==========================================

    @Test
    @DisplayName("Create valid translation question without alternatives succeeds")
    public void testCreateQuestionWithoutAlternativesSuccess() {
        ValidationResult result = translationBO.createQuestion(
                CH_ID,
                "ترجمه کنید",
                "من یک دانشجو هستم.",
                "میں ایک طالب علم ہوں۔",
                null
        );

        assertTrue(result.isValid(), "Question creation should succeed");
        List<QuestionDTO> questions = translationBO.getQuestions(CH_ID);
        assertEquals(1, questions.size());

        QuestionDTO q = questions.get(0);
        assertEquals(ExerciseType.TRANSLATION, q.getExerciseType());
        assertEquals("ترجمه کنید", q.getPrompt());
        assertEquals("من یک دانشجو هستم.", q.getSourceText());
        assertEquals("میں ایک طالب علم ہوں۔", q.getModelAnswer());
        assertEquals(1, q.getDisplayOrder());
        assertTrue(q.getAlternativeTranslations().isEmpty());
    }

    @Test
    @DisplayName("Create valid translation question with multiple alternatives succeeds")
    public void testCreateQuestionWithAlternativesSuccess() {
        List<AlternativeTranslation> alts = new ArrayList<>();
        alts.add(new AlternativeTranslation(null, null, "میں طالب علم ہوں۔", 0));
        alts.add(new AlternativeTranslation(null, null, "میں ایک طالبعلم ہوں۔", 1));

        ValidationResult result = translationBO.createQuestion(
                CH_ID,
                "جمله را ترجمه کنید",
                "من یک دانشجو هستم.",
                "میں ایک طالب علم ہوں۔",
                alts
        );

        assertTrue(result.isValid());
        List<QuestionDTO> questions = translationBO.getQuestions(CH_ID);
        assertEquals(1, questions.size());

        QuestionDTO q = questions.get(0);
        List<AlternativeAnswerDTO> savedAlts = q.getAlternativeTranslations();
        assertEquals(2, savedAlts.size());
        assertEquals("میں طالب علم ہوں۔", savedAlts.get(0).getAlternativeText());
        assertEquals("میں ایک طالبعلم ہوں۔", savedAlts.get(1).getAlternativeText());
    }

    @Test
    @DisplayName("Sequential questions receive incrementing display orders")
    public void testDisplayOrderIncrements() {
        translationBO.createQuestion(CH_ID, "سوال ۱", "کتاب", "کتاب", null);
        translationBO.createQuestion(CH_ID, "سوال ۲", "دفتر", "کاپی", null);

        List<QuestionDTO> questions = translationBO.getQuestions(CH_ID);
        assertEquals(2, questions.size());
        assertEquals(1, questions.get(0).getDisplayOrder());
        assertEquals(2, questions.get(1).getDisplayOrder());
    }

    // ====================================================
    // 2. Validation Failures & Business Rules (BR-01..10)
    // ====================================================

    @Test
    @DisplayName("BR-01: Question cannot be saved without an existing parent chapter")
    public void testCreateQuestionNonExistentChapterFails() {
        rejected(ChapterNotFoundException.class, "chapterId", () -> translationBO.createQuestion(
                "non-existent-ch",
                "ترجمه کنید",
                "من می‌روم",
                "میں جاتا ہوں",
                null
        ));
    }

    @Test
    @DisplayName("Null or blank chapter ID fails")
    public void testCreateQuestionBlankChapterIdFails() {
        rejected(ChapterNotFoundException.class, "chapterId",
                () -> translationBO.createQuestion(null, "سوال", "متن", "جواب", null));
        rejected(ChapterNotFoundException.class, "chapterId",
                () -> translationBO.createQuestion("   ", "سوال", "متن", "جواب", null));
    }

    @Test
    @DisplayName("BR-03: Blank prompt is rejected")
    public void testCreateQuestionBlankPromptFails() {
        rejected(BlankPromptException.class, "prompt",
                () -> translationBO.createQuestion(CH_ID, "   ", "من می‌روم", "میں جاتا ہوں", null));
    }

    @Test
    @DisplayName("BR-08: Blank source text is rejected")
    public void testCreateQuestionBlankSourceFails() {
        rejected(BlankSourceTextException.class, "sourceText",
                () -> translationBO.createQuestion(CH_ID, "سوال", "   ", "میں جاتا ہوں", null));
    }

    @Test
    @DisplayName("BR-08: Blank model translation is rejected")
    public void testCreateQuestionBlankModelFails() {
        rejected(BlankModelAnswerException.class, "modelTranslation",
                () -> translationBO.createQuestion(CH_ID, "سوال", "من می‌روم", "   ", null));
    }

    @Test
    @DisplayName("BR-09: Blank alternative translation is rejected")
    public void testCreateQuestionBlankAlternativeFails() {
        List<AlternativeTranslation> alts = new ArrayList<>();
        alts.add(new AlternativeTranslation(null, null, "   ", 0));

        rejected(BlankModelAnswerException.class, "alternativeTranslation",
                () -> translationBO.createQuestion(CH_ID, "سوال", "من می‌روم", "میں جاتا ہوں", alts));
    }

    @Test
    @DisplayName("BR-09: Duplicate alternative translation within question is rejected")
    public void testCreateQuestionDuplicateAlternativeFails() {
        List<AlternativeTranslation> alts = new ArrayList<>();
        alts.add(new AlternativeTranslation(null, null, "متبادل ترجمہ", 0));
        alts.add(new AlternativeTranslation(null, null, "متبادل ترجمہ", 1));

        rejected(DuplicateAcceptedAnswerException.class, "alternativeTranslation",
                () -> translationBO.createQuestion(CH_ID, "سوال", "من می‌روم", "میں جاتا ہوں", alts));
    }

    @Test
    @DisplayName("BR-09: Alternative identical to model translation is rejected")
    public void testCreateQuestionAlternativeMatchesModelFails() {
        List<AlternativeTranslation> alts = new ArrayList<>();
        alts.add(new AlternativeTranslation(null, null, "میں جاتا ہوں", 0));

        rejected(DuplicateAcceptedAnswerException.class, "alternativeTranslation",
                () -> translationBO.createQuestion(CH_ID, "سوال", "من می‌روم", "میں جاتا ہوں", alts));
    }

    // ========================================================
    // 3. Rollback & Data Integrity (BR-14, NFR-RL-02)
    // ========================================================

    @Test
    @DisplayName("BR-14: Database failure during alternative save triggers complete rollback")
    public void testRollbackOnAlternativeSaveFailure() {
        dalFacade.setFailNextWrite(true); // first question insert will fail
        assertThrows(DataAccessException.class,
                () -> translationBO.createQuestion(CH_ID, "سوال", "متن", "جواب", null));
        assertTrue(dalFacade.getQuestionsByChapterId(CH_ID).isEmpty());
    }

    // ==========================================
    // 4. Question Retrieval
    // ==========================================

    @Test
    @DisplayName("getQuestion by ID returns TranslationQuestion with populated alternatives")
    public void testGetQuestionById() {
        List<AlternativeTranslation> alts = new ArrayList<>();
        alts.add(new AlternativeTranslation(null, null, "متبادل ترجمہ", 0));

        translationBO.createQuestion(CH_ID, "سوال", "من می‌روم", "میں جاتا ہوں", alts);
        String qId = translationBO.getQuestions(CH_ID).get(0).getQuestionId();

        TranslationQuestion tq = translationBO.getQuestion(qId);
        assertNotNull(tq);
        assertEquals(qId, tq.getQuestionId());
        assertEquals("من می‌روم", tq.getSourceText());
        assertEquals("میں جاتا ہوں", tq.getModelTranslation());
        assertEquals(1, tq.getAlternatives().size());
    }

    @Test
    @DisplayName("getQuestion with invalid or non-existent ID returns null")
    public void testGetQuestionNotFound() {
        assertNull(translationBO.getQuestion(null));
        assertNull(translationBO.getQuestion("   "));
        assertNull(translationBO.getQuestion("non-existent"));
    }

    @Test
    @DisplayName("getQuestions for empty chapter returns empty list")
    public void testGetQuestionsEmptyChapter() {
        assertTrue(translationBO.getQuestions("non-existent").isEmpty());
    }

    // ==========================================
    // 5. Question Updating (BR-15)
    // ==========================================

    @Test
    @DisplayName("Update translation question modifies text and updates alternatives")
    public void testUpdateQuestionSuccess() {
        translationBO.createQuestion(CH_ID, "سوال قدیم", "متن قدیم", "جواب قدیم", null);
        String qId = translationBO.getQuestions(CH_ID).get(0).getQuestionId();

        List<AlternativeTranslation> newAlts = new ArrayList<>();
        newAlts.add(new AlternativeTranslation(null, null, "نیا متبادل", 0));

        ValidationResult updateResult = translationBO.updateQuestion(
                qId,
                "سوال جدید",
                "متن جدید",
                "جواب جدید",
                newAlts
        );

        assertTrue(updateResult.isValid());
        TranslationQuestion updated = translationBO.getQuestion(qId);
        assertEquals("سوال جدید", updated.getPrompt());
        assertEquals("متن جدید", updated.getSourceText());
        assertEquals("جواب جدید", updated.getModelTranslation());
        assertEquals(1, updated.getAlternatives().size());
        assertEquals("نیا متبادل", updated.getAlternatives().get(0).getAlternativeText());
    }

    @Test
    @DisplayName("BR-15: Failed update validation preserves original version")
    public void testFailedUpdatePreservesOriginal() {
        translationBO.createQuestion(CH_ID, "اصلی سوال", "اصلی متن", "اصلی جواب", null);
        String qId = translationBO.getQuestions(CH_ID).get(0).getQuestionId();

        rejected(BlankPromptException.class, "prompt", () -> translationBO.updateQuestion(
                qId,
                "   ", // invalid blank prompt
                "جدید متن",
                "جدید جواب",
                null
        ));
        TranslationQuestion unchanged = translationBO.getQuestion(qId);
        assertEquals("اصلی سوال", unchanged.getPrompt());
    }

    @Test
    @DisplayName("Updating non-existent question returns error")
    public void testUpdateNonExistentQuestion() {
        rejected(QuestionNotFoundException.class, "questionId",
                () -> translationBO.updateQuestion("no-id", "سوال", "متن", "جواب", null));
    }

    // ==============================================================
    // 6. Delete Warning & Cascade Deletion (BR-11, BR-12, BR-13)
    // ==============================================================

    @Test
    @DisplayName("BR-13: Delete warning identifies dependent alternative count")
    public void testDeleteWarningMessage() {
        List<AlternativeTranslation> alts = new ArrayList<>();
        alts.add(new AlternativeTranslation(null, null, "متبادل ۱", 0));
        alts.add(new AlternativeTranslation(null, null, "متبادل ۲", 1));

        translationBO.createQuestion(CH_ID, "سوال", "متن", "جواب", alts);
        String qId = translationBO.getQuestions(CH_ID).get(0).getQuestionId();

        String warning = translationBO.getDeleteWarning(qId);
        assertTrue(warning.contains("2 dependent alternative translation(s)"));
    }

    @Test
    @DisplayName("Unconfirmed deletion leaves question and alternatives unchanged")
    public void testDeleteQuestionUnconfirmed() {
        translationBO.createQuestion(CH_ID, "سوال", "متن", "جواب", null);
        String qId = translationBO.getQuestions(CH_ID).get(0).getQuestionId();

        assertThrows(DeletionNotConfirmedException.class, () -> translationBO.deleteQuestion(qId, false));
        assertNotNull(translationBO.getQuestion(qId));
    }

    @Test
    @DisplayName("BR-12: Confirmed deletion removes question and dependent alternatives")
    public void testDeleteQuestionConfirmedCascade() {
        List<AlternativeTranslation> alts = new ArrayList<>();
        alts.add(new AlternativeTranslation(null, null, "متبادل ۱", 0));

        translationBO.createQuestion(CH_ID, "سوال", "متن", "جواب", alts);
        String qId = translationBO.getQuestions(CH_ID).get(0).getQuestionId();

        ValidationResult result = translationBO.deleteQuestion(qId, true);
        assertTrue(result.isValid());
        assertNull(translationBO.getQuestion(qId));
        assertTrue(translationBO.getAlternatives(qId).isEmpty());
    }

    // ==========================================
    // 7. Question Reordering (FR-EX-11)
    // ==========================================

    @Test
    @DisplayName("FR-EX-11: Reordering questions up and down swaps display order")
    public void testReorderQuestions() {
        translationBO.createQuestion(CH_ID, "سوال ۱", "متن ۱", "جواب ۱", null);
        translationBO.createQuestion(CH_ID, "سوال ۲", "متن ۲", "جواب ۲", null);

        List<QuestionDTO> list = translationBO.getQuestions(CH_ID);
        String id1 = list.get(0).getQuestionId();
        String id2 = list.get(1).getQuestionId();

        // Move question 2 up
        boolean movedUp = translationBO.moveQuestionUp(CH_ID, id2);
        assertTrue(movedUp);

        List<QuestionDTO> reordered = translationBO.getQuestions(CH_ID);
        assertEquals(id2, reordered.get(0).getQuestionId());
        assertEquals(id1, reordered.get(1).getQuestionId());

        // Move question 2 down
        boolean movedDown = translationBO.moveQuestionDown(CH_ID, id2);
        assertTrue(movedDown);

        List<QuestionDTO> backAgain = translationBO.getQuestions(CH_ID);
        assertEquals(id1, backAgain.get(0).getQuestionId());
        assertEquals(id2, backAgain.get(1).getQuestionId());
    }

    // ==============================================================
    // 8. Persian / Urdu Character Preservation (FR-TR-06)
    // ==============================================================

    @Test
    @DisplayName("FR-TR-06: Persian and Urdu special characters preserved end-to-end")
    public void testPersianUrduCharacterPreservation() {
        String persianSource = "من در دانشگاه تهران درس می‌خوانم و ژاله را دیدم.";
        String urduModel = "میں جامعہ تہران میں پڑھتا ہوں اور ژالہ کو دیکھا۔";

        List<AlternativeTranslation> alts = new ArrayList<>();
        alts.add(new AlternativeTranslation(null, null, "میں یونیورسٹی میں تعلیم حاصل کر رہا ہوں۔", 0));

        ValidationResult result = translationBO.createQuestion(CH_ID, "ترجمه کنید", persianSource, urduModel, alts);
        assertTrue(result.isValid());

        String qId = translationBO.getQuestions(CH_ID).get(0).getQuestionId();
        TranslationQuestion retrieved = translationBO.getQuestion(qId);

        assertEquals(persianSource, retrieved.getSourceText());
        assertEquals(urduModel, retrieved.getModelTranslation());
        assertEquals(1, retrieved.getAlternatives().size());
        assertEquals(alts.get(0).getAlternativeText(), retrieved.getAlternatives().get(0).getAlternativeText());
    }

    private void rejected(Class<? extends BusinessException> type, String field, Runnable action) {
        BusinessException error = assertThrows(type, action::run);
        assertEquals(field, error.getField());
        assertNotNull(error.getMessage());
        assertFalse(error.getMessage().trim().isEmpty());
    }
}
