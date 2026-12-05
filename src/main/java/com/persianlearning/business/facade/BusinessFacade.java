package com.persianlearning.business.facade;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.business.bo.ChapterContentBO;
import com.persianlearning.business.bo.ChapterStructureBO;
import com.persianlearning.business.bo.ExerciseAttemptBO;
import com.persianlearning.business.bo.ExerciseResultBO;
import com.persianlearning.business.bo.ExerciseConfigBO;
import com.persianlearning.business.bo.GlossaryBO;
import com.persianlearning.business.bo.LearnerChapterBO;
import com.persianlearning.business.bo.MatchingBO;
import com.persianlearning.business.bo.McqBO;
import com.persianlearning.business.bo.PersianTypingBO;
import com.persianlearning.business.bo.SentenceCompletionBO;
import com.persianlearning.business.bo.TranslationBO;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.contract.ContractVersion;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.ActiveAttemptDTO;
import com.persianlearning.dto.AlternativeAnswerDTO;
import com.persianlearning.dto.AlternativeCompletion;
import com.persianlearning.dto.AlternativePersianTyping;
import com.persianlearning.dto.AlternativeTranslation;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterComponent;
import com.persianlearning.dto.ChapterComponentDTO;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.dto.ComponentType;
import com.persianlearning.dto.ExercisePresentationDTO;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.ExerciseSubmissionDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.GlossaryEntry;
import com.persianlearning.dto.GlossaryEntryDTO;
import com.persianlearning.dto.LearnerResponseDTO;
import com.persianlearning.dto.MatchingPair;
import com.persianlearning.dto.MatchingPairDTO;
import com.persianlearning.dto.McqOption;
import com.persianlearning.dto.McqOptionDTO;
import com.persianlearning.dto.MultipleChoiceQuestion;
import com.persianlearning.dto.PersianTypingQuestion;
import com.persianlearning.dto.Question;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.dto.SentenceCompletionQuestion;
import com.persianlearning.dto.TranslationQuestion;
import com.persianlearning.dto.VocabularyMatchingQuestion;
import com.persianlearning.patterns.observer.Observer;

public class BusinessFacade implements IBusinessFacade {

    private final ChapterBO chapterBO;
    private final ChapterStructureBO structureBO;
    private final ChapterContentBO contentBO;
    private final GlossaryBO glossaryBO;

    private final ExerciseConfigBO exerciseConfigBO;
    private final McqBO mcqBO;
    private final MatchingBO matchingBO;
    private final SentenceCompletionBO sentenceCompletionBO;
    private final TranslationBO translationBO;
    private final PersianTypingBO persianTypingBO;
    private final LearnerChapterBO learnerChapterBO;
    private final ExerciseAttemptBO exerciseAttemptBO;
    private final ExerciseResultBO exerciseResultBO;

    public BusinessFacade(ChapterBO chapterBO,
                          ChapterStructureBO structureBO,
                          ChapterContentBO contentBO,
                          GlossaryBO glossaryBO) {
        this(chapterBO, structureBO, contentBO, glossaryBO, null, null, null, null, null, null, null, null, null);
    }

    public BusinessFacade(ChapterBO chapterBO,
                          ChapterStructureBO structureBO,
                          ChapterContentBO contentBO,
                          GlossaryBO glossaryBO,
                          ExerciseConfigBO exerciseConfigBO,
                          McqBO mcqBO,
                          MatchingBO matchingBO,
                          SentenceCompletionBO sentenceCompletionBO,
                          TranslationBO translationBO) {
        this(chapterBO, structureBO, contentBO, glossaryBO, exerciseConfigBO, mcqBO, matchingBO, sentenceCompletionBO, translationBO, null, null, null, null);
    }

    public BusinessFacade(ChapterBO chapterBO,
                          ChapterStructureBO structureBO,
                          ChapterContentBO contentBO,
                          GlossaryBO glossaryBO,
                          ExerciseConfigBO exerciseConfigBO,
                          McqBO mcqBO,
                          MatchingBO matchingBO,
                          SentenceCompletionBO sentenceCompletionBO,
                          TranslationBO translationBO,
                          PersianTypingBO persianTypingBO,
                          LearnerChapterBO learnerChapterBO,
                          ExerciseAttemptBO exerciseAttemptBO) {
        this(chapterBO, structureBO, contentBO, glossaryBO, exerciseConfigBO, mcqBO, matchingBO, sentenceCompletionBO, translationBO, persianTypingBO, learnerChapterBO, exerciseAttemptBO, null);
    }

    public BusinessFacade(ChapterBO chapterBO,
                          ChapterStructureBO structureBO,
                          ChapterContentBO contentBO,
                          GlossaryBO glossaryBO,
                          ExerciseConfigBO exerciseConfigBO,
                          McqBO mcqBO,
                          MatchingBO matchingBO,
                          SentenceCompletionBO sentenceCompletionBO,
                          TranslationBO translationBO,
                          PersianTypingBO persianTypingBO,
                          LearnerChapterBO learnerChapterBO,
                          ExerciseAttemptBO exerciseAttemptBO,
                          ExerciseResultBO exerciseResultBO) {
        this.chapterBO = chapterBO;
        this.structureBO = structureBO;
        this.contentBO = contentBO;
        this.glossaryBO = glossaryBO;
        this.exerciseConfigBO = exerciseConfigBO;
        this.mcqBO = mcqBO;
        this.matchingBO = matchingBO;
        this.sentenceCompletionBO = sentenceCompletionBO;
        this.translationBO = translationBO;
        this.persianTypingBO = persianTypingBO;
        this.learnerChapterBO = learnerChapterBO;
        this.exerciseAttemptBO = exerciseAttemptBO;
        this.exerciseResultBO = exerciseResultBO;
    }

    // UC-01: Chapter Management

    @Override
    public ValidationResult createChapter(String title) {
        return chapterBO.createChapter(title);
    }

    @Override
    public List<ChapterDTO> getAllChapters() {
        return chapterBO.getAllChapterDTOs();
    }

    @Override
    public ChapterDTO getChapter(String id) {
        return chapterBO.getChapterDTO(id);
    }

    @Override
    public ValidationResult renameChapter(String id, String title) {
        return chapterBO.renameChapter(id, title);
    }

    @Override
    public ValidationResult renameChapter(String id, String title, int expectedVersion) {
        return chapterBO.renameChapter(id, title, expectedVersion);
    }

    @Override
    public String getDeleteWarning(String id) {
        return chapterBO.getDeleteWarning(id);
    }

    @Override
    public ValidationResult deleteChapter(String id, boolean confirmed) {
        return chapterBO.deleteChapter(id, confirmed);
    }

    @Override
    public void addChapterObserver(Observer observer) {
        chapterBO.addObserver(observer);
    }

    @Override
    public void publishChapters() {
        chapterBO.publishChapters();
    }

    @Override
    public void removeChapterObserver(Observer observer) {
        chapterBO.removeObserver(observer);
    }

    @Override
    public void addStructureObserver(Observer observer) {
        structureBO.addObserver(observer);
    }

    @Override
    public void addContentObserver(Observer observer) {
        contentBO.addObserver(observer);
    }

    @Override
    public void addGlossaryObserver(Observer observer) {
        glossaryBO.addObserver(observer);
    }

    @Override
    public void addExerciseObserver(Observer observer) {
        if (exerciseConfigBO != null) {
            exerciseConfigBO.addObserver(observer);
        }
    }

    @Override
    public void addMcqObserver(Observer observer) {
        if (mcqBO != null) {
            mcqBO.addObserver(observer);
        }
    }

    @Override
    public void addMatchingObserver(Observer observer) {
        if (matchingBO != null) {
            matchingBO.addObserver(observer);
        }
    }

    @Override
    public void addSentenceObserver(Observer observer) {
        if (sentenceCompletionBO != null) {
            sentenceCompletionBO.addObserver(observer);
        }
    }

    @Override
    public void addTranslationObserver(Observer observer) {
        if (translationBO != null) {
            translationBO.addObserver(observer);
        }
    }

    @Override
    public void addPersianTypingObserver(Observer observer) {
        if (persianTypingBO != null) {
            persianTypingBO.addObserver(observer);
        }
    }

    @Override
    public void removePersianTypingObserver(Observer observer) {
        if (persianTypingBO != null) {
            persianTypingBO.removeObserver(observer);
        }
    }

    @Override
    public void addExerciseAttemptObserver(Observer observer) {
        if (exerciseAttemptBO != null) {
            exerciseAttemptBO.addObserver(observer);
        }
    }

    @Override
    public void removeExerciseAttemptObserver(Observer observer) {
        if (exerciseAttemptBO != null) {
            exerciseAttemptBO.removeObserver(observer);
        }
    }

    @Override
    public void addExerciseResultObserver(Observer observer) {
        if (exerciseResultBO != null && observer != null) {
            exerciseResultBO.addObserver(observer);
        }
    }

    @Override
    public void removeExerciseResultObserver(Observer observer) {
        if (exerciseResultBO != null && observer != null) {
            exerciseResultBO.removeObserver(observer);
        }
    }

    // UC-02: Chapter Structure

    @Override
    public List<ComponentType> getSupportedComponents() {
        return structureBO.getSupportedComponents();
    }

    @Override
    public List<Chapter> getAvailableChapters() {
        return structureBO.getAvailableChapters();
    }

    @Override
    public List<ChapterComponent> getStructure(String id) {
        return structureBO.getStructure(id);
    }

    @Override
    public List<ChapterComponentDTO> getStructureDTO(String id) {
        List<ChapterComponent> components = structureBO.getStructure(id);
        List<ChapterComponentDTO> dtos = new ArrayList<>();
        if (components != null) {
            for (ChapterComponent c : components) {
                if (c != null) {
                    dtos.add(new ChapterComponentDTO(c.getComponentId(), c.getChapterId(), c.getType(), c.getOrderIndex(), c.getContent()));
                }
            }
        }
        return dtos;
    }

    @Override
    public ValidationResult configureStructure(String id, List<ComponentType> types) {
        return structureBO.configureStructure(id, types);
    }

    // UC-03: Instructional Content

    @Override
    public List<ChapterComponent> getConfiguredComponents(String id) {
        return contentBO.getConfiguredComponents(id);
    }

    @Override
    public List<ChapterComponentDTO> getConfiguredComponentDTOs(String id) {
        List<ChapterComponent> components = contentBO.getConfiguredComponents(id);
        List<ChapterComponentDTO> dtos = new ArrayList<>();
        if (components != null) {
            for (ChapterComponent c : components) {
                if (c != null) {
                    dtos.add(new ChapterComponentDTO(c.getComponentId(), c.getChapterId(), c.getType(), c.getOrderIndex(), c.getContent()));
                }
            }
        }
        return dtos;
    }

    @Override
    public ValidationResult saveContent(String componentId, String content) {
        return contentBO.saveContent(componentId, content);
    }

    @Override
    public ValidationResult removeContent(String componentId) {
        return contentBO.removeContent(componentId);
    }

    @Override
    public boolean isChapterComplete(String id) {
        return contentBO.isChapterComplete(id);
    }

    // UC-04: Glossary Management

    @Override
    public List<Chapter> getGlossaryChapters() {
        return glossaryBO.getChapters();
    }

    @Override
    public ValidationResult addGlossaryEntry(String chapterId, String persian, String urdu) {
        return glossaryBO.addEntry(chapterId, persian, urdu);
    }

    @Override
    public List<GlossaryEntry> getGlossaryEntries(String chapterId) {
        return glossaryBO.getEntries(chapterId);
    }

    @Override
    public List<GlossaryEntryDTO> getGlossaryEntryDTOs(String chapterId) {
        List<GlossaryEntry> entries = glossaryBO.getEntries(chapterId);
        List<GlossaryEntryDTO> dtos = new ArrayList<>();
        if (entries != null) {
            for (GlossaryEntry g : entries) {
                if (g != null) {
                    dtos.add(new GlossaryEntryDTO(g.getEntryId(), g.getChapterId(), g.getPersianWord(), g.getUrduMeaning()));
                }
            }
        }
        return dtos;
    }

    @Override
    public GlossaryEntry getGlossaryEntry(String entryId) {
        return glossaryBO.getEntry(entryId);
    }

    @Override
    public GlossaryEntryDTO getGlossaryEntryDTO(String entryId) {
        GlossaryEntry g = glossaryBO.getEntry(entryId);
        if (g == null) {
            return null;
        }
        return new GlossaryEntryDTO(g.getEntryId(), g.getChapterId(), g.getPersianWord(), g.getUrduMeaning());
    }

    @Override
    public ValidationResult updateGlossaryEntry(String entryId, String persian, String urdu) {
        return glossaryBO.updateEntry(entryId, persian, urdu);
    }

    @Override
    public String getGlossaryDeleteWarning(String entryId) {
        return glossaryBO.getDeleteWarning(entryId);
    }

    @Override
    public ValidationResult deleteGlossaryEntry(String entryId, boolean confirmed) {
        return glossaryBO.deleteEntry(entryId, confirmed);
    }

    // Chapter Exercise Configuration
    @Override
    public List<ExerciseType> getSupportedExerciseTypes() {
        if (exerciseConfigBO != null) {
            return exerciseConfigBO.getSupportedExerciseTypes();
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public List<ExerciseType> getConfiguredExerciseTypes(String chapterId) {
        if (exerciseConfigBO != null) {
            return exerciseConfigBO.getConfiguredTypes(chapterId);
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public ValidationResult saveConfiguredExerciseTypes(String chapterId, List<ExerciseType> types) {
        if (exerciseConfigBO != null) {
            return exerciseConfigBO.saveConfiguredTypes(chapterId, types);
        } else {
            return ValidationResult.ok();
        }
    }

    // UC-05: Multiple Choice Questions
    @Override
    public List<QuestionDTO> getMcqQuestions(String chapterId) {
        if (mcqBO != null) {
            return mcqBO.getQuestions(chapterId);
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public MultipleChoiceQuestion getMcqQuestion(String questionId) {
        if (mcqBO != null) {
            return mcqBO.getQuestion(questionId);
        } else {
            return null;
        }
    }

    @Override
    public List<McqOptionDTO> getMcqOptions(String questionId) {
        if (mcqBO != null) {
            return mcqBO.getOptions(questionId);
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public ValidationResult createMcq(String chapterId, String prompt, List<McqOption> options) {
        if (mcqBO != null) {
            return mcqBO.createQuestion(chapterId, prompt, options);
        } else {
            return ValidationResult.ok();
        }
    }

    @Override
    public ValidationResult updateMcq(String questionId, String prompt, List<McqOption> options) {
        if (mcqBO != null) {
            return mcqBO.updateQuestion(questionId, prompt, options);
        } else {
            return ValidationResult.ok();
        }
    }

    @Override
    public String getMcqDeleteWarning(String questionId) {
        if (mcqBO != null) {
            return mcqBO.getDeleteWarning(questionId);
        } else {
            return "";
        }
    }

    @Override
    public ValidationResult deleteMcq(String questionId, boolean confirmed) {
        if (mcqBO != null) {
            return mcqBO.deleteQuestion(questionId, confirmed);
        } else {
            return ValidationResult.ok();
        }
    }

    @Override
    public ValidationResult reorderMcq(String chapterId, String questionId, boolean moveUp) {
        if (mcqBO != null) {
            return mcqBO.reorderQuestion(chapterId, questionId, moveUp);
        } else {
            return ValidationResult.ok();
        }
    }

 // UC-06: Vocabulary Matching Questions
    @Override
    public List<QuestionDTO> getMatchingQuestions(String chapterId) {
        if (matchingBO != null) {
            return matchingBO.getQuestions(chapterId);
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public VocabularyMatchingQuestion getMatchingQuestion(String questionId) {
        if (matchingBO != null) {
            return matchingBO.getQuestion(questionId);
        } else {
            return null;
        }
    }

    @Override
    public List<MatchingPairDTO> getMatchingPairs(String questionId) {
        if (matchingBO != null) {
            return matchingBO.getPairs(questionId);
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public ValidationResult createMatchingQuestion(String chapterId, String prompt, List<MatchingPair> pairs) {
        if (matchingBO != null) {
            return matchingBO.createQuestion(chapterId, prompt, pairs);
        } else {
            return ValidationResult.ok();
        }
    }

    @Override
    public ValidationResult updateMatchingQuestion(String questionId, String prompt, List<MatchingPair> pairs) {
        if (matchingBO != null) {
            return matchingBO.updateQuestion(questionId, prompt, pairs);
        } else {
            return ValidationResult.ok();
        }
    }

    @Override
    public String getMatchingDeleteWarning(String questionId) {
        if (matchingBO != null) {
            return matchingBO.getDeleteWarning(questionId);
        } else {
            return "";
        }
    }

    @Override
    public ValidationResult deleteMatchingQuestion(String questionId, boolean confirmed) {
        if (matchingBO != null) {
            return matchingBO.deleteQuestion(questionId, confirmed);
        } else {
            return ValidationResult.ok();
        }
    }

    @Override
    public ValidationResult reorderMatchingQuestion(String chapterId, String questionId, boolean moveUp) {
        if (matchingBO != null) {
            return matchingBO.reorderQuestion(chapterId, questionId, moveUp);
        } else {
            return ValidationResult.ok();
        }
    }

    @Override
    public com.persianlearning.dto.MatchingPair pairFromGlossary(String chapterId, String entryId) {
        if (matchingBO != null) {
            return matchingBO.pairFromGlossary(chapterId, entryId);
        } else {
            return null;
        }
    }

    // UC-07: Sentence Completion Questions
    @Override
    public List<QuestionDTO> getSentenceCompletionQuestions(String chapterId) {
        return requireSentenceCompletionBO().getQuestions(chapterId);
    }

    @Override
    public SentenceCompletionQuestion getSentenceCompletionQuestion(String questionId) {
        return requireSentenceCompletionBO().getQuestion(questionId);
    }

    @Override
    public List<AlternativeAnswerDTO> getSentenceCompletionAlternatives(String questionId) {
        return requireSentenceCompletionBO().getAlternatives(questionId);
    }

    private SentenceCompletionBO requireSentenceCompletionBO() {
        if (sentenceCompletionBO == null) {
            throw new DataAccessException("Sentence completion is unavailable.", null);
        }
        return sentenceCompletionBO;
    }

    @Override
    public ValidationResult createSentenceCompletion(String chapterId, String prompt, String sentence, String modelCompletion, List<AlternativeCompletion> alternatives) {
        if (sentenceCompletionBO != null) {
            return sentenceCompletionBO.createQuestion(chapterId, prompt, sentence, modelCompletion, alternatives);
        }
        return ValidationResult.error("general", "Sentence completion is unavailable.");
    }

    @Override
    public ValidationResult updateSentenceCompletion(String questionId, String prompt, String sentence, String modelCompletion, List<AlternativeCompletion> alternatives) {
        if (sentenceCompletionBO != null) {
            return sentenceCompletionBO.updateQuestion(questionId, prompt, sentence, modelCompletion, alternatives);
        }
        return ValidationResult.error("general", "Sentence completion is unavailable.");
    }

    @Override
    public String getSentenceCompletionDeleteWarning(String questionId) {
        return requireSentenceCompletionBO().getDeleteWarning(questionId);
    }

    @Override
    public ValidationResult deleteSentenceCompletion(String questionId, boolean confirmed) {
        if (sentenceCompletionBO != null) {
            return sentenceCompletionBO.deleteQuestion(questionId, confirmed);
        }
        return ValidationResult.error("general", "Sentence completion is unavailable.");
    }

    @Override
    public ValidationResult moveSentenceCompletionQuestion(String chapterId, String questionId, int direction) {
        if (sentenceCompletionBO != null) {
            return sentenceCompletionBO.moveQuestion(chapterId, questionId, direction);
        }
        return ValidationResult.error("general", "Sentence completion is unavailable.");
    }

    // UC-08: Translation Questions
    @Override
    public List<QuestionDTO> getTranslationQuestions(String chapterId) {
        if (translationBO != null) {
            return translationBO.getQuestions(chapterId);
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public TranslationQuestion getTranslationQuestion(String questionId) {
        if (translationBO != null) {
            return translationBO.getQuestion(questionId);
        } else {
            return null;
        }
    }

    @Override
    public List<AlternativeAnswerDTO> getTranslationAlternatives(String questionId) {
        if (translationBO != null) {
            return translationBO.getAlternatives(questionId);
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public ValidationResult createTranslationQuestion(String chapterId, String prompt, String sourceText, String modelTranslation, List<AlternativeTranslation> alternatives) {
        if (translationBO != null) {
            return translationBO.createQuestion(chapterId, prompt, sourceText, modelTranslation, alternatives);
        } else {
            return ValidationResult.ok();
        }
    }

    @Override
    public ValidationResult updateTranslationQuestion(String questionId, String prompt, String sourceText, String modelTranslation, List<AlternativeTranslation> alternatives) {
        if (translationBO != null) {
            return translationBO.updateQuestion(questionId, prompt, sourceText, modelTranslation, alternatives);
        } else {
            return ValidationResult.ok();
        }
    }

    @Override
    public String getTranslationDeleteWarning(String questionId) {
        if (translationBO != null) {
            return translationBO.getDeleteWarning(questionId);
        } else {
            return "";
        }
    }

    @Override
    public ValidationResult deleteTranslationQuestion(String questionId, boolean confirmed) {
        if (translationBO != null) {
            return translationBO.deleteQuestion(questionId, confirmed);
        } else {
            return ValidationResult.ok();
        }
    }

    @Override
    public boolean moveTranslationQuestionUp(String chapterId, String questionId) {
        if (translationBO != null) {
            return translationBO.moveQuestionUp(chapterId, questionId);
        }
        return false;
    }

    @Override
    public boolean moveTranslationQuestionDown(String chapterId, String questionId) {
        if (translationBO != null) {
            return translationBO.moveQuestionDown(chapterId, questionId);
        }
        return false;
    }

    // UC-09: Persian-Typing Questions
    @Override
    public List<QuestionDTO> getPersianTypingQuestions(String chapterId) {
        if (persianTypingBO != null) {
            return persianTypingBO.getQuestions(chapterId);
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public PersianTypingQuestion getPersianTypingQuestion(String questionId) {
        if (persianTypingBO != null) {
            return persianTypingBO.getQuestion(questionId);
        } else {
            return null;
        }
    }

    @Override
    public List<AlternativeAnswerDTO> getPersianTypingAlternatives(String questionId) {
        if (persianTypingBO != null) {
            return persianTypingBO.getAlternatives(questionId);
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public ValidationResult createPersianTypingQuestion(String chapterId, String prompt, String modelAnswer, List<AlternativePersianTyping> alternatives) {
        if (persianTypingBO != null) {
            return persianTypingBO.createQuestion(chapterId, prompt, modelAnswer, alternatives);
        } else {
            return ValidationResult.ok();
        }
    }

    @Override
    public ValidationResult updatePersianTypingQuestion(String questionId, String prompt, String modelAnswer, List<AlternativePersianTyping> alternatives) {
        if (persianTypingBO != null) {
            return persianTypingBO.updateQuestion(questionId, prompt, modelAnswer, alternatives);
        } else {
            return ValidationResult.ok();
        }
    }

    @Override
    public String getPersianTypingDeleteWarning(String questionId) {
        if (persianTypingBO != null) {
            return persianTypingBO.getDeleteWarning(questionId);
        } else {
            return "";
        }
    }

    @Override
    public ValidationResult deletePersianTypingQuestion(String questionId, boolean confirmed) {
        if (persianTypingBO != null) {
            return persianTypingBO.deleteQuestion(questionId, confirmed);
        } else {
            return ValidationResult.ok();
        }
    }

    @Override
    public boolean movePersianTypingQuestionUp(String chapterId, String questionId) {
        if (persianTypingBO != null) {
            return persianTypingBO.moveQuestionUp(chapterId, questionId);
        }
        return false;
    }

    @Override
    public boolean movePersianTypingQuestionDown(String chapterId, String questionId) {
        if (persianTypingBO != null) {
            return persianTypingBO.moveQuestionDown(chapterId, questionId);
        }
        return false;
    }

    // UC-10: Browse, Select, and Read a Chapter
    @Override
    public List<Chapter> getLearnerChapters() {
        if (learnerChapterBO != null) {
            return learnerChapterBO.getAvailableChapters();
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public Chapter getLearnerChapter(String chapterId) {
        if (learnerChapterBO != null) {
            return learnerChapterBO.getChapter(chapterId);
        } else {
            return null;
        }
    }

    @Override
    public List<ChapterComponent> getLearnerChapterComponents(String chapterId) {
        if (learnerChapterBO != null) {
            return learnerChapterBO.getChapterReadingComponents(chapterId);
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public List<GlossaryEntry> getLearnerChapterGlossary(String chapterId) {
        if (learnerChapterBO != null) {
            return learnerChapterBO.getChapterGlossary(chapterId);
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public boolean canAttemptExercise(String chapterId) {
        if (learnerChapterBO != null) {
            return learnerChapterBO.hasQuestions(chapterId);
        } else {
            return false;
        }
    }

    // UC-11: Attempt a Chapter Exercise
    @Override
    public ActiveAttemptDTO startExerciseAttempt(String chapterId) {
        if (exerciseAttemptBO != null) {
            return exerciseAttemptBO.startAttempt(chapterId);
        } else {
            return null;
        }
    }

    @Override
    public ActiveAttemptDTO getActiveExerciseAttempt() {
        if (exerciseAttemptBO != null) {
            return exerciseAttemptBO.getActiveAttempt();
        } else {
            return null;
        }
    }

    @Override
    public List<Question> getActiveExerciseQuestions() {
        if (exerciseAttemptBO != null) {
            return exerciseAttemptBO.getActiveQuestions();
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public void recordLearnerResponse(String questionId, LearnerResponseDTO response) {
        if (exerciseAttemptBO != null) {
            exerciseAttemptBO.recordResponse(questionId, response);
        }
    }

    @Override
    public LearnerResponseDTO getLearnerResponse(String questionId) {
        if (exerciseAttemptBO != null) {
            return exerciseAttemptBO.getResponse(questionId);
        } else {
            return null;
        }
    }

    @Override
    public List<String> getUnansweredQuestions() {
        if (exerciseAttemptBO != null) {
            return exerciseAttemptBO.getUnansweredQuestionIds();
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public boolean hasUnansweredQuestions() {
        if (exerciseAttemptBO != null) {
            return exerciseAttemptBO.hasUnansweredQuestions();
        } else {
            return false;
        }
    }

    @Override
    public void cancelExerciseSubmission() {
        if (exerciseAttemptBO != null) {
            exerciseAttemptBO.cancelSubmission();
        }
    }

    @Override
    public ExerciseResultDTO confirmAndSubmitExercise() {
        if (exerciseAttemptBO != null) {
            ExerciseResultDTO result = exerciseAttemptBO.confirmAndSubmit();
            if (exerciseResultBO != null && result != null) {
                exerciseResultBO.setResult(result);
            }
            return result;
        } else {
            return null;
        }
    }

    // UC-12: View Results and Corrective Feedback
    @Override
    public ExerciseResultDTO getLatestExerciseResult() {
        if (exerciseResultBO != null) {
            return exerciseResultBO.getLatestResult();
        } else if (exerciseAttemptBO != null) {
            return exerciseAttemptBO.getLatestResult();
        } else {
            return null;
        }
    }

    @Override
    public void clearExerciseResult() {
        if (exerciseResultBO != null) {
            exerciseResultBO.clearResult();
        } else if (exerciseAttemptBO != null) {
            exerciseAttemptBO.clearResult();
        }
    }

    // WP-02: Stateless distributed contract methods (AR-SV-03, AR-RC-06, AR-FP-05)
    @Override
    public String getContractVersion() {
        return ContractVersion.CURRENT;
    }

    @Override
    public ExercisePresentationDTO getExercisePresentation(String chapterId) {
        if (exerciseAttemptBO == null) {
            throw new IllegalStateException("ExerciseAttemptBO is not configured.");
        }
        return exerciseAttemptBO.getExercisePresentation(chapterId);
    }

    @Override
    public ExerciseResultDTO submitExercise(ExerciseSubmissionDTO submission) {
        if (exerciseAttemptBO == null) {
            throw new IllegalStateException("ExerciseAttemptBO is not configured.");
        }
        return exerciseAttemptBO.submitExercise(submission);
    }
}
