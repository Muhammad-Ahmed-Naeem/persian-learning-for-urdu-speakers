package com.persianlearning.dal.dao.mysql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.persianlearning.dal.dao.IAlternativeAnswerDAO;
import com.persianlearning.dal.dao.IExerciseAttemptDAO;
import com.persianlearning.dal.dao.IMatchingPairDAO;
import com.persianlearning.dal.dao.IMcqOptionDAO;
import com.persianlearning.dal.dao.IQuestionDAO;
import com.persianlearning.dto.AlternativeCompletion;
import com.persianlearning.dto.AlternativePersianTyping;
import com.persianlearning.dto.AlternativeTranslation;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.MatchingPair;
import com.persianlearning.dto.McqOption;
import com.persianlearning.dto.Question;

// UC-11 DAO: Exercise Attempt Question Loading
public class ExerciseAttemptMySQLDAO implements IExerciseAttemptDAO {

    private final IQuestionDAO questionDAO;
    private final IMcqOptionDAO mcqOptionDAO;
    private final IMatchingPairDAO matchingPairDAO;
    private final IAlternativeAnswerDAO alternativeAnswerDAO;

    public ExerciseAttemptMySQLDAO() {
        this.questionDAO = new QuestionMySQLDAO();
        this.mcqOptionDAO = new McqOptionMySQLDAO();
        this.matchingPairDAO = new MatchingPairMySQLDAO();
        this.alternativeAnswerDAO = new AlternativeAnswerMySQLDAO();
    }

    public ExerciseAttemptMySQLDAO(IQuestionDAO questionDAO, IMcqOptionDAO mcqOptionDAO,
                                   IMatchingPairDAO matchingPairDAO, IAlternativeAnswerDAO alternativeAnswerDAO) {
        this.questionDAO = questionDAO;
        this.mcqOptionDAO = mcqOptionDAO;
        this.matchingPairDAO = matchingPairDAO;
        this.alternativeAnswerDAO = alternativeAnswerDAO;
    }

    @Override
    public List<Question> loadConfiguredQuestionsForAttempt(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return Collections.emptyList();
        }

        // chapter ke configured questions load karte hain sorted by display order
        String sql = "SELECT q.question_id, q.chapter_id, q.exercise_type, q.prompt, q.display_order, " +
                "q.incomplete_sentence, q.model_answer, q.source_text FROM question q " +
                "WHERE q.chapter_id = ? " +
                "ORDER BY q.display_order ASC";

        List<Question> list = new ArrayList<>();
        try (Connection conn = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, chapterId.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Question q = new Question();
                    q.setQuestionId(rs.getString("question_id"));
                    q.setChapterId(rs.getString("chapter_id"));
                    q.setExerciseType(ExerciseType.fromString(rs.getString("exercise_type")));
                    q.setPrompt(rs.getString("prompt"));
                    q.setDisplayOrder(rs.getInt("display_order"));
                    q.setIncompleteSentence(rs.getString("incomplete_sentence"));
                    q.setModelAnswer(rs.getString("model_answer"));
                    q.setSourceText(rs.getString("source_text"));
                    list.add(q);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<McqOption> loadMcqOptions(String questionId) {
        if (mcqOptionDAO != null) {
            return mcqOptionDAO.getOptionsByQuestionId(questionId);
        }
        return Collections.emptyList();
    }

    @Override
    public List<MatchingPair> loadMatchingPairs(String questionId) {
        if (matchingPairDAO != null) {
            return matchingPairDAO.getPairsByQuestionId(questionId);
        }
        return Collections.emptyList();
    }

    @Override
    public List<AlternativeCompletion> loadCompletionAlternatives(String questionId) {
        if (alternativeAnswerDAO != null) {
            return alternativeAnswerDAO.getCompletionsByQuestionId(questionId);
        }
        return Collections.emptyList();
    }

    @Override
    public List<AlternativeTranslation> loadTranslationAlternatives(String questionId) {
        if (alternativeAnswerDAO != null) {
            return alternativeAnswerDAO.getTranslationsByQuestionId(questionId);
        }
        return Collections.emptyList();
    }

    @Override
    public List<AlternativePersianTyping> loadPersianTypingAlternatives(String questionId) {
        if (alternativeAnswerDAO != null) {
            return alternativeAnswerDAO.getPersianTypingsByQuestionId(questionId);
        }
        return Collections.emptyList();
    }
}
