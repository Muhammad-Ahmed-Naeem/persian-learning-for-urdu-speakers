package com.persianlearning.business.bo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import com.persianlearning.business.exception.ChapterNotFoundException;
import com.persianlearning.business.exception.DeletionNotConfirmedException;
import com.persianlearning.business.exception.QuestionNotFoundException;
import com.persianlearning.business.validation.PersianTypingValidator;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.AlternativeAnswerDTO;
import com.persianlearning.dto.AlternativePersianTyping;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.PersianTypingQuestion;
import com.persianlearning.dto.Question;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;


public class PersianTypingBO extends Observable {

    private final IDALFacade dalFacade;

    public PersianTypingBO(IDALFacade dalFacade) {
        this.dalFacade = dalFacade;
    }

 
    public List<QuestionDTO> getQuestions(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return Collections.emptyList();
        }

        List<Question> questions = dalFacade.getQuestionsByChapterAndType(chapterId.trim(), ExerciseType.PERSIAN_TYPING);
        if (questions == null || questions.isEmpty()) {
            return Collections.emptyList();
        }

        List<QuestionDTO> dtoList = new ArrayList<>();
        for (Question q : questions) {
            if (q != null) {
                QuestionDTO dto = new QuestionDTO(
                        q.getQuestionId(),
                        q.getChapterId(),
                        q.getExerciseType(),
                        q.getPrompt(),
                        q.getDisplayOrder()
                );
                dto.setModelAnswer(q.getModelAnswer());

                List<AlternativeAnswerDTO> alts = getAlternatives(q.getQuestionId());
                dto.setAlternativePersianTypings(alts);
                dtoList.add(dto);
            }
        }
        return dtoList;
    }

    
    public PersianTypingQuestion getQuestion(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return null;
        }

        Question q = dalFacade.getQuestionById(questionId.trim());
        if (q == null || q.getExerciseType() != ExerciseType.PERSIAN_TYPING) {
            return null;
        }

        PersianTypingQuestion ptq = new PersianTypingQuestion(
                q.getQuestionId(),
                q.getChapterId(),
                q.getPrompt(),
                q.getDisplayOrder(),
                q.getModelAnswer()
        );

        List<AlternativePersianTyping> alts = dalFacade.getPersianTypingsByQuestionId(questionId.trim());
        if (alts != null) {
            alts.sort(Comparator.comparingInt(AlternativePersianTyping::getOrderIndex));
            ptq.setAlternatives(alts);
        } else {
            ptq.setAlternatives(new ArrayList<>());
        }

        return ptq;
    }

    // UC-09: retrieve alternative accepted answers for question as DTOs
    public List<AlternativeAnswerDTO> getAlternatives(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return Collections.emptyList();
        }

        List<AlternativePersianTyping> alts = dalFacade.getPersianTypingsByQuestionId(questionId.trim());
        if (alts == null || alts.isEmpty()) {
            return Collections.emptyList();
        }

        List<AlternativeAnswerDTO> dtoList = new ArrayList<>();
        for (AlternativePersianTyping alt : alts) {
            if (alt != null) {
                dtoList.add(new AlternativeAnswerDTO(
                        alt.getAltId(),
                        alt.getAlternativeText(),
                        alt.getOrderIndex()
                ));
            }
        }
        dtoList.sort(Comparator.comparingInt(AlternativeAnswerDTO::getOrderIndex));
        return dtoList;
    }

    
    public ValidationResult createQuestion(String chapterId, String prompt, String modelAnswer, List<AlternativePersianTyping> alternatives) {
        PersianTypingValidator.validateOrThrow(prompt, modelAnswer, alternatives);

        if (chapterId == null || chapterId.trim().isEmpty() || dalFacade.getChapterById(chapterId.trim()) == null) {
            throw new ChapterNotFoundException("chapterId", "Chapter was not found. Choose an existing chapter before saving the question.");
        }

        int nextOrder = 1;
        List<Question> existing = dalFacade.getQuestionsByChapterId(chapterId.trim());
        if (existing != null) {
            for (Question q : existing) {
                if (q != null && q.getDisplayOrder() >= nextOrder) {
                    nextOrder = q.getDisplayOrder() + 1;
                }
            }
        }

        String questionId = UUID.randomUUID().toString();
        Question question = new Question(questionId, chapterId.trim(), ExerciseType.PERSIAN_TYPING, prompt.trim(), nextOrder);
        question.setModelAnswer(modelAnswer.trim());

        try {
            if (!dalFacade.addQuestion(question)) {
                throw new DataAccessException("Could not save the Persian-typing question. Nothing was stored.", null);
            }
            if (alternatives != null) {
                int orderIndex = 0;
                for (AlternativePersianTyping alt : alternatives) {
                    String altId;
                    if (alt.getAltId() != null && !alt.getAltId().trim().isEmpty()) {
                        altId = alt.getAltId().trim();
                    } else {
                        altId = UUID.randomUUID().toString();
                    }

                    AlternativePersianTyping toSave = new AlternativePersianTyping(
                            altId,
                            questionId,
                            alt.getAlternativeText().trim(),
                            orderIndex
                    );
                    orderIndex++;

                    if (!dalFacade.addPersianTyping(toSave)) {
                        throw new DataAccessException("Could not save an accepted alternative answer.", null);
                    }
                }
            }
        } catch (RuntimeException failure) {
            dalFacade.deleteQuestionCascade(questionId);
            throw failure;
        }

        notifyObservers();
        return ValidationResult.ok();
    }

    
    public ValidationResult updateQuestion(String questionId, String prompt, String modelAnswer, List<AlternativePersianTyping> alternatives) {
        PersianTypingValidator.validateOrThrow(prompt, modelAnswer, alternatives);

        if (questionId == null || questionId.trim().isEmpty()) {
            throw new QuestionNotFoundException("questionId", "Question was not found. Select a saved Persian-typing question and try again.");
        }
        Question existing = dalFacade.getQuestionById(questionId.trim());
        if (existing == null || existing.getExerciseType() != ExerciseType.PERSIAN_TYPING) {
            throw new QuestionNotFoundException("questionId", "Question was not found. Select a saved Persian-typing question and try again.");
        }

        String oldPrompt = existing.getPrompt();
        String oldModel = existing.getModelAnswer();

        existing.setPrompt(prompt.trim());
        existing.setModelAnswer(modelAnswer.trim());

        boolean updated = dalFacade.updateQuestion(existing);
        if (!updated) {
            existing.setPrompt(oldPrompt);
            existing.setModelAnswer(oldModel);
            throw new DataAccessException("Could not update the Persian-typing question. The saved question was left unchanged.", null);
        }

        dalFacade.deletePersianTypingsByQuestionId(questionId.trim());
        if (alternatives != null && !alternatives.isEmpty()) {
            int orderIndex = 0;
            for (AlternativePersianTyping alt : alternatives) {
                String altId;
                if (alt.getAltId() != null && !alt.getAltId().trim().isEmpty()) {
                    altId = alt.getAltId().trim();
                } else {
                    altId = UUID.randomUUID().toString();
                }

                AlternativePersianTyping toSave = new AlternativePersianTyping(
                        altId,
                        questionId.trim(),
                        alt.getAlternativeText().trim(),
                        orderIndex
                );
                orderIndex++;
                dalFacade.addPersianTyping(toSave);
            }
        }

        notifyObservers();
        return ValidationResult.ok();
    }

    
    public ValidationResult deleteQuestion(String questionId, boolean confirmed) {
        if (questionId == null || questionId.trim().isEmpty()) {
            throw new QuestionNotFoundException("questionId", "Question was not found. Select a saved Persian-typing question and try again.");
        }
        if (!confirmed) {
            throw new DeletionNotConfirmedException("confirmation", "Deletion was not confirmed. The question and its accepted answers were left unchanged.");
        }

        Question existing = dalFacade.getQuestionById(questionId.trim());
        if (existing == null || existing.getExerciseType() != ExerciseType.PERSIAN_TYPING) {
            throw new QuestionNotFoundException("questionId", "Question was not found. Select a saved Persian-typing question and try again.");
        }

        String chapterId = existing.getChapterId();
        if (!dalFacade.deleteQuestionCascade(questionId.trim())) {
            throw new DataAccessException("Could not delete the Persian-typing question. The saved question was left unchanged.", null);
        }

        resequenceDisplayOrders(chapterId);
        notifyObservers();
        return ValidationResult.ok();
    }

    // UC-09: generate warning message listing count of alternative answers to be deleted
    public String getDeleteWarning(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return "Are you sure you want to delete this Persian-typing question?";
        }

        List<AlternativePersianTyping> alts = dalFacade.getPersianTypingsByQuestionId(questionId.trim());
        int altCount = 0;
        if (alts != null) {
            altCount = alts.size();
        }

        return "Are you sure you want to delete this Persian-typing question? "
                + "This will permanently remove the question, its model answer, and "
                + altCount + " dependent alternative answer(s).";
    }

    
    public boolean moveQuestionUp(String chapterId, String questionId) {
        if (chapterId == null || questionId == null) {
            return false;
        }
        List<Question> list = dalFacade.getQuestionsByChapterAndType(chapterId.trim(), ExerciseType.PERSIAN_TYPING);
        if (list == null || list.size() < 2) {
            return false;
        }

        list.sort(Comparator.comparingInt(Question::getDisplayOrder));
        int targetIdx = -1;
        for (int i = 0; i < list.size(); i++) {
            if (questionId.equals(list.get(i).getQuestionId())) {
                targetIdx = i;
                break;
            }
        }

        if (targetIdx <= 0) {
            return false;
        }

        Question current = list.get(targetIdx);
        Question prev = list.get(targetIdx - 1);

        int tempOrder = current.getDisplayOrder();
        current.setDisplayOrder(prev.getDisplayOrder());
        prev.setDisplayOrder(tempOrder);

        dalFacade.updateQuestionOrder(current.getQuestionId(), current.getDisplayOrder());
        dalFacade.updateQuestionOrder(prev.getQuestionId(), prev.getDisplayOrder());
        notifyObservers();
        return true;
    }

    
    public boolean moveQuestionDown(String chapterId, String questionId) {
        if (chapterId == null || questionId == null) {
            return false;
        }
        List<Question> list = dalFacade.getQuestionsByChapterAndType(chapterId.trim(), ExerciseType.PERSIAN_TYPING);
        if (list == null || list.size() < 2) {
            return false;
        }

        list.sort(Comparator.comparingInt(Question::getDisplayOrder));
        int targetIdx = -1;
        for (int i = 0; i < list.size(); i++) {
            if (questionId.equals(list.get(i).getQuestionId())) {
                targetIdx = i;
                break;
            }
        }

        if (targetIdx < 0 || targetIdx >= list.size() - 1) {
            return false;
        }

        Question current = list.get(targetIdx);
        Question next = list.get(targetIdx + 1);

        int tempOrder = current.getDisplayOrder();
        current.setDisplayOrder(next.getDisplayOrder());
        next.setDisplayOrder(tempOrder);

        dalFacade.updateQuestionOrder(current.getQuestionId(), current.getDisplayOrder());
        dalFacade.updateQuestionOrder(next.getQuestionId(), next.getDisplayOrder());
        notifyObservers();
        return true;
    }

    private void resequenceDisplayOrders(String chapterId) {
        List<Question> remaining = dalFacade.getQuestionsByChapterId(chapterId);
        if (remaining != null && !remaining.isEmpty()) {
            remaining.sort(Comparator.comparingInt(Question::getDisplayOrder));
            int order = 1;
            for (Question q : remaining) {
                if (q.getDisplayOrder() != order) {
                    dalFacade.updateQuestionOrder(q.getQuestionId(), order);
                    q.setDisplayOrder(order);
                }
                order++;
            }
        }
    }

    @Override
    protected void dispatch(Observer observer) {
        observer.update(this);
    }
}
