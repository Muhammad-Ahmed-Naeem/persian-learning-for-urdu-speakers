package com.persianlearning.dal.dao;

import java.util.List;

import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.Question;
import com.persianlearning.dto.SentenceCompletionQuestion;

public interface IQuestionDAO {
    List<Question> getQuestionsByChapterId(String chapterId);
    List<Question> getQuestionsByChapterAndType(String chapterId, ExerciseType type);
    Question getQuestionById(String questionId);
    boolean addQuestion(Question question);
    boolean updateQuestion(Question question);
    boolean deleteQuestion(String questionId);
    boolean deleteQuestionsByChapterId(String chapterId);
    boolean updateQuestionOrder(String questionId, int newOrder);

    default SentenceCompletionQuestion getSentenceCompletionById(String questionId) {
        throw new DataAccessException("Sentence-completion storage is unavailable.", null);
    }

    default boolean saveSentenceCompletion(SentenceCompletionQuestion question, boolean creating) {
        throw new DataAccessException("Sentence-completion storage is unavailable.", null);
    }

    default boolean moveSentenceCompletionQuestion(String chapterId, String questionId, int direction) {
        throw new DataAccessException("Sentence-completion storage is unavailable.", null);
    }

    default boolean deleteSentenceCompletionQuestion(String questionId) {
        throw new DataAccessException("Sentence-completion storage is unavailable.", null);
    }
}
