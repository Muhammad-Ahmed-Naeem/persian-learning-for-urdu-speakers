package com.persianlearning.business.bo;

import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dal.exception.DuplicateAlternativeCompletionException;
import com.persianlearning.model.AlternativeCompletion;
import com.persianlearning.model.ExerciseType;
import com.persianlearning.model.SentenceCompletionQuestion;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SentenceCompletionBOSaveTest {

    private static final String CHAPTER_ID = "chapter-1";
    private static final String QUESTION_ID = "question-1";
    private static final String PROMPT = "جملہ مکمل کریں";
    private static final String SENTENCE = "من ___ می‌خورم.";
    private static final String MODEL_ANSWER = "نان";

    private final SaveStub storage = new SaveStub();
    private final IBusinessFacade facade = new BusinessFacade(null, null, null, null, null, null,
            null, new SentenceCompletionBO(storage), null);

    @Test
    void createsSentenceCompletionWithAlternativesInFormOrder() {
        AlternativeCompletion first = new AlternativeCompletion(null, null, " سیب ", 9);
        AlternativeCompletion second = new AlternativeCompletion(null, null, "برنج", 4);

        ValidationResult result = facade.createSentenceCompletion(CHAPTER_ID, PROMPT, SENTENCE, MODEL_ANSWER,
                Arrays.asList(first, second));

        assertTrue(result.isValid());
        assertTrue(storage.creating);
        SentenceCompletionQuestion saved = storage.saved;
        assertNotNull(saved.getQuestionId());
        assertEquals(CHAPTER_ID, saved.getChapterId());
        assertEquals(ExerciseType.SENTENCE_COMPLETION, saved.getExerciseType());
        assertEquals(PROMPT, saved.getPrompt());
        assertEquals(SENTENCE, saved.getIncompleteSentence());
        assertEquals(MODEL_ANSWER, saved.getModelCompletion());

        AlternativeCompletion savedFirst = saved.getAlternatives().get(0);
        AlternativeCompletion savedSecond = saved.getAlternatives().get(1);
        assertEquals(saved.getQuestionId(), savedFirst.getQuestionId());
        assertEquals(saved.getQuestionId(), savedSecond.getQuestionId());
        assertNotNull(savedFirst.getAltId());
        assertNotNull(savedSecond.getAltId());
        assertNotEquals(savedFirst.getAltId(), savedSecond.getAltId());
        assertEquals(" سیب ", savedFirst.getAlternativeText());
        assertEquals("برنج", savedSecond.getAlternativeText());
        assertEquals(1, savedFirst.getOrderIndex());
        assertEquals(2, savedSecond.getOrderIndex());
        assertEquals(9, first.getOrderIndex());
        assertEquals(4, second.getOrderIndex());
    }

    @Test
    void validEditCanReplaceTheModelAnswerAndClearAlternatives() {
        assertTrue(facade.updateSentenceCompletion(QUESTION_ID, PROMPT, SENTENCE, MODEL_ANSWER,
                Collections.singletonList(new AlternativeCompletion(null, null, "برنج", 1))).isValid());

        ValidationResult result = facade.updateSentenceCompletion(" " + QUESTION_ID + " ", PROMPT, SENTENCE,
                "سیب", Collections.emptyList());

        assertTrue(result.isValid());
        assertFalse(storage.creating);
        assertEquals(QUESTION_ID, storage.saved.getQuestionId());
        assertEquals("سیب", storage.saved.getModelCompletion());
        assertTrue(storage.saved.getAlternatives().isEmpty());
    }

    @Test
    void rejectsInvalidCreateBeforeStorage() {
        ValidationResult result = facade.createSentenceCompletion(CHAPTER_ID, PROMPT, "من نان می‌خورم.",
                MODEL_ANSWER, null);

        assertError("sentence", result);
        assertEquals(0, storage.calls);
    }

    @Test
    void rejectsInvalidEditBeforeReplacingTheSavedQuestion() {
        assertTrue(facade.updateSentenceCompletion(QUESTION_ID, PROMPT, SENTENCE, MODEL_ANSWER, null).isValid());

        ValidationResult result = facade.updateSentenceCompletion(QUESTION_ID, PROMPT, SENTENCE, "", null);

        assertError("modelCompletion", result);
        assertEquals(1, storage.calls);
        assertEquals(MODEL_ANSWER, storage.saved.getModelCompletion());
    }

    @Test
    void reportsUnavailableChapterOnCreate() {
        storage.recordAvailable = false;

        ValidationResult result = facade.createSentenceCompletion(CHAPTER_ID, PROMPT, SENTENCE, MODEL_ANSWER, null);

        assertError("chapterId", result);
        assertEquals(1, storage.calls);
        assertNull(storage.saved);
    }

    @Test
    void reportsMissingQuestionOnEdit() {
        storage.recordAvailable = false;

        ValidationResult result = facade.updateSentenceCompletion(QUESTION_ID, PROMPT, SENTENCE, MODEL_ANSWER, null);

        assertError("questionId", result);
        assertNull(storage.saved);
    }

    @Test
    void givesTheCallerAFriendlyErrorWhenStorageThrows() {
        assertTrue(facade.updateSentenceCompletion(QUESTION_ID, PROMPT, SENTENCE, MODEL_ANSWER, null).isValid());
        storage.failure = new DataAccessException("Test storage failure", new SQLException("Test SQL cause"));

        ValidationResult result = facade.updateSentenceCompletion(QUESTION_ID, PROMPT, SENTENCE, "سیب", null);

        assertError("general", result);
        assertEquals("Could not confirm the save. Reload the question list before trying again.", result.getMessage());
        assertEquals(2, storage.calls);
        assertEquals(MODEL_ANSWER, storage.saved.getModelCompletion());
    }

    @Test
    void reportsDatabaseDuplicatesOnAlternativesAndKeepsThePreviousVersion() {
        assertTrue(facade.updateSentenceCompletion(QUESTION_ID, PROMPT, SENTENCE, MODEL_ANSWER, null).isValid());
        SentenceCompletionQuestion previous = storage.saved;
        storage.failure = new DuplicateAlternativeCompletionException(new SQLException("Test duplicate alternative"));

        ValidationResult result = facade.updateSentenceCompletion(QUESTION_ID, PROMPT, SENTENCE, MODEL_ANSWER,
                Arrays.asList(new AlternativeCompletion(null, null, "\u06a9\u062a\u0627\u0628", 1),
                        new AlternativeCompletion(null, null, "\u06a9\u0650\u062a\u0627\u0628", 2)));

        assertError("alternatives", result);
        assertEquals("Each accepted completion must be different, including the model completion.", result.getMessage());
        assertEquals(2, storage.calls);
        assertEquals(previous, storage.saved);
    }

    @Test
    void facadeReportsUnavailableSentenceCompletionService() {
        IBusinessFacade unwiredFacade = new BusinessFacade(null, null, null, null);

        assertError("general", unwiredFacade.createSentenceCompletion(
                CHAPTER_ID, PROMPT, SENTENCE, MODEL_ANSWER, null));
        assertError("general", unwiredFacade.updateSentenceCompletion(
                QUESTION_ID, PROMPT, SENTENCE, MODEL_ANSWER, null));
    }

    private void assertError(String field, ValidationResult result) {
        assertFalse(result.isValid());
        assertEquals(field, result.getField());
        assertFalse(result.getMessage().trim().isEmpty());
    }

    private static class SaveStub extends InMemoryDALFacade {

        private SentenceCompletionQuestion saved;
        private DataAccessException failure;
        private boolean recordAvailable = true;
        private boolean creating;
        private int calls;

        @Override
        public boolean saveSentenceCompletion(SentenceCompletionQuestion question, boolean creating) {
            calls++;
            if (failure != null) {
                throw failure;
            }
            if (!recordAvailable) {
                return false;
            }
            this.creating = creating;
            saved = question;
            return true;
        }
    }
}
