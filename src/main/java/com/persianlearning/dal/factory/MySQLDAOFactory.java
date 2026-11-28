package com.persianlearning.dal.factory;

import com.persianlearning.dal.dao.IAlternativeAnswerDAO;
import com.persianlearning.dal.dao.IChapterComponentDAO;
import com.persianlearning.dal.dao.IChapterDAO;
import com.persianlearning.dal.dao.IExerciseConfigDAO;
import com.persianlearning.dal.dao.IGlossaryEntryDAO;
import com.persianlearning.dal.dao.IMatchingPairDAO;
import com.persianlearning.dal.dao.IMcqOptionDAO;
import com.persianlearning.dal.dao.IQuestionDAO;
import com.persianlearning.dal.dao.mysql.AlternativeAnswerMySQLDAO;
import com.persianlearning.dal.dao.mysql.ChapterComponentMySQLDAO;
import com.persianlearning.dal.dao.mysql.ChapterMySQLDAO;
import com.persianlearning.dal.dao.mysql.ExerciseConfigMySQLDAO;
import com.persianlearning.dal.dao.mysql.GlossaryEntryMySQLDAO;
import com.persianlearning.dal.dao.mysql.MatchingPairMySQLDAO;
import com.persianlearning.dal.dao.mysql.McqOptionMySQLDAO;
import com.persianlearning.dal.dao.mysql.QuestionMySQLDAO;

public class MySQLDAOFactory extends AbstractDAOFactory {

    public MySQLDAOFactory() {
    }

    @Override
    public IChapterDAO createChapterDAO() {
        return new ChapterMySQLDAO();
    }

    @Override
    public IChapterComponentDAO createChapterComponentDAO() {
        return new ChapterComponentMySQLDAO();
    }

    @Override
    public IGlossaryEntryDAO createGlossaryEntryDAO() {
        return new GlossaryEntryMySQLDAO();
    }

    @Override
    public IQuestionDAO createQuestionDAO() {
        return new QuestionMySQLDAO();
    }

    @Override
    public IMcqOptionDAO createMcqOptionDAO() {
        return new McqOptionMySQLDAO();
    }

    @Override
    public IMatchingPairDAO createMatchingPairDAO() {
        return new MatchingPairMySQLDAO();
    }

    @Override
    public IAlternativeAnswerDAO createAlternativeAnswerDAO() {
        return new AlternativeAnswerMySQLDAO();
    }

    @Override
    public IExerciseConfigDAO createExerciseConfigDAO() {
        return new ExerciseConfigMySQLDAO();
    }

    // Iteration 3 DAOs
    @Override
    public com.persianlearning.dal.dao.ILearnerChapterDAO createLearnerChapterDAO() {
        return new com.persianlearning.dal.dao.mysql.LearnerChapterMySQLDAO();
    }

    @Override
    public com.persianlearning.dal.dao.IExerciseAttemptDAO createExerciseAttemptDAO() {
        return new com.persianlearning.dal.dao.mysql.ExerciseAttemptMySQLDAO();
    }

    @Override
    public com.persianlearning.dal.dao.IExerciseResultDAO createExerciseResultDAO() {
        return new com.persianlearning.dal.dao.mysql.ExerciseResultMySQLDAO();
    }
}
