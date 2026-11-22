package com.persianlearning.business.bo;

import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.AlternativeAnswerDTO;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.model.AlternativeCompletion;
import com.persianlearning.model.ExerciseType;
import com.persianlearning.model.Question;
import com.persianlearning.model.SentenceCompletionQuestion;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SentenceCompletionBOReadTest {

    private static final String CHAPTER_ID = "chapter-1";
    private static final String QUESTION_ID = "question-1";
    private static final String PROMPT = "جملہ مکمل کریں";
    private static final String SENTENCE = "من ___ می‌خورم.";
    private static final String MODEL_ANSWER = "نان";

    private final ReadStub storage = new ReadStub();
    private final IBusinessFacade facade = new BusinessFacade(null, null, null, null, null, null,
            null, new SentenceCompletionBO(storage), null);

    @Test
    void listsOnlySentenceCompletionsForTheSelectedChapterInSavedOrder() {
        storage.addQuestion(question("last", CHAPTER_ID, 5));
        storage.addQuestion(new Question("translation", CHAPTER_ID, ExerciseType.TRANSLATION, "ترجمہ", 2));
        storage.addQuestion(question("other-chapter", "chapter-2", 3));
        storage.addQuestion(question("first", CHAPTER_ID, 1));

        List<QuestionDTO> questions = facade.getSentenceCompletionQuestions(" " + CHAPTER_ID + " ");

        assertEquals(2, questions.size());
        QuestionDTO first = questions.get(0);
        assertEquals("first", first.getQuestionId());
        assertEquals(CHAPTER_ID, first.getChapterId());
        assertEquals(ExerciseType.SENTENCE_COMPLETION, first.getExerciseType());
        assertEquals(1, first.getDisplayOrder());
        assertEquals(PROMPT, first.getPrompt());
        assertEquals(SENTENCE, first.getIncompleteSentence());
        assertEquals(MODEL_ANSWER, first.getModelAnswer());
        assertEquals("last", questions.get(1).getQuestionId());
        assertEquals(5, questions.get(1).getDisplayOrder());
        assertEquals(0, storage.detailReads);
    }

    @Test
    void loadsTheSavedDetailsAndAlternativesByQuestionId() {
        storage.detail = questionWithAlternatives();

        SentenceCompletionQuestion loaded = facade.getSentenceCompletionQuestion(" " + QUESTION_ID + " ");

        assertEquals(QUESTION_ID, storage.lastQuestionId);
        assertEquals(CHAPTER_ID, loaded.getChapterId());
        assertEquals(SENTENCE, loaded.getIncompleteSentence());
        assertEquals(MODEL_ANSWER, loaded.getModelCompletion());
        assertEquals(7, loaded.getDisplayOrder());
        assertEquals(" برنج ", loaded.getAlternatives().get(0).getAlternativeText());
        assertEquals("سیب", loaded.getAlternatives().get(1).getAlternativeText());
        assertEquals(1, storage.detailReads);
    }

    @Test
    void mapsAlternativeIdsTextAndNonConsecutivePositionsWithoutChangingThem() {
        storage.detail = questionWithAlternatives();

        List<AlternativeAnswerDTO> answers = facade.getSentenceCompletionAlternatives(QUESTION_ID);

        assertEquals(2, answers.size());
        assertEquals("alt-1", answers.get(0).getAltId());
        assertEquals(" برنج ", answers.get(0).getAlternativeText());
        assertEquals(2, answers.get(0).getOrderIndex());
        assertEquals("alt-2", answers.get(1).getAltId());
        assertEquals("سیب", answers.get(1).getAlternativeText());
        assertEquals(5, answers.get(1).getOrderIndex());
        assertEquals(1, storage.detailReads);
    }

    @Test
    void returnsNoQuestionForAnUnknownIdAndNoRowsForAnEmptyChapter() {
        assertTrue(facade.getSentenceCompletionQuestions(CHAPTER_ID).isEmpty());
        assertNull(facade.getSentenceCompletionQuestion("missing"));
        assertTrue(facade.getSentenceCompletionAlternatives("missing").isEmpty());
    }

    @Test
    void keepsTheQuestionWhenNoAlternativesWereSaved() {
        storage.detail = question(QUESTION_ID, CHAPTER_ID, 1);

        assertEquals(MODEL_ANSWER, facade.getSentenceCompletionQuestion(QUESTION_ID).getModelCompletion());
        assertTrue(facade.getSentenceCompletionAlternatives(QUESTION_ID).isEmpty());
    }

    @Test
    void skipsStorageForBlankIdentifiers() {
        assertTrue(facade.getSentenceCompletionQuestions(" ").isEmpty());
        assertTrue(facade.getSentenceCompletionQuestions(null).isEmpty());
        assertNull(facade.getSentenceCompletionQuestion(" "));
        assertTrue(facade.getSentenceCompletionAlternatives(null).isEmpty());
        assertEquals(0, storage.listReads);
        assertEquals(0, storage.detailReads);
    }

    @Test
    void reportsReadFailuresInsteadOfReturningEmptyData() {
        storage.failure = new DataAccessException("Could not load questions.", new SQLException("Test cause"));

        assertSame(storage.failure, assertThrows(DataAccessException.class,
                () -> facade.getSentenceCompletionQuestions(CHAPTER_ID)));
        assertSame(storage.failure, assertThrows(DataAccessException.class,
                () -> facade.getSentenceCompletionQuestion(QUESTION_ID)));
        assertSame(storage.failure, assertThrows(DataAccessException.class,
                () -> facade.getSentenceCompletionAlternatives(QUESTION_ID)));
    }

    @Test
    void reportsUnavailableReadService() {
        IBusinessFacade unwired = new BusinessFacade(null, null, null, null);

        assertThrows(DataAccessException.class, () -> unwired.getSentenceCompletionQuestions(CHAPTER_ID));
        assertThrows(DataAccessException.class, () -> unwired.getSentenceCompletionQuestion(QUESTION_ID));
    }

    private SentenceCompletionQuestion question(String id, String chapterId, int order) {
        return new SentenceCompletionQuestion(id, chapterId, PROMPT, order, SENTENCE, MODEL_ANSWER);
    }

    private SentenceCompletionQuestion questionWithAlternatives() {
        SentenceCompletionQuestion question = question(QUESTION_ID, CHAPTER_ID, 7);
        question.setAlternatives(Arrays.asList(
                new AlternativeCompletion("alt-1", QUESTION_ID, " برنج ", 2),
                new AlternativeCompletion("alt-2", QUESTION_ID, "سیب", 5)));
        return question;
    }

    private static class ReadStub extends InMemoryDALFacade {
        private SentenceCompletionQuestion detail;
        private DataAccessException failure;
        private String lastQuestionId;
        private int listReads;
        private int detailReads;

        @Override
        public List<Question> getQuestionsByChapterAndType(String chapterId, ExerciseType type) {
            listReads++;
            if (failure != null) {
                throw failure;
            }
            return super.getQuestionsByChapterAndType(chapterId, type);
        }

        @Override
        public SentenceCompletionQuestion getSentenceCompletionById(String questionId) {
            detailReads++;
            lastQuestionId = questionId;
            if (failure != null) {
                throw failure;
            }
            return detail;
        }
    }
}
