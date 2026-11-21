package com.persianlearning.business.bo;

import com.persianlearning.business.validation.SentenceCompletionValidator;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.AlternativeAnswerDTO;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.model.AlternativeCompletion;
import com.persianlearning.model.SentenceCompletionQuestion;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

// UC-07 BO - Member 3
public class SentenceCompletionBO {

    private static final Logger LOGGER = Logger.getLogger(SentenceCompletionBO.class.getName());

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

    public ValidationResult createQuestion(String chapterId, String prompt, String sentence,
                                           String modelCompletion, List<AlternativeCompletion> alternatives) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return ValidationResult.error("chapterId", "Select a chapter before saving.");
        }
        return saveQuestion(UUID.randomUUID().toString(), chapterId.trim(), prompt, sentence,
                modelCompletion, alternatives);
    }

    public ValidationResult updateQuestion(String questionId, String prompt, String sentence,
                                           String modelCompletion, List<AlternativeCompletion> alternatives) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return ValidationResult.error("questionId", "Select a question before saving.");
        }
        return saveQuestion(questionId.trim(), null, prompt, sentence, modelCompletion, alternatives);
    }

    private ValidationResult saveQuestion(String questionId, String chapterId, String prompt, String sentence,
                                          String modelCompletion, List<AlternativeCompletion> alternatives) {
        ValidationResult validation = SentenceCompletionValidator.validate(prompt, sentence,
                modelCompletion, alternatives);
        if (!validation.isValid()) {
            return validation;
        }

        boolean creating = chapterId != null;
        SentenceCompletionQuestion question = new SentenceCompletionQuestion(questionId, chapterId,
                prompt, 0, sentence, modelCompletion);
        List<AlternativeCompletion> ordered = new ArrayList<>();
        if (alternatives != null) {
            // Form mein jo order hai, usi tarah jawabat save karo.
            int position = 1;
            for (AlternativeCompletion alternative : alternatives) {
                ordered.add(new AlternativeCompletion(UUID.randomUUID().toString(), questionId,
                        alternative.getAlternativeText(), position));
                position++;
            }
        }
        question.setAlternatives(ordered);

        try {
            if (dalFacade.saveSentenceCompletion(question, creating)) {
                return ValidationResult.ok();
            }
            if (creating) {
                return ValidationResult.error("chapterId",
                        "Select an existing chapter with Sentence Completion enabled.");
            }
            return ValidationResult.error("questionId", "The selected sentence-completion question was not found.");
        } catch (DataAccessException failure) {
            LOGGER.log(Level.WARNING, "Could not confirm the sentence-completion save.", failure);
            return ValidationResult.error("general",
                    "Could not confirm the save. Reload the question list before trying again.");
        }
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
