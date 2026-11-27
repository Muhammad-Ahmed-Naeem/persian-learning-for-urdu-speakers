package com.persianlearning.business.bo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import com.persianlearning.business.exception.ChapterNotFoundException;
import com.persianlearning.business.exception.DeletionNotConfirmedException;
import com.persianlearning.business.exception.InvalidDisplayOrderException;
import com.persianlearning.business.exception.QuestionNotFoundException;
import com.persianlearning.business.validation.MatchingValidator;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.GlossaryEntry;
import com.persianlearning.dto.MatchingPair;
import com.persianlearning.dto.MatchingPairDTO;
import com.persianlearning.dto.Question;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.dto.VocabularyMatchingQuestion;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

public class MatchingBO extends Observable {

    private final IDALFacade dalFacade;

    public MatchingBO(IDALFacade dalFacade) {
        if (dalFacade == null) {
            throw new IllegalArgumentException("DAL facade cannot be null.");
        }
        this.dalFacade = dalFacade;
    }

    public List<QuestionDTO> getQuestions(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return Collections.emptyList();
        }
        List<Question> questions = dalFacade.getQuestionsByChapterAndType(chapterId.trim(), ExerciseType.VOCABULARY_MATCHING);
        List<QuestionDTO> dtos = new ArrayList<QuestionDTO>();
        if (questions == null) {
            return dtos;
        }
        for (int i = 0; i < questions.size(); i++) {
            Question question = questions.get(i);
            QuestionDTO dto = new QuestionDTO(
                    question.getQuestionId(),
                    question.getChapterId(),
                    question.getExerciseType(),
                    question.getPrompt(),
                    question.getDisplayOrder());
            dto.setPairs(getPairs(question.getQuestionId()));
            dtos.add(dto);
        }
        return dtos;
    }

    public VocabularyMatchingQuestion getQuestion(String questionId) {
        Question base = requireMatchingQuestion(questionId);
        VocabularyMatchingQuestion question = new VocabularyMatchingQuestion(
                base.getQuestionId(),
                base.getChapterId(),
                base.getPrompt(),
                base.getDisplayOrder());
        question.setPairs(loadPairs(base.getQuestionId()));
        return question;
    }

    public List<MatchingPairDTO> getPairs(String questionId) {
        List<MatchingPair> pairs = loadPairs(questionId);
        List<MatchingPairDTO> dtos = new ArrayList<MatchingPairDTO>();
        for (int i = 0; i < pairs.size(); i++) {
            MatchingPair pair = pairs.get(i);
            dtos.add(new MatchingPairDTO(pair.getPairId(), pair.getLeftItem(), pair.getRightItem(), pair.getOrderIndex()));
        }
        return dtos;
    }

    public MatchingPair pairFromGlossary(String chapterId, String entryId) {
        if (chapterId == null || chapterId.trim().isEmpty() || dalFacade.getChapterById(chapterId.trim()) == null) {
            throw new ChapterNotFoundException("chapterId",
                    "Chapter was not found. Choose an existing chapter before using its glossary.");
        }
        GlossaryEntry entry = entryId == null ? null : dalFacade.getEntryById(entryId.trim());
        if (entry == null || !chapterId.trim().equals(entry.getChapterId())) {
            throw new QuestionNotFoundException("glossaryEntryId",
                    "That glossary term is not in this chapter. Choose a term from the chapter glossary. The glossary was not changed.");
        }
        MatchingPair pair = new MatchingPair(null, null, entry.getPersianWord(), entry.getUrduMeaning(), 0);
        pair.setGlossaryEntryId(entry.getEntryId());
        return pair;
    }

    public ValidationResult createQuestion(String chapterId, String prompt, List<MatchingPair> pairs) {
        MatchingValidator.validate(prompt, pairs);
        if (chapterId == null || chapterId.trim().isEmpty() || dalFacade.getChapterById(chapterId.trim()) == null) {
            throw new ChapterNotFoundException("chapterId",
                    "Chapter was not found. Choose an existing chapter before saving the question.");
        }
        String questionId = UUID.randomUUID().toString();
        int order = nextOrder(chapterId.trim());
        Question question = new Question(questionId, chapterId.trim(), ExerciseType.VOCABULARY_MATCHING, prompt.trim(), order);
        if (!dalFacade.addQuestion(question)) {
            throw new DataAccessException("Could not save the vocabulary-matching question. Nothing was stored.", null);
        }
        try {
            writePairs(questionId, pairs);
        } catch (RuntimeException exception) {
            dalFacade.deleteQuestionCascade(questionId);
            throw exception;
        }
        notifyObservers();
        return ValidationResult.ok();
    }

    public ValidationResult updateQuestion(String questionId, String prompt, List<MatchingPair> pairs) {
        MatchingValidator.validate(prompt, pairs);
        Question existing = requireMatchingQuestion(questionId);
        String oldPrompt = existing.getPrompt();
        List<MatchingPair> oldPairs = copyPairs(loadPairs(existing.getQuestionId()));
        existing.setPrompt(prompt.trim());
        existing.setExerciseType(ExerciseType.VOCABULARY_MATCHING);
        if (!dalFacade.updateQuestion(existing)) {
            existing.setPrompt(oldPrompt);
            throw new DataAccessException("Could not update the vocabulary-matching question. The saved question was left unchanged.", null);
        }
        try {
            writePairs(existing.getQuestionId(), pairs);
        } catch (RuntimeException exception) {
            existing.setPrompt(oldPrompt);
            dalFacade.updateQuestion(existing);
            dalFacade.deletePairsByQuestionId(existing.getQuestionId());
            restorePairs(oldPairs);
            throw exception;
        }
        notifyObservers();
        return ValidationResult.ok();
    }

    public String getDeleteWarning(String questionId) {
        Question question = requireMatchingQuestion(questionId);
        List<MatchingPair> pairs = loadPairs(question.getQuestionId());
        StringBuilder warning = new StringBuilder();
        warning.append("Deleting this question will also remove these pairs:");
        if (pairs.isEmpty()) {
            warning.append(" none are saved yet.");
        }
        for (int i = 0; i < pairs.size(); i++) {
            MatchingPair pair = pairs.get(i);
            warning.append(" ");
            warning.append(i + 1);
            warning.append(") ");
            warning.append(pair.getLeftItem());
            warning.append(" = ");
            warning.append(pair.getRightItem());
            warning.append(".");
        }
        warning.append(" Confirm the deletion to continue, or cancel to keep the question.");
        return warning.toString();
    }

    public ValidationResult deleteQuestion(String questionId, boolean confirmed) {
        Question question = requireMatchingQuestion(questionId);
        if (!confirmed) {
            throw new DeletionNotConfirmedException("confirmation",
                    "Deletion was not confirmed. The question and its pairs were left unchanged.");
        }
        if (!dalFacade.deleteQuestionCascade(question.getQuestionId())) {
            throw new DataAccessException("Could not delete the vocabulary-matching question. The saved question was left unchanged.", null);
        }
        notifyObservers();
        return ValidationResult.ok();
    }

    public ValidationResult reorderQuestion(String chapterId, String questionId, boolean moveUp) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            throw new ChapterNotFoundException("chapterId",
                    "Chapter was not found. Choose an existing chapter before changing question order.");
        }
        requireMatchingQuestion(questionId);
        List<Question> questions = dalFacade.getQuestionsByChapterAndType(chapterId.trim(), ExerciseType.VOCABULARY_MATCHING);
        if (questions == null || questions.size() < 2) {
            throw new InvalidDisplayOrderException("displayOrder",
                    "Display order cannot change until this chapter has at least two vocabulary-matching questions. Add another question first.");
        }
        int index = -1;
        for (int i = 0; i < questions.size(); i++) {
            if (questionId.trim().equals(questions.get(i).getQuestionId())) {
                index = i;
                break;
            }
        }
        if (index < 0) {
            throw new QuestionNotFoundException("questionId",
                    "Question was not found in this chapter. Select a saved vocabulary-matching question and try again.");
        }
        int target = moveUp ? index - 1 : index + 1;
        if (target < 0 || target >= questions.size()) {
            return ValidationResult.ok();
        }
        Question current = questions.get(index);
        Question neighbor = questions.get(target);
        int currentOrder = current.getDisplayOrder();
        int neighborOrder = neighbor.getDisplayOrder();
        if (currentOrder < 1 || neighborOrder < 1 || currentOrder == neighborOrder) {
            throw new InvalidDisplayOrderException("displayOrder",
                    "Display order must be a unique positive position in this chapter. Choose a different order.");
        }
        if (!dalFacade.updateQuestionOrder(current.getQuestionId(), -1)
                || !dalFacade.updateQuestionOrder(neighbor.getQuestionId(), currentOrder)
                || !dalFacade.updateQuestionOrder(current.getQuestionId(), neighborOrder)) {
            dalFacade.updateQuestionOrder(current.getQuestionId(), currentOrder);
            dalFacade.updateQuestionOrder(neighbor.getQuestionId(), neighborOrder);
            throw new DataAccessException("Could not save the question order. The previous order was restored.", null);
        }
        notifyObservers();
        return ValidationResult.ok();
    }

    private Question requireMatchingQuestion(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            throw new QuestionNotFoundException("questionId",
                    "Question was not found. Select a saved vocabulary-matching question and try again.");
        }
        Question question = dalFacade.getQuestionById(questionId.trim());
        if (question == null || question.getExerciseType() != ExerciseType.VOCABULARY_MATCHING) {
            throw new QuestionNotFoundException("questionId",
                    "Question was not found. Select a saved vocabulary-matching question and try again.");
        }
        return question;
    }

    private int nextOrder(String chapterId) {
        List<Question> existing = dalFacade.getQuestionsByChapterId(chapterId);
        int next = 1;
        if (existing != null) {
            for (int i = 0; i < existing.size(); i++) {
                if (existing.get(i).getDisplayOrder() >= next) {
                    next = existing.get(i).getDisplayOrder() + 1;
                }
            }
        }
        if (next < 1) {
            throw new InvalidDisplayOrderException("displayOrder",
                    "Display order must be a unique positive position in this chapter. Choose a different order.");
        }
        return next;
    }

    private List<MatchingPair> loadPairs(String questionId) {
        List<MatchingPair> pairs = dalFacade.getPairsByQuestionId(questionId);
        if (pairs == null) {
            return new ArrayList<MatchingPair>();
        }
        return pairs;
    }

    private void writePairs(String questionId, List<MatchingPair> pairs) {
        if (!dalFacade.deletePairsByQuestionId(questionId)) {
            throw new DataAccessException("Could not replace the pairs for this question. No partial question was kept.", null);
        }
        for (int i = 0; i < pairs.size(); i++) {
            MatchingPair source = pairs.get(i);
            String pairId = source.getPairId();
            if (pairId == null || pairId.trim().isEmpty()) {
                pairId = UUID.randomUUID().toString();
                source.setPairId(pairId);
            }
            MatchingPair stored = new MatchingPair(
                    pairId,
                    questionId,
                    source.getLeftItem().trim(),
                    source.getRightItem().trim(),
                    i + 1);
            stored.setGlossaryEntryId(source.getGlossaryEntryId());
            if (!dalFacade.addPair(stored)) {
                throw new DataAccessException(
                        "Could not save pair " + (i + 1) + ". The question was not left half-saved.",
                        null);
            }
        }
    }

    private void restorePairs(List<MatchingPair> pairs) {
        for (int i = 0; i < pairs.size(); i++) {
            dalFacade.addPair(pairs.get(i));
        }
    }

    private List<MatchingPair> copyPairs(List<MatchingPair> pairs) {
        List<MatchingPair> copy = new ArrayList<MatchingPair>();
        for (int i = 0; i < pairs.size(); i++) {
            MatchingPair pair = pairs.get(i);
            MatchingPair cloned = new MatchingPair(
                    pair.getPairId(),
                    pair.getQuestionId(),
                    pair.getLeftItem(),
                    pair.getRightItem(),
                    pair.getOrderIndex());
            cloned.setGlossaryEntryId(pair.getGlossaryEntryId());
            copy.add(cloned);
        }
        return copy;
    }

    @Override
    protected void dispatch(Observer observer) {
        observer.update(this);
    }
}
