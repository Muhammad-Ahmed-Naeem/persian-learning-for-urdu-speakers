package com.persianlearning.business.facade;

import com.persianlearning.dto.*;
import com.persianlearning.business.validation.ValidationResult;
import java.util.List;

/** Operations used by the five question editors and their settings tab. */
public interface ExerciseAuthoringFacade {
    List<GlossaryEntry> getGlossaryEntries(String chapterId);
    List<ExerciseType> getConfiguredExerciseTypes(String chapterId);
    ValidationResult saveConfiguredExerciseTypes(String chapterId, List<ExerciseType> types);
    List<QuestionDTO> getMcqQuestions(String chapterId);
    List<McqOptionDTO> getMcqOptions(String questionId);
    ValidationResult createMcq(String chapterId, String prompt, List<McqOption> options);
    ValidationResult updateMcq(String questionId, String prompt, List<McqOption> options);
    String getMcqDeleteWarning(String questionId);
    ValidationResult deleteMcq(String questionId, boolean confirmed);
    ValidationResult reorderMcq(String chapterId, String questionId, boolean moveUp);
    List<QuestionDTO> getMatchingQuestions(String chapterId);
    VocabularyMatchingQuestion getMatchingQuestion(String questionId);
    ValidationResult createMatchingQuestion(String chapterId, String prompt, List<MatchingPair> pairs);
    ValidationResult updateMatchingQuestion(String questionId, String prompt, List<MatchingPair> pairs);
    String getMatchingDeleteWarning(String questionId);
    ValidationResult deleteMatchingQuestion(String questionId, boolean confirmed);
    ValidationResult reorderMatchingQuestion(String chapterId, String questionId, boolean moveUp);
    MatchingPair pairFromGlossary(String chapterId, String entryId);
    List<QuestionDTO> getSentenceCompletionQuestions(String chapterId);
    SentenceCompletionQuestion getSentenceCompletionQuestion(String questionId);
    ValidationResult createSentenceCompletion(String chapterId, String prompt, String sentence, String modelCompletion, List<AlternativeCompletion> alternatives);
    ValidationResult updateSentenceCompletion(String questionId, String prompt, String sentence, String modelCompletion, List<AlternativeCompletion> alternatives);
    String getSentenceCompletionDeleteWarning(String questionId);
    ValidationResult deleteSentenceCompletion(String questionId, boolean confirmed);
    ValidationResult moveSentenceCompletionQuestion(String chapterId, String questionId, int direction);
    List<QuestionDTO> getTranslationQuestions(String chapterId);
    TranslationQuestion getTranslationQuestion(String questionId);
    ValidationResult createTranslationQuestion(String chapterId, String prompt, String sourceText, String modelTranslation, List<AlternativeTranslation> alternatives);
    ValidationResult updateTranslationQuestion(String questionId, String prompt, String sourceText, String modelTranslation, List<AlternativeTranslation> alternatives);
    String getTranslationDeleteWarning(String questionId);
    ValidationResult deleteTranslationQuestion(String questionId, boolean confirmed);
    boolean moveTranslationQuestionUp(String chapterId, String questionId);
    boolean moveTranslationQuestionDown(String chapterId, String questionId);
    List<QuestionDTO> getPersianTypingQuestions(String chapterId);
    PersianTypingQuestion getPersianTypingQuestion(String questionId);
    ValidationResult createPersianTypingQuestion(String chapterId, String prompt, String modelAnswer, List<AlternativePersianTyping> alternatives);
    ValidationResult updatePersianTypingQuestion(String questionId, String prompt, String modelAnswer, List<AlternativePersianTyping> alternatives);
    String getPersianTypingDeleteWarning(String questionId);
    ValidationResult deletePersianTypingQuestion(String questionId, boolean confirmed);
    boolean movePersianTypingQuestionUp(String chapterId, String questionId);
    boolean movePersianTypingQuestionDown(String chapterId, String questionId);
}
