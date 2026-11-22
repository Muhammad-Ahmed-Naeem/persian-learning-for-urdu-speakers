package com.persianlearning.dal.dao.mysql;

import com.persianlearning.dal.dao.IMatchingPairDAO;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.model.MatchingPair;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class MatchingPairMySQLDAO implements IMatchingPairDAO {

    @Override
    public List<MatchingPair> getPairsByQuestionId(String questionId) {
        List<MatchingPair> pairs = new ArrayList<MatchingPair>();
        if (questionId == null || questionId.trim().isEmpty()) {
            return pairs;
        }
        String sql = "SELECT pair_id, question_id, left_item, right_item, order_index, glossary_entry_id "
                + "FROM matching_pair WHERE question_id = ? ORDER BY order_index ASC";
        try (Connection connection = MySQLConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, questionId.trim());
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    MatchingPair pair = new MatchingPair(
                            rows.getString("pair_id"),
                            rows.getString("question_id"),
                            rows.getString("left_item"),
                            rows.getString("right_item"),
                            rows.getInt("order_index"));
                    pair.setGlossaryEntryId(rows.getString("glossary_entry_id"));
                    pairs.add(pair);
                }
            }
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Could not load the vocabulary-matching pairs. Check the database connection and try again.",
                    exception);
        }
        return pairs;
    }

    @Override
    public boolean addPair(MatchingPair pair) {
        if (pair == null || pair.getQuestionId() == null || pair.getQuestionId().trim().isEmpty()) {
            return false;
        }
        if (pair.getPairId() == null || pair.getPairId().trim().isEmpty()) {
            pair.setPairId(UUID.randomUUID().toString());
        }
        String sql = "INSERT INTO matching_pair (pair_id, question_id, left_item, right_item, order_index, glossary_entry_id) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = MySQLConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, pair.getPairId().trim());
            statement.setString(2, pair.getQuestionId().trim());
            statement.setString(3, pair.getLeftItem());
            statement.setString(4, pair.getRightItem());
            statement.setInt(5, pair.getOrderIndex());
            if (pair.getGlossaryEntryId() == null || pair.getGlossaryEntryId().trim().isEmpty()) {
                statement.setNull(6, Types.VARCHAR);
            } else {
                statement.setString(6, pair.getGlossaryEntryId().trim());
            }
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Could not save a vocabulary-matching pair. Check the database connection and try again.",
                    exception);
        }
    }

    @Override
    public boolean updatePair(MatchingPair pair) {
        if (pair == null || pair.getPairId() == null || pair.getPairId().trim().isEmpty()) {
            return false;
        }
        String sql = "UPDATE matching_pair SET left_item = ?, right_item = ?, order_index = ?, glossary_entry_id = ? "
                + "WHERE pair_id = ?";
        try (Connection connection = MySQLConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, pair.getLeftItem());
            statement.setString(2, pair.getRightItem());
            statement.setInt(3, pair.getOrderIndex());
            if (pair.getGlossaryEntryId() == null || pair.getGlossaryEntryId().trim().isEmpty()) {
                statement.setNull(4, Types.VARCHAR);
            } else {
                statement.setString(4, pair.getGlossaryEntryId().trim());
            }
            statement.setString(5, pair.getPairId().trim());
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Could not update a vocabulary-matching pair. Check the database connection and try again.",
                    exception);
        }
    }

    @Override
    public boolean deletePair(String pairId) {
        if (pairId == null || pairId.trim().isEmpty()) {
            return false;
        }
        String sql = "DELETE FROM matching_pair WHERE pair_id = ?";
        try (Connection connection = MySQLConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, pairId.trim());
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Could not delete a vocabulary-matching pair. Check the database connection and try again.",
                    exception);
        }
    }

    @Override
    public boolean deletePairsByQuestionId(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return false;
        }
        String sql = "DELETE FROM matching_pair WHERE question_id = ?";
        try (Connection connection = MySQLConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, questionId.trim());
            statement.executeUpdate();
            return true;
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Could not delete the vocabulary-matching pairs for this question. Check the database connection and try again.",
                    exception);
        }
    }
}
