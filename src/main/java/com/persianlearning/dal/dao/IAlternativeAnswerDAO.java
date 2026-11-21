package com.persianlearning.dal.dao;

import com.persianlearning.model.AlternativeCompletion;
import com.persianlearning.model.AlternativeTranslation;
import java.util.List;

public interface IAlternativeAnswerDAO {
    List<AlternativeCompletion> getCompletionsByQuestionId(String questionId);
    boolean addCompletion(AlternativeCompletion completion);
    boolean deleteCompletion(String altId);
    boolean deleteCompletionsByQuestionId(String questionId);

    List<AlternativeTranslation> getTranslationsByQuestionId(String questionId);
    boolean addTranslation(AlternativeTranslation translation);
    boolean deleteTranslation(String altId);
    boolean deleteTranslationsByQuestionId(String questionId);
}
