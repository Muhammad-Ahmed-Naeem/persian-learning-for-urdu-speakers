package com.persianlearning.business.bo;

import com.persianlearning.business.validation.SentenceCompletionValidator;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.AlternativeAnswerDTO;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.model.AlternativeCompletion;
import com.persianlearning.model.SentenceCompletionQuestion;

import java.util.Collections;
import java.util.List;

// UC-07 BO - Member 3
public class SentenceCompletionBO {

    private final IDALFacade dalFacade;

    public SentenceCompletionBO(IDALFacade dalFacade) {
        this.dalFacade = dalFacade;
    }

    public List<QuestionDTO> getQuestions(String chapterId) {
        // TODO: get sentence completion questions from dalFacade and convert them to DTOs
        return Collections.emptyList();
    }

    public SentenceCompletionQuestion getQuestion(String questionId) {
        // TODO: load sentence completion question and its alternatives by id from dalFacade
        return null;
    }

    public List<AlternativeAnswerDTO> getAlternatives(String questionId) {
        // TODO: fetch accepted alternative completions for this question as DTOs
        return Collections.emptyList();
    }

    public ValidationResult createQuestion(String chapterId, String prompt, String sentence, String modelCompletion, List<AlternativeCompletion> alternatives) {
        // TODO:
        // 1. validate with SentenceCompletionValidator
        // 2. check chapter exists
        // 3. save question and alternative completions via dalFacade
        return ValidationResult.ok();
    }

    public ValidationResult updateQuestion(String questionId, String prompt, String sentence, String modelCompletion, List<AlternativeCompletion> alternatives) {
        // TODO: validate inputs and update question and alternatives in database
        return ValidationResult.ok();
    }

    public String getDeleteWarning(String questionId) {
        // TODO: return warning message for deleting sentence completion question and alternatives
        return "Are you sure you want to delete this sentence-completion question and its alternative completions?";
    }

    public ValidationResult deleteQuestion(String questionId, boolean confirmed) {
        // TODO: delete question and alternatives if confirmed is true
        return ValidationResult.ok();
    }
}
