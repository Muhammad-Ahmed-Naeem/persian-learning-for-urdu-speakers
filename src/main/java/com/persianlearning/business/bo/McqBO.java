package com.persianlearning.business.bo;

import com.persianlearning.business.validation.McqValidator;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.McqOptionDTO;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.model.McqOption;
import com.persianlearning.model.MultipleChoiceQuestion;

import java.util.Collections;
import java.util.List;

// UC-05 BO - Ahmed Naeem
public class McqBO {

    private final IDALFacade dalFacade;

    public McqBO(IDALFacade dalFacade) {
        this.dalFacade = dalFacade;
    }

    public List<QuestionDTO> getQuestions(String chapterId) {
        // TODO: get questions from dalFacade and convert them to DTOs
        return Collections.emptyList();
    }

    public MultipleChoiceQuestion getQuestion(String questionId) {
        // TODO: find question and options by id from dalFacade
        return null;
    }

    public List<McqOptionDTO> getOptions(String questionId) {
        // TODO: fetch options for question and return DTO list
        return Collections.emptyList();
    }

    public ValidationResult createQuestion(String chapterId, String prompt, List<McqOption> options) {
        // TODO:
        // 1. validate with McqValidator
        // 2. check chapter exists
        // 3. save question and options using dalFacade
        return ValidationResult.ok();
    }

    public ValidationResult updateQuestion(String questionId, String prompt, List<McqOption> options) {
        // TODO: validate inputs and update question in database
        return ValidationResult.ok();
    }

    public String getDeleteWarning(String questionId) {
        // TODO: build confirmation message showing how many options will be deleted
        return "Are you sure you want to delete this multiple-choice question and all its options?";
    }

    public ValidationResult deleteQuestion(String questionId, boolean confirmed) {
        // TODO: if confirmed is true, delete question and options via dalFacade
        return ValidationResult.ok();
    }
}
