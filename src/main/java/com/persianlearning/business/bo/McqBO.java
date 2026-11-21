package com.persianlearning.business.bo;

import com.persianlearning.business.validation.McqValidator;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.McqOptionDTO;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.model.ExerciseType;
import com.persianlearning.model.McqOption;
import com.persianlearning.model.MultipleChoiceQuestion;
import com.persianlearning.model.Question;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

// Business Object for UC-05: Multiple-Choice Questions
// Implemented by Ahmed Naeem
public class McqBO {

    private final IDALFacade dalFacade;

    public McqBO(IDALFacade dalFacade) {
        if (dalFacade == null) {
            throw new IllegalArgumentException("DAL facade cannot be null.");
        }
        this.dalFacade = dalFacade;
    }

    // returns all MCQ questions for a chapter mapped to DTOs for the UI layer
    public List<QuestionDTO> getQuestions(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return Collections.emptyList();
        }

        List<QuestionDTO> dtoList = new ArrayList<>();
        try {
            // fetch only questions of type MULTIPLE_CHOICE for this chapter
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

    // loads a single full MCQ domain object including its options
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

    // returns options for a question mapped to McqOptionDTO objects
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

    // creates and saves a new MCQ question with all its options
    public ValidationResult createQuestion(String chapterId, String prompt, List<McqOption> options) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return ValidationResult.error("chapterId", "Chapter ID cannot be empty.");
        }

        // rule 1: check that the parent chapter actually exists in database
        try {
            if (dalFacade.getChapterById(chapterId.trim()) == null) {
                return ValidationResult.error("chapterId", "Selected chapter does not exist.");
            }
        } catch (Exception e) {
            return ValidationResult.error("general", "Could not verify chapter: " + e.getMessage());
        }

        // rule 2: validate prompt and options with validator
        ValidationResult validation = McqValidator.validate(prompt, options);
        if (!validation.isValid()) {
            return validation;
        }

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

            // step 1: save base question row
            Question baseQuestion = new Question(
                    questionId,
                    chapterId.trim(),
                    ExerciseType.MULTIPLE_CHOICE,
                    prompt.trim(),
                    nextOrder
            );

            boolean questionSaved = dalFacade.addQuestion(baseQuestion);
            if (!questionSaved) {
                return ValidationResult.error("general", "Failed to save base question to database.");
            }

            // step 2: save each option associated with this question
            for (int i = 0; i < options.size(); i++) {
                McqOption opt = options.get(i);
                opt.setQuestionId(questionId);
                opt.setOrderIndex(i + 1);

                if (opt.getOptionId() == null || opt.getOptionId().trim().isEmpty()) {
                    opt.setOptionId(UUID.randomUUID().toString());
                }

                boolean optionSaved = dalFacade.addOption(opt);
                if (!optionSaved) {
                    // rollback base question to avoid orphan records in case of option insert failure
                    dalFacade.deleteQuestionCascade(questionId);
                    return ValidationResult.error("general", "Failed to save question options. Changes rolled back.");
                }
            }

            return ValidationResult.ok();

        } catch (Exception e) {
            // safety rollback
            dalFacade.deleteQuestionCascade(questionId);
            return ValidationResult.error("general", "An error occurred while creating question: " + e.getMessage());
        }
    }

    // updates prompt and replaces options of an existing MCQ
    public ValidationResult updateQuestion(String questionId, String prompt, List<McqOption> options) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return ValidationResult.error("questionId", "Question ID cannot be empty.");
        }

        try {
            Question existing = dalFacade.getQuestionById(questionId.trim());
            if (existing == null) {
                return ValidationResult.error("questionId", "Question not found. It may have been deleted.");
            }

            ValidationResult validation = McqValidator.validate(prompt, options);
            if (!validation.isValid()) {
                return validation;
            }

            // update the prompt text of base question
            existing.setPrompt(prompt.trim());
            boolean updated = dalFacade.updateQuestion(existing);
            if (!updated) {
                return ValidationResult.error("general", "Failed to update question prompt.");
            }

            // replace options cleanly: delete old options and insert the new ones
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
                    return ValidationResult.error("general", "Failed to update answer options.");
                }
            }

            return ValidationResult.ok();

        } catch (Exception e) {
            return ValidationResult.error("general", "An error occurred while updating question: " + e.getMessage());
        }
    }

    // builds a descriptive warning identifying child options before deletion (BR-11, BR-13)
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

    // deletes question and its options when confirmed by user
    public ValidationResult deleteQuestion(String questionId, boolean confirmed) {
        if (!confirmed) {
            return ValidationResult.error("delete", "Deletion cancelled by user.");
        }

        if (questionId == null || questionId.trim().isEmpty()) {
            return ValidationResult.error("questionId", "Question ID cannot be empty.");
        }

        try {
            Question q = dalFacade.getQuestionById(questionId.trim());
            if (q == null) {
                return ValidationResult.error("questionId", "Question does not exist or was already deleted.");
            }

            boolean deleted = dalFacade.deleteQuestionCascade(questionId.trim());
            if (deleted) {
                return ValidationResult.ok();
            } else {
                return ValidationResult.error("general", "Could not delete question from database.");
            }
        } catch (Exception e) {
            return ValidationResult.error("general", "Error while deleting question: " + e.getMessage());
        }
    }

    // reorders a question up or down within its chapter (FR-EX-11)
    public ValidationResult reorderQuestion(String chapterId, String questionId, boolean moveUp) {
        if (chapterId == null || questionId == null) {
            return ValidationResult.error("reorder", "Chapter ID and Question ID are required.");
        }

        try {
            List<Question> questions = dalFacade.getQuestionsByChapterAndType(chapterId.trim(), ExerciseType.MULTIPLE_CHOICE);
            if (questions == null || questions.size() < 2) {
                return ValidationResult.error("reorder", "At least two questions are required to reorder.");
            }

            int targetIndex = -1;
            for (int i = 0; i < questions.size(); i++) {
                if (questions.get(i).getQuestionId().equals(questionId.trim())) {
                    targetIndex = i;
                    break;
                }
            }

            if (targetIndex == -1) {
                return ValidationResult.error("reorder", "Question not found in this chapter.");
            }

            int swapIndex;
            if (moveUp) {
                swapIndex = targetIndex - 1;
            } else {
                swapIndex = targetIndex + 1;
            }

            if (swapIndex < 0 || swapIndex >= questions.size()) {
                return ValidationResult.ok(); // already at boundary
            }

            Question q1 = questions.get(targetIndex);
            Question q2 = questions.get(swapIndex);

            int order1 = q1.getDisplayOrder();
            int order2 = q2.getDisplayOrder();

            // use a temporary negative order to prevent unique constraint conflicts on (chapter_id, display_order)
            dalFacade.updateQuestionOrder(q1.getQuestionId(), -1);
            dalFacade.updateQuestionOrder(q2.getQuestionId(), order1);
            dalFacade.updateQuestionOrder(q1.getQuestionId(), order2);

            return ValidationResult.ok();

        } catch (Exception e) {
            return ValidationResult.error("general", "Failed to reorder questions: " + e.getMessage());
        }
    }
}
