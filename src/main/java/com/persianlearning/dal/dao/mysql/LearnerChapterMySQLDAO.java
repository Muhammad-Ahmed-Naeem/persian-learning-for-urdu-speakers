package com.persianlearning.dal.dao.mysql;

import java.sql.Connection;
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
        // TODO: UC-10 implement SQL query to fetch chapter by ID
        return null;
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
