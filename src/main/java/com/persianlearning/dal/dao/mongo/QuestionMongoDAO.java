package com.persianlearning.dal.dao.mongo;

import com.persianlearning.dal.dao.IQuestionDAO;
import com.persianlearning.model.ExerciseType;
import com.persianlearning.model.Question;

import java.util.Collections;
import java.util.List;

// MongoDb support in iter2
public class QuestionMongoDAO implements IQuestionDAO {

    @Override
    public List<Question> getQuestionsByChapterId(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return Collections.emptyList();
    }

    @Override
    public List<Question> getQuestionsByChapterAndType(String chapterId, ExerciseType type) {
        if (chapterId == null || type == null) {
            return Collections.emptyList();
        }
        return Collections.emptyList();
    }

    @Override
    public Question getQuestionById(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return null;
        }
        return null;
    }

    @Override
    public boolean addQuestion(Question question) {
        if (question == null) {
            return false;
        }
        return true;
    }

    @Override
    public boolean updateQuestion(Question question) {
        if (question == null || question.getQuestionId() == null) {
            return false;
        }
        return true;
    }

    @Override
    public boolean deleteQuestion(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return false;
        }
        return true;
    }

    @Override
    public boolean deleteQuestionsByChapterId(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return false;
        }
        return true;
    }

    @Override
    public boolean updateQuestionOrder(String questionId, int newOrder) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return false;
        }
        return true;
    }
}
