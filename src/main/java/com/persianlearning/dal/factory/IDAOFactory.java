package com.persianlearning.dal.factory;

import com.persianlearning.dal.dao.IAlternativeAnswerDAO;
import com.persianlearning.dal.dao.IChapterComponentDAO;
import com.persianlearning.dal.dao.IChapterDAO;
import com.persianlearning.dal.dao.IExerciseConfigDAO;
import com.persianlearning.dal.dao.IGlossaryEntryDAO;
import com.persianlearning.dal.dao.IMatchingPairDAO;
import com.persianlearning.dal.dao.IMcqOptionDAO;
import com.persianlearning.dal.dao.IQuestionDAO;

public interface IDAOFactory {
    IChapterDAO createChapterDAO();
    IChapterComponentDAO createChapterComponentDAO();
    IGlossaryEntryDAO createGlossaryEntryDAO();

    // Iteration 2 DAOs
    IQuestionDAO createQuestionDAO();
    IMcqOptionDAO createMcqOptionDAO();
    IMatchingPairDAO createMatchingPairDAO();
    IAlternativeAnswerDAO createAlternativeAnswerDAO();
    IExerciseConfigDAO createExerciseConfigDAO();

    // Iteration 3 DAOs
    com.persianlearning.dal.dao.ILearnerChapterDAO createLearnerChapterDAO();
    com.persianlearning.dal.dao.IExerciseAttemptDAO createExerciseAttemptDAO();
    com.persianlearning.dal.dao.IExerciseResultDAO createExerciseResultDAO();
}
