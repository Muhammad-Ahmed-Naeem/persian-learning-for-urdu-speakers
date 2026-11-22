package com.persianlearning.dal.factory;

import com.persianlearning.dal.dao.IAlternativeAnswerDAO;
import com.persianlearning.dal.dao.IChapterDAO;
import com.persianlearning.dal.dao.IChapterComponentDAO;
import com.persianlearning.dal.dao.IExerciseConfigDAO;
import com.persianlearning.dal.dao.IGlossaryEntryDAO;
import com.persianlearning.dal.dao.IMatchingPairDAO;
import com.persianlearning.dal.dao.IMcqOptionDAO;
import com.persianlearning.dal.dao.IQuestionDAO;
import com.persianlearning.dal.dao.mongo.ChapterMongoDAO;
import com.persianlearning.dal.dao.mongo.ChapterComponentMongoDAO;
import com.persianlearning.dal.dao.mongo.GlossaryEntryMongoDAO;
import com.persianlearning.dal.dao.mongo.McqOptionMongoDAO;
import com.persianlearning.dal.dao.mongo.QuestionMongoDAO;

public class MongoDAOFactory extends AbstractDAOFactory {

    public MongoDAOFactory() {
    }

    @Override
    public IChapterDAO createChapterDAO() {
        return new ChapterMongoDAO();
    }

    @Override
    public IChapterComponentDAO createChapterComponentDAO() {
        return new ChapterComponentMongoDAO();
    }

    @Override
    public IGlossaryEntryDAO createGlossaryEntryDAO() {
        return new GlossaryEntryMongoDAO();
    }

    @Override
    public IQuestionDAO createQuestionDAO() {
        return new QuestionMongoDAO();
    }

    @Override
    public IMcqOptionDAO createMcqOptionDAO() {
        return new McqOptionMongoDAO();
    }

    @Override
    public IMatchingPairDAO createMatchingPairDAO() {
        return null;
    }

    @Override
    public IAlternativeAnswerDAO createAlternativeAnswerDAO() {
        return null;
    }

    @Override
    public IExerciseConfigDAO createExerciseConfigDAO() {
        return null;
    }
}
