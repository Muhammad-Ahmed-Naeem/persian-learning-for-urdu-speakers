package com.persianlearning.dal.dao.mysql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.persianlearning.dal.dao.IMcqOptionDAO;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.McqOption;

// Dao for handling mcq_option table in MySQL

public class McqOptionMySQLDAO implements IMcqOptionDAO {

    private final boolean strictReads;

    public McqOptionMySQLDAO() {
        this(false);
    }

    McqOptionMySQLDAO(boolean strictReads) {
        this.strictReads = strictReads;
    }

    @Override
    public List<McqOption> getOptionsByQuestionId(String questionId) {
        List<McqOption> options = new ArrayList<>();
        if (questionId == null || questionId.trim().isEmpty()) {
            return options;
        }

        // fetch all options for this question sorted by their order index
        String sql = "SELECT option_id, question_id, option_text, is_correct, order_index "
                + "FROM mcq_option WHERE question_id = ? ORDER BY order_index ASC";

        try (Connection conn = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, questionId.trim());

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    String optId = rs.getString("option_id");
                    String qId = rs.getString("question_id");
                    String text = rs.getString("option_text");
                    boolean isCorrect = rs.getBoolean("is_correct");
                    int orderIndex = rs.getInt("order_index");

                    McqOption opt = new McqOption(optId, qId, text, isCorrect, orderIndex);
                    options.add(opt);
                }
            }
        } catch (SQLException e) {
            if (strictReads) {
                throw new DataAccessException("Could not load the exercise's multiple-choice options.", e);
            }
            System.err.println("Error loading MCQ options for question " + questionId + ": " + e.getMessage());
            e.printStackTrace();
        }

        return options;
    }

    @Override
    public boolean addOption(McqOption option) {
        if (option == null) {
            return false;
        }
        if (option.getQuestionId() == null || option.getQuestionId().trim().isEmpty()) {
        	
            return false;
        }
        if (option.getOptionText() == null) {
        	
            return false;
        }

        // generate an id if one was not assigned yet
        if (option.getOptionId() == null || option.getOptionId().trim().isEmpty()) {
            option.setOptionId(UUID.randomUUID().toString());
        }

        String sql = "INSERT INTO mcq_option (option_id, question_id, option_text, is_correct, order_index) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, option.getOptionId().trim());
            stmt.setString(2, option.getQuestionId().trim());
            stmt.setString(3, option.getOptionText().trim());
            stmt.setBoolean(4, option.isCorrect());
            stmt.setInt(5, option.getOrderIndex());

            int rowsInserted = stmt.executeUpdate();
            return rowsInserted > 0;

        } catch (SQLException e) {
            System.err.println("Error inserting MCQ option " + option.getOptionId() + ": " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public boolean updateOption(McqOption option) {
        if (option == null || option.getOptionId() == null || option.getOptionId().trim().isEmpty()) {
            return false;
        }
        if (option.getOptionText() == null) {
            return false;
        }

        String sql = "UPDATE mcq_option SET option_text = ?, is_correct = ?, order_index = ? "
                + "WHERE option_id = ?";

        try (Connection conn = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, option.getOptionText().trim());
            stmt.setBoolean(2, option.isCorrect());
            stmt.setInt(3, option.getOrderIndex());
            stmt.setString(4, option.getOptionId().trim());

            int rowsUpdated = stmt.executeUpdate();
            return rowsUpdated > 0;

        } catch (SQLException e) {
            System.err.println("Error updating MCQ option " + option.getOptionId() + ": " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public boolean deleteOption(String optionId) {
        if (optionId == null || optionId.trim().isEmpty()) {
            return false;
        }

        String sql = "DELETE FROM mcq_option WHERE option_id = ?";

        try (Connection conn = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, optionId.trim());

            int rowsDeleted = stmt.executeUpdate();
            return rowsDeleted > 0;

        } catch (SQLException e) {
            System.err.println("Error deleting MCQ option " + optionId + ": " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public boolean deleteOptionsByQuestionId(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return false;
        }

        String sql = "DELETE FROM mcq_option WHERE question_id = ?";

        try (Connection conn = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, questionId.trim());
            stmt.executeUpdate();
            
            return true;

        } catch (SQLException e) {
            System.err.println("Error deleting options for question " + questionId + ": " + e.getMessage());
            e.printStackTrace();
            
            return false;
        }
    }
}
