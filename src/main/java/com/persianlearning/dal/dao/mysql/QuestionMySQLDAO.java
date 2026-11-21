package com.persianlearning.dal.dao.mysql;

import com.persianlearning.dal.dao.IQuestionDAO;
import com.persianlearning.model.ExerciseType;
import com.persianlearning.model.Question;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Common DAO for question table shared across all exercise types
public class QuestionMySQLDAO implements IQuestionDAO {

    @Override
    public List<Question> getQuestionsByChapterId(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return Collections.emptyList();
        }

        String sql = "SELECT question_id, chapter_id, exercise_type, prompt, display_order, " +
                "incomplete_sentence, model_answer, source_text FROM question " +
                "WHERE chapter_id = ? ORDER BY display_order ASC";

        List<Question> list = new ArrayList<>();
        try (Connection conn = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, chapterId.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<Question> getQuestionsByChapterAndType(String chapterId, ExerciseType type) {
        if (chapterId == null || type == null) {
            return Collections.emptyList();
        }

        String sql = "SELECT question_id, chapter_id, exercise_type, prompt, display_order, " +
                "incomplete_sentence, model_answer, source_text FROM question " +
                "WHERE chapter_id = ? AND exercise_type = ? ORDER BY display_order ASC";

        List<Question> list = new ArrayList<>();
        try (Connection conn = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, chapterId.trim());
            stmt.setString(2, type.name());
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public Question getQuestionById(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return null;
        }

        String sql = "SELECT question_id, chapter_id, exercise_type, prompt, display_order, " +
                "incomplete_sentence, model_answer, source_text FROM question WHERE question_id = ?";

        try (Connection conn = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, questionId.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public boolean addQuestion(Question question) {
        if (question == null) return false;

        String sql = "INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, " +
                "incomplete_sentence, model_answer, source_text) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, question.getQuestionId());
            stmt.setString(2, question.getChapterId());
            stmt.setString(3, question.getExerciseType().name());
            stmt.setString(4, question.getPrompt());
            stmt.setInt(5, question.getDisplayOrder());
            stmt.setString(6, question.getIncompleteSentence());
            stmt.setString(7, question.getModelAnswer());
            stmt.setString(8, question.getSourceText());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public boolean updateQuestion(Question question) {
        if (question == null) return false;

        String sql = "UPDATE question SET prompt = ?, incomplete_sentence = ?, model_answer = ?, " +
                "source_text = ?, display_order = ? WHERE question_id = ?";

        try (Connection conn = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, question.getPrompt());
            stmt.setString(2, question.getIncompleteSentence());
            stmt.setString(3, question.getModelAnswer());
            stmt.setString(4, question.getSourceText());
            stmt.setInt(5, question.getDisplayOrder());
            stmt.setString(6, question.getQuestionId());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public boolean deleteQuestion(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return false;
        }

        String sql = "DELETE FROM question WHERE question_id = ?";
        try (Connection conn = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, questionId.trim());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public boolean deleteQuestionsByChapterId(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return false;
        }

        String sql = "DELETE FROM question WHERE chapter_id = ?";
        try (Connection conn = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, chapterId.trim());
            stmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public boolean updateQuestionOrder(String questionId, int newOrder) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return false;
        }

        String sql = "UPDATE question SET display_order = ? WHERE question_id = ?";
        try (Connection conn = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, newOrder);
            stmt.setString(2, questionId.trim());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private Question mapRow(ResultSet rs) throws SQLException {
        String id = rs.getString("question_id");
        String chapterId = rs.getString("chapter_id");
        ExerciseType type = ExerciseType.valueOf(rs.getString("exercise_type"));
        String prompt = rs.getString("prompt");
        int order = rs.getInt("display_order");

        Question q = new Question(id, chapterId, type, prompt, order);
        q.setIncompleteSentence(rs.getString("incomplete_sentence"));
        q.setModelAnswer(rs.getString("model_answer"));
        q.setSourceText(rs.getString("source_text"));
        return q;
    }
}
