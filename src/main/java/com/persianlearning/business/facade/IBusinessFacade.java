package com.persianlearning.business.facade;

import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dto.ChapterComponentDTO;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.dto.GlossaryEntryDTO;
import com.persianlearning.model.Chapter;
import com.persianlearning.model.ChapterComponent;
import com.persianlearning.model.ComponentType;
import com.persianlearning.model.GlossaryEntry;
import com.persianlearning.patterns.observer.Observer;

import java.util.List;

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
    void removeChapterObserver(Observer observer);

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
    List<com.persianlearning.model.ExerciseType> getSupportedExerciseTypes();
    List<com.persianlearning.model.ExerciseType> getConfiguredExerciseTypes(String chapterId);
    ValidationResult saveConfiguredExerciseTypes(String chapterId, List<com.persianlearning.model.ExerciseType> types);

    // UC-05: Multiple Choice Questions
    List<com.persianlearning.dto.QuestionDTO> getMcqQuestions(String chapterId);
    com.persianlearning.model.MultipleChoiceQuestion getMcqQuestion(String questionId);
    List<com.persianlearning.dto.McqOptionDTO> getMcqOptions(String questionId);
    ValidationResult createMcq(String chapterId, String prompt, List<com.persianlearning.model.McqOption> options);
    ValidationResult updateMcq(String questionId, String prompt, List<com.persianlearning.model.McqOption> options);
    String getMcqDeleteWarning(String questionId);
    ValidationResult deleteMcq(String questionId, boolean confirmed);
    ValidationResult reorderMcq(String chapterId, String questionId, boolean moveUp);

    // UC-06: Vocabulary Matching Questions
    List<com.persianlearning.dto.QuestionDTO> getMatchingQuestions(String chapterId);
    com.persianlearning.model.VocabularyMatchingQuestion getMatchingQuestion(String questionId);
    List<com.persianlearning.dto.MatchingPairDTO> getMatchingPairs(String questionId);
    ValidationResult createMatchingQuestion(String chapterId, String prompt, List<com.persianlearning.model.MatchingPair> pairs);
    ValidationResult updateMatchingQuestion(String questionId, String prompt, List<com.persianlearning.model.MatchingPair> pairs);
    String getMatchingDeleteWarning(String questionId);
    ValidationResult deleteMatchingQuestion(String questionId, boolean confirmed);

    ValidationResult reorderMatchingQuestion(String chapterId, String questionId, boolean moveUp);
    com.persianlearning.model.MatchingPair pairFromGlossary(String chapterId, String entryId);
    
    
    // UC-07: Sentence Completion Questions
    List<com.persianlearning.dto.QuestionDTO> getSentenceCompletionQuestions(String chapterId);
    com.persianlearning.model.SentenceCompletionQuestion getSentenceCompletionQuestion(String questionId);
    List<com.persianlearning.dto.AlternativeAnswerDTO> getSentenceCompletionAlternatives(String questionId);
    ValidationResult createSentenceCompletion(String chapterId, String prompt, String sentence, String modelCompletion, List<com.persianlearning.model.AlternativeCompletion> alternatives);
    ValidationResult updateSentenceCompletion(String questionId, String prompt, String sentence, String modelCompletion, List<com.persianlearning.model.AlternativeCompletion> alternatives);
    String getSentenceCompletionDeleteWarning(String questionId);
    ValidationResult deleteSentenceCompletion(String questionId, boolean confirmed);
    ValidationResult moveSentenceCompletionQuestion(String chapterId, String questionId, int direction);

    // UC-08: Translation Questions
    List<com.persianlearning.dto.QuestionDTO> getTranslationQuestions(String chapterId);
    com.persianlearning.model.TranslationQuestion getTranslationQuestion(String questionId);
    List<com.persianlearning.dto.AlternativeAnswerDTO> getTranslationAlternatives(String questionId);
    ValidationResult createTranslationQuestion(String chapterId, String prompt, String sourceText, String modelTranslation, List<com.persianlearning.model.AlternativeTranslation> alternatives);
    ValidationResult updateTranslationQuestion(String questionId, String prompt, String sourceText, String modelTranslation, List<com.persianlearning.model.AlternativeTranslation> alternatives);
    String getTranslationDeleteWarning(String questionId);
    ValidationResult deleteTranslationQuestion(String questionId, boolean confirmed);
    default boolean moveTranslationQuestionUp(String chapterId, String questionId) { return false; }
    default boolean moveTranslationQuestionDown(String chapterId, String questionId) { return false; }
}
