package com.persianlearning.business.bo;

import com.persianlearning.business.validation.MatchingValidator;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.MatchingPairDTO;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.model.MatchingPair;
import com.persianlearning.model.VocabularyMatchingQuestion;

import java.util.Collections;
import java.util.List;

// UC-06 BO - Member 2
public class MatchingBO {

    private final IDALFacade dalFacade;

    public MatchingBO(IDALFacade dalFacade) {
        this.dalFacade = dalFacade;
    }

    public List<QuestionDTO> getQuestions(String chapterId) {
        // TODO: get matching questions from dalFacade and convert them to DTOs
        return Collections.emptyList();
    }

    public VocabularyMatchingQuestion getQuestion(String questionId) {
        // TODO: load matching question and its pairs by id from dalFacade
        return null;
    }

    public List<MatchingPairDTO> getPairs(String questionId) {
        // TODO: fetch pairs for this question from dalFacade as DTOs
        return Collections.emptyList();
    }

    public ValidationResult createQuestion(String chapterId, String prompt, List<MatchingPair> pairs) {
        // TODO:
        // 1. validate with MatchingValidator
        // 2. check chapter exists
        // 3. save question and pairs via dalFacade
        return ValidationResult.ok();
    }

    public ValidationResult updateQuestion(String questionId, String prompt, List<MatchingPair> pairs) {
        // TODO: validate inputs and update question and pairs in database
        return ValidationResult.ok();
    }

    public String getDeleteWarning(String questionId) {
        // TODO: return warning message for deleting matching question and pairs
        return "Are you sure you want to delete this matching question and its pairs?";
    }

    public ValidationResult deleteQuestion(String questionId, boolean confirmed) {
        // TODO: delete question and child pairs if confirmed is true
        return ValidationResult.ok();
    }
}
