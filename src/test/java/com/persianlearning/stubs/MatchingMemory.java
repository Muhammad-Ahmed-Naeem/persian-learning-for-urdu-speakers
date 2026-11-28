package com.persianlearning.stubs;

import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.AlternativeCompletion;
import com.persianlearning.dto.AlternativeTranslation;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterComponent;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.GlossaryEntry;
import com.persianlearning.dto.MatchingPair;
import com.persianlearning.dto.McqOption;
import com.persianlearning.dto.Question;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MatchingMemory implements IDALFacade {

    private final Map<String, Chapter> chapters = new LinkedHashMap<String, Chapter>();
    private final Map<String, GlossaryEntry> glossary = new LinkedHashMap<String, GlossaryEntry>();
    private final Map<String, Question> questions = new LinkedHashMap<String, Question>();
    private final Map<String, MatchingPair> pairs = new LinkedHashMap<String, MatchingPair>();
    private boolean failNextPair;

    public void failNextPair() {
        this.failNextPair = true;
    }

    public int glossaryCount() {
        return glossary.size();
    }

    @Override
    public boolean addChapter(Chapter chapter) {
        chapters.put(chapter.getChapterId(), chapter);
        return true;
    }

    @Override
    public Chapter getChapterById(String id) {
        return chapters.get(id);
    }

    @Override
    public List<Chapter> getAllChapters() {
        return new ArrayList<Chapter>(chapters.values());
    }

    @Override
    public boolean updateChapter(Chapter chapter) {
        return false;
    }

    @Override
    public boolean deleteChapter(String id) {
        return chapters.remove(id) != null;
    }

    @Override
    public boolean saveStructure(String chapterId, List<ChapterComponent> components) {
        return false;
    }

    @Override
    public List<ChapterComponent> getComponentsByChapterId(String chapterId) {
        return Collections.emptyList();
    }

    @Override
    public ChapterComponent getComponentById(String id) {
        return null;
    }

    @Override
    public boolean updateComponentContent(String id, String content) {
        return false;
    }

    @Override
    public boolean deleteComponent(String id) {
        return false;
    }

    @Override
    public boolean deleteComponentsByChapterId(String chapterId) {
        return false;
    }

    @Override
    public boolean addEntry(GlossaryEntry entry) {
        glossary.put(entry.getEntryId(), entry);
        return true;
    }

    @Override
    public List<GlossaryEntry> getEntriesByChapterId(String chapterId) {
        List<GlossaryEntry> found = new ArrayList<GlossaryEntry>();
        for (GlossaryEntry entry : glossary.values()) {
            if (chapterId.equals(entry.getChapterId())) {
                found.add(entry);
            }
        }
        return found;
    }

    @Override
    public GlossaryEntry getEntryById(String id) {
        return glossary.get(id);
    }

    @Override
    public GlossaryEntry getEntryByPersianWord(String persian) {
        return null;
    }

    @Override
    public boolean updateEntry(GlossaryEntry entry) {
        return false;
    }

    @Override
    public boolean deleteEntry(String id) {
        return false;
    }

    @Override
    public boolean deleteEntriesByChapterId(String chapterId) {
        return false;
    }

    @Override
    public List<Question> getQuestionsByChapterId(String chapterId) {
        List<Question> found = new ArrayList<Question>();
        for (Question question : questions.values()) {
            if (chapterId.equals(question.getChapterId())) {
                found.add(question);
            }
        }
        return found;
    }

    @Override
    public List<Question> getQuestionsByChapterAndType(String chapterId, ExerciseType type) {
        List<Question> found = getQuestionsByChapterId(chapterId);
        List<Question> typed = new ArrayList<Question>();
        for (int i = 0; i < found.size(); i++) {
            if (found.get(i).getExerciseType() == type) {
                typed.add(found.get(i));
            }
        }
        for (int i = 0; i < typed.size(); i++) {
            for (int j = i + 1; j < typed.size(); j++) {
                if (typed.get(j).getDisplayOrder() < typed.get(i).getDisplayOrder()) {
                    Question swap = typed.get(i);
                    typed.set(i, typed.get(j));
                    typed.set(j, swap);
                }
            }
        }
        return typed;
    }

    @Override
    public Question getQuestionById(String questionId) {
        return questions.get(questionId);
    }

    @Override
    public boolean addQuestion(Question question) {
        questions.put(question.getQuestionId(), question);
        return true;
    }

    @Override
    public boolean updateQuestion(Question question) {
        if (!questions.containsKey(question.getQuestionId())) {
            return false;
        }
        questions.put(question.getQuestionId(), question);
        return true;
    }

    @Override
    public boolean deleteQuestion(String questionId) {
        return questions.remove(questionId) != null;
    }

    @Override
    public boolean deleteQuestionsByChapterId(String chapterId) {
        return false;
    }

    @Override
    public boolean updateQuestionOrder(String questionId, int newOrder) {
        Question question = questions.get(questionId);
        if (question == null) {
            return false;
        }
        question.setDisplayOrder(newOrder);
        return true;
    }

    @Override
    public List<McqOption> getOptionsByQuestionId(String questionId) {
        return Collections.emptyList();
    }

    @Override
    public boolean addOption(McqOption option) {
        return false;
    }

    @Override
    public boolean updateOption(McqOption option) {
        return false;
    }

    @Override
    public boolean deleteOption(String optionId) {
        return false;
    }

    @Override
    public boolean deleteOptionsByQuestionId(String questionId) {
        return true;
    }

    @Override
    public List<MatchingPair> getPairsByQuestionId(String questionId) {
        List<MatchingPair> found = new ArrayList<MatchingPair>();
        for (MatchingPair pair : pairs.values()) {
            if (questionId.equals(pair.getQuestionId())) {
                found.add(pair);
            }
        }
        for (int i = 0; i < found.size(); i++) {
            for (int j = i + 1; j < found.size(); j++) {
                if (found.get(j).getOrderIndex() < found.get(i).getOrderIndex()) {
                    MatchingPair swap = found.get(i);
                    found.set(i, found.get(j));
                    found.set(j, swap);
                }
            }
        }
        return found;
    }

    @Override
    public boolean addPair(MatchingPair pair) {
        if (failNextPair) {
            failNextPair = false;
            return false;
        }
        pairs.put(pair.getPairId(), pair);
        return true;
    }

    @Override
    public boolean updatePair(MatchingPair pair) {
        return false;
    }

    @Override
    public boolean deletePair(String pairId) {
        return pairs.remove(pairId) != null;
    }

    @Override
    public boolean deletePairsByQuestionId(String questionId) {
        List<String> ids = new ArrayList<String>();
        for (MatchingPair pair : pairs.values()) {
            if (questionId.equals(pair.getQuestionId())) {
                ids.add(pair.getPairId());
            }
        }
        for (int i = 0; i < ids.size(); i++) {
            pairs.remove(ids.get(i));
        }
        return true;
    }

    @Override
    public List<AlternativeCompletion> getCompletionsByQuestionId(String questionId) {
        return Collections.emptyList();
    }

    @Override
    public boolean addCompletion(AlternativeCompletion completion) {
        return false;
    }

    @Override
    public boolean deleteCompletion(String altId) {
        return false;
    }

    @Override
    public boolean deleteCompletionsByQuestionId(String questionId) {
        return true;
    }

    @Override
    public List<AlternativeTranslation> getTranslationsByQuestionId(String questionId) {
        return Collections.emptyList();
    }

    @Override
    public boolean addTranslation(AlternativeTranslation translation) {
        return false;
    }

    @Override
    public boolean deleteTranslation(String altId) {
        return false;
    }

    @Override
    public boolean deleteTranslationsByQuestionId(String questionId) {
        return true;
    }

    @Override
    public List<com.persianlearning.dto.AlternativePersianTyping> getPersianTypingsByQuestionId(String questionId) {
        return Collections.emptyList();
    }

    @Override
    public boolean addPersianTyping(com.persianlearning.dto.AlternativePersianTyping typing) {
        return false;
    }

    @Override
    public boolean deletePersianTyping(String altId) {
        return false;
    }

    @Override
    public boolean deletePersianTypingsByQuestionId(String questionId) {
        return true;
    }

    @Override
    public List<ExerciseType> getConfiguredTypes(String chapterId) {
        return Collections.emptyList();
    }

    @Override
    public boolean saveConfiguredTypes(String chapterId, List<ExerciseType> types) {
        return false;
    }

    @Override
    public boolean deleteConfigByChapterId(String chapterId) {
        return false;
    }

    @Override
    public boolean deleteChapterCascade(String id) {
        return deleteChapter(id);
    }

    @Override
    public boolean deleteQuestionCascade(String questionId) {
        deletePairsByQuestionId(questionId);
        return deleteQuestion(questionId);
    }

    // UC-10 stubs
    @Override
    public List<Chapter> getAvailableChapters() {
        return getAllChapters();
    }

    @Override
    public List<ChapterComponent> getOrderedChapterComponents(String chapterId) {
        return Collections.emptyList();
    }

    @Override
    public List<GlossaryEntry> getChapterGlossary(String chapterId) {
        return Collections.emptyList();
    }

    @Override
    public boolean hasConfiguredQuestions(String chapterId) {
        return false;
    }

    // UC-11 stubs
    @Override
    public List<Question> loadConfiguredQuestionsForAttempt(String chapterId) {
        return Collections.emptyList();
    }

    @Override
    public List<McqOption> loadMcqOptions(String questionId) {
        return Collections.emptyList();
    }

    @Override
    public List<MatchingPair> loadMatchingPairs(String questionId) {
        return getPairsByQuestionId(questionId);
    }

    @Override
    public List<AlternativeCompletion> loadCompletionAlternatives(String questionId) {
        return Collections.emptyList();
    }

    @Override
    public List<AlternativeTranslation> loadTranslationAlternatives(String questionId) {
        return Collections.emptyList();
    }

    @Override
    public List<com.persianlearning.dto.AlternativePersianTyping> loadPersianTypingAlternatives(String questionId) {
        return Collections.emptyList();
    }

    // UC-12 stubs
    @Override
    public void saveResultSummary(com.persianlearning.dto.ExerciseResultDTO result) {
    }

    @Override
    public com.persianlearning.dto.ExerciseResultDTO getLatestResultByChapter(String chapterId) {
        return null;
    }

    @Override
    public String getModelAnswerExplanation(String questionId) {
        return "";
    }
}
