package com.persianlearning.dal.dao.mysql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.persianlearning.dal.dao.IAlternativeAnswerDAO;
import com.persianlearning.dal.dao.IQuestionDAO;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.AlternativeCompletion;
import com.persianlearning.dto.AlternativePersianTyping;
import com.persianlearning.dto.AlternativeTranslation;
import com.persianlearning.dto.SentenceCompletionQuestion;

// DAO for tables alternative_completion (UC-07) and alternative_translation (UC-08)
// Prototypes only - Member 3 and Member 4 will implement their respective methods
public class AlternativeAnswerMySQLDAO implements IAlternativeAnswerDAO {

    private final IQuestionDAO questionDAO;
    private final boolean strictReads;

    public AlternativeAnswerMySQLDAO() {
        this(new QuestionMySQLDAO());
    }

    AlternativeAnswerMySQLDAO(IQuestionDAO questionDAO) {
        this(questionDAO, false);
    }

    AlternativeAnswerMySQLDAO(IQuestionDAO questionDAO, boolean strictReads) {
        this.questionDAO = questionDAO;
        this.strictReads = strictReads;
    }

    // UC-07: Sentence completion alternatives (Member 3)

    @Override
    public List<AlternativeCompletion> getCompletionsByQuestionId(String questionId) {
        SentenceCompletionQuestion question = questionDAO.getSentenceCompletionById(questionId);
        if (question == null) {
            return Collections.emptyList();
        }
        return question.getAlternatives();
    }

    @Override
    public boolean addCompletion(AlternativeCompletion completion) {
        // TODO: Member 3 implement insert into alternative_completion table
        return false;
    }

    @Override
    public boolean deleteCompletion(String altId) {
        // TODO: Member 3 implement delete from alternative_completion by altId
        return false;
    }

    @Override
    public boolean deleteCompletionsByQuestionId(String questionId) {
        // TODO: Member 3 implement delete all alternatives for questionId
        return false;
    }

    // UC-08: Translation alternatives (Member 4)

    @Override
    public List<AlternativeTranslation> getTranslationsByQuestionId(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return Collections.emptyList();
        }
        String sql = "SELECT alt_id, question_id, alternative_text, order_index FROM alternative_translation WHERE question_id = ? ORDER BY order_index ASC";
        List<AlternativeTranslation> list = new ArrayList<>();
        try (Connection conn = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, questionId.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(new AlternativeTranslation(
                            rs.getString("alt_id"),
                            rs.getString("question_id"),
                            rs.getString("alternative_text"),
                            rs.getInt("order_index")
                    ));
                }
            }
        } catch (SQLException e) {
            if (strictReads) {
                throw new DataAccessException("Could not load the exercise's translation alternatives.", e);
            }
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public boolean addTranslation(AlternativeTranslation translation) {
        if (translation == null || translation.getAltId() == null || translation.getQuestionId() == null) {
            return false;
        }
        String sql = "INSERT INTO alternative_translation (alt_id, question_id, alternative_text, order_index) VALUES (?, ?, ?, ?)";
        try (Connection conn = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, translation.getAltId().trim());
            stmt.setString(2, translation.getQuestionId().trim());
            stmt.setString(3, translation.getAlternativeText() != null ? translation.getAlternativeText() : "");
            stmt.setInt(4, translation.getOrderIndex());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public boolean deleteTranslation(String altId) {
        if (altId == null || altId.trim().isEmpty()) {
            return false;
        }
        String sql = "DELETE FROM alternative_translation WHERE alt_id = ?";
        try (Connection conn = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, altId.trim());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public boolean deleteTranslationsByQuestionId(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return false;
        }
        String sql = "DELETE FROM alternative_translation WHERE question_id = ?";
        try (Connection conn = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, questionId.trim());
            stmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // UC-09: Persian typing alternatives
    @Override
    public List<AlternativePersianTyping> getPersianTypingsByQuestionId(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return Collections.emptyList();
        }
        List<AlternativePersianTyping> list = new ArrayList<>();
        String sql = "SELECT alt_id, question_id, alternative_text, order_index "
                   + "FROM alternative_persian_typing "
                   + "WHERE question_id = ? "
                   + "ORDER BY order_index ASC";
        try (Connection conn = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, questionId.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(new AlternativePersianTyping(
                            rs.getString("alt_id"),
                            rs.getString("question_id"),
                            rs.getString("alternative_text"),
                            rs.getInt("order_index")
                    ));
                }
            }
        } catch (SQLException e) {
            if (strictReads) {
                throw new DataAccessException("Could not load the exercise's Persian typing alternatives.", e);
            }
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public boolean addPersianTyping(AlternativePersianTyping typing) {
        if (typing == null || typing.getAltId() == null || typing.getQuestionId() == null) {
            return false;
        }
        String sql = "INSERT INTO alternative_persian_typing (alt_id, question_id, alternative_text, order_index) VALUES (?, ?, ?, ?)";
        try (Connection conn = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, typing.getAltId().trim());
            stmt.setString(2, typing.getQuestionId().trim());
            String altText = "";
            if (typing.getAlternativeText() != null) {
                altText = typing.getAlternativeText();
            }
            stmt.setString(3, altText);
            stmt.setInt(4, typing.getOrderIndex());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public boolean deletePersianTyping(String altId) {
        if (altId == null || altId.trim().isEmpty()) {
            return false;
        }
        String sql = "DELETE FROM alternative_persian_typing WHERE alt_id = ?";
        try (Connection conn = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, altId.trim());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public boolean deletePersianTypingsByQuestionId(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return false;
        }
        String sql = "DELETE FROM alternative_persian_typing WHERE question_id = ?";
        try (Connection conn = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, questionId.trim());
            stmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
