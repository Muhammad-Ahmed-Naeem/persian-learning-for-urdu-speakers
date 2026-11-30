package com.persianlearning.dal.dao.mysql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet; 
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.persianlearning.dal.dao.IGlossaryEntryDAO;
import com.persianlearning.dto.GlossaryEntry;

public class GlossaryEntryMySQLDAO implements IGlossaryEntryDAO {

@Override
public boolean addEntry(GlossaryEntry entry) {
    // pehle check karlo ke entry ya uski values missing toh nahi hain
    if (entry == null || entry.getEntryId() == null || entry.getChapterId() == null
            || entry.getPersianWord() == null || entry.getUrduMeaning() == null) {
        return false;
    }

    // this query adds a new glossary word into the database
    // question marks are placeholders jin mein hum actual values set karenge
    String sql = "INSERT INTO glossary_entry (entry_id, chapter_id, persian_word, urdu_meaning) "
            + "VALUES (?, ?, ?, ?)";
    try (Connection conn = MySQLConnectionFactory.getConnection();
         PreparedStatement stmt = conn.prepareStatement(sql)) {

        // setting the values one by one in the same order as the question marks
        stmt.setString(1, entry.getEntryId());
        stmt.setString(2, entry.getChapterId());
        stmt.setString(3, entry.getPersianWord());
        stmt.setString(4, entry.getUrduMeaning());

        // agar database mein row add ho gayi then this returns true
        return stmt.executeUpdate() > 0;

    } catch (SQLException e) {
        e.printStackTrace();
        return false;
    }
}

@Override
public List<GlossaryEntry> getEntriesByChapterId(String chapterId) {
    // i create an empty list first so there is always a list to return
    List<GlossaryEntry> entries = new ArrayList<>();
    if (chapterId == null) {
        return entries;
    }

    try (Connection conn = MySQLConnectionFactory.getConnection()) {
        readChapterEntries(conn, chapterId, entries);
    } catch (SQLException e) {
        throw new com.persianlearning.dal.exception.DataAccessException("Could not load chapter glossary.", e);
    }
    return entries;
}

static void readChapterEntries(Connection connection, String chapterId, List<GlossaryEntry> entries)
        throws SQLException {
    String sql = "SELECT entry_id, chapter_id, persian_word, urdu_meaning "
            + "FROM glossary_entry WHERE chapter_id = ? ORDER BY persian_word ASC";
    try (PreparedStatement stmt = connection.prepareStatement(sql)) {
        stmt.setString(1, chapterId);
        try (ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                entries.add(readEntry(rs));
            }
        }
    }
}

@Override
public GlossaryEntry getEntryById(String id) {
    // id missing ho toh database search karne ki zaroorat nahi
    if (id == null) {
        return null;
    }
    String sql = "SELECT entry_id, chapter_id, persian_word, urdu_meaning "
            + "FROM glossary_entry WHERE entry_id = ?";
    return findOne(sql, id);
}

@Override
public GlossaryEntry getEntryByPersianWord(String persian) {
    // i check for null first taake unnecessary database query na chale
    if (persian == null) {
        return null;
    }

    // LIMIT 1 means we only need one matching entry
    String sql = "SELECT entry_id, chapter_id, persian_word, urdu_meaning "
            + "FROM glossary_entry WHERE persian_word = ? LIMIT 1";
    return findOne(sql, persian);
}

@Override
public boolean updateEntry(GlossaryEntry entry) {
    // entry ya required values missing hon toh update nahi karna
    if (entry == null || entry.getEntryId() == null
            || entry.getPersianWord() == null || entry.getUrduMeaning() == null) {
        return false;
    }

    // updating both words so purani values get replaced with the new ones
    // WHERE entry_id makes sure ke sirf selected entry update ho
    String sql = "UPDATE glossary_entry SET persian_word = ?, urdu_meaning = ? WHERE entry_id = ?";
    try (Connection conn = MySQLConnectionFactory.getConnection();
         PreparedStatement stmt = conn.prepareStatement(sql)) {

        // setting the new Persian word then the Urdu meaning and finally the entry id
        stmt.setString(1, entry.getPersianWord());
        stmt.setString(2, entry.getUrduMeaning());
        stmt.setString(3, entry.getEntryId());

        // true means at least one row was updated successfully
        return stmt.executeUpdate() > 0;

    } catch (SQLException e) {
        e.printStackTrace();
        return false;
    }
}

@Override
public boolean deleteEntry(String id) {
    // id nahi hai toh pata nahi chalega ke which entry to delete
    if (id == null) {
        return false;
    }

    String sql = "DELETE FROM glossary_entry WHERE entry_id = ?";
    try (Connection conn = MySQLConnectionFactory.getConnection();
         PreparedStatement stmt = conn.prepareStatement(sql)) {

        stmt.setString(1, id);

        // only the entry with this id will be deleted
        return stmt.executeUpdate() > 0;

    } catch (SQLException e) {
        e.printStackTrace();
        return false;
    }
}

@Override
public boolean deleteEntriesByChapterId(String chapterId) {
    // chapter id missing hai toh delete nahi kar sakte
    if (chapterId == null) {
        return false;
    }

    // this query removes all glossary words belonging to this chapter
    String sql = "DELETE FROM glossary_entry WHERE chapter_id = ?";
    try (Connection conn = MySQLConnectionFactory.getConnection();
         PreparedStatement stmt = conn.prepareStatement(sql)) {

        stmt.setString(1, chapterId);
        stmt.executeUpdate();

        // even if there were no words to delete its fine
        return true;

    } catch (SQLException e) {
        e.printStackTrace();
        return false;
    }
}

// i made this helper so i dont have to repeat the same database code
// it searches for one entry and returns it if found
private GlossaryEntry findOne(String sql, String value) {
    try (Connection conn = MySQLConnectionFactory.getConnection();
         PreparedStatement stmt = conn.prepareStatement(sql)) {

        stmt.setString(1, value);
        try (ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                return readEntry(rs);
            }
        }

    } catch (SQLException e) {
        e.printStackTrace();
    }

    // no matching entry found toh return null
    return null;
}

private static GlossaryEntry readEntry(ResultSet rs) throws SQLException {
    // getting the database values and turning them into a GlossaryEntry object
    return new GlossaryEntry(
            rs.getString("entry_id"),
            rs.getString("chapter_id"),
            rs.getString("persian_word"),
            rs.getString("urdu_meaning"));
}


}
