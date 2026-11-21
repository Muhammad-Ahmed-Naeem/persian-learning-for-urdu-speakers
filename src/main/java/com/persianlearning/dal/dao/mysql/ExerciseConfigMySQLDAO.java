package com.persianlearning.dal.dao.mysql;

import com.persianlearning.dal.dao.IExerciseConfigDAO;
import com.persianlearning.model.ExerciseType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Common DAO for chapter_exercise_config table
public class ExerciseConfigMySQLDAO implements IExerciseConfigDAO {

    @Override
    public List<ExerciseType> getConfiguredTypes(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return Collections.emptyList();
        }

        String sql = "SELECT exercise_type FROM chapter_exercise_config WHERE chapter_id = ?";
        List<ExerciseType> list = new ArrayList<>();

        try (Connection conn = MySQLConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, chapterId.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    ExerciseType type = ExerciseType.fromString(rs.getString("exercise_type"));
                    if (type != null) {
                        list.add(type);
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public boolean saveConfiguredTypes(String chapterId, List<ExerciseType> types) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return false;
        }

        String deleteSql = "DELETE FROM chapter_exercise_config WHERE chapter_id = ?";
        String insertSql = "INSERT INTO chapter_exercise_config (chapter_id, exercise_type) VALUES (?, ?)";

        try (Connection conn = MySQLConnectionFactory.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement delStmt = conn.prepareStatement(deleteSql)) {
                    delStmt.setString(1, chapterId.trim());
                    delStmt.executeUpdate();
                }

                if (types != null && !types.isEmpty()) {
                    try (PreparedStatement insStmt = conn.prepareStatement(insertSql)) {
                        for (ExerciseType type : types) {
                            insStmt.setString(1, chapterId.trim());
                            insStmt.setString(2, type.name());
                            insStmt.addBatch();
                        }
                        insStmt.executeBatch();
                    }
                }

                conn.commit();
                return true;
            } catch (SQLException ex) {
                conn.rollback();
                ex.printStackTrace();
                return false;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public boolean deleteConfigByChapterId(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return false;
        }

        String sql = "DELETE FROM chapter_exercise_config WHERE chapter_id = ?";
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
}
