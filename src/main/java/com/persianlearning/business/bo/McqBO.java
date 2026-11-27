package com.persianlearning.business.bo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import com.persianlearning.business.exception.BlankOptionException;
import com.persianlearning.business.exception.BlankPromptException;
import com.persianlearning.business.exception.ChapterNotFoundException;
import com.persianlearning.business.exception.DeletionNotConfirmedException;
import com.persianlearning.business.exception.DuplicateOptionException;
import com.persianlearning.business.exception.InsufficientOptionsException;
import com.persianlearning.business.exception.InvalidDisplayOrderException;
import com.persianlearning.business.exception.MultipleCorrectOptionsException;
import com.persianlearning.business.exception.NoCorrectOptionException;
import com.persianlearning.business.exception.QuestionNotFoundException;
import com.persianlearning.business.validation.McqValidator;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.McqOption;
import com.persianlearning.dto.McqOptionDTO;
import com.persianlearning.dto.MultipleChoiceQuestion;
import com.persianlearning.dto.Question;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

// BO for Uc5 Mcqs

public class McqBO extends Observable {

    private final IDALFacade dalFacade;

    public McqBO(IDALFacade dalFacade) {
        if (dalFacade == null) {
            throw new IllegalArgumentException("DAL facade cannot be null.");
        }
        this.dalFacade = dalFacade;
    }

    // returns all Mcqs for a chapter mapped to DTOs for ui layer
    public List<QuestionDTO> getQuestions(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return Collections.emptyList();
        }

        List<QuestionDTO> dtoList = new ArrayList<>();
        try {
            // fetch only qs of type MULTIPLE_CHOICE for this chapter
            List<Question> questions = dalFacade.getQuestionsByChapterAndType(chapterId.trim(), ExerciseType.MULTIPLE_CHOICE);
            if (questions == null) {
                return Collections.emptyList();
            }

            for (Question q : questions) {
                QuestionDTO dto = new QuestionDTO(
                        q.getQuestionId(),
                        q.getChapterId(),
                        q.getExerciseType(),
                        q.getPrompt(),
                        q.getDisplayOrder()
                );

                // load child options for this question so DTO has full data
                List<McqOptionDTO> optionDTOs = getOptions(q.getQuestionId());
                dto.setOptions(optionDTOs);
                dtoList.add(dto);
            }
        } catch (Exception e) {
            System.err.println("Error loading MCQs for chapter " + chapterId + ": " + e.getMessage());
            e.printStackTrace();
        }

        return dtoList;
    }

    // loads a single complete mcq domain object including its options
    public MultipleChoiceQuestion getQuestion(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return null;
        }

        try {
            Question baseQ = dalFacade.getQuestionById(questionId.trim());
            if (baseQ == null || baseQ.getExerciseType() != ExerciseType.MULTIPLE_CHOICE) {
                return null;
            }

            MultipleChoiceQuestion mcq = new MultipleChoiceQuestion(
                    baseQ.getQuestionId(),
                    baseQ.getChapterId(),
                    baseQ.getPrompt(),
                    baseQ.getDisplayOrder()
            );

            List<McqOption> options = dalFacade.getOptionsByQuestionId(questionId.trim());
            if (options != null) {
                mcq.setOptions(options);
            }
            return mcq;
        } catch (Exception e) {
        	
            System.err.println("Error loading MCQ question " + questionId + ": " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    // domain lookup throwing QuestionNotFoundException if not found
    public MultipleChoiceQuestion requireQuestion(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            throw new QuestionNotFoundException("questionId", "Question ID cannot be empty.");
        }
        MultipleChoiceQuestion mcq = getQuestion(questionId.trim());
        if (mcq == null) {
            throw new QuestionNotFoundException("questionId", "Question was not found. Select a saved multiple-choice question.");
        }
        return mcq;
    }

    // returns options for a questionn mapped to McqOptionDTO objects
    public List<McqOptionDTO> getOptions(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return Collections.emptyList();
        }

        List<McqOptionDTO> list = new ArrayList<>();
        try {
            List<McqOption> options = dalFacade.getOptionsByQuestionId(questionId.trim());
            if (options != null) {
                for (McqOption opt : options) {
                    list.add(new McqOptionDTO(
                            opt.getOptionId(),
                            opt.getOptionText(),
                            opt.isCorrect(),
                            opt.getOrderIndex()
                    ));
                }
            }
        } catch (Exception e) {
            System.err.println("Error loading options for question " + questionId + ": " + e.getMessage());
            e.printStackTrace();
        }
        return list;
    }

    // creates and saves a new mcq with all its options
    public ValidationResult createQuestion(String chapterId, String prompt, List<McqOption> options) {
        try {
            createQuestionOrThrow(chapterId, prompt, options);
            notifyObservers();
        return ValidationResult.ok();
        } catch (ChapterNotFoundException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (BlankPromptException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (InsufficientOptionsException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (BlankOptionException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (DuplicateOptionException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (NoCorrectOptionException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (MultipleCorrectOptionsException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (InvalidDisplayOrderException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (Exception e) {
            return ValidationResult.error("general", "An error occurred while creating question: " + e.getMessage());
        }
    }

    public ValidationResult createQuestionOrThrow(String chapterId, String prompt, List<McqOption> options) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            throw new ChapterNotFoundException("chapterId", "Chapter ID cannot be empty.");
        }

        // r1: check that the parent chapter actually exists in database
        try {
            if (dalFacade.getChapterById(chapterId.trim()) == null) {
                throw new ChapterNotFoundException("chapterId", "Selected chapter does not exist.");
            }
        } catch (ChapterNotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new DataAccessException("Could not verify chapter: " + e.getMessage(), e);
        }

        // r2: validate prompt and options with validator
        McqValidator.validateOrThrow(prompt, options);

        String questionId = UUID.randomUUID().toString();

        try {
            // calculate the next display order for this chapter
            List<Question> existingQuestions = dalFacade.getQuestionsByChapterId(chapterId.trim());
            int nextOrder = 1;
            if (existingQuestions != null) {
                for (Question q : existingQuestions) {
                    if (q.getDisplayOrder() >= nextOrder) {
                        nextOrder = q.getDisplayOrder() + 1;
                    }
                }
            }

            // saving base question row
            Question baseQuestion = new Question(
                    questionId,
                    chapterId.trim(),
                    ExerciseType.MULTIPLE_CHOICE,
                    prompt.trim(),
                    nextOrder
            );

            boolean questionSaved = dalFacade.addQuestion(baseQuestion);
            if (!questionSaved) {
                throw new DataAccessException("Failed to save base question to database.", null);
            }

            // save each option associated with this Q
            for (int i = 0; i < options.size(); i++) {
                McqOption opt = options.get(i);
                opt.setQuestionId(questionId);
                opt.setOrderIndex(i + 1);

                if (opt.getOptionId() == null || opt.getOptionId().trim().isEmpty()) {
                    opt.setOptionId(UUID.randomUUID().toString());
                }

                boolean optionSaved = dalFacade.addOption(opt);
                if (!optionSaved) {
                    // rollback base Q to avoid orphan records in case of option insert failure
                    dalFacade.deleteQuestionCascade(questionId);
                    throw new DataAccessException("Failed to save question options. Changes rolled back.", null);
                }
            }

            notifyObservers();
        return ValidationResult.ok();

        } catch (Exception e) {
            // safety rollback
            dalFacade.deleteQuestionCascade(questionId);
            if (e instanceof DataAccessException) {
                throw (DataAccessException) e;
            }
            throw new DataAccessException("An error occurred while creating question: " + e.getMessage(), e);
        }
    }

    // updates prompt and replaces options of an existing MCQ
    public ValidationResult updateQuestion(String questionId, String prompt, List<McqOption> options) {
        try {
            updateQuestionOrThrow(questionId, prompt, options);
            notifyObservers();
        return ValidationResult.ok();
        } catch (QuestionNotFoundException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (BlankPromptException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (InsufficientOptionsException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (BlankOptionException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (DuplicateOptionException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (NoCorrectOptionException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (MultipleCorrectOptionsException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (Exception e) {
            return ValidationResult.error("general", "An error occurred while updating question: " + e.getMessage());
        }
    }

    public ValidationResult updateQuestionOrThrow(String questionId, String prompt, List<McqOption> options) {
        if (questionId == null || questionId.trim().isEmpty()) {
            throw new QuestionNotFoundException("questionId", "Question ID cannot be empty.");
        }

        try {
            Question existing = dalFacade.getQuestionById(questionId.trim());
            if (existing == null) {
                throw new QuestionNotFoundException("questionId", "Question not found. It may have been deleted.");
            }

            McqValidator.validateOrThrow(prompt, options);

            // update the prompt text of base question
            existing.setPrompt(prompt.trim());
            boolean updated = dalFacade.updateQuestion(existing);
            if (!updated) {
                throw new DataAccessException("Failed to update question prompt.", null);
            }

            // replace options cleanly.. delete old options and insert the new ones
            dalFacade.deleteOptionsByQuestionId(questionId.trim());

            for (int i = 0; i < options.size(); i++) {
                McqOption opt = options.get(i);
                opt.setQuestionId(questionId.trim());
                opt.setOrderIndex(i + 1);

                if (opt.getOptionId() == null || opt.getOptionId().trim().isEmpty()) {
                    opt.setOptionId(UUID.randomUUID().toString());
                }

                boolean optionSaved = dalFacade.addOption(opt);
                if (!optionSaved) {
                    throw new DataAccessException("Failed to update answer options.", null);
                }
            }

            notifyObservers();
        return ValidationResult.ok();

        } catch (QuestionNotFoundException e) {
            throw e;
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new DataAccessException("An error occurred while updating question: " + e.getMessage(), e);
        }
    }

    public String getDeleteWarning(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return "Are you sure you want to delete this question?";
        }

        try {
            List<McqOption> options = dalFacade.getOptionsByQuestionId(questionId.trim());
            int count = 0;
            if (options != null) {
                count = options.size();
            }

            if (count == 1) {
                return "This question has 1 answer option which will also be permanently deleted. Are you sure you want to proceed?";
            }
            return "This question has " + count + " answer options which will also be permanently deleted. Are you sure you want to proceed?";
        } catch (Exception e) {
            return "Are you sure you want to delete this multiple-choice question and all its options?";
        }
    }

    // deletes q and its options when confirmed by user
    public ValidationResult deleteQuestion(String questionId, boolean confirmed) {
        try {
            deleteQuestionOrThrow(questionId, confirmed);
            notifyObservers();
        return ValidationResult.ok();
        } catch (DeletionNotConfirmedException e) {
            return ValidationResult.error("delete", e.getMessage());
        } catch (QuestionNotFoundException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (Exception e) {
            return ValidationResult.error("general", "Error while deleting question: " + e.getMessage());
        }
    }

    public ValidationResult deleteQuestionOrThrow(String questionId, boolean confirmed) {
        if (!confirmed) {
            throw new DeletionNotConfirmedException("delete", "Deletion cancelled by user.");
        }

        if (questionId == null || questionId.trim().isEmpty()) {
            throw new QuestionNotFoundException("questionId", "Question ID cannot be empty.");
        }

        try {
            Question q = dalFacade.getQuestionById(questionId.trim());
            if (q == null) {
                throw new QuestionNotFoundException("questionId", "Question does not exist or was already deleted.");
            }

            boolean deleted = dalFacade.deleteQuestionCascade(questionId.trim());
            if (deleted) {
                notifyObservers();
        return ValidationResult.ok();
            } else {
                throw new DataAccessException("Could not delete question from database.", null);
            }
        } catch (QuestionNotFoundException e) {
            throw e;
        } catch (DataAccessException e) {
            throw e;
        } catch (Exception e) {
            throw new DataAccessException("Error while deleting question: " + e.getMessage(), e);
        }
    }

    // reorders a question up or down within its chapter
    public ValidationResult reorderQuestion(String chapterId, String questionId, boolean moveUp) {
        try {
            return reorderQuestionOrThrow(chapterId, questionId, moveUp);
        } catch (ChapterNotFoundException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (QuestionNotFoundException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (InvalidDisplayOrderException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (Exception e) {
            return ValidationResult.error("general", "Failed to reorder questions: " + e.getMessage());
        }
    }

    public ValidationResult reorderQuestionOrThrow(String chapterId, String questionId, boolean moveUp) {
        if (chapterId == null || questionId == null) {
            throw new QuestionNotFoundException("reorder", "Chapter ID and Question ID are required.");
        }

        try {
            List<Question> questions = dalFacade.getQuestionsByChapterAndType(chapterId.trim(), ExerciseType.MULTIPLE_CHOICE);
            if (questions == null || questions.size() < 2) {
                throw new InvalidDisplayOrderException("reorder", "At least two questions are required to reorder.");
            }

            int targetIndex = -1;
            for (int i = 0; i < questions.size(); i++) {
                if (questions.get(i).getQuestionId().equals(questionId.trim())) {
                    targetIndex = i;
                    break;
                }
            }

            if (targetIndex == -1) {
                throw new QuestionNotFoundException("reorder", "Question not found in this chapter.");
            }

            int swapIndex;
            if (moveUp) {
                swapIndex = targetIndex - 1;
            } else {
                swapIndex = targetIndex + 1;
            }

            if (swapIndex < 0 || swapIndex >= questions.size()) {
                notifyObservers();
        return ValidationResult.ok(); // already at boundary
            }

            Question q1 = questions.get(targetIndex);
            Question q2 = questions.get(swapIndex);

            int order1 = q1.getDisplayOrder();
            int order2 = q2.getDisplayOrder();

            // use a temp -ve order to prevent unique constraint conflicts on (chapter_id, display_order)
            dalFacade.updateQuestionOrder(q1.getQuestionId(), -1);
            dalFacade.updateQuestionOrder(q2.getQuestionId(), order1);
            dalFacade.updateQuestionOrder(q1.getQuestionId(), order2);

            notifyObservers();
        return ValidationResult.ok();

        } catch (QuestionNotFoundException e) {
            throw e;
        } catch (InvalidDisplayOrderException e) {
            throw e;
        } catch (Exception e) {
            throw new DataAccessException("Failed to reorder questions: " + e.getMessage(), e);
        }
    }

    @Override
    protected void dispatch(Observer observer) {
        observer.update(this);
    }
}
