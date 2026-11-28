package com.persianlearning.dal.facade;

import com.persianlearning.dal.dao.IAlternativeAnswerDAO;
import com.persianlearning.dal.dao.IChapterComponentDAO;
import com.persianlearning.dal.dao.IChapterDAO;
import com.persianlearning.dal.dao.IExerciseAttemptDAO;
import com.persianlearning.dal.dao.IExerciseConfigDAO;
import com.persianlearning.dal.dao.IExerciseResultDAO;
import com.persianlearning.dal.dao.IGlossaryEntryDAO;
import com.persianlearning.dal.dao.ILearnerChapterDAO;
import com.persianlearning.dal.dao.IMatchingPairDAO;
import com.persianlearning.dal.dao.IMcqOptionDAO;
import com.persianlearning.dal.dao.IQuestionDAO;

public interface IDALFacade extends IChapterDAO, IChapterComponentDAO, IGlossaryEntryDAO,
        IQuestionDAO, IMcqOptionDAO, IMatchingPairDAO, IAlternativeAnswerDAO, IExerciseConfigDAO,
        ILearnerChapterDAO, IExerciseAttemptDAO, IExerciseResultDAO {
    boolean deleteChapterCascade(String id);
    boolean deleteQuestionCascade(String questionId);

    default boolean hasConfiguredQuestions(String chapterId) {
        return !loadConfiguredQuestionsForAttempt(chapterId).isEmpty();
    }
}
