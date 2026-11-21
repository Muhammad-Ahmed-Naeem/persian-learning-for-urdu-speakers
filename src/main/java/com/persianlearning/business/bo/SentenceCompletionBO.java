package com.persianlearning.business.bo;

import com.persianlearning.business.validation.SentenceCompletionValidator;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dal.exception.DuplicateAlternativeCompletionException;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.AlternativeAnswerDTO;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.model.AlternativeCompletion;
import com.persianlearning.model.ExerciseType;
import com.persianlearning.model.Question;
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
    private static final String QUESTION_NOT_FOUND = "The selected sentence-completion question was not found.";

    private final IDALFacade dalFacade;

    public SentenceCompletionBO(IDALFacade dalFacade) {
        this.dalFacade = dalFacade;
    }

    public List<QuestionDTO> getQuestions(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return Collections.emptyList();
        }

        List<QuestionDTO> questions = new ArrayList<>();
        for (Question saved : dalFacade.getQuestionsByChapterAndType(chapterId.trim(), ExerciseType.SENTENCE_COMPLETION)) {
            QuestionDTO question = new QuestionDTO(saved.getQuestionId(), saved.getChapterId(),
                    saved.getExerciseType(), saved.getPrompt(), saved.getDisplayOrder());
            question.setIncompleteSentence(saved.getIncompleteSentence());
            question.setModelAnswer(saved.getModelAnswer());
            questions.add(question);
        }
        return questions;
    }

    public SentenceCompletionQuestion getQuestion(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return null;
        }
        return dalFacade.getSentenceCompletionById(questionId.trim());
    }

    public List<AlternativeAnswerDTO> getAlternatives(String questionId) {
        SentenceCompletionQuestion question = getQuestion(questionId);
        if (question == null) {
            return Collections.emptyList();
        }

        List<AlternativeAnswerDTO> alternatives = new ArrayList<>();
        for (AlternativeCompletion answer : question.getAlternatives()) {
            alternatives.add(new AlternativeAnswerDTO(answer.getAltId(), answer.getAlternativeText(),
                    answer.getOrderIndex()));
        }
        return alternatives;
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
            return ValidationResult.error("questionId", QUESTION_NOT_FOUND);
        } catch (DuplicateAlternativeCompletionException duplicate) {
            return ValidationResult.error("alternatives",
                    "Each accepted completion must be different, including the model completion.");
        } catch (DataAccessException failure) {
            LOGGER.log(Level.WARNING, "Could not confirm the sentence-completion save.", failure);
            return ValidationResult.error("general",
                    "Could not confirm the save. Reload the question list before trying again.");
        }
    }

    public ValidationResult moveQuestion(String chapterId, String questionId, int direction) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return ValidationResult.error("chapterId", "Select a chapter first.");
        }
        if (questionId == null || questionId.trim().isEmpty()) {
            return ValidationResult.error("questionId", "Select a question to move.");
        }
        if (direction != -1 && direction != 1) {
            return ValidationResult.error("direction", "Move the question up or down by one position.");
        }

        try {
            if (dalFacade.moveSentenceCompletionQuestion(chapterId.trim(), questionId.trim(), direction)) {
                return ValidationResult.ok();
            }
            return ValidationResult.error("order", "This question could not move in that direction. Select Reload to check the list.");
        } catch (DataAccessException failure) {
            LOGGER.log(Level.WARNING, "Could not confirm the sentence-completion order.", failure);
            return ValidationResult.error("general",
                    "Could not confirm the new order. Select Reload to check the list before trying again.");
        }
    }

    public String getDeleteWarning(String questionId) {
        SentenceCompletionQuestion question = getQuestion(questionId);
        if (question == null) {
            throw new IllegalArgumentException(QUESTION_NOT_FOUND);
        }

        // Tasdeeq se pehle hataaye jane wale jawabat dikhao.
        StringBuilder warning = new StringBuilder(
                "Deleting this question permanently removes its model completion and all saved alternatives.\n\n");
        warning.append("Model completion: ").append(question.getModelCompletion());
        if (question.getAlternatives().isEmpty()) {
            warning.append("\nSaved alternatives: none.");
        } else {
            warning.append("\nSaved alternatives:");
            for (AlternativeCompletion alternative : question.getAlternatives()) {
                warning.append("\n- ").append(alternative.getAlternativeText());
            }
        }
        warning.append("\n\nDelete this question?");
        return warning.toString();
    }

    public ValidationResult deleteQuestion(String questionId, boolean confirmed) {
        if (!confirmed) {
            return ValidationResult.error("confirmation", "Deletion was not confirmed.");
        }
        if (questionId == null || questionId.trim().isEmpty()) {
            return ValidationResult.error("questionId", "Select a question before deleting.");
        }

        try {
            if (dalFacade.deleteSentenceCompletionQuestion(questionId.trim())) {
                return ValidationResult.ok();
            }
            return ValidationResult.error("questionId", QUESTION_NOT_FOUND);
        } catch (DataAccessException failure) {
            LOGGER.log(Level.WARNING, "Could not confirm the sentence-completion deletion.", failure);
            return ValidationResult.error("general",
                    "Could not confirm the deletion. Reload the question list before trying again.");
        }
    }
}
