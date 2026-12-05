package com.persianlearning.contract;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dto.AlternativeAnswerDTO;
import com.persianlearning.dto.ChapterComponentDTO;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.dto.ComponentType;
import com.persianlearning.dto.ExercisePresentationDTO;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.ExerciseSubmissionDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.GlossaryEntryDTO;
import com.persianlearning.dto.MatchingPairDTO;
import com.persianlearning.dto.McqOptionDTO;
import com.persianlearning.dto.QuestionDTO;

public interface RemoteBusinessFacade extends Remote {

    String getContractVersion() throws RemoteException;

    // UC-01: Chapter Management
    ValidationResult createChapter(String title) throws RemoteException;
    List<ChapterDTO> getAllChapters() throws RemoteException;
    ChapterDTO getChapter(String id) throws RemoteException;
    ValidationResult renameChapter(String id, String title, int expectedVersion) throws RemoteException;
    String getDeleteWarning(String id) throws RemoteException;
    ValidationResult deleteChapter(String id, boolean confirmed) throws RemoteException;

    // UC-02: Chapter Structure
    List<ComponentType> getSupportedComponents() throws RemoteException;
    List<ChapterComponentDTO> getStructureDTO(String chapterId) throws RemoteException;
    ValidationResult configureStructure(String chapterId, List<ComponentType> types) throws RemoteException;

    // UC-03: Instructional Content
    List<ChapterComponentDTO> getConfiguredComponentDTOs(String chapterId) throws RemoteException;
    ValidationResult saveContent(String componentId, String content) throws RemoteException;
    ValidationResult removeContent(String componentId) throws RemoteException;
    boolean isChapterComplete(String chapterId) throws RemoteException;

    // UC-04: Glossary Management
    List<ChapterDTO> getGlossaryChapters() throws RemoteException;
    ValidationResult addGlossaryEntry(String chapterId, String persian, String urdu) throws RemoteException;
    List<GlossaryEntryDTO> getGlossaryEntryDTOs(String chapterId) throws RemoteException;
    GlossaryEntryDTO getGlossaryEntryDTO(String entryId) throws RemoteException;
    ValidationResult updateGlossaryEntry(String entryId, String persian, String urdu) throws RemoteException;
    String getGlossaryDeleteWarning(String entryId) throws RemoteException;
    ValidationResult deleteGlossaryEntry(String entryId, boolean confirmed) throws RemoteException;

    // Chapter Exercise Configuration
    List<ExerciseType> getSupportedExerciseTypes() throws RemoteException;
    List<ExerciseType> getConfiguredExerciseTypes(String chapterId) throws RemoteException;
    ValidationResult saveConfiguredExerciseTypes(String chapterId, List<ExerciseType> types) throws RemoteException;

    // UC-05: Multiple Choice Questions
    List<QuestionDTO> getMcqQuestions(String chapterId) throws RemoteException;
    QuestionDTO getMcqQuestionDTO(String questionId) throws RemoteException;
    List<McqOptionDTO> getMcqOptions(String questionId) throws RemoteException;
    ValidationResult createMcq(String chapterId, String prompt, List<McqOptionDTO> options) throws RemoteException;
    ValidationResult updateMcq(String questionId, String prompt, List<McqOptionDTO> options) throws RemoteException;
    String getMcqDeleteWarning(String questionId) throws RemoteException;
    ValidationResult deleteMcq(String questionId, boolean confirmed) throws RemoteException;
    ValidationResult reorderMcq(String chapterId, String questionId, boolean moveUp) throws RemoteException;

    // UC-06: Vocabulary Matching Questions
    List<QuestionDTO> getMatchingQuestions(String chapterId) throws RemoteException;
    QuestionDTO getMatchingQuestionDTO(String questionId) throws RemoteException;
    List<MatchingPairDTO> getMatchingPairs(String questionId) throws RemoteException;
    ValidationResult createMatchingQuestion(String chapterId, String prompt, List<MatchingPairDTO> pairs) throws RemoteException;
    ValidationResult updateMatchingQuestion(String questionId, String prompt, List<MatchingPairDTO> pairs) throws RemoteException;
    String getMatchingDeleteWarning(String questionId) throws RemoteException;
    ValidationResult deleteMatchingQuestion(String questionId, boolean confirmed) throws RemoteException;
    ValidationResult reorderMatchingQuestion(String chapterId, String questionId, boolean moveUp) throws RemoteException;
    MatchingPairDTO pairFromGlossary(String chapterId, String entryId) throws RemoteException;

    // UC-07: Sentence Completion Questions
    List<QuestionDTO> getSentenceCompletionQuestions(String chapterId) throws RemoteException;
    QuestionDTO getSentenceCompletionQuestionDTO(String questionId) throws RemoteException;
    List<AlternativeAnswerDTO> getSentenceCompletionAlternatives(String questionId) throws RemoteException;
    ValidationResult createSentenceCompletion(String chapterId, String prompt, String sentence, String modelCompletion, List<AlternativeAnswerDTO> alternatives) throws RemoteException;
    ValidationResult updateSentenceCompletion(String questionId, String prompt, String sentence, String modelCompletion, List<AlternativeAnswerDTO> alternatives) throws RemoteException;
    String getSentenceCompletionDeleteWarning(String questionId) throws RemoteException;
    ValidationResult deleteSentenceCompletion(String questionId, boolean confirmed) throws RemoteException;
    ValidationResult moveSentenceCompletionQuestion(String chapterId, String questionId, int direction) throws RemoteException;

    // UC-08: Translation Questions
    List<QuestionDTO> getTranslationQuestions(String chapterId) throws RemoteException;
    QuestionDTO getTranslationQuestionDTO(String questionId) throws RemoteException;
    List<AlternativeAnswerDTO> getTranslationAlternatives(String questionId) throws RemoteException;
    ValidationResult createTranslationQuestion(String chapterId, String prompt, String sourceText, String modelTranslation, List<AlternativeAnswerDTO> alternatives) throws RemoteException;
    ValidationResult updateTranslationQuestion(String questionId, String prompt, String sourceText, String modelTranslation, List<AlternativeAnswerDTO> alternatives) throws RemoteException;
    String getTranslationDeleteWarning(String questionId) throws RemoteException;
    ValidationResult deleteTranslationQuestion(String questionId, boolean confirmed) throws RemoteException;
    boolean moveTranslationQuestionUp(String chapterId, String questionId) throws RemoteException;
    boolean moveTranslationQuestionDown(String chapterId, String questionId) throws RemoteException;

    // UC-09: Persian-Typing Questions
    List<QuestionDTO> getPersianTypingQuestions(String chapterId) throws RemoteException;
    QuestionDTO getPersianTypingQuestionDTO(String questionId) throws RemoteException;
    List<AlternativeAnswerDTO> getPersianTypingAlternatives(String questionId) throws RemoteException;
    ValidationResult createPersianTypingQuestion(String chapterId, String prompt, String modelAnswer, List<AlternativeAnswerDTO> alternatives) throws RemoteException;
    ValidationResult updatePersianTypingQuestion(String questionId, String prompt, String modelAnswer, List<AlternativeAnswerDTO> alternatives) throws RemoteException;
    String getPersianTypingDeleteWarning(String questionId) throws RemoteException;
    ValidationResult deletePersianTypingQuestion(String questionId, boolean confirmed) throws RemoteException;
    boolean movePersianTypingQuestionUp(String chapterId, String questionId) throws RemoteException;
    boolean movePersianTypingQuestionDown(String chapterId, String questionId) throws RemoteException;

    // UC-10: Browse, Select, and Read a Chapter
    List<ChapterDTO> getLearnerChapters() throws RemoteException;
    ChapterDTO getLearnerChapter(String chapterId) throws RemoteException;
    List<ChapterComponentDTO> getLearnerChapterComponents(String chapterId) throws RemoteException;
    List<GlossaryEntryDTO> getLearnerChapterGlossary(String chapterId) throws RemoteException;
    boolean canAttemptExercise(String chapterId) throws RemoteException;

    // UC-11 & UC-12: Exercise Delivery & Evaluation
    ExercisePresentationDTO getExercisePresentation(String chapterId) throws RemoteException;
    ExerciseResultDTO submitExercise(ExerciseSubmissionDTO submission) throws RemoteException;
}
