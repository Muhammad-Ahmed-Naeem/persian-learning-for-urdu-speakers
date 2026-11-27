package com.persianlearning.business.bo;

import com.persianlearning.business.exception.DeletionNotConfirmedException;
import com.persianlearning.business.exception.QuestionNotFoundException;
import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.AlternativeCompletion;
import com.persianlearning.dto.SentenceCompletionQuestion;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SentenceCompletionBODeleteTest {

    private static final String QUESTION_ID = "question-1";
    private static final String MODEL_ANSWER = "نان";
    private static final String FIRST_ALTERNATIVE = "برنج";
    private static final String SECOND_ALTERNATIVE = "سیب";

    private final SentenceCompletionQuestion question = new SentenceCompletionQuestion(
            QUESTION_ID, "chapter-1", "جملہ مکمل کریں", 1, "من ___ می‌خورم.", MODEL_ANSWER);
    private final DeleteStub storage = new DeleteStub(question);
    private final IBusinessFacade facade = new BusinessFacade(null, null, null, null, null, null,
            null, new SentenceCompletionBO(storage), null);

    @Test
    void warningShowsTheSavedModelAndAlternativesInOrder() {
        question.setAlternatives(Arrays.asList(
                new AlternativeCompletion("alt-1", QUESTION_ID, FIRST_ALTERNATIVE, 1),
                new AlternativeCompletion("alt-2", QUESTION_ID, SECOND_ALTERNATIVE, 2)));

        String warning = facade.getSentenceCompletionDeleteWarning(" " + QUESTION_ID + " ");

        assertTrue(warning.contains("Model completion: " + MODEL_ANSWER));
        assertTrue(warning.contains("Saved alternatives:\n- " + FIRST_ALTERNATIVE + "\n- " + SECOND_ALTERNATIVE));
        assertEquals(0, storage.deleteCalls);
    }

    @Test
    void warningExplainsWhenThereAreNoSavedAlternatives() {
        String warning = facade.getSentenceCompletionDeleteWarning(QUESTION_ID);

        assertTrue(warning.contains(MODEL_ANSWER));
        assertTrue(warning.contains("Saved alternatives: none."));
        assertEquals(0, storage.deleteCalls);
    }

    @Test
    void warningForAnUnknownQuestionStopsBeforeDeletion() {
        assertThrows(QuestionNotFoundException.class,
                () -> facade.getSentenceCompletionDeleteWarning("missing"));

        assertEquals(0, storage.deleteCalls);
        assertSame(question, storage.saved);
    }

    @Test
    void warningPropagatesAReadFailureSoTheCallerCanStopConfirmation() {
        storage.readFailure = new DataAccessException("Could not load the question.", new SQLException("Test cause"));

        assertSame(storage.readFailure, assertThrows(DataAccessException.class,
                () -> facade.getSentenceCompletionDeleteWarning(QUESTION_ID)));
        assertEquals(0, storage.deleteCalls);
    }

    @Test
    void cancelledDeletionDoesNotCallStorage() {
        question.getAlternatives().add(new AlternativeCompletion("alt-1", QUESTION_ID, FIRST_ALTERNATIVE, 1));

        DeletionNotConfirmedException result = assertThrows(DeletionNotConfirmedException.class,
                () -> facade.deleteSentenceCompletion(QUESTION_ID, false));

        assertEquals("confirmation", result.getField());
        assertFalse(result.getMessage().trim().isEmpty());
        assertEquals(0, storage.deleteCalls);
        assertSame(question, storage.saved);
        assertEquals(FIRST_ALTERNATIVE, storage.saved.getAlternatives().get(0).getAlternativeText());
    }

    @Test
    void confirmedDeletionUsesTheSelectedQuestionId() {
        ValidationResult result = facade.deleteSentenceCompletion(" " + QUESTION_ID + " ", true);

        assertTrue(result.isValid());
        assertEquals(1, storage.deleteCalls);
        assertEquals(QUESTION_ID, storage.lastDeletedId);
    }

    @Test
    void confirmedDeletionRejectsBlankOrMissingQuestions() {
        QuestionNotFoundException blank = assertThrows(QuestionNotFoundException.class,
                () -> facade.deleteSentenceCompletion(" ", true));
        assertEquals("questionId", blank.getField());
        assertEquals(0, storage.deleteCalls);

        QuestionNotFoundException missing = assertThrows(QuestionNotFoundException.class,
                () -> facade.deleteSentenceCompletion("missing", true));
        assertEquals("questionId", missing.getField());
        assertEquals(1, storage.deleteCalls);
        assertSame(question, storage.saved);
    }

    @Test
    void deletionReportsAStorageFailureAsAnError() {
        storage.deleteFailure = new DataAccessException("Could not delete the question.", new SQLException("Test cause"));

        DataAccessException result = assertThrows(DataAccessException.class,
                () -> facade.deleteSentenceCompletion(QUESTION_ID, true));

        assertTrue(result.getMessage().contains("left unchanged"));
        assertSame(storage.deleteFailure, result.getCause());
        assertEquals(1, storage.deleteCalls);
    }

    @Test
    void reportsAnUnavailableSentenceCompletionService() {
        IBusinessFacade unwired = new BusinessFacade(null, null, null, null);

        assertThrows(DataAccessException.class, () -> unwired.getSentenceCompletionDeleteWarning(QUESTION_ID));
        assertError("general", unwired.deleteSentenceCompletion(QUESTION_ID, true));
    }

    private void assertError(String field, ValidationResult result) {
        assertFalse(result.isValid());
        assertEquals(field, result.getField());
        assertFalse(result.getMessage().trim().isEmpty());
    }

    private static class DeleteStub extends InMemoryDALFacade {
        private final SentenceCompletionQuestion saved;
        private DataAccessException readFailure;
        private DataAccessException deleteFailure;
        private String lastDeletedId;
        private int deleteCalls;

        private DeleteStub(SentenceCompletionQuestion saved) {
            this.saved = saved;
        }

        @Override
        public SentenceCompletionQuestion getSentenceCompletionById(String questionId) {
            if (readFailure != null) {
                throw readFailure;
            }
            if (saved.getQuestionId().equals(questionId)) {
                return saved;
            }
            return null;
        }

        @Override
        public boolean deleteSentenceCompletionQuestion(String questionId) {
            deleteCalls++;
            lastDeletedId = questionId;
            if (deleteFailure != null) {
                throw deleteFailure;
            }
            return saved.getQuestionId().equals(questionId);
        }
    }
}
