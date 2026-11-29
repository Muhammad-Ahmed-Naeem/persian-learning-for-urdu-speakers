package com.persianlearning.dal.facade;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.persianlearning.business.bo.LearnerChapterBO;
import com.persianlearning.dal.dao.mysql.ExerciseAttemptMySQLDAO;
import com.persianlearning.dal.dao.mysql.LearnerChapterMySQLDAO;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.Question;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfiguredQuestionLoadingTest {
    private static final String CHAPTER_ID = "chapter-1";

    @Test
    void fallbackOnlyLoadsEnabledQuestionsForTheChapterInSavedOrder() {
        Question first = question("first", CHAPTER_ID, ExerciseType.TRANSLATION, 2);
        Question last = question("last", CHAPTER_ID, ExerciseType.MULTIPLE_CHOICE, 8);
        Question disabled = question("disabled", CHAPTER_ID, ExerciseType.SENTENCE_COMPLETION, 3);
        Question elsewhere = question("elsewhere", "chapter-2", ExerciseType.MULTIPLE_CHOICE, 1);
        InMemoryDALFacade storage = new QuestionStorage(last, disabled, elsewhere, first);
        storage.saveConfiguredTypes(CHAPTER_ID, Arrays.asList(ExerciseType.MULTIPLE_CHOICE, ExerciseType.TRANSLATION));
        DALFacade facade = new DALFacade(null, null, null, storage, null, null, null, storage);

        assertEquals(Arrays.asList(first, last), facade.loadConfiguredQuestionsForAttempt(" " + CHAPTER_ID + " "));
        assertTrue(new LearnerChapterBO(facade).hasQuestions(CHAPTER_ID));
    }

    @Test
    void savedQuestionsOfDisabledTypesCannotStartAnAttempt() {
        InMemoryDALFacade storage = new QuestionStorage(question("q1", CHAPTER_ID, ExerciseType.MULTIPLE_CHOICE, 1));
        storage.saveConfiguredTypes(CHAPTER_ID, Collections.singletonList(ExerciseType.TRANSLATION));
        DALFacade facade = new DALFacade(null, null, null, storage, null, null, null, storage);

        assertTrue(facade.loadConfiguredQuestionsForAttempt(CHAPTER_ID).isEmpty());
        assertFalse(new LearnerChapterBO(facade).hasQuestions(CHAPTER_ID));
    }

    @Test
    void blankChapterIdsDoNotCallStorage() {
        ConfiguredQuestionSource source = new ConfiguredQuestionSource();
        DALFacade facade = facadeUsing(source);

        assertFalse(new LearnerChapterBO(facade).hasQuestions(null));
        assertTrue(facade.loadConfiguredQuestionsForAttempt("  ").isEmpty());
        assertEquals(0, source.calls);
    }

    @Test
    void learnerAndAttemptUseTheSameConfiguredQuestionDao() {
        ConfiguredQuestionSource source = new ConfiguredQuestionSource();
        DALFacade facade = facadeUsing(source);
        LearnerChapterBO learner = new LearnerChapterBO(facade);

        assertFalse(learner.hasQuestions(CHAPTER_ID));
        source.questions = Collections.singletonList(question("q1", CHAPTER_ID, ExerciseType.TRANSLATION, 2));
        assertTrue(learner.hasQuestions(" " + CHAPTER_ID + " "));
        assertEquals(source.questions, facade.loadConfiguredQuestionsForAttempt(CHAPTER_ID));
        assertEquals(3, source.calls);
    }

    @Test
    void storageFailureIsVisibleToLearnerInsteadOfLookingLikeAnEmptyChapter() {
        ConfiguredQuestionSource source = new ConfiguredQuestionSource();
        source.failure = new DataAccessException("Test database failure", null);
        LearnerChapterBO learner = new LearnerChapterBO(facadeUsing(source));

        assertSame(source.failure, assertThrows(DataAccessException.class, () -> learner.hasQuestions(CHAPTER_ID)));
    }

    @Test
    void learnerUsesItsDaoWhenTheApplicationDoesNotSupplyAnAttemptDao() {
        DataAccessException failure = new DataAccessException("Test learner query failed", null);
        LearnerChapterMySQLDAO learnerDao = new LearnerChapterMySQLDAO() {
            @Override
            public boolean hasConfiguredQuestions(String chapterId) {
                if (CHAPTER_ID.equals(chapterId)) {
                    return true;
                }
                throw failure;
            }
        };
        DALFacade facade = new DALFacade(null, null, null, null, null, null, null, null, learnerDao, null, null);
        LearnerChapterBO learner = new LearnerChapterBO(facade);

        assertTrue(learner.hasQuestions(CHAPTER_ID));
        assertSame(failure, assertThrows(DataAccessException.class, () -> learner.hasQuestions("unavailable")));
    }

    private static DALFacade facadeUsing(ConfiguredQuestionSource source) {
        return new DALFacade(null, null, null, null, null, null, null, null,
                new LearnerChapterMySQLDAO(), source, null);
    }

    private static Question question(String id, String chapterId, ExerciseType type, int order) {
        return new Question(id, chapterId, type, "Prompt for " + id, order);
    }

    private static class ConfiguredQuestionSource extends ExerciseAttemptMySQLDAO {
        private List<Question> questions = Collections.emptyList();
        private DataAccessException failure;
        private int calls;

        @Override
        public List<Question> loadConfiguredQuestionsForAttempt(String chapterId) {
            assertEquals(CHAPTER_ID, chapterId);
            calls++;
            if (failure != null) {
                throw failure;
            }
            return questions;
        }
    }

    private static class QuestionStorage extends InMemoryDALFacade {
        private final List<Question> questions;

        QuestionStorage(Question... questions) {
            this.questions = Arrays.asList(questions);
        }

        @Override
        public List<Question> getQuestionsByChapterId(String chapterId) {
            assertEquals(CHAPTER_ID, chapterId);
            return questions;
        }
    }
}
