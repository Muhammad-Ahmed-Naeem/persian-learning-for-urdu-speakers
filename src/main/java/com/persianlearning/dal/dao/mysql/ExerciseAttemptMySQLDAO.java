package com.persianlearning.dal.dao.mysql;

import java.util.Collections;
import java.util.List;

import com.persianlearning.dal.dao.IExerciseAttemptDAO;
import com.persianlearning.dto.AlternativeCompletion;
import com.persianlearning.dto.AlternativePersianTyping;
import com.persianlearning.dto.AlternativeTranslation;
import com.persianlearning.dto.MatchingPair;
import com.persianlearning.dto.McqOption;
import com.persianlearning.dto.Question;

// UC-11 DAO: Exercise Attempt Question Loading
public class ExerciseAttemptMySQLDAO implements IExerciseAttemptDAO {

    @Override
    public List<Question> loadConfiguredQuestionsForAttempt(String chapterId) {
        // TODO: UC-11 implement SQL join between chapter exercise config and question
        return Collections.emptyList();
    }

    @Override
    public List<McqOption> loadMcqOptions(String questionId) {
        // TODO: UC-11 implement SQL query to load options for MCQ evaluation
        return Collections.emptyList();
    }

    @Override
    public List<MatchingPair> loadMatchingPairs(String questionId) {
        // TODO: UC-11 implement SQL query to load pairs for matching evaluation
        return Collections.emptyList();
    }

    @Override
    public List<AlternativeCompletion> loadCompletionAlternatives(String questionId) {
        // TODO: UC-11 implement SQL query to load accepted completions
        return Collections.emptyList();
    }

    @Override
    public List<AlternativeTranslation> loadTranslationAlternatives(String questionId) {
        // TODO: UC-11 implement SQL query to load accepted translations
        return Collections.emptyList();
    }

    @Override
    public List<AlternativePersianTyping> loadPersianTypingAlternatives(String questionId) {
        // TODO: UC-11 implement SQL query to load accepted Persian typings
        return Collections.emptyList();
    }
}
