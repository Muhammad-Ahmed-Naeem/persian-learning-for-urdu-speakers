package com.persianlearning.dal.facade;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import com.persianlearning.dal.dao.IAlternativeAnswerDAO;
import com.persianlearning.dal.dao.IChapterComponentDAO;
import com.persianlearning.dal.dao.IChapterDAO;
import com.persianlearning.dal.dao.IExerciseConfigDAO;
import com.persianlearning.dal.dao.IGlossaryEntryDAO;
import com.persianlearning.dal.dao.IMatchingPairDAO;
import com.persianlearning.dal.dao.IMcqOptionDAO;
import com.persianlearning.dal.dao.IQuestionDAO;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.AlternativeCompletion;
import com.persianlearning.dto.AlternativeTranslation;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterComponent;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dal.dao.ILearnerChapterDAO;
import com.persianlearning.dal.dao.IExerciseAttemptDAO;
import com.persianlearning.dal.dao.IExerciseResultDAO;
import com.persianlearning.dto.AlternativePersianTyping;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.GlossaryEntry;
import com.persianlearning.dto.MatchingPair;
import com.persianlearning.dto.McqOption;
import com.persianlearning.dto.Question;
import com.persianlearning.dto.SentenceCompletionQuestion;

public class DALFacade implements IDALFacade {

    private IChapterDAO chapterDAO;
    private IChapterComponentDAO componentDAO;
    private IGlossaryEntryDAO glossaryDAO;

    private IQuestionDAO questionDAO;
    private IMcqOptionDAO mcqOptionDAO;
    private IMatchingPairDAO matchingPairDAO;
    private IAlternativeAnswerDAO alternativeAnswerDAO;
    private IExerciseConfigDAO exerciseConfigDAO;

    private ILearnerChapterDAO learnerChapterDAO;
    private IExerciseAttemptDAO exerciseAttemptDAO;
    private IExerciseResultDAO exerciseResultDAO;

    public DALFacade(IChapterDAO c, IChapterComponentDAO cc, IGlossaryEntryDAO g) {
        this.chapterDAO = c;
        this.componentDAO = cc;
        this.glossaryDAO = g;
    }

    public DALFacade(IChapterDAO c, IChapterComponentDAO cc, IGlossaryEntryDAO g,
                     IQuestionDAO q, IMcqOptionDAO mo, IMatchingPairDAO mp,
                     IAlternativeAnswerDAO aa, IExerciseConfigDAO ec) {
        this.chapterDAO = c;
        this.componentDAO = cc;
        this.glossaryDAO = g;
        this.questionDAO = q;
        this.mcqOptionDAO = mo;
        this.matchingPairDAO = mp;
        this.alternativeAnswerDAO = aa;
        this.exerciseConfigDAO = ec;
    }

    public DALFacade(IChapterDAO c, IChapterComponentDAO cc, IGlossaryEntryDAO g,
                     IQuestionDAO q, IMcqOptionDAO mo, IMatchingPairDAO mp,
                     IAlternativeAnswerDAO aa, IExerciseConfigDAO ec,
                     ILearnerChapterDAO lc, IExerciseAttemptDAO ea, IExerciseResultDAO er) {
        this(c, cc, g, q, mo, mp, aa, ec);
        this.learnerChapterDAO = lc;
        this.exerciseAttemptDAO = ea;
        this.exerciseResultDAO = er;
    }

    @Override
    public boolean addChapter(Chapter chapter) {
    	
        return chapterDAO.addChapter(chapter);
    }

    @Override
    public Chapter getChapterById(String id) {
    	
    	
        return chapterDAO.getChapterById(id);
    }

    @Override
    public List<Chapter> getAllChapters() {
    	
        return chapterDAO.getAllChapters();
    }

    @Override
    public boolean updateChapter(Chapter chapter) {
    	
        return chapterDAO.updateChapter(chapter);
    }

    @Override
    public boolean deleteChapter(String id) {
        return chapterDAO.deleteChapter(id);
    }

    @Override
    public boolean saveStructure(String chapterId, List<ChapterComponent> components) 
    {
        return componentDAO.saveStructure(chapterId, components);
    }

    @Override
    public List<ChapterComponent> getComponentsByChapterId(String chapterId) {
        return componentDAO.getComponentsByChapterId(chapterId);
    }

    @Override
    public ChapterComponent getComponentById(String id) 
    {
        return componentDAO.getComponentById(id);
    }

    @Override
    public boolean updateComponentContent(String id, String content) 
    {
    	
        return componentDAO.updateComponentContent(id, content);
    }

    @Override
    public boolean deleteComponent(String id) {
        return componentDAO.deleteComponent(id);
    }

    @Override
    public boolean deleteComponentsByChapterId(String chapterId) {
        return componentDAO.deleteComponentsByChapterId(chapterId);
    }

    @Override
    public boolean addEntry(GlossaryEntry entry) {
        return glossaryDAO.addEntry(entry);
    }

    @Override
    public List<GlossaryEntry> getEntriesByChapterId(String chapterId) {
        return glossaryDAO.getEntriesByChapterId(chapterId);
    }

    @Override
    public GlossaryEntry getEntryById(String id) {
        return glossaryDAO.getEntryById(id);
    }

    @Override
    public GlossaryEntry getEntryByPersianWord(String persian) {
        return glossaryDAO.getEntryByPersianWord(persian);
    }

    @Override
    public boolean updateEntry(GlossaryEntry entry) {
        return glossaryDAO.updateEntry(entry);
    }

    @Override
    public boolean deleteEntry(String id) {
    	
        return glossaryDAO.deleteEntry(id);
    }

    @Override
    public boolean deleteEntriesByChapterId(String chapterId) {
    	
        return glossaryDAO.deleteEntriesByChapterId(chapterId);
    }

    @Override
    public boolean deleteChapterCascade(String id) {
        if (questionDAO != null) questionDAO.deleteQuestionsByChapterId(id);
        if (exerciseConfigDAO != null) exerciseConfigDAO.deleteConfigByChapterId(id);
        glossaryDAO.deleteEntriesByChapterId(id);
        componentDAO.deleteComponentsByChapterId(id);
        return chapterDAO.deleteChapter(id);
    }

    @Override
    public boolean deleteQuestionCascade(String questionId) {
        if (mcqOptionDAO != null) mcqOptionDAO.deleteOptionsByQuestionId(questionId);
        if (matchingPairDAO != null) matchingPairDAO.deletePairsByQuestionId(questionId);
        if (alternativeAnswerDAO != null) {
            alternativeAnswerDAO.deleteCompletionsByQuestionId(questionId);
            alternativeAnswerDAO.deleteTranslationsByQuestionId(questionId);
            alternativeAnswerDAO.deletePersianTypingsByQuestionId(questionId);
        }
        return questionDAO != null && questionDAO.deleteQuestion(questionId);
    }

    // Question DAO methods
    @Override
    public List<Question> getQuestionsByChapterId(String chapterId) {
        if (questionDAO != null) {
            return questionDAO.getQuestionsByChapterId(chapterId);
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public List<Question> getQuestionsByChapterAndType(String chapterId, ExerciseType type) {
        if (questionDAO == null) {
            throw new DataAccessException("Question storage is unavailable.", null);
        }
        return questionDAO.getQuestionsByChapterAndType(chapterId, type);
    }

    @Override
    public Question getQuestionById(String questionId) {
        if (questionDAO != null) {
            return questionDAO.getQuestionById(questionId);
        } else {
            return null;
        }
    }

    @Override
    public boolean addQuestion(Question question) {
        if (questionDAO != null) {
            return questionDAO.addQuestion(question);
        } else {
            return false;
        }
    }

    @Override
    public boolean updateQuestion(Question question) {
        if (questionDAO != null) {
            return questionDAO.updateQuestion(question);
        } else {
            return false;
        }
    }

    @Override
    public boolean deleteQuestion(String questionId) {
        if (questionDAO != null) {
            return questionDAO.deleteQuestion(questionId);
        } else {
            return false;
        }
    }

    @Override
    public boolean deleteQuestionsByChapterId(String chapterId) {
        if (questionDAO != null) {
            return questionDAO.deleteQuestionsByChapterId(chapterId);
        } else {
            return false;
        }
    }

    @Override
    public boolean updateQuestionOrder(String questionId, int newOrder) {
        if (questionDAO != null) {
            return questionDAO.updateQuestionOrder(questionId, newOrder);
        } else {
            return false;
        }
    }

    @Override
    public SentenceCompletionQuestion getSentenceCompletionById(String questionId) {
        if (questionDAO == null) {
            return IDALFacade.super.getSentenceCompletionById(questionId);
        }
        return questionDAO.getSentenceCompletionById(questionId);
    }

    @Override
    public boolean saveSentenceCompletion(SentenceCompletionQuestion question, boolean creating) {
        if (questionDAO == null) {
            return IDALFacade.super.saveSentenceCompletion(question, creating);
        }
        return questionDAO.saveSentenceCompletion(question, creating);
    }

    @Override
    public boolean deleteSentenceCompletionQuestion(String questionId) {
        if (questionDAO == null) {
            return IDALFacade.super.deleteSentenceCompletionQuestion(questionId);
        }
        return questionDAO.deleteSentenceCompletionQuestion(questionId);
    }

    @Override
    public boolean moveSentenceCompletionQuestion(String chapterId, String questionId, int direction) {
        if (questionDAO == null) {
            return IDALFacade.super.moveSentenceCompletionQuestion(chapterId, questionId, direction);
        }
        return questionDAO.moveSentenceCompletionQuestion(chapterId, questionId, direction);
    }

    // MCQ Options DAO methods
    @Override
    public List<McqOption> getOptionsByQuestionId(String questionId) {
        if (mcqOptionDAO != null) {
            return mcqOptionDAO.getOptionsByQuestionId(questionId);
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public boolean addOption(McqOption option) {
        if (mcqOptionDAO != null) {
            return mcqOptionDAO.addOption(option);
        } else {
            return false;
        }
    }

    @Override
    public boolean updateOption(McqOption option) {
        if (mcqOptionDAO != null) {
            return mcqOptionDAO.updateOption(option);
        } else {
            return false;
        }
    }

    @Override
    public boolean deleteOption(String optionId) {
        if (mcqOptionDAO != null) {
            return mcqOptionDAO.deleteOption(optionId);
        } else {
            return false;
        }
    }

    @Override
    public boolean deleteOptionsByQuestionId(String questionId) {
        if (mcqOptionDAO != null) {
            return mcqOptionDAO.deleteOptionsByQuestionId(questionId);
        } else {
            return false;
        }
    }

    // Matching Pair DAO methods
    @Override
    public List<MatchingPair> getPairsByQuestionId(String questionId) {
        if (matchingPairDAO != null) {
            return matchingPairDAO.getPairsByQuestionId(questionId);
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public boolean addPair(MatchingPair pair) {
        if (matchingPairDAO != null) {
            return matchingPairDAO.addPair(pair);
        } else {
            return false;
        }
    }

    @Override
    public boolean updatePair(MatchingPair pair) {
        if (matchingPairDAO != null) {
            return matchingPairDAO.updatePair(pair);
        } else {
            return false;
        }
    }

    @Override
    public boolean deletePair(String pairId) {
        if (matchingPairDAO != null) {
            return matchingPairDAO.deletePair(pairId);
        } else {
            return false;
        }
    }

    @Override
    public boolean deletePairsByQuestionId(String questionId) {
        if (matchingPairDAO != null) {
            return matchingPairDAO.deletePairsByQuestionId(questionId);
        } else {
            return false;
        }
    }

    // Alternative Answer DAO methods
    @Override
    public List<AlternativeCompletion> getCompletionsByQuestionId(String questionId) {
        if (alternativeAnswerDAO != null) {
            return alternativeAnswerDAO.getCompletionsByQuestionId(questionId);
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public boolean addCompletion(AlternativeCompletion completion) {
        if (alternativeAnswerDAO != null) {
            return alternativeAnswerDAO.addCompletion(completion);
        } else {
            return false;
        }
    }

    @Override
    public boolean deleteCompletion(String altId) {
        if (alternativeAnswerDAO != null) {
            return alternativeAnswerDAO.deleteCompletion(altId);
        } else {
            return false;
        }
    }

    @Override
    public boolean deleteCompletionsByQuestionId(String questionId) {
        if (alternativeAnswerDAO != null) {
            return alternativeAnswerDAO.deleteCompletionsByQuestionId(questionId);
        } else {
            return false;
        }
    }

    @Override
    public List<AlternativeTranslation> getTranslationsByQuestionId(String questionId) {
        if (alternativeAnswerDAO != null) {
            return alternativeAnswerDAO.getTranslationsByQuestionId(questionId);
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public boolean addTranslation(AlternativeTranslation translation) {
        if (alternativeAnswerDAO != null) {
            return alternativeAnswerDAO.addTranslation(translation);
        } else {
            return false;
        }
    }

    @Override
    public boolean deleteTranslation(String altId) {
        if (alternativeAnswerDAO != null) {
            return alternativeAnswerDAO.deleteTranslation(altId);
        } else {
            return false;
        }
    }

    @Override
    public boolean deleteTranslationsByQuestionId(String questionId) {
        if (alternativeAnswerDAO != null) {
            return alternativeAnswerDAO.deleteTranslationsByQuestionId(questionId);
        } else {
            return false;
        }
    }

    // UC-09: Persian typing alternatives
    @Override
    public List<com.persianlearning.dto.AlternativePersianTyping> getPersianTypingsByQuestionId(String questionId) {
        if (alternativeAnswerDAO != null) {
            return alternativeAnswerDAO.getPersianTypingsByQuestionId(questionId);
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public boolean addPersianTyping(com.persianlearning.dto.AlternativePersianTyping typing) {
        if (alternativeAnswerDAO != null) {
            return alternativeAnswerDAO.addPersianTyping(typing);
        } else {
            return false;
        }
    }

    @Override
    public boolean deletePersianTyping(String altId) {
        if (alternativeAnswerDAO != null) {
            return alternativeAnswerDAO.deletePersianTyping(altId);
        } else {
            return false;
        }
    }

    @Override
    public boolean deletePersianTypingsByQuestionId(String questionId) {
        if (alternativeAnswerDAO != null) {
            return alternativeAnswerDAO.deletePersianTypingsByQuestionId(questionId);
        } else {
            return false;
        }
    }

    // Exercise Config DAO methods
    @Override
    public List<ExerciseType> getConfiguredTypes(String chapterId) {
        if (exerciseConfigDAO != null) {
            return exerciseConfigDAO.getConfiguredTypes(chapterId);
        } else {
            return Collections.emptyList();
        }
    }

    @Override
    public boolean saveConfiguredTypes(String chapterId, List<ExerciseType> types) {
        if (exerciseConfigDAO != null) {
            return exerciseConfigDAO.saveConfiguredTypes(chapterId, types);
        } else {
            return false;
        }
    }

    @Override
    public boolean deleteConfigByChapterId(String chapterId) {
        if (exerciseConfigDAO != null) {
            return exerciseConfigDAO.deleteConfigByChapterId(chapterId);
        } else {
            return false;
        }
    }

    // UC-10: Learner Chapter Reading Access
    @Override
    public List<Chapter> getAvailableChapters() {
        if (learnerChapterDAO != null) {
            return learnerChapterDAO.getAvailableChapters();
        }
        return getAllChapters();
    }

    @Override
    public List<ChapterComponent> getOrderedChapterComponents(String chapterId) {
        if (learnerChapterDAO != null) {
            return learnerChapterDAO.getOrderedChapterComponents(chapterId);
        }
        return getComponentsByChapterId(chapterId);
    }

    @Override
    public List<GlossaryEntry> getChapterGlossary(String chapterId) {
        if (learnerChapterDAO != null) {
            return learnerChapterDAO.getChapterGlossary(chapterId);
        }
        return getEntriesByChapterId(chapterId);
    }

    @Override
    public boolean hasConfiguredQuestions(String chapterId) {
        if (exerciseAttemptDAO == null && learnerChapterDAO != null) {
            return learnerChapterDAO.hasConfiguredQuestions(chapterId);
        }
        return IDALFacade.super.hasConfiguredQuestions(chapterId);
    }

    // UC-11: Exercise Attempt Question Loading
    @Override
    public List<Question> loadConfiguredQuestionsForAttempt(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return Collections.emptyList();
        }
        String id = chapterId.trim();
        if (exerciseAttemptDAO != null) {
            return exerciseAttemptDAO.loadConfiguredQuestionsForAttempt(id);
        }

        // Facades built with the older constructor still honor saved configuration.
        List<ExerciseType> configuredTypes = getConfiguredTypes(id);
        if (configuredTypes.isEmpty()) {
            return Collections.emptyList();
        }
        List<Question> configuredQuestions = new ArrayList<>();
        for (Question question : getQuestionsByChapterId(id)) {
            if (id.equals(question.getChapterId()) && configuredTypes.contains(question.getExerciseType())) {
                configuredQuestions.add(question);
            }
        }
        configuredQuestions.sort(Comparator.comparingInt(Question::getDisplayOrder));
        return configuredQuestions;
    }

    @Override
    public List<McqOption> loadMcqOptions(String questionId) {
        if (exerciseAttemptDAO != null) {
            return exerciseAttemptDAO.loadMcqOptions(questionId);
        }
        return getOptionsByQuestionId(questionId);
    }

    @Override
    public List<MatchingPair> loadMatchingPairs(String questionId) {
        if (exerciseAttemptDAO != null) {
            return exerciseAttemptDAO.loadMatchingPairs(questionId);
        }
        return getPairsByQuestionId(questionId);
    }

    @Override
    public List<com.persianlearning.dto.AlternativeCompletion> loadCompletionAlternatives(String questionId) {
        if (exerciseAttemptDAO != null) {
            return exerciseAttemptDAO.loadCompletionAlternatives(questionId);
        }
        return getCompletionsByQuestionId(questionId);
    }

    @Override
    public List<com.persianlearning.dto.AlternativeTranslation> loadTranslationAlternatives(String questionId) {
        if (exerciseAttemptDAO != null) {
            return exerciseAttemptDAO.loadTranslationAlternatives(questionId);
        }
        return getTranslationsByQuestionId(questionId);
    }

    @Override
    public List<AlternativePersianTyping> loadPersianTypingAlternatives(String questionId) {
        if (exerciseAttemptDAO != null) {
            return exerciseAttemptDAO.loadPersianTypingAlternatives(questionId);
        }
        return getPersianTypingsByQuestionId(questionId);
    }

    // UC-12: Exercise Result and Corrective Feedback Access
    @Override
    public void saveResultSummary(ExerciseResultDTO result) {
        if (exerciseResultDAO != null) {
            exerciseResultDAO.saveResultSummary(result);
        }
    }

    @Override
    public ExerciseResultDTO getLatestResultByChapter(String chapterId) {
        if (exerciseResultDAO != null) {
            return exerciseResultDAO.getLatestResultByChapter(chapterId);
        }
        return null;
    }

    @Override
    public String getModelAnswerExplanation(String questionId) {
        if (exerciseResultDAO != null) {
            return exerciseResultDAO.getModelAnswerExplanation(questionId);
        }
        return "";
    }
}
