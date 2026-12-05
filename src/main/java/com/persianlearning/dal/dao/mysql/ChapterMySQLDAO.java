package com.persianlearning.dal.dao.mysql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.persianlearning.dal.dao.IChapterDAO;
import com.persianlearning.dto.Chapter;

public class ChapterMySQLDAO implements IChapterDAO {

    private Connection getConnection() throws SQLException {
        return MySQLConnectionFactory.getConnection();
    }

    @Override
    public boolean addChapter(Chapter chapter) {
        if (chapter == null || chapter.getChapterId() == null || chapter.getTitle() == null) {
            return false;
        }

        String sql = "INSERT INTO chapter (chapter_id, title) VALUES (?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, chapter.getChapterId());
            stmt.setString(2, chapter.getTitle());
            return stmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public Chapter getChapterById(String id) {
        if (id == null) {
            return null;
        }

        String sql = "SELECT chapter_id, title, version FROM chapter WHERE chapter_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new Chapter(rs.getString("chapter_id"), rs.getString("title"), rs.getInt("version"));
                }
            }

        } catch (SQLException e) {
            throw new com.persianlearning.dal.exception.DataAccessException("Could not read chapter", e);
        }
        return null;
    }

    @Override
    public List<Chapter> getAllChapters() {
        List<Chapter> chapters = new ArrayList<>();
        try (Connection conn = getConnection()) {
            readChapterTitles(conn, chapters);
        } catch (SQLException e) {
            throw new com.persianlearning.dal.exception.DataAccessException("Could not read chapters", e);
        }
        return chapters;
    }

    static void readChapterTitles(Connection connection, List<Chapter> chapters) throws SQLException {
        String sql = "SELECT chapter_id, title, version FROM chapter ORDER BY title ASC";
        try (PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                chapters.add(new Chapter(rs.getString("chapter_id"), rs.getString("title"), rs.getInt("version")));
            }
        }
    }

    @Override
    public boolean updateChapter(Chapter chapter) {
        if (chapter == null || chapter.getChapterId() == null || chapter.getTitle() == null) {
            return false;
        }

        String sql = "UPDATE chapter SET title = ?, version = version + 1 WHERE chapter_id = ? AND version = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, chapter.getTitle());
            stmt.setString(2, chapter.getChapterId());
            stmt.setInt(3, chapter.getVersion());
            if (stmt.executeUpdate() == 0) {
                try (PreparedStatement revision = conn.prepareStatement(
                        "SELECT version FROM chapter WHERE chapter_id = ? FOR UPDATE")) {
                    revision.setString(1, chapter.getChapterId());
                    try (ResultSet row = revision.executeQuery()) {
                        if (!row.next()) return false;
                        throw new com.persianlearning.contract.ConcurrencyConflictException("title", "Chapter",
                                chapter.getChapterId(), chapter.getVersion(), row.getInt(1),
                                "The chapter title has changed since you opened it.");
                    }
                }
            }
            chapter.setVersion(chapter.getVersion() + 1);
            return true;
        } catch (SQLException e) {
            throw new com.persianlearning.dal.exception.DataAccessException("Could not rename chapter", e);
        }
    }

    @Override
    public boolean deleteChapter(String id) {
        if (id == null) 
        {
            return false;
        }

        String sql = "DELETE FROM chapter WHERE chapter_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, id);
            return stmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
