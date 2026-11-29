package com.persianlearning.dal.dao.mysql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.persianlearning.dal.dao.IExerciseAttemptDAO;
import com.persianlearning.dal.exception.DataAccessException;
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
        return readConfiguredQuestions(chapterId);
    }

    static List<Question> readConfiguredQuestions(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return Collections.emptyList();
        }

        String sql = "SELECT q.question_id, q.chapter_id, q.exercise_type, q.prompt, q.display_order, "
                + "q.incomplete_sentence, q.model_answer, q.source_text "
                + "FROM question q JOIN chapter_exercise_config cfg "
                + "ON q.chapter_id = cfg.chapter_id AND q.exercise_type = cfg.exercise_type "
                + "WHERE q.chapter_id = ? ORDER BY q.display_order ASC";
        List<Question> questions = new ArrayList<>();
        try (Connection connection = MySQLConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, chapterId.trim());
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    questions.add(QuestionMySQLDAO.mapRow(rows));
                }
            }
        } catch (SQLException failure) {
            throw new DataAccessException("Could not load configured exercise questions.", failure);
        }
        return questions;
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
