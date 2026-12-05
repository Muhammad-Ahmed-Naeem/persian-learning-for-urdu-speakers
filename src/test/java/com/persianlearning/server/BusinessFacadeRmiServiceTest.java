package com.persianlearning.server;

import static org.junit.jupiter.api.Assertions.*;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.persianlearning.business.exception.ChapterNotFoundException;
import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.contract.ConcurrencyConflictException;
import com.persianlearning.contract.ContractVersion;
import com.persianlearning.contract.RemoteServiceException;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.*;
import com.persianlearning.patterns.observer.Observer;

// WP-02 JUnit 5 Tests: BusinessFacadeRmiService delegation & exception sanitization (hand-written stub, no Mockito)
public class BusinessFacadeRmiServiceTest {

    private BusinessFacadeRmiService service;

    @AfterEach
    void tearDown() {
        if (service != null) {
            try {
                UnicastRemoteObject.unexportObject(service, true);
            } catch (Exception ignored) {
            }
        }
    }

    @Test
    void delegatesContractVersionAndReadCalls() throws RemoteException {
        StubBusinessFacade stub = new StubBusinessFacade();
        stub.chapters = Collections.singletonList(new ChapterDTO("ch-1", "فصل اول"));
        service = new BusinessFacadeRmiService(stub, 0, false);

        assertEquals(ContractVersion.CURRENT, service.getContractVersion());
        List<ChapterDTO> chapters = service.getAllChapters();
        assertEquals(1, chapters.size());
        assertEquals("ch-1", chapters.get(0).getChapterId());
    }

    @Test
    void sanitizesDataAccessExceptionWithoutLeakingSqlOrCause() throws RemoteException {
        StubBusinessFacade stub = new StubBusinessFacade();
        stub.throwOnGetChapters = new DataAccessException("SELECT * FROM chapter WHERE secret_key='123' failed at /var/db", new RuntimeException("db error"));
        service = new BusinessFacadeRmiService(stub, 0, false);

        RemoteServiceException ex = assertThrows(RemoteServiceException.class, () -> service.getAllChapters());
        assertEquals("SERVICE_ERROR", ex.getErrorCode());
        assertNull(ex.getCause(), "Internal cause must not cross the RMI boundary");
        assertFalse(ex.getMessage().contains("SELECT"), "SQL must not leak to client");
        assertFalse(ex.getMessage().contains("/var/db"), "Server path must not leak to client");
    }

    @Test
    void preservesBusinessExceptionsAcrossBoundary() throws RemoteException {
        StubBusinessFacade stub = new StubBusinessFacade();
        stub.throwOnPresentation = new ChapterNotFoundException("chapterId", "Chapter not found.");
        service = new BusinessFacadeRmiService(stub, 0, false);

        ChapterNotFoundException ex = assertThrows(ChapterNotFoundException.class,
                () -> service.getExercisePresentation("missing-ch"));
        assertEquals("chapterId", ex.getField());
    }

    @Test
    void preservesConcurrencyConflictExceptionAcrossBoundary() throws RemoteException {
        StubBusinessFacade stub = new StubBusinessFacade();
        stub.throwOnRename = new ConcurrencyConflictException("title", "Chapter", "ch-1", 1, 2, "Stale version");
        service = new BusinessFacadeRmiService(stub, 0, false);

        ConcurrencyConflictException ex = assertThrows(ConcurrencyConflictException.class,
                () -> service.renameChapter("ch-1", "New Title", 1));
        assertEquals(1, ex.getExpectedVersion());
        assertEquals(2, ex.getActualVersion());
    }

    private static final class StubBusinessFacade implements IBusinessFacade {
        List<ChapterDTO> chapters = Collections.emptyList();
        RuntimeException throwOnGetChapters;
        RuntimeException throwOnPresentation;
        RuntimeException throwOnRename;

        @Override public ValidationResult createChapter(String title) { return ValidationResult.ok(); }
        @Override public List<ChapterDTO> getAllChapters() {
            if (throwOnGetChapters != null) throw throwOnGetChapters;
            return chapters;
        }
        @Override public ChapterDTO getChapter(String id) { return null; }
        @Override public ValidationResult renameChapter(String id, String title) { return ValidationResult.ok(); }
        @Override public ValidationResult renameChapter(String id, String title, int expectedVersion) {
            if (throwOnRename != null) throw throwOnRename;
            return ValidationResult.ok();
        }
        @Override public String getDeleteWarning(String id) { return ""; }
        @Override public ValidationResult deleteChapter(String id, boolean confirmed) { return ValidationResult.ok(); }
        @Override public ExercisePresentationDTO getExercisePresentation(String chapterId) {
            if (throwOnPresentation != null) throw throwOnPresentation;
            return new ExercisePresentationDTO(chapterId, "Title", Collections.<ExerciseQuestionDTO>emptyList());
        }
        @Override public void addChapterObserver(Observer observer) {}
        @Override public void publishChapters() {}
        @Override public void removeChapterObserver(Observer observer) {}
        @Override public void addStructureObserver(Observer observer) {}
        @Override public void addContentObserver(Observer observer) {}
        @Override public void addGlossaryObserver(Observer observer) {}
        @Override public void addExerciseObserver(Observer observer) {}
        @Override public void addMcqObserver(Observer observer) {}
        @Override public void addMatchingObserver(Observer observer) {}
        @Override public void addSentenceObserver(Observer observer) {}
        @Override public void addTranslationObserver(Observer observer) {}
        @Override public void addPersianTypingObserver(Observer observer) {}
        @Override public void removePersianTypingObserver(Observer observer) {}
        @Override public void addExerciseAttemptObserver(Observer observer) {}
        @Override public void removeExerciseAttemptObserver(Observer observer) {}
        @Override public void addExerciseResultObserver(Observer observer) {}
        @Override public void removeExerciseResultObserver(Observer observer) {}
        @Override public List<ComponentType> getSupportedComponents() { return Collections.emptyList(); }
        @Override public List<Chapter> getAvailableChapters() { return Collections.emptyList(); }
        @Override public List<ChapterComponent> getStructure(String id) { return Collections.emptyList(); }
        @Override public List<ChapterComponentDTO> getStructureDTO(String id) { return Collections.emptyList(); }
        @Override public ValidationResult configureStructure(String id, List<ComponentType> types) { return ValidationResult.ok(); }
        @Override public List<ChapterComponent> getConfiguredComponents(String id) { return Collections.emptyList(); }
        @Override public List<ChapterComponentDTO> getConfiguredComponentDTOs(String id) { return Collections.emptyList(); }
        @Override public ValidationResult saveContent(String componentId, String content) { return ValidationResult.ok(); }
        @Override public ValidationResult removeContent(String componentId) { return ValidationResult.ok(); }
        @Override public boolean isChapterComplete(String id) { return false; }
        @Override public List<Chapter> getGlossaryChapters() { return Collections.emptyList(); }
        @Override public ValidationResult addGlossaryEntry(String chapterId, String persian, String urdu) { return ValidationResult.ok(); }
        @Override public List<GlossaryEntry> getGlossaryEntries(String chapterId) { return Collections.emptyList(); }
        @Override public List<GlossaryEntryDTO> getGlossaryEntryDTOs(String chapterId) { return Collections.emptyList(); }
        @Override public GlossaryEntry getGlossaryEntry(String entryId) { return null; }
        @Override public GlossaryEntryDTO getGlossaryEntryDTO(String entryId) { return null; }
        @Override public ValidationResult updateGlossaryEntry(String entryId, String persian, String urdu) { return ValidationResult.ok(); }
        @Override public String getGlossaryDeleteWarning(String entryId) { return ""; }
        @Override public ValidationResult deleteGlossaryEntry(String entryId, boolean confirmed) { return ValidationResult.ok(); }
        @Override public List<ExerciseType> getSupportedExerciseTypes() { return Collections.emptyList(); }
        @Override public List<ExerciseType> getConfiguredExerciseTypes(String chapterId) { return Collections.emptyList(); }
        @Override public ValidationResult saveConfiguredExerciseTypes(String chapterId, List<ExerciseType> types) { return ValidationResult.ok(); }
        @Override public List<QuestionDTO> getMcqQuestions(String chapterId) { return Collections.emptyList(); }
        @Override public MultipleChoiceQuestion getMcqQuestion(String questionId) { return null; }
        @Override public List<McqOptionDTO> getMcqOptions(String questionId) { return Collections.emptyList(); }
        @Override public ValidationResult createMcq(String chapterId, String prompt, List<McqOption> options) { return ValidationResult.ok(); }
        @Override public ValidationResult updateMcq(String questionId, String prompt, List<McqOption> options) { return ValidationResult.ok(); }
        @Override public String getMcqDeleteWarning(String questionId) { return ""; }
        @Override public ValidationResult deleteMcq(String questionId, boolean confirmed) { return ValidationResult.ok(); }
        @Override public ValidationResult reorderMcq(String chapterId, String questionId, boolean moveUp) { return ValidationResult.ok(); }
        @Override public List<QuestionDTO> getMatchingQuestions(String chapterId) { return Collections.emptyList(); }
        @Override public VocabularyMatchingQuestion getMatchingQuestion(String questionId) { return null; }
        @Override public List<MatchingPairDTO> getMatchingPairs(String questionId) { return Collections.emptyList(); }
        @Override public ValidationResult createMatchingQuestion(String chapterId, String prompt, List<MatchingPair> pairs) { return ValidationResult.ok(); }
        @Override public ValidationResult updateMatchingQuestion(String questionId, String prompt, List<MatchingPair> pairs) { return ValidationResult.ok(); }
        @Override public String getMatchingDeleteWarning(String questionId) { return ""; }
        @Override public ValidationResult deleteMatchingQuestion(String questionId, boolean confirmed) { return ValidationResult.ok(); }
        @Override public ValidationResult reorderMatchingQuestion(String chapterId, String questionId, boolean moveUp) { return ValidationResult.ok(); }
        @Override public MatchingPair pairFromGlossary(String chapterId, String entryId) { return null; }
        @Override public List<QuestionDTO> getSentenceCompletionQuestions(String chapterId) { return Collections.emptyList(); }
        @Override public SentenceCompletionQuestion getSentenceCompletionQuestion(String questionId) { return null; }
        @Override public List<AlternativeAnswerDTO> getSentenceCompletionAlternatives(String questionId) { return Collections.emptyList(); }
        @Override public ValidationResult createSentenceCompletion(String chapterId, String prompt, String sentence, String modelCompletion, List<AlternativeCompletion> alternatives) { return ValidationResult.ok(); }
        @Override public ValidationResult updateSentenceCompletion(String questionId, String prompt, String sentence, String modelCompletion, List<AlternativeCompletion> alternatives) { return ValidationResult.ok(); }
        @Override public String getSentenceCompletionDeleteWarning(String questionId) { return ""; }
        @Override public ValidationResult deleteSentenceCompletion(String questionId, boolean confirmed) { return ValidationResult.ok(); }
        @Override public ValidationResult moveSentenceCompletionQuestion(String chapterId, String questionId, int direction) { return ValidationResult.ok(); }
        @Override public List<QuestionDTO> getTranslationQuestions(String chapterId) { return Collections.emptyList(); }
        @Override public TranslationQuestion getTranslationQuestion(String questionId) { return null; }
        @Override public List<AlternativeAnswerDTO> getTranslationAlternatives(String questionId) { return Collections.emptyList(); }
        @Override public ValidationResult createTranslationQuestion(String chapterId, String prompt, String sourceText, String modelTranslation, List<AlternativeTranslation> alternatives) { return ValidationResult.ok(); }
        @Override public ValidationResult updateTranslationQuestion(String questionId, String prompt, String sourceText, String modelTranslation, List<AlternativeTranslation> alternatives) { return ValidationResult.ok(); }
        @Override public String getTranslationDeleteWarning(String questionId) { return ""; }
        @Override public ValidationResult deleteTranslationQuestion(String questionId, boolean confirmed) { return ValidationResult.ok(); }
        @Override public List<QuestionDTO> getPersianTypingQuestions(String chapterId) { return Collections.emptyList(); }
        @Override public PersianTypingQuestion getPersianTypingQuestion(String questionId) { return null; }
        @Override public List<AlternativeAnswerDTO> getPersianTypingAlternatives(String questionId) { return Collections.emptyList(); }
        @Override public ValidationResult createPersianTypingQuestion(String chapterId, String prompt, String modelAnswer, List<AlternativePersianTyping> alternatives) { return ValidationResult.ok(); }
        @Override public ValidationResult updatePersianTypingQuestion(String questionId, String prompt, String modelAnswer, List<AlternativePersianTyping> alternatives) { return ValidationResult.ok(); }
        @Override public String getPersianTypingDeleteWarning(String questionId) { return ""; }
        @Override public ValidationResult deletePersianTypingQuestion(String questionId, boolean confirmed) { return ValidationResult.ok(); }
        @Override public List<Chapter> getLearnerChapters() { return Collections.emptyList(); }
        @Override public Chapter getLearnerChapter(String chapterId) { return null; }
        @Override public List<ChapterComponent> getLearnerChapterComponents(String chapterId) { return Collections.emptyList(); }
        @Override public List<GlossaryEntry> getLearnerChapterGlossary(String chapterId) { return Collections.emptyList(); }
        @Override public boolean canAttemptExercise(String chapterId) { return false; }
        @Override public ActiveAttemptDTO startExerciseAttempt(String chapterId) { return null; }
        @Override public ActiveAttemptDTO getActiveExerciseAttempt() { return null; }
        @Override public List<Question> getActiveExerciseQuestions() { return Collections.emptyList(); }
        @Override public void recordLearnerResponse(String questionId, LearnerResponseDTO response) {}
        @Override public LearnerResponseDTO getLearnerResponse(String questionId) { return null; }
        @Override public List<String> getUnansweredQuestions() { return Collections.emptyList(); }
        @Override public boolean hasUnansweredQuestions() { return false; }
        @Override public void cancelExerciseSubmission() {}
        @Override public ExerciseResultDTO confirmAndSubmitExercise() { return null; }
        @Override public ExerciseResultDTO getLatestExerciseResult() { return null; }
        @Override public void clearExerciseResult() {}
    }
}
