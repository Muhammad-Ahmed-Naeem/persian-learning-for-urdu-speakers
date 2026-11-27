package com.persianlearning.business.bo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.persianlearning.business.exception.ChapterNotFoundException;
import com.persianlearning.business.exception.DeletionNotConfirmedException;
import com.persianlearning.business.exception.DuplicateAcceptedAnswerException;
import com.persianlearning.business.exception.InvalidDisplayOrderException;
import com.persianlearning.business.exception.QuestionNotFoundException;
import com.persianlearning.business.validation.SentenceCompletionValidator;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dal.exception.DuplicateAlternativeCompletionException;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.AlternativeAnswerDTO;
import com.persianlearning.dto.AlternativeCompletion;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.Question;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.dto.SentenceCompletionQuestion;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

// UC-07 BO - Member 3
public class SentenceCompletionBO extends Observable {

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
            throw new ChapterNotFoundException("chapterId", "Chapter was not found. Choose an existing chapter before saving the question.");
        }
        return saveQuestion(UUID.randomUUID().toString(), chapterId.trim(), prompt, sentence,
                modelCompletion, alternatives);
    }

    public ValidationResult updateQuestion(String questionId, String prompt, String sentence,
                                           String modelCompletion, List<AlternativeCompletion> alternatives) {
        if (questionId == null || questionId.trim().isEmpty()) {
            throw new QuestionNotFoundException("questionId", "Question was not found. Select a saved sentence-completion question and try again.");
        }
        return saveQuestion(questionId.trim(), null, prompt, sentence, modelCompletion, alternatives);
    }

    private ValidationResult saveQuestion(String questionId, String chapterId, String prompt, String sentence,
                                          String modelCompletion, List<AlternativeCompletion> alternatives) {
        SentenceCompletionValidator.validate(prompt, sentence, modelCompletion, alternatives);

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
            if (!dalFacade.saveSentenceCompletion(question, creating)) {
                if (creating) {
                    throw new ChapterNotFoundException("chapterId",
                            "Chapter was not found. Choose an existing chapter before saving the question.");
                }
                throw new QuestionNotFoundException("questionId",
                        "Question was not found. Select a saved sentence-completion question and try again.");
            }
        } catch (DuplicateAlternativeCompletionException duplicate) {
            throw new DuplicateAcceptedAnswerException("alternatives",
                    "That accepted completion is repeated. Remove the duplicate and try again.");
        } catch (ChapterNotFoundException failure) {
            throw failure;
        } catch (QuestionNotFoundException failure) {
            throw failure;
        } catch (RuntimeException failure) {
            throw new DataAccessException("Could not save the sentence-completion question. Nothing was stored.", failure);
        }
        notifyObservers();
        return ValidationResult.ok();
    }

    public ValidationResult moveQuestion(String chapterId, String questionId, int direction) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            throw new ChapterNotFoundException("chapterId", "Chapter was not found. Choose an existing chapter before changing question order.");
        }
        if (questionId == null || questionId.trim().isEmpty()) {
            throw new QuestionNotFoundException("questionId", "Question was not found. Select a saved sentence-completion question and try again.");
        }
        if (direction != -1 && direction != 1) {
            throw new InvalidDisplayOrderException("displayOrder", "Display order must move up or down by one position. Choose a saved question and try again.");
        }
        try {
            if (!dalFacade.moveSentenceCompletionQuestion(chapterId.trim(), questionId.trim(), direction)) {
                throw new InvalidDisplayOrderException("displayOrder", "Display order cannot change in that direction. Select another question and try again.");
            }
        } catch (InvalidDisplayOrderException failure) {
            throw failure;
        } catch (RuntimeException failure) {
            throw new DataAccessException("Could not save the question order. The previous order was restored.", failure);
        }
        notifyObservers();
        return ValidationResult.ok();
    }

    public String getDeleteWarning(String questionId) {
        SentenceCompletionQuestion question = getQuestion(questionId);
        if (question == null) {
            throw new QuestionNotFoundException("questionId", "Question was not found. Select a saved sentence-completion question and try again.");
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
        if (questionId == null || questionId.trim().isEmpty()) {
            throw new QuestionNotFoundException("questionId", "Question was not found. Select a saved sentence-completion question and try again.");
        }
        if (!confirmed) {
            throw new DeletionNotConfirmedException("confirmation", "Deletion was not confirmed. The question and its accepted completions were left unchanged.");
        }
        try {
            if (!dalFacade.deleteSentenceCompletionQuestion(questionId.trim())) {
                throw new QuestionNotFoundException("questionId", "Question was not found. Select a saved sentence-completion question and try again.");
            }
        } catch (QuestionNotFoundException failure) {
            throw failure;
        } catch (RuntimeException failure) {
            throw new DataAccessException("Could not delete the sentence-completion question. The saved question was left unchanged.", failure);
        }
        notifyObservers();
        return ValidationResult.ok();
    }

    @Override
    protected void dispatch(Observer observer) {
        observer.update(this);
    }
}
