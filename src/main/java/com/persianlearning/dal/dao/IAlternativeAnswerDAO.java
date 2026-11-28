package com.persianlearning.dal.dao;

import java.util.List;

import com.persianlearning.dto.AlternativeCompletion;
import com.persianlearning.dto.AlternativePersianTyping;
import com.persianlearning.dto.AlternativeTranslation;

public interface IAlternativeAnswerDAO {
    List<AlternativeCompletion> getCompletionsByQuestionId(String questionId);
    boolean addCompletion(AlternativeCompletion completion);
    boolean deleteCompletion(String altId);
    boolean deleteCompletionsByQuestionId(String questionId);

    List<AlternativeTranslation> getTranslationsByQuestionId(String questionId);
    boolean addTranslation(AlternativeTranslation translation);
    boolean deleteTranslation(String altId);
    boolean deleteTranslationsByQuestionId(String questionId);

    List<AlternativePersianTyping> getPersianTypingsByQuestionId(String questionId);
    boolean addPersianTyping(AlternativePersianTyping typing);
    boolean deletePersianTyping(String altId);
    boolean deletePersianTypingsByQuestionId(String questionId);
}
