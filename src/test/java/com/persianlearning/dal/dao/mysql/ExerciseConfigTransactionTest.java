package com.persianlearning.dal.dao.mysql;

import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ExerciseType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static java.util.Collections.singletonList;
import static org.junit.jupiter.api.Assertions.*;

@Tag("integration")
class ExerciseConfigTransactionTest {
    private final ChapterMySQLDAO chapters = new ChapterMySQLDAO();
    private final ExerciseConfigMySQLDAO exercises = new ExerciseConfigMySQLDAO();
    private final String chapterId = UUID.randomUUID().toString();
    private final List<ExerciseType> original = singletonList(ExerciseType.VOCABULARY_MATCHING);
    private final List<ExerciseType> replacement = singletonList(ExerciseType.MULTIPLE_CHOICE);

    @BeforeEach
    void createChapter() {
        assertTrue(chapters.addChapter(new Chapter(chapterId, "Transaction test " + chapterId)));
        assertTrue(exercises.saveConfiguredTypes(chapterId, original));
    }

    @AfterEach
    void removeChapter() {
        TransactionManager.rollback();
        chapters.deleteChapter(chapterId);
    }

    @Test
    void serverCanCommitConfiguredTypes() throws SQLException {
        TransactionManager.begin();
        assertTrue(exercises.saveConfiguredTypes(chapterId, replacement));
        TransactionManager.commit();
        assertEquals(replacement, exercises.getConfiguredTypes(chapterId));
    }

    @Test
    void serverCanUndoASuccessfulDaoSave() throws SQLException {
        TransactionManager.begin();
        assertTrue(exercises.saveConfiguredTypes(chapterId, replacement));
        TransactionManager.rollback();
        assertEquals(original, exercises.getConfiguredTypes(chapterId));
    }

    @Test
    void failedDaoWritePreventsCommitOfEarlierWrites() throws SQLException {
        TransactionManager.begin();
        assertTrue(exercises.saveConfiguredTypes(chapterId, replacement));
        // The duplicate key fails after the DAO has already removed the previous types.
        assertFalse(exercises.saveConfiguredTypes(chapterId,
                Arrays.asList(ExerciseType.VOCABULARY_MATCHING, ExerciseType.VOCABULARY_MATCHING)));
        assertThrows(SQLException.class, TransactionManager::commit);
        assertFalse(TransactionManager.isTransactionActive());
        assertEquals(original, exercises.getConfiguredTypes(chapterId));
    }
}
