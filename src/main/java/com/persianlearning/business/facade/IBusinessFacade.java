package com.persianlearning.business.facade;

import java.util.List;

import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.contract.ContractVersion;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterComponent;
import com.persianlearning.dto.ChapterComponentDTO;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.dto.ComponentType;
import com.persianlearning.dto.ExercisePresentationDTO;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.ExerciseSubmissionDTO;
import com.persianlearning.dto.GlossaryEntry;
import com.persianlearning.dto.GlossaryEntryDTO;
import com.persianlearning.patterns.observer.Observer;

/**
 * Unified business facade acting as the single entry point from the
 * Presentation Layer into the Business Logic Layer.
 */
public interface IBusinessFacade {

    // UC-01: Chapter Management
    ValidationResult createChapter(String title);
    List<ChapterDTO> getAllChapters();
    ChapterDTO getChapter(String id);
    ValidationResult renameChapter(String id, String title);
    String getDeleteWarning(String id);
    ValidationResult deleteChapter(String id, boolean confirmed);
    void addChapterObserver(Observer observer);
    void publishChapters();
    void removeChapterObserver(Observer observer);
    void addStructureObserver(Observer observer);
    void addContentObserver(Observer observer);
    void addGlossaryObserver(Observer observer);
    void addExerciseObserver(Observer observer);
    void addMcqObserver(Observer observer);
    void addMatchingObserver(Observer observer);
    void addSentenceObserver(Observer observer);
    void addTranslationObserver(Observer observer);
    void addPersianTypingObserver(Observer observer);
    void removePersianTypingObserver(Observer observer);
    void addExerciseAttemptObserver(Observer observer);
    void removeExerciseAttemptObserver(Observer observer);
    void addExerciseResultObserver(Observer observer);
    void removeExerciseResultObserver(Observer observer);

    // UC-02: Chapter Structure
    List<ComponentType> getSupportedComponents();
    List<Chapter> getAvailableChapters();
    List<ChapterComponent> getStructure(String id);
    List<ChapterComponentDTO> getStructureDTO(String id);
    ValidationResult configureStructure(String id, List<ComponentType> types);

    // UC-03: Instructional Content
    List<ChapterComponent> getConfiguredComponents(String id);
    List<ChapterComponentDTO> getConfiguredComponentDTOs(String id);
    ValidationResult saveContent(String componentId, String content);
    ValidationResult removeContent(String componentId);
    boolean isChapterComplete(String id);

    // UC-04: Glossary Management
    List<Chapter> getGlossaryChapters();
    ValidationResult addGlossaryEntry(String chapterId, String persian, String urdu);
    List<GlossaryEntry> getGlossaryEntries(String chapterId);
    List<GlossaryEntryDTO> getGlossaryEntryDTOs(String chapterId);
    GlossaryEntry getGlossaryEntry(String entryId);
    GlossaryEntryDTO getGlossaryEntryDTO(String entryId);
    ValidationResult updateGlossaryEntry(String entryId, String persian, String urdu);
    String getGlossaryDeleteWarning(String entryId);
    ValidationResult deleteGlossaryEntry(String entryId, boolean confirmed);

    // Chapter Exercise Configuration
    List<com.persianlearning.dto.ExerciseType> getSupportedExerciseTypes();
    List<com.persianlearning.dto.ExerciseType> getConfiguredExerciseTypes(String chapterId);
    ValidationResult saveConfiguredExerciseTypes(String chapterId, List<com.persianlearning.dto.ExerciseType> types);

    // UC-05: Multiple Choice Questions
    List<com.persianlearning.dto.QuestionDTO> getMcqQuestions(String chapterId);
    com.persianlearning.dto.MultipleChoiceQuestion getMcqQuestion(String questionId);
    List<com.persianlearning.dto.McqOptionDTO> getMcqOptions(String questionId);
    ValidationResult createMcq(String chapterId, String prompt, List<com.persianlearning.dto.McqOption> options);
    ValidationResult updateMcq(String questionId, String prompt, List<com.persianlearning.dto.McqOption> options);
    String getMcqDeleteWarning(String questionId);
    ValidationResult deleteMcq(String questionId, boolean confirmed);
    ValidationResult reorderMcq(String chapterId, String questionId, boolean moveUp);

    // UC-06: Vocabulary Matching Questions
    List<com.persianlearning.dto.QuestionDTO> getMatchingQuestions(String chapterId);
    com.persianlearning.dto.VocabularyMatchingQuestion getMatchingQuestion(String questionId);
    List<com.persianlearning.dto.MatchingPairDTO> getMatchingPairs(String questionId);
    ValidationResult createMatchingQuestion(String chapterId, String prompt, List<com.persianlearning.dto.MatchingPair> pairs);
    ValidationResult updateMatchingQuestion(String questionId, String prompt, List<com.persianlearning.dto.MatchingPair> pairs);
    String getMatchingDeleteWarning(String questionId);
    ValidationResult deleteMatchingQuestion(String questionId, boolean confirmed);

    ValidationResult reorderMatchingQuestion(String chapterId, String questionId, boolean moveUp);
    com.persianlearning.dto.MatchingPair pairFromGlossary(String chapterId, String entryId);
    
    
    // UC-07: Sentence Completion Questions
    List<com.persianlearning.dto.QuestionDTO> getSentenceCompletionQuestions(String chapterId);
    com.persianlearning.dto.SentenceCompletionQuestion getSentenceCompletionQuestion(String questionId);
    List<com.persianlearning.dto.AlternativeAnswerDTO> getSentenceCompletionAlternatives(String questionId);
    ValidationResult createSentenceCompletion(String chapterId, String prompt, String sentence, String modelCompletion, List<com.persianlearning.dto.AlternativeCompletion> alternatives);
    ValidationResult updateSentenceCompletion(String questionId, String prompt, String sentence, String modelCompletion, List<com.persianlearning.dto.AlternativeCompletion> alternatives);
    String getSentenceCompletionDeleteWarning(String questionId);
    ValidationResult deleteSentenceCompletion(String questionId, boolean confirmed);
    ValidationResult moveSentenceCompletionQuestion(String chapterId, String questionId, int direction);

    // UC-08: Translation Questions
    List<com.persianlearning.dto.QuestionDTO> getTranslationQuestions(String chapterId);
    com.persianlearning.dto.TranslationQuestion getTranslationQuestion(String questionId);
    List<com.persianlearning.dto.AlternativeAnswerDTO> getTranslationAlternatives(String questionId);
    ValidationResult createTranslationQuestion(String chapterId, String prompt, String sourceText, String modelTranslation, List<com.persianlearning.dto.AlternativeTranslation> alternatives);
    ValidationResult updateTranslationQuestion(String questionId, String prompt, String sourceText, String modelTranslation, List<com.persianlearning.dto.AlternativeTranslation> alternatives);
    String getTranslationDeleteWarning(String questionId);
    ValidationResult deleteTranslationQuestion(String questionId, boolean confirmed);
    default boolean moveTranslationQuestionUp(String chapterId, String questionId) { return false; }
    default boolean moveTranslationQuestionDown(String chapterId, String questionId) { return false; }

    // UC-09: Persian-Typing Questions
    List<com.persianlearning.dto.QuestionDTO> getPersianTypingQuestions(String chapterId);
    com.persianlearning.dto.PersianTypingQuestion getPersianTypingQuestion(String questionId);
    List<com.persianlearning.dto.AlternativeAnswerDTO> getPersianTypingAlternatives(String questionId);
    ValidationResult createPersianTypingQuestion(String chapterId, String prompt, String modelAnswer, List<com.persianlearning.dto.AlternativePersianTyping> alternatives);
    ValidationResult updatePersianTypingQuestion(String questionId, String prompt, String modelAnswer, List<com.persianlearning.dto.AlternativePersianTyping> alternatives);
    String getPersianTypingDeleteWarning(String questionId);
    ValidationResult deletePersianTypingQuestion(String questionId, boolean confirmed);
    default boolean movePersianTypingQuestionUp(String chapterId, String questionId) { return false; }
    default boolean movePersianTypingQuestionDown(String chapterId, String questionId) { return false; }

    // UC-10: Browse, Select, and Read a Chapter
    List<com.persianlearning.dto.Chapter> getLearnerChapters();
    com.persianlearning.dto.Chapter getLearnerChapter(String chapterId);
    List<com.persianlearning.dto.ChapterComponent> getLearnerChapterComponents(String chapterId);
    List<com.persianlearning.dto.GlossaryEntry> getLearnerChapterGlossary(String chapterId);
    boolean canAttemptExercise(String chapterId);

    // UC-11: Attempt a Chapter Exercise
    com.persianlearning.dto.ActiveAttemptDTO startExerciseAttempt(String chapterId);
    com.persianlearning.dto.ActiveAttemptDTO getActiveExerciseAttempt();
    List<com.persianlearning.dto.Question> getActiveExerciseQuestions();
    void recordLearnerResponse(String questionId, com.persianlearning.dto.LearnerResponseDTO response);
    com.persianlearning.dto.LearnerResponseDTO getLearnerResponse(String questionId);
    List<String> getUnansweredQuestions();
    boolean hasUnansweredQuestions();
    void cancelExerciseSubmission();
    /**
     * Evaluates the confirmed attempt and publishes a complete result for UC-12.
     * The attempt view opens the results screen after receiving that result.
     */
    com.persianlearning.dto.ExerciseResultDTO confirmAndSubmitExercise();

    // UC-12: View Results and Corrective Feedback
    /** Reads the current completed result, or null when no result is available. */
    com.persianlearning.dto.ExerciseResultDTO getLatestExerciseResult();
    void clearExerciseResult();

    // Temporary defaults so existing code compiles before WP-02/WP-03 wire these up.
    // WP02: override getExercisePresentation (strip answers) and submitExercise in BusinessFacade.
    // WP03: override both in BusinessFacadeRmiClient to call RemoteBusinessFacade.
    default String getContractVersion() {
        return ContractVersion.CURRENT;
    }

    default ExercisePresentationDTO getExercisePresentation(String chapterId) {
        throw new UnsupportedOperationException("getExercisePresentation is not implemented.");
    }

    default ExerciseResultDTO submitExercise(ExerciseSubmissionDTO submission) {
        throw new UnsupportedOperationException("submitExercise is not implemented.");
    }
}
