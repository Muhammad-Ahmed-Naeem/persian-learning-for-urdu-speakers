package com.persianlearning.dal.dao.mysql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.persianlearning.dal.dao.ILearnerChapterDAO;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterComponent;
import com.persianlearning.dto.GlossaryEntry;

// UC-10 DAO: Learner Chapter Reading Access
public class LearnerChapterMySQLDAO implements ILearnerChapterDAO {

    @Override
    public List<Chapter> getAvailableChapters() {
        List<Chapter> chapters = new ArrayList<>();
        try (Connection connection = MySQLConnectionFactory.getConnection()) {
            ChapterMySQLDAO.readChapterTitles(connection, chapters);
            return chapters;
        } catch (SQLException failure) {
            throw new DataAccessException("Could not load the learner chapter list.", failure);
        }
    }

    @Override
    public Chapter getChapterById(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return null;
        }
        String sql = "SELECT chapter_id, title FROM chapter WHERE chapter_id = ?";
        try (Connection connection = MySQLConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, chapterId.trim());
            try (ResultSet row = statement.executeQuery()) {
                return row.next() ? new Chapter(row.getString("chapter_id"), row.getString("title")) : null;
            }
        } catch (SQLException failure) {
            throw new DataAccessException("Could not load the learner chapter.", failure);
        }
    }

    @Override
    public List<ChapterComponent> getOrderedChapterComponents(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return Collections.emptyList();
        }
        try (Connection connection = MySQLConnectionFactory.getConnection()) {
            return ChapterComponentMySQLDAO.loadComponents(connection, chapterId.trim(), false);
        } catch (SQLException failure) {
            throw new DataAccessException("Could not load the learner chapter content.", failure);
        }
    }

    @Override
    public List<GlossaryEntry> getChapterGlossary(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return Collections.emptyList();
        }
        List<GlossaryEntry> entries = new ArrayList<>();
        try (Connection connection = MySQLConnectionFactory.getConnection()) {
            GlossaryEntryMySQLDAO.readChapterEntries(connection, chapterId.trim(), entries);
            return entries;
        } catch (SQLException failure) {
            throw new DataAccessException("Could not load the learner chapter glossary.", failure);
        }
    }

    @Override
    public boolean hasConfiguredQuestions(String chapterId) {
        return !ExerciseAttemptMySQLDAO.readConfiguredQuestions(chapterId).isEmpty();
    }
}
