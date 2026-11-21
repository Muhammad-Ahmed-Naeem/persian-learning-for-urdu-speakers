package com.persianlearning.dal.dao.mysql;

import com.persianlearning.dal.dao.IAlternativeAnswerDAO;
import com.persianlearning.model.AlternativeCompletion;
import com.persianlearning.model.AlternativeTranslation;

import java.util.Collections;
import java.util.List;

// DAO for tables alternative_completion (UC-07) and alternative_translation (UC-08)
// Prototypes only - Member 3 and Member 4 will implement their respective methods
public class AlternativeAnswerMySQLDAO implements IAlternativeAnswerDAO {

    // UC-07: Sentence completion alternatives (Member 3)

    @Override
    public List<AlternativeCompletion> getCompletionsByQuestionId(String questionId) {
        // TODO: Member 3 implement query from alternative_completion table by questionId
        return Collections.emptyList();
    }

    @Override
    public boolean addCompletion(AlternativeCompletion completion) {
        // TODO: Member 3 implement insert into alternative_completion table
        return false;
    }

    @Override
    public boolean deleteCompletion(String altId) {
        // TODO: Member 3 implement delete from alternative_completion by altId
        return false;
    }

    @Override
    public boolean deleteCompletionsByQuestionId(String questionId) {
        // TODO: Member 3 implement delete all alternatives for questionId
        return false;
    }

    // UC-08: Translation alternatives (Member 4)

    @Override
    public List<AlternativeTranslation> getTranslationsByQuestionId(String questionId) {
        // TODO: Member 4 implement query from alternative_translation table by questionId
        return Collections.emptyList();
    }

    @Override
    public boolean addTranslation(AlternativeTranslation translation) {
        // TODO: Member 4 implement insert into alternative_translation table
        return false;
    }

    @Override
    public boolean deleteTranslation(String altId) {
        // TODO: Member 4 implement delete from alternative_translation by altId
        return false;
    }

    @Override
    public boolean deleteTranslationsByQuestionId(String questionId) {
        // TODO: Member 4 implement delete all translation alternatives for questionId
        return false;
    }
}
