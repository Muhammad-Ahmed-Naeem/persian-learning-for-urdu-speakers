package com.persianlearning.stubs;

import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.AlternativeCompletion;
import com.persianlearning.dto.AlternativePersianTyping;
import com.persianlearning.dto.AlternativeTranslation;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterComponent;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.GlossaryEntry;
import com.persianlearning.dto.MatchingPair;
import com.persianlearning.dto.McqOption;
import com.persianlearning.dto.Question;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class InMemoryDALFacade implements IDALFacade {

    private final Map<String, Chapter> chapters = new LinkedHashMap<>();
    private final Map<String, ChapterComponent> components = new LinkedHashMap<>();
    private final Map<String, GlossaryEntry> glossaryEntries = new LinkedHashMap<>();

    private final Map<String, Question> questions = new LinkedHashMap<>();
    private final Map<String, McqOption> mcqOptions = new LinkedHashMap<>();
    private final Map<String, MatchingPair> matchingPairs = new LinkedHashMap<>();
    private final Map<String, AlternativeCompletion> alternativeCompletions = new LinkedHashMap<>();
    private final Map<String, AlternativeTranslation> alternativeTranslations = new LinkedHashMap<>();
    private final Map<String, AlternativePersianTyping> alternativePersianTypings = new LinkedHashMap<>();
    private final Map<String, List<ExerciseType>> exerciseConfigs = new LinkedHashMap<>();

    private boolean failNextWrite = false;

    public void setFailNextWrite(boolean failNextWrite) {
        this.failNextWrite = failNextWrite;
    }

    public void reset() {
        chapters.clear();
        components.clear();
        glossaryEntries.clear();
        questions.clear();
        mcqOptions.clear();
        matchingPairs.clear();
        alternativeCompletions.clear();
        alternativeTranslations.clear();
        alternativePersianTypings.clear();
        exerciseConfigs.clear();
        failNextWrite = false;
    }

    @Override
    public boolean addChapter(Chapter chapter) {
        if (failNextWrite) {
            failNextWrite = false;
            return false;
        }
        chapters.put(chapter.getChapterId(), chapter);
        return true;
    }

    @Override
    public Chapter getChapterById(String id) {
        return chapters.get(id);
    }

    @Override
    public List<Chapter> getAllChapters() {
        return new ArrayList<>(chapters.values());
    }

    @Override
    public boolean updateChapter(Chapter chapter) {
        if (failNextWrite) {
            failNextWrite = false;
            return false;
        }
        if (chapters.containsKey(chapter.getChapterId())) {
            chapters.put(chapter.getChapterId(), chapter);
            return true;
        }
        return false;
    }

    @Override
    public boolean deleteChapter(String id) {
        return chapters.remove(id) != null;
    }

    @Override
    public boolean saveStructure(String chapterId, List<ChapterComponent> list) {
        if (failNextWrite) {
            failNextWrite = false;
            return false;
        }
        deleteComponentsByChapterId(chapterId);
        for (ChapterComponent cc : list) {
            components.put(cc.getComponentId(), cc);
        }
        return true;
    }

    @Override
    public List<ChapterComponent> getComponentsByChapterId(String chapterId) {
        List<ChapterComponent> result = new ArrayList<>();
        for (ChapterComponent cc : components.values()) {
            if (chapterId.equals(cc.getChapterId())) {
                result.add(cc);
            }
        }
        return result;
    }

    @Override
    public ChapterComponent getComponentById(String id) {
        return components.get(id);
    }

    @Override
    public boolean updateComponentContent(String id, String content) {
        if (failNextWrite) {
            failNextWrite = false;
            return false;
        }
        ChapterComponent cc = components.get(id);
        if (cc != null) {
            cc.setContent(content);
            return true;
        }
        return false;
    }

    @Override
    public boolean deleteComponent(String id) {
        return components.remove(id) != null;
    }

    @Override
    public boolean deleteComponentsByChapterId(String chapterId) {
        List<String> toRemove = new ArrayList<>();
        for (ChapterComponent cc : components.values()) {
            if (chapterId.equals(cc.getChapterId())) {
                toRemove.add(cc.getComponentId());
            }
        }
        for (String id : toRemove) {
            components.remove(id);
        }
        return true;
    }

    @Override
    public boolean addEntry(GlossaryEntry entry) {
        if (failNextWrite) {
            failNextWrite = false;
            return false;
        }
        glossaryEntries.put(entry.getEntryId(), entry);
        return true;
    }

    @Override
    public List<GlossaryEntry> getEntriesByChapterId(String chapterId) {
        List<GlossaryEntry> result = new ArrayList<>();
        for (GlossaryEntry ge : glossaryEntries.values()) {
            if (chapterId.equals(ge.getChapterId())) {
                result.add(ge);
            }
        }
        return result;
    }

    @Override
    public GlossaryEntry getEntryById(String id) {
        return glossaryEntries.get(id);
    }

    @Override
    public GlossaryEntry getEntryByPersianWord(String persian) {
        if (persian == null) {
            return null;
        }
        for (GlossaryEntry ge : glossaryEntries.values()) {
            if (persian.equals(ge.getPersianWord())) {
                return ge;
            }
        }
        return null;
    }

    @Override
    public boolean updateEntry(GlossaryEntry entry) {
        if (failNextWrite) {
            failNextWrite = false;
            return false;
        }
        if (glossaryEntries.containsKey(entry.getEntryId())) {
            glossaryEntries.put(entry.getEntryId(), entry);
            return true;
        }
        return false;
    }

    @Override
    public boolean deleteEntry(String id) {
        return glossaryEntries.remove(id) != null;
    }

    @Override
    public boolean deleteEntriesByChapterId(String chapterId) {
        List<String> toRemove = new ArrayList<>();
        for (GlossaryEntry ge : glossaryEntries.values()) {
            if (chapterId.equals(ge.getChapterId())) {
                toRemove.add(ge.getEntryId());
            }
        }
        for (String id : toRemove) {
            glossaryEntries.remove(id);
        }
        return true;
    }

    @Override
    public boolean deleteChapterCascade(String id) {
        deleteQuestionsByChapterId(id);
        deleteConfigByChapterId(id);
        deleteEntriesByChapterId(id);
        deleteComponentsByChapterId(id);
        return deleteChapter(id);
    }

    @Override
    public boolean deleteQuestionCascade(String questionId) {
        deleteOptionsByQuestionId(questionId);
        deletePairsByQuestionId(questionId);
        deleteCompletionsByQuestionId(questionId);
        deleteTranslationsByQuestionId(questionId);
        deletePersianTypingsByQuestionId(questionId);
        return deleteQuestion(questionId);
    }

    // Question DAO stubs
    @Override
    public List<Question> getQuestionsByChapterId(String chapterId) {
        List<Question> result = new ArrayList<>();
        for (Question q : questions.values()) {
            if (chapterId.equals(q.getChapterId())) {
                result.add(q);
            }
        }
        Collections.sort(result, Comparator.comparingInt(Question::getDisplayOrder));
        return result;
    }

    @Override
    public List<Question> getQuestionsByChapterAndType(String chapterId, ExerciseType type) {
        List<Question> result = new ArrayList<>();
        for (Question q : questions.values()) {
            if (chapterId.equals(q.getChapterId()) && type == q.getExerciseType()) {
                result.add(q);
            }
        }
        Collections.sort(result, Comparator.comparingInt(Question::getDisplayOrder));
        return result;
    }

    @Override
    public Question getQuestionById(String questionId) {
        return questions.get(questionId);
    }

    @Override
    public boolean addQuestion(Question question) {
        if (failNextWrite) {
            failNextWrite = false;
            return false;
        }
        questions.put(question.getQuestionId(), question);
        return true;
    }

    @Override
    public boolean updateQuestion(Question question) {
        if (failNextWrite) {
            failNextWrite = false;
            return false;
        }
        if (questions.containsKey(question.getQuestionId())) {
            questions.put(question.getQuestionId(), question);
            return true;
        }
        return false;
    }

    @Override
    public boolean deleteQuestion(String questionId) {
        return questions.remove(questionId) != null;
    }

    @Override
    public boolean deleteQuestionsByChapterId(String chapterId) {
        List<String> toRemove = new ArrayList<>();
        for (Question q : questions.values()) {
            if (chapterId.equals(q.getChapterId())) {
                toRemove.add(q.getQuestionId());
            }
        }
        for (String id : toRemove) {
            deleteQuestionCascade(id);
        }
        return true;
    }

    @Override
    public boolean updateQuestionOrder(String questionId, int newOrder) {
        Question q = questions.get(questionId);
        if (q != null) {
            q.setDisplayOrder(newOrder);
            return true;
        }
        return false;
    }

    // MCQ Options DAO stubs
    @Override
    public List<McqOption> getOptionsByQuestionId(String questionId) {
        List<McqOption> result = new ArrayList<>();
        for (McqOption opt : mcqOptions.values()) {
            if (questionId.equals(opt.getQuestionId())) {
                result.add(opt);
            }
        }
        Collections.sort(result, Comparator.comparingInt(McqOption::getOrderIndex));
        return result;
    }

    @Override
    public boolean addOption(McqOption option) {
        if (failNextWrite) {
            failNextWrite = false;
            return false;
        }
        mcqOptions.put(option.getOptionId(), option);
        return true;
    }

    @Override
    public boolean updateOption(McqOption option) {
        if (failNextWrite) {
            failNextWrite = false;
            return false;
        }
        if (mcqOptions.containsKey(option.getOptionId())) {
            mcqOptions.put(option.getOptionId(), option);
            return true;
        }
        return false;
    }

    @Override
    public boolean deleteOption(String optionId) {
        return mcqOptions.remove(optionId) != null;
    }

    @Override
    public boolean deleteOptionsByQuestionId(String questionId) {
        List<String> toRemove = new ArrayList<>();
        for (McqOption opt : mcqOptions.values()) {
            if (questionId.equals(opt.getQuestionId())) {
                toRemove.add(opt.getOptionId());
            }
        }
        for (String id : toRemove) {
            mcqOptions.remove(id);
        }
        return true;
    }

    // Matching Pair DAO stubs
    @Override
    public List<MatchingPair> getPairsByQuestionId(String questionId) {
        List<MatchingPair> result = new ArrayList<>();
        for (MatchingPair pair : matchingPairs.values()) {
            if (questionId.equals(pair.getQuestionId())) {
                result.add(pair);
            }
        }
        Collections.sort(result, Comparator.comparingInt(MatchingPair::getOrderIndex));
        return result;
    }

    @Override
    public boolean addPair(MatchingPair pair) {
        if (failNextWrite) {
            failNextWrite = false;
            return false;
        }
        matchingPairs.put(pair.getPairId(), pair);
        return true;
    }

    @Override
    public boolean updatePair(MatchingPair pair) {
        if (failNextWrite) {
            failNextWrite = false;
            return false;
        }
        if (matchingPairs.containsKey(pair.getPairId())) {
            matchingPairs.put(pair.getPairId(), pair);
            return true;
        }
        return false;
    }

    @Override
    public boolean deletePair(String pairId) {
        return matchingPairs.remove(pairId) != null;
    }

    @Override
    public boolean deletePairsByQuestionId(String questionId) {
        List<String> toRemove = new ArrayList<>();
        for (MatchingPair pair : matchingPairs.values()) {
            if (questionId.equals(pair.getQuestionId())) {
                toRemove.add(pair.getPairId());
            }
        }
        for (String id : toRemove) {
            matchingPairs.remove(id);
        }
        return true;
    }

    // Alternative Answer DAO stubs
    @Override
    public List<AlternativeCompletion> getCompletionsByQuestionId(String questionId) {
        List<AlternativeCompletion> result = new ArrayList<>();
        for (AlternativeCompletion c : alternativeCompletions.values()) {
            if (questionId.equals(c.getQuestionId())) {
                result.add(c);
            }
        }
        Collections.sort(result, Comparator.comparingInt(AlternativeCompletion::getOrderIndex));
        return result;
    }

    @Override
    public boolean addCompletion(AlternativeCompletion completion) {
        if (failNextWrite) {
            failNextWrite = false;
            return false;
        }
        alternativeCompletions.put(completion.getAltId(), completion);
        return true;
    }

    @Override
    public boolean deleteCompletion(String altId) {
        return alternativeCompletions.remove(altId) != null;
    }

    @Override
    public boolean deleteCompletionsByQuestionId(String questionId) {
        List<String> toRemove = new ArrayList<>();
        for (AlternativeCompletion c : alternativeCompletions.values()) {
            if (questionId.equals(c.getQuestionId())) {
                toRemove.add(c.getAltId());
            }
        }
        for (String id : toRemove) {
            alternativeCompletions.remove(id);
        }
        return true;
    }

    @Override
    public List<AlternativeTranslation> getTranslationsByQuestionId(String questionId) {
        List<AlternativeTranslation> result = new ArrayList<>();
        for (AlternativeTranslation t : alternativeTranslations.values()) {
            if (questionId.equals(t.getQuestionId())) {
                result.add(t);
            }
        }
        Collections.sort(result, Comparator.comparingInt(AlternativeTranslation::getOrderIndex));
        return result;
    }

    @Override
    public boolean addTranslation(AlternativeTranslation translation) {
        if (failNextWrite) {
            failNextWrite = false;
            return false;
        }
        alternativeTranslations.put(translation.getAltId(), translation);
        return true;
    }

    @Override
    public boolean deleteTranslation(String altId) {
        return alternativeTranslations.remove(altId) != null;
    }

    @Override
    public boolean deleteTranslationsByQuestionId(String questionId) {
        List<String> toRemove = new ArrayList<>();
        for (AlternativeTranslation t : alternativeTranslations.values()) {
            if (questionId.equals(t.getQuestionId())) {
                toRemove.add(t.getAltId());
            }
        }
        for (String id : toRemove) {
            alternativeTranslations.remove(id);
        }
        return true;
    }

    // UC-09 Persian typing alternatives stub methods
    @Override
    public List<AlternativePersianTyping> getPersianTypingsByQuestionId(String questionId) {
        List<AlternativePersianTyping> result = new ArrayList<>();
        for (AlternativePersianTyping p : alternativePersianTypings.values()) {
            if (questionId.equals(p.getQuestionId())) {
                result.add(p);
            }
        }
        Collections.sort(result, Comparator.comparingInt(AlternativePersianTyping::getOrderIndex));
        return result;
    }

    @Override
    public boolean addPersianTyping(AlternativePersianTyping typing) {
        if (failNextWrite) {
            failNextWrite = false;
            return false;
        }
        alternativePersianTypings.put(typing.getAltId(), typing);
        return true;
    }

    @Override
    public boolean deletePersianTyping(String altId) {
        return alternativePersianTypings.remove(altId) != null;
    }

    @Override
    public boolean deletePersianTypingsByQuestionId(String questionId) {
        List<String> toRemove = new ArrayList<>();
        for (AlternativePersianTyping p : alternativePersianTypings.values()) {
            if (questionId.equals(p.getQuestionId())) {
                toRemove.add(p.getAltId());
            }
        }
        for (String id : toRemove) {
            alternativePersianTypings.remove(id);
        }
        return true;
    }

    // Exercise Config DAO stubs
    @Override
    public List<ExerciseType> getConfiguredTypes(String chapterId) {
        List<ExerciseType> list = exerciseConfigs.get(chapterId);
        if (list != null) {
            return new ArrayList<>(list);
        }
        return new ArrayList<>();
    }

    @Override
    public boolean saveConfiguredTypes(String chapterId, List<ExerciseType> types) {
        if (failNextWrite) {
            failNextWrite = false;
            return false;
        }
        if (types != null) {
            exerciseConfigs.put(chapterId, new ArrayList<>(types));
        } else {
            exerciseConfigs.put(chapterId, new ArrayList<>());
        }
        return true;
    }

    @Override
    public boolean deleteConfigByChapterId(String chapterId) {
        return exerciseConfigs.remove(chapterId) != null;
    }

    // UC-10: Learner Chapter Reading Access Stubs
    @Override
    public List<Chapter> getAvailableChapters() {
        return getAllChapters();
    }

    @Override
    public List<ChapterComponent> getOrderedChapterComponents(String chapterId) {
        return getComponentsByChapterId(chapterId);
    }

    @Override
    public List<GlossaryEntry> getChapterGlossary(String chapterId) {
        return getEntriesByChapterId(chapterId);
    }

    // UC-11: Exercise Attempt Question Loading Stubs
    @Override
    public List<Question> loadConfiguredQuestionsForAttempt(String chapterId) {
        List<ExerciseType> configuredTypes = getConfiguredTypes(chapterId);
        List<Question> configuredQuestions = new ArrayList<>();
        for (Question question : getQuestionsByChapterId(chapterId)) {
            if (configuredTypes.contains(question.getExerciseType())) {
                configuredQuestions.add(question);
            }
        }
        return configuredQuestions;
    }

    @Override
    public List<McqOption> loadMcqOptions(String questionId) {
        return getOptionsByQuestionId(questionId);
    }

    @Override
    public List<MatchingPair> loadMatchingPairs(String questionId) {
        return getPairsByQuestionId(questionId);
    }

    @Override
    public List<AlternativeCompletion> loadCompletionAlternatives(String questionId) {
        return getCompletionsByQuestionId(questionId);
    }

    @Override
    public List<AlternativeTranslation> loadTranslationAlternatives(String questionId) {
        return getTranslationsByQuestionId(questionId);
    }

    @Override
    public List<AlternativePersianTyping> loadPersianTypingAlternatives(String questionId) {
        return getPersianTypingsByQuestionId(questionId);
    }

    // UC-12: Exercise Result and Corrective Feedback Stubs
    private ExerciseResultDTO latestStubResult;

    @Override
    public void saveResultSummary(ExerciseResultDTO result) {
        this.latestStubResult = result;
    }

    @Override
    public ExerciseResultDTO getLatestResultByChapter(String chapterId) {
        return latestStubResult;
    }

    @Override
    public String getModelAnswerExplanation(String questionId) {
        return "";
    }
}
