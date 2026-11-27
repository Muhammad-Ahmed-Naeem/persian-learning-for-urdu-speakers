package com.persianlearning.business.bo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import com.persianlearning.business.exception.ChapterNotFoundException;
import com.persianlearning.business.exception.DeletionNotConfirmedException;
import com.persianlearning.business.exception.QuestionNotFoundException;
import com.persianlearning.business.validation.TranslationValidator;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.AlternativeAnswerDTO;
import com.persianlearning.dto.AlternativeTranslation;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.Question;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.dto.TranslationQuestion;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

// UC-08 BO - Member 4
public class TranslationBO extends Observable {

    private final IDALFacade dalFacade;

    public TranslationBO(IDALFacade dalFacade) {
        this.dalFacade = dalFacade;
    }

    public List<QuestionDTO> getQuestions(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return Collections.emptyList();
        }

        List<Question> questions = dalFacade.getQuestionsByChapterAndType(chapterId.trim(), ExerciseType.TRANSLATION);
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
                dto.setSourceText(q.getSourceText());
                dto.setModelAnswer(q.getModelAnswer());

                List<AlternativeAnswerDTO> alts = getAlternatives(q.getQuestionId());
                dto.setAlternativeTranslations(alts);
                dtoList.add(dto);
            }
        }
        return dtoList;
    }

    public TranslationQuestion getQuestion(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return null;
        }

        Question q = dalFacade.getQuestionById(questionId.trim());
        if (q == null || q.getExerciseType() != ExerciseType.TRANSLATION) {
            return null;
        }

        TranslationQuestion tq = new TranslationQuestion(
                q.getQuestionId(),
                q.getChapterId(),
                q.getPrompt(),
                q.getDisplayOrder(),
                q.getSourceText(),
                q.getModelAnswer()
        );

        List<AlternativeTranslation> alts = dalFacade.getTranslationsByQuestionId(questionId.trim());
        if (alts != null) {
            alts.sort(Comparator.comparingInt(AlternativeTranslation::getOrderIndex));
            tq.setAlternatives(alts);
        } else {
            tq.setAlternatives(new ArrayList<>());
        }

        return tq;
    }

    public List<AlternativeAnswerDTO> getAlternatives(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return Collections.emptyList();
        }

        List<AlternativeTranslation> alts = dalFacade.getTranslationsByQuestionId(questionId.trim());
        if (alts == null || alts.isEmpty()) {
            return Collections.emptyList();
        }

        List<AlternativeAnswerDTO> dtoList = new ArrayList<>();
        for (AlternativeTranslation alt : alts) {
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

    public ValidationResult createQuestion(String chapterId, String prompt, String sourceText, String modelTranslation, List<AlternativeTranslation> alternatives) {
        TranslationValidator.validate(prompt, sourceText, modelTranslation, alternatives);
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
        Question question = new Question(questionId, chapterId.trim(), ExerciseType.TRANSLATION, prompt.trim(), nextOrder);
        question.setSourceText(sourceText.trim());
        question.setModelAnswer(modelTranslation.trim());

        try {
            if (!dalFacade.addQuestion(question)) {
                throw new DataAccessException("Could not save the translation question. Nothing was stored.", null);
            }
            if (alternatives != null) {
                int orderIndex = 0;
                for (AlternativeTranslation alt : alternatives) {
                    String altId = (alt.getAltId() != null && !alt.getAltId().trim().isEmpty())
                            ? alt.getAltId().trim()
                            : UUID.randomUUID().toString();
                    AlternativeTranslation toSave = new AlternativeTranslation(
                            altId, questionId, alt.getAlternativeText().trim(), orderIndex++);
                    if (!dalFacade.addTranslation(toSave)) {
                        throw new DataAccessException("Could not save an accepted translation. The question was not left half-saved.", null);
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

    public ValidationResult updateQuestion(String questionId, String prompt, String sourceText, String modelTranslation, List<AlternativeTranslation> alternatives) {
        TranslationValidator.validate(prompt, sourceText, modelTranslation, alternatives);
        if (questionId == null || questionId.trim().isEmpty()) {
            throw new QuestionNotFoundException("questionId", "Question was not found. Select a saved translation question and try again.");
        }
        Question existing = dalFacade.getQuestionById(questionId.trim());
        if (existing == null || existing.getExerciseType() != ExerciseType.TRANSLATION) {
            throw new QuestionNotFoundException("questionId", "Question was not found. Select a saved translation question and try again.");
        }

        String oldPrompt = existing.getPrompt();
        String oldSource = existing.getSourceText();
        String oldModel = existing.getModelAnswer();

        existing.setPrompt(prompt.trim());
        existing.setSourceText(sourceText.trim());
        existing.setModelAnswer(modelTranslation.trim());

        boolean updated = dalFacade.updateQuestion(existing);
        if (!updated) {
            existing.setPrompt(oldPrompt);
            existing.setSourceText(oldSource);
            existing.setModelAnswer(oldModel);
            throw new DataAccessException("Could not update the translation question. The saved question was left unchanged.", null);
        }

        dalFacade.deleteTranslationsByQuestionId(questionId.trim());
        if (alternatives != null && !alternatives.isEmpty()) {
            int orderIndex = 0;
            for (AlternativeTranslation alt : alternatives) {
                String altId = (alt.getAltId() != null && !alt.getAltId().trim().isEmpty())
                        ? alt.getAltId().trim()
                        : UUID.randomUUID().toString();
                AlternativeTranslation toSave = new AlternativeTranslation(
                        altId,
                        questionId.trim(),
                        alt.getAlternativeText().trim(),
                        orderIndex++
                );
                dalFacade.addTranslation(toSave);
            }
        }

        notifyObservers();
        return ValidationResult.ok();
    }

    public String getDeleteWarning(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return "Are you sure you want to delete this translation question?";
        }

        List<AlternativeTranslation> alts = dalFacade.getTranslationsByQuestionId(questionId.trim());
        int altCount = (alts != null) ? alts.size() : 0;

        return "Are you sure you want to delete this translation question? "
                + "This will permanently remove the question, its model translation, and "
                + altCount + " dependent alternative translation(s).";
    }

    public ValidationResult deleteQuestion(String questionId, boolean confirmed) {
        if (questionId == null || questionId.trim().isEmpty()) {
            throw new QuestionNotFoundException("questionId", "Question was not found. Select a saved translation question and try again.");
        }
        if (!confirmed) {
            throw new DeletionNotConfirmedException("confirmation", "Deletion was not confirmed. The question and its accepted translations were left unchanged.");
        }
        if (!dalFacade.deleteQuestionCascade(questionId.trim())) {
            throw new DataAccessException("Could not delete the translation question. The saved question was left unchanged.", null);
        }
        notifyObservers();
        return ValidationResult.ok();
    }

    public boolean moveQuestionUp(String chapterId, String questionId) {
        if (chapterId == null || questionId == null) return false;
        List<Question> list = dalFacade.getQuestionsByChapterAndType(chapterId.trim(), ExerciseType.TRANSLATION);
        if (list == null || list.size() < 2) return false;

        list.sort(Comparator.comparingInt(Question::getDisplayOrder));
        int targetIdx = -1;
        for (int i = 0; i < list.size(); i++) {
            if (questionId.equals(list.get(i).getQuestionId())) {
                targetIdx = i;
                break;
            }
        }

        if (targetIdx <= 0) return false; // Already at the top

        Question current = list.get(targetIdx);
        Question prev = list.get(targetIdx - 1);

        int tempOrder = current.getDisplayOrder();
        current.setDisplayOrder(prev.getDisplayOrder());
        prev.setDisplayOrder(tempOrder);

        dalFacade.updateQuestionOrder(current.getQuestionId(), current.getDisplayOrder());
        dalFacade.updateQuestionOrder(prev.getQuestionId(), prev.getDisplayOrder());
        return true;
    }

    public boolean moveQuestionDown(String chapterId, String questionId) {
        if (chapterId == null || questionId == null) return false;
        List<Question> list = dalFacade.getQuestionsByChapterAndType(chapterId.trim(), ExerciseType.TRANSLATION);
        if (list == null || list.size() < 2) return false;

        list.sort(Comparator.comparingInt(Question::getDisplayOrder));
        int targetIdx = -1;
        for (int i = 0; i < list.size(); i++) {
            if (questionId.equals(list.get(i).getQuestionId())) {
                targetIdx = i;
                break;
            }
        }

        if (targetIdx < 0 || targetIdx >= list.size() - 1) return false; // Already at the bottom

        Question current = list.get(targetIdx);
        Question next = list.get(targetIdx + 1);

        int tempOrder = current.getDisplayOrder();
        current.setDisplayOrder(next.getDisplayOrder());
        next.setDisplayOrder(tempOrder);

        dalFacade.updateQuestionOrder(current.getQuestionId(), current.getDisplayOrder());
        dalFacade.updateQuestionOrder(next.getQuestionId(), next.getDisplayOrder());
        return true;
    }

    @Override
    protected void dispatch(Observer observer) {
        observer.update(this);
    }
}
