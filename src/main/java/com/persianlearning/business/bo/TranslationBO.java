package com.persianlearning.business.bo;

import com.persianlearning.business.validation.TranslationValidator;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.AlternativeAnswerDTO;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.model.AlternativeTranslation;
import com.persianlearning.model.TranslationQuestion;

import java.util.Collections;
import java.util.List;

// UC-08 BO - Member 4
public class TranslationBO {

    private final IDALFacade dalFacade;

    public TranslationBO(IDALFacade dalFacade) {
        this.dalFacade = dalFacade;
    }

    public List<QuestionDTO> getQuestions(String chapterId) {
        // TODO: get translation questions from dalFacade and convert them to DTOs
        return Collections.emptyList();
    }

    public TranslationQuestion getQuestion(String questionId) {
        // TODO: load translation question and its alternatives by id from dalFacade
        return null;
    }

    public List<AlternativeAnswerDTO> getAlternatives(String questionId) {
        // TODO: fetch accepted alternative translations for this question as DTOs
        return Collections.emptyList();
    }

    public ValidationResult createQuestion(String chapterId, String prompt, String sourceText, String modelTranslation, List<AlternativeTranslation> alternatives) {
        // TODO:
        // 1. validate with TranslationValidator
        // 2. check chapter exists
        // 3. save question and alternative translations via dalFacade
        return ValidationResult.ok();
    }

    public ValidationResult updateQuestion(String questionId, String prompt, String sourceText, String modelTranslation, List<AlternativeTranslation> alternatives) {
        // TODO: validate inputs and update question and alternatives in database
        return ValidationResult.ok();
    }

    public String getDeleteWarning(String questionId) {
        // TODO: return warning message for deleting translation question and alternatives
        return "Are you sure you want to delete this translation question and its alternative translations?";
    }

    public ValidationResult deleteQuestion(String questionId, boolean confirmed) {
        // TODO: delete question and alternatives if confirmed is true
        return ValidationResult.ok();
    }
}
