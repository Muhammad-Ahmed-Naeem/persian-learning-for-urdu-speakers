package com.persianlearning.dal.dao.mysql;

import com.persianlearning.dal.dao.IQuestionDAO;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dal.exception.DuplicateAlternativeCompletionException;
import com.persianlearning.model.AlternativeCompletion;
import com.persianlearning.model.ExerciseType;
import com.persianlearning.model.Question;
import com.persianlearning.model.SentenceCompletionQuestion;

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
        } catch (SQLException failure) {
            throw new DataAccessException("Could not load the chapter's questions.", failure);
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
    public SentenceCompletionQuestion getSentenceCompletionById(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return null;
        }

        // Sawal aur us ke jawabat aik query mein parho.
        String sql = "SELECT q.question_id, q.chapter_id, q.prompt, q.display_order, "
                + "q.incomplete_sentence, q.model_answer, a.alt_id, a.alternative_text, a.order_index "
                + "FROM question q LEFT JOIN alternative_completion a ON a.question_id = q.question_id "
                + "WHERE q.question_id = ? AND q.exercise_type = ? ORDER BY a.order_index";

        try (Connection connection = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, questionId.trim());
            stmt.setString(2, ExerciseType.SENTENCE_COMPLETION.name());
            try (ResultSet rows = stmt.executeQuery()) {
                if (!rows.next()) {
                    return null;
                }

                String savedQuestionId = rows.getString("question_id");
                SentenceCompletionQuestion question = new SentenceCompletionQuestion(savedQuestionId,
                        rows.getString("chapter_id"), rows.getString("prompt"), rows.getInt("display_order"),
                        rows.getString("incomplete_sentence"), rows.getString("model_answer"));
                do {
                    String alternativeId = rows.getString("alt_id");
                    if (alternativeId != null) {
                        question.getAlternatives().add(new AlternativeCompletion(alternativeId, savedQuestionId,
                                rows.getString("alternative_text"), rows.getInt("order_index")));
                    }
                } while (rows.next());

                return question;
            }
        } catch (SQLException failure) {
            throw new DataAccessException("Could not load the sentence-completion question.", failure);
        }
    }

    @Override
    public boolean addQuestion(Question question) {
        if (question == null) return false;

        try (Connection conn = MySQLConnectionFactory.getConnection()) {
            return insertQuestion(conn, question, question.getDisplayOrder());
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
    public boolean deleteSentenceCompletionQuestion(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return false;
        }

        // Sawal delete ho to foreign key us ke alternatives bhi hata deti hai.
        String sql = "DELETE FROM question WHERE question_id = ? AND exercise_type = ?";
        try (Connection connection = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, questionId.trim());
            stmt.setString(2, ExerciseType.SENTENCE_COMPLETION.name());
            return stmt.executeUpdate() == 1;
        } catch (SQLException failure) {
            throw new DataAccessException("Could not delete the sentence-completion question.", failure);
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

    @Override
    public boolean moveSentenceCompletionQuestion(String chapterId, String questionId, int direction) {
        if (chapterId == null || chapterId.trim().isEmpty()
                || questionId == null || questionId.trim().isEmpty()
                || (direction != -1 && direction != 1)) {
            return false;
        }

        try (Connection connection = MySQLConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try {
                if (!swapSentenceCompletionOrder(connection, chapterId.trim(), questionId.trim(), direction)) {
                    connection.rollback();
                    return false;
                }
                connection.commit();
                return true;
            } catch (SQLException | RuntimeException failure) {
                rollback(connection, failure);
                throw failure;
            }
        } catch (SQLException failure) {
            throw new DataAccessException("Could not change the sentence-completion question order.", failure);
        }
    }

    private boolean swapSentenceCompletionOrder(Connection connection, String chapterId,
                                                String questionId, int direction) throws SQLException {
        // Chapter lock se save aur reorder aik saath order nahi badlein ge.
        String lockChapter = "SELECT chapter_id FROM chapter WHERE chapter_id = ? FOR UPDATE";
        try (PreparedStatement stmt = connection.prepareStatement(lockChapter)) {
            stmt.setString(1, chapterId);
            try (ResultSet rows = stmt.executeQuery()) {
                if (!rows.next()) {
                    return false;
                }
            }
        }

        String readOrder = "SELECT question_id, exercise_type, display_order FROM question "
                + "WHERE chapter_id = ? ORDER BY display_order FOR UPDATE";
        List<QuestionPosition> positions = new ArrayList<>();
        int selectedIndex = -1;
        int sparePosition = 0;
        try (PreparedStatement stmt = connection.prepareStatement(readOrder)) {
            stmt.setString(1, chapterId);
            try (ResultSet rows = stmt.executeQuery()) {
                while (rows.next()) {
                    int position = rows.getInt("display_order");
                    if (position == sparePosition) {
                        sparePosition++;
                    }
                    if (ExerciseType.SENTENCE_COMPLETION.name().equals(rows.getString("exercise_type"))) {
                        String id = rows.getString("question_id");
                        if (questionId.equals(id)) {
                            selectedIndex = positions.size();
                        }
                        positions.add(new QuestionPosition(id, position));
                    }
                }
            }
        }

        int adjacentIndex = selectedIndex + direction;
        if (selectedIndex < 0 || adjacentIndex < 0 || adjacentIndex >= positions.size()) {
            return false;
        }

        QuestionPosition selected = positions.get(selectedIndex);
        QuestionPosition adjacent = positions.get(adjacentIndex);
        String update = "UPDATE question SET display_order = ? WHERE question_id = ?";

        // Pehle aik khaali position istemal karo taake unique order na tootay.
        try (PreparedStatement stmt = connection.prepareStatement(update)) {
            writeOrder(stmt, selected.questionId, sparePosition);
            writeOrder(stmt, adjacent.questionId, selected.position);
            writeOrder(stmt, selected.questionId, adjacent.position);
        }
        return true;
    }

    private void writeOrder(PreparedStatement stmt, String questionId, int position) throws SQLException {
        stmt.setInt(1, position);
        stmt.setString(2, questionId);
        if (stmt.executeUpdate() != 1) {
            throw new SQLException("Question order could not be updated.");
        }
    }

    private static final class QuestionPosition {
        private final String questionId;
        private final int position;

        private QuestionPosition(String questionId, int position) {
            this.questionId = questionId;
            this.position = position;
        }
    }

    @Override
    public boolean saveSentenceCompletion(SentenceCompletionQuestion question, boolean creating) {
        if (question.getExerciseType() != ExerciseType.SENTENCE_COMPLETION) {
            throw new IllegalArgumentException("Expected a sentence-completion question.");
        }

        try (Connection connection = MySQLConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try {
                // Sawal aur us ke jawabat aik hi transaction mein save karo.
                if (!writeSentenceQuestion(connection, question, creating)) {
                    connection.rollback();
                    return false;
                }
                replaceCompletions(connection, question);
                connection.commit();
                return true;
            } catch (SQLException | RuntimeException failure) {
                rollback(connection, failure);
                throw failure;
            }
        } catch (DuplicateAlternativeCompletionException duplicate) {
            if (duplicate.getSuppressed().length != 0) {
                throw new DataAccessException("Unable to save the sentence-completion question.", duplicate);
            }
            throw duplicate;
        } catch (SQLException failure) {
            throw new DataAccessException("Unable to save the sentence-completion question.", failure);
        }
    }

    private boolean writeSentenceQuestion(Connection connection, SentenceCompletionQuestion question,
                                          boolean creating) throws SQLException {
        if (creating) {
            // Agla order nikalne se pehle chapter aur us ki setting lock karo.
            String lockChapter = "SELECT c.chapter_id FROM chapter c "
                    + "JOIN chapter_exercise_config cfg ON cfg.chapter_id = c.chapter_id "
                    + "WHERE c.chapter_id = ? AND cfg.exercise_type = ? FOR UPDATE";
            if (!lockSentenceRecord(connection, lockChapter, question.getChapterId())) {
                return false;
            }

            String nextOrder = "SELECT COALESCE(MAX(display_order), 0) + 1 FROM question WHERE chapter_id = ?";
            int order;
            try (PreparedStatement stmt = connection.prepareStatement(nextOrder)) {
                stmt.setString(1, question.getChapterId());
                try (ResultSet rows = stmt.executeQuery()) {
                    rows.next();
                    order = rows.getInt(1);
                }
            }
            return insertQuestion(connection, question, order);
        }

        String lockQuestion = "SELECT question_id FROM question WHERE question_id = ? AND exercise_type = ? FOR UPDATE";
        if (!lockSentenceRecord(connection, lockQuestion, question.getQuestionId())) {
            return false;
        }

        String update = "UPDATE question SET prompt = ?, incomplete_sentence = ?, model_answer = ? "
                + "WHERE question_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(update)) {
            stmt.setString(1, question.getPrompt());
            stmt.setString(2, question.getIncompleteSentence());
            stmt.setString(3, question.getModelAnswer());
            stmt.setString(4, question.getQuestionId());
            stmt.executeUpdate();
            return true;
        }
    }

    private boolean lockSentenceRecord(Connection connection, String sql, String id) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, id);
            stmt.setString(2, ExerciseType.SENTENCE_COMPLETION.name());
            try (ResultSet rows = stmt.executeQuery()) {
                return rows.next();
            }
        }
    }

    private boolean insertQuestion(Connection connection, Question question, int order) throws SQLException {
        String sql = "INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, "
                + "incomplete_sentence, model_answer, source_text) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, question.getQuestionId());
            stmt.setString(2, question.getChapterId());
            stmt.setString(3, question.getExerciseType().name());
            stmt.setString(4, question.getPrompt());
            stmt.setInt(5, order);
            stmt.setString(6, question.getIncompleteSentence());
            stmt.setString(7, question.getModelAnswer());
            stmt.setString(8, question.getSourceText());
            return stmt.executeUpdate() > 0;
        }
    }

    private void replaceCompletions(Connection connection, SentenceCompletionQuestion question)
            throws SQLException {
        String delete = "DELETE FROM alternative_completion WHERE question_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(delete)) {
            stmt.setString(1, question.getQuestionId());
            stmt.executeUpdate();
        }

        String insert = "INSERT INTO alternative_completion "
                + "(alt_id, question_id, alternative_text, order_index) VALUES (?, ?, ?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(insert)) {
            for (AlternativeCompletion alternative : question.getAlternatives()) {
                stmt.setString(1, alternative.getAltId());
                stmt.setString(2, question.getQuestionId());
                stmt.setString(3, alternative.getAlternativeText());
                stmt.setInt(4, alternative.getOrderIndex());
                stmt.addBatch();
            }
            try {
                stmt.executeBatch();
            } catch (SQLException failure) {
                if (isDuplicateAlternativeText(failure)) {
                    throw new DuplicateAlternativeCompletionException(failure);
                }
                throw failure;
            }
        }

        if (!question.getAlternatives().isEmpty()) {
            checkAlternativeAgainstModelCompletion(connection, question);
        }
    }

    private boolean isDuplicateAlternativeText(SQLException failure) {
        for (SQLException error = failure; error != null; error = error.getNextException()) {
            String message = error.getMessage();
            if (error.getErrorCode() == 1062 && message != null
                    && (message.endsWith("'uq_alt_completion_text'")
                    || message.endsWith(".uq_alt_completion_text'"))) {
                return true;
            }
        }
        return false;
    }

    private void checkAlternativeAgainstModelCompletion(Connection connection, SentenceCompletionQuestion question)
            throws SQLException {
        // Model aur alternatives ka muqabla column ke apne collation se karo.
        String sql = "SELECT 1 FROM alternative_completion WHERE question_id = ? AND alternative_text = ? LIMIT 1";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, question.getQuestionId());
            stmt.setString(2, question.getModelCompletion());
            try (ResultSet rows = stmt.executeQuery()) {
                if (rows.next()) {
                    throw new DuplicateAlternativeCompletionException(null);
                }
            }
        }
    }

    private void rollback(Connection connection, Throwable failure) {
        try {
            connection.rollback();
        } catch (SQLException rollbackFailure) {
            failure.addSuppressed(rollbackFailure);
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
