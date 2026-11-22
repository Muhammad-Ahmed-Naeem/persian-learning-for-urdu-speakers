package com.persianlearning.business.bo;

import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SentenceCompletionBOOrderTest {

    private final OrderStub storage = new OrderStub();
    private final IBusinessFacade facade = new BusinessFacade(null, null, null, null, null, null,
            null, new SentenceCompletionBO(storage), null);

    @Test
    void savesMovesUpAndDownForTheSelectedChapterAndQuestion() {
        assertTrue(facade.moveSentenceCompletionQuestion(" chapter ", " question ", -1).isValid());
        assertEquals("chapter", storage.chapter);
        assertEquals("question", storage.question);
        assertEquals(-1, storage.direction);

        assertTrue(facade.moveSentenceCompletionQuestion("chapter", "question", 1).isValid());
        assertEquals(1, storage.direction);
        assertEquals(2, storage.calls);
    }

    @Test
    void validatesIdentifiersAndDirectionBeforeCallingStorage() {
        assertError("chapterId", facade.moveSentenceCompletionQuestion(" ", "question", 1));
        assertError("questionId", facade.moveSentenceCompletionQuestion("chapter", null, 1));
        assertError("direction", facade.moveSentenceCompletionQuestion("chapter", "question", 0));
        assertError("direction", facade.moveSentenceCompletionQuestion("chapter", "question", 2));
        assertEquals(0, storage.calls);
    }

    @Test
    void reportsWhenTheQuestionCannotMove() {
        storage.canMove = false;
        assertError("order", facade.moveSentenceCompletionQuestion("chapter", "question", -1));
        assertEquals(1, storage.calls);
    }

    @Test
    void reportsStorageFailureAndUnavailableService() {
        storage.failure = new DataAccessException("Could not save the order.", new SQLException("Test cause"));
        ValidationResult failure = facade.moveSentenceCompletionQuestion("chapter", "question", 1);
        assertError("general", failure);
        assertTrue(failure.getMessage().contains("Reload"));

        IBusinessFacade unwired = new BusinessFacade(null, null, null, null);
        assertError("general", unwired.moveSentenceCompletionQuestion("chapter", "question", 1));
        assertEquals(1, storage.calls);
    }

    private void assertError(String field, ValidationResult result) {
        assertFalse(result.isValid());
        assertEquals(field, result.getField());
    }

    private static class OrderStub extends InMemoryDALFacade {
        private String chapter;
        private String question;
        private int direction;
        private int calls;
        private boolean canMove = true;
        private DataAccessException failure;

        @Override
        public boolean moveSentenceCompletionQuestion(String chapterId, String questionId, int offset) {
            calls++;
            chapter = chapterId;
            question = questionId;
            direction = offset;
            if (failure != null) {
                throw failure;
            }
            return canMove;
        }
    }
}
