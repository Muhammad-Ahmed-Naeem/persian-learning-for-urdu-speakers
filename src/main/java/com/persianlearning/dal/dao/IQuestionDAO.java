package com.persianlearning.dal.dao;

import com.persianlearning.model.ExerciseType;
import com.persianlearning.model.Question;
import java.util.List;

public interface IQuestionDAO {
    List<Question> getQuestionsByChapterId(String chapterId);
    List<Question> getQuestionsByChapterAndType(String chapterId, ExerciseType type);
    Question getQuestionById(String questionId);
    boolean addQuestion(Question question);
    boolean updateQuestion(Question question);
    boolean deleteQuestion(String questionId);
    boolean deleteQuestionsByChapterId(String chapterId);
    boolean updateQuestionOrder(String questionId, int newOrder);
}
