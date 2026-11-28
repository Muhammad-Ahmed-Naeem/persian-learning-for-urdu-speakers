package com.persianlearning.dal.dao;

import java.util.List;

import com.persianlearning.dto.AlternativeCompletion;
import com.persianlearning.dto.AlternativePersianTyping;
import com.persianlearning.dto.AlternativeTranslation;
import com.persianlearning.dto.MatchingPair;
import com.persianlearning.dto.McqOption;
import com.persianlearning.dto.Question;

// UC-11 DAO interface: Exercise Attempt Question Loading
public interface IExerciseAttemptDAO {
    /**
     * Reads a chapter's questions for its enabled exercise types, in saved display order.
     * The business layer checks the type-specific content needed to start an attempt.
     */
    List<Question> loadConfiguredQuestionsForAttempt(String chapterId);
    List<McqOption> loadMcqOptions(String questionId);
    List<MatchingPair> loadMatchingPairs(String questionId);
    List<AlternativeCompletion> loadCompletionAlternatives(String questionId);
    List<AlternativeTranslation> loadTranslationAlternatives(String questionId);
    List<AlternativePersianTyping> loadPersianTypingAlternatives(String questionId);
}
