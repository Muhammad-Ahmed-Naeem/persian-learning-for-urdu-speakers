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
import com.persianlearning.dal.exception.DataAccessException;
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
        this.mcqOptionDAO = new McqOptionMySQLDAO(true);
        this.matchingPairDAO = new MatchingPairMySQLDAO();
        this.alternativeAnswerDAO = new AlternativeAnswerMySQLDAO(questionDAO, true);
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
