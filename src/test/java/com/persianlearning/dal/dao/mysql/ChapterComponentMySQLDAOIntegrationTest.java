package com.persianlearning.dal.dao.mysql;

import com.persianlearning.business.bo.ChapterStructureBO;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dal.facade.DALFacade;
import com.persianlearning.model.ChapterComponent;
import com.persianlearning.model.ComponentType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** Requires the configured MySQL schema; removes only its own UUID-based fixtures. */
@Tag("integration")
public class ChapterComponentMySQLDAOIntegrationTest {

    private Connection fixtureConnection;
    private final List<String> fixtureChapterIds = new ArrayList<>();
    private ChapterComponentMySQLDAO dao;
    private String chapterId;

    @BeforeEach
    public void setUp() throws SQLException {
        fixtureConnection = MySQLConnectionFactory.getConnection();
        dao = new ChapterComponentMySQLDAO();
        chapterId = createChapter();
    }

    @AfterEach
    public void tearDown() throws SQLException {
        if (fixtureConnection != null) {
            try (Connection connection = fixtureConnection;
                 PreparedStatement delete = connection.prepareStatement(
                         "DELETE FROM chapter WHERE chapter_id = ?")) {
                for (String id : fixtureChapterIds) {
                    delete.setString(1, id);
                    delete.executeUpdate();
                }
            }
        }
    }

    @Test
    public void loadsAllTypesInSavedOrderAndPreservesUnicodeContent() throws SQLException {
        ComponentType[] types = ComponentType.values();
        List<String> componentIds = new ArrayList<>();
        String unicodeContent = "سلام، فارسی — اردو وضاحت 🌷";
        for (int index = 0; index < types.length; index++) {
            componentIds.add(UUID.randomUUID().toString());
        }
        // Insert in reverse order so the test depends on the SQL ORDER BY clause.
        for (int index = types.length - 1; index >= 0; index--) {
            insertComponent(componentIds.get(index), chapterId, types[index], index,
                    index == 0 ? unicodeContent : "");
        }

        List<ChapterComponent> components = dao.getComponentsByChapterId(chapterId);

        assertEquals(types.length, components.size());
        for (int index = 0; index < types.length; index++) {
            ChapterComponent component = components.get(index);
            assertEquals(componentIds.get(index), component.getComponentId());
            assertEquals(chapterId, component.getChapterId());
            assertEquals(types[index], component.getType());
            assertEquals(index, component.getOrderIndex());
            assertEquals(index == 0 ? unicodeContent : "", component.getContent());
        }
    }

    @Test
    public void existingChapterWithoutStructureReturnsEmptyList() {
        assertTrue(dao.getComponentsByChapterId(chapterId).isEmpty());
    }

    @Test
    public void unknownChapterReturnsEmptyList() {
        assertTrue(dao.getComponentsByChapterId(UUID.randomUUID().toString()).isEmpty());
    }

    @Test
    public void readsOnlyTheRequestedChapter() throws SQLException {
        String otherChapterId = createChapter();
        String componentId = UUID.randomUUID().toString();
        insertComponent(componentId, chapterId, ComponentType.GLOSSARY, 0, "");
        insertComponent(UUID.randomUUID().toString(), otherChapterId, ComponentType.EXAMPLES, 0, "Other chapter");

        List<ChapterComponent> components = dao.getComponentsByChapterId(chapterId);

        assertEquals(1, components.size());
        assertEquals(componentId, components.get(0).getComponentId());
        assertEquals(chapterId, components.get(0).getChapterId());
    }

    @Test
    public void savesInitialStructureWithAllSevenTypes() {
        List<ChapterComponent> requested = new ArrayList<>();
        for (ComponentType type : ComponentType.values()) {
            requested.add(new ChapterComponent(UUID.randomUUID().toString(), chapterId,
                    type, requested.size(), ""));
        }

        assertTrue(dao.saveStructure(chapterId, requested));

        assertStructureEquals(requested, dao.getComponentsByChapterId(chapterId));
    }

    @Test
    public void reversesAllSevenComponentsWithoutUniqueOrderConflicts() throws SQLException {
        List<ChapterComponent> requested = new ArrayList<>();
        ComponentType[] types = ComponentType.values();
        for (int index = 0; index < types.length; index++) {
            String id = UUID.randomUUID().toString();
            insertComponent(id, chapterId, types[index], index, "Content " + types[index]);
        }
        List<ChapterComponent> original = dao.getComponentsByChapterId(chapterId);
        for (int index = original.size() - 1; index >= 0; index--) {
            requested.add(reordered(original.get(index), requested.size()));
        }

        assertTrue(dao.saveStructure(chapterId, requested));

        assertStructureEquals(requested, dao.getComponentsByChapterId(chapterId));
    }

    @Test
    public void normalizesGappedAndMaximumIndexesWithoutOverflow() throws SQLException {
        String examplesId = UUID.randomUUID().toString();
        String glossaryId = UUID.randomUUID().toString();
        insertComponent(examplesId, chapterId, ComponentType.EXAMPLES, 2, "Examples");
        insertComponent(glossaryId, chapterId, ComponentType.GLOSSARY, Integer.MAX_VALUE, "Glossary");
        List<ChapterComponent> requested = Arrays.asList(
                new ChapterComponent(glossaryId, chapterId, ComponentType.GLOSSARY, 0, "Glossary"),
                new ChapterComponent(examplesId, chapterId, ComponentType.EXAMPLES, 1, "Examples"));

        assertTrue(dao.saveStructure(chapterId, requested));

        assertStructureEquals(requested, dao.getComponentsByChapterId(chapterId));
    }

    @Test
    public void addsAndRemovesComponentsWithoutChangingGlossaryOrOtherChapter() throws SQLException {
        List<ChapterComponent> original = seedStructure();
        String otherId = createChapter();
        insertComponent(UUID.randomUUID().toString(), otherId, ComponentType.GLOSSARY, 0, "Other content");
        List<ChapterComponent> otherOriginal = dao.getComponentsByChapterId(otherId);
        String entryId = UUID.randomUUID().toString();
        try (PreparedStatement insert = fixtureConnection.prepareStatement(
                "INSERT INTO glossary_entry (entry_id, chapter_id, persian_word, urdu_meaning) VALUES (?, ?, ?, ?)")) {
            insert.setString(1, entryId);
            insert.setString(2, chapterId);
            insert.setString(3, "واژه-" + entryId);
            insert.setString(4, "اردو معنی");
            insert.executeUpdate();
        }
        List<ChapterComponent> requested = Arrays.asList(reordered(original.get(2), 0),
                new ChapterComponent(UUID.randomUUID().toString(), chapterId, ComponentType.GRAMMAR_NOTE, 1, ""));

        assertTrue(dao.saveStructure(chapterId, requested));

        assertStructureEquals(requested, dao.getComponentsByChapterId(chapterId));
        assertStructureEquals(otherOriginal, dao.getComponentsByChapterId(otherId));
        try (PreparedStatement select = fixtureConnection.prepareStatement(
                "SELECT urdu_meaning FROM glossary_entry WHERE entry_id = ?")) {
            select.setString(1, entryId);
            try (ResultSet rows = select.executeQuery()) {
                assertTrue(rows.next());
                assertEquals("اردو معنی", rows.getString("urdu_meaning"));
            }
        }
    }

    @Test
    public void retainedRowsPreserveNewerContentAndTheirCreationTime() throws SQLException {
        List<ChapterComponent> original = seedStructure();
        ChapterComponent examples = original.get(0);
        Timestamp createdAt = Timestamp.valueOf("2025-01-01 12:00:00");
        try (PreparedStatement update = fixtureConnection.prepareStatement(
                "UPDATE chapter_component SET content = ?, created_at = ? WHERE component_id = ?")) {
            update.setString(1, "تازہ اردو وضاحت 🌷");
            update.setTimestamp(2, createdAt);
            update.setString(3, examples.getComponentId());
            update.executeUpdate();
        }

        // The candidate still contains the old content read before UC-03's update.
        assertTrue(dao.saveStructure(chapterId, Arrays.asList(
                reordered(original.get(2), 0), reordered(examples, 1), reordered(original.get(1), 2))));

        ChapterComponent saved = dao.getComponentsByChapterId(chapterId).get(1);
        assertEquals(examples.getComponentId(), saved.getComponentId());
        assertEquals("تازہ اردو وضاحت 🌷", saved.getContent());
        try (PreparedStatement select = fixtureConnection.prepareStatement(
                "SELECT created_at FROM chapter_component WHERE component_id = ?")) {
            select.setString(1, examples.getComponentId());
            try (ResultSet rows = select.executeQuery()) {
                assertTrue(rows.next());
                assertEquals(createdAt, rows.getTimestamp("created_at"));
            }
        }
    }

    @Test
    public void repeatedUnchangedSavesPreserveIdsAndContent() throws SQLException {
        List<ChapterComponent> original = seedStructure();

        assertTrue(dao.saveStructure(chapterId, original));
        assertTrue(dao.saveStructure(chapterId, original));

        assertStructureEquals(original, dao.getComponentsByChapterId(chapterId));
    }

    @Test
    public void saveForMissingChapterReturnsFalse() {
        String missingId = UUID.randomUUID().toString();

        assertFalse(dao.saveStructure(missingId, Collections.singletonList(
                new ChapterComponent(UUID.randomUUID().toString(), missingId, ComponentType.GLOSSARY, 0, ""))));

        assertTrue(dao.getComponentsByChapterId(missingId).isEmpty());
    }

    @Test
    public void staleRetainedComponentIdIsRejectedWithoutChangingStoredRows() throws SQLException {
        List<ChapterComponent> original = seedStructure();

        assertFalse(dao.saveStructure(chapterId, Collections.singletonList(
                new ChapterComponent(UUID.randomUUID().toString(), chapterId, ComponentType.GLOSSARY, 0, ""))));

        assertStructureEquals(original, dao.getComponentsByChapterId(chapterId));
    }

    @Test
    public void removedComponentIdCannotBeReusedForAnotherType() throws SQLException {
        List<ChapterComponent> original = seedStructure();
        List<ChapterComponent> requested = Arrays.asList(reordered(original.get(2), 0),
                new ChapterComponent(original.get(0).getComponentId(), chapterId, ComponentType.GRAMMAR_NOTE, 1, ""));

        assertFalse(dao.saveStructure(chapterId, requested));

        assertStructureEquals(original, dao.getComponentsByChapterId(chapterId));
    }

    @Test
    public void insertFailureRollsBackDeletesReordersAndEarlierInserts() throws SQLException {
        List<ChapterComponent> original = seedStructure();
        String otherId = createChapter();
        String foreignComponentId = UUID.randomUUID().toString();
        insertComponent(foreignComponentId, otherId, ComponentType.GLOSSARY, 0, "Other chapter");
        List<ChapterComponent> otherOriginal = dao.getComponentsByChapterId(otherId);
        List<ChapterComponent> requested = Arrays.asList(
                reordered(original.get(2), 0),
                new ChapterComponent(UUID.randomUUID().toString(), chapterId, ComponentType.PERSIAN_READING, 1, ""),
                new ChapterComponent(foreignComponentId, chapterId, ComponentType.GRAMMAR_NOTE, 2, ""));

        // The final insert violates the primary key after earlier transaction writes have run.
        assertThrows(DataAccessException.class, () -> dao.saveStructure(chapterId, requested));

        assertStructureEquals(original, dao.getComponentsByChapterId(chapterId));
        assertStructureEquals(otherOriginal, dao.getComponentsByChapterId(otherId));
    }

    @Test
    public void readersNeverSeeUncommittedTemporaryIndexesOrPartialStructure() throws Exception {
        List<ChapterComponent> original = seedStructure();
        List<ChapterComponent> requested = Arrays.asList(reordered(original.get(2), 0),
                new ChapterComponent(UUID.randomUUID().toString(), chapterId, ComponentType.GRAMMAR_NOTE, 1, ""));
        CountDownLatch beforeCommit = new CountDownLatch(1);
        CountDownLatch allowCommit = new CountDownLatch(1);
        ChapterComponentMySQLDAO pausedDao = new ChapterComponentMySQLDAO() {
            @Override
            protected Connection getConnection() throws SQLException {
                return pauseCommit(super.getConnection(), beforeCommit, allowCommit);
            }
        };
        ExecutorService worker = Executors.newSingleThreadExecutor();
        try {
            Future<Boolean> saved = worker.submit(() -> pausedDao.saveStructure(chapterId, requested));
            assertTrue(beforeCommit.await(10, TimeUnit.SECONDS), "Save did not reach the commit boundary");
            assertStructureEquals(original, dao.getComponentsByChapterId(chapterId));
            allowCommit.countDown();
            assertTrue(saved.get(10, TimeUnit.SECONDS));
            assertStructureEquals(requested, dao.getComponentsByChapterId(chapterId));
        } finally {
            allowCommit.countDown();
            worker.shutdownNow();
            assertTrue(worker.awaitTermination(10, TimeUnit.SECONDS));
        }
    }

    @Test
    public void businessObjectSavesAndReloadsThroughTheRealFacade() throws SQLException {
        ChapterStructureBO structureBO = new ChapterStructureBO(new DALFacade(
                new ChapterMySQLDAO(), dao, new GlossaryEntryMySQLDAO()));
        assertTrue(structureBO.configureStructure(chapterId,
                Arrays.asList(ComponentType.EXAMPLES, ComponentType.GLOSSARY)).isValid());
        List<ChapterComponent> original = structureBO.getStructure(chapterId);
        try (PreparedStatement update = fixtureConnection.prepareStatement(
                "UPDATE chapter_component SET content = ? WHERE component_id = ?")) {
            update.setString(1, "سلام — اردو مثال");
            update.setString(2, original.get(0).getComponentId());
            update.executeUpdate();
        }

        assertTrue(structureBO.configureStructure(chapterId, Arrays.asList(
                ComponentType.GLOSSARY, ComponentType.GRAMMAR_NOTE, ComponentType.EXAMPLES)).isValid());

        List<ChapterComponent> saved = structureBO.getStructure(chapterId);
        assertEquals(3, saved.size());
        assertEquals(original.get(1).getComponentId(), saved.get(0).getComponentId());
        assertEquals(ComponentType.GRAMMAR_NOTE, saved.get(1).getType());
        assertEquals("", saved.get(1).getContent());
        assertEquals(original.get(0).getComponentId(), saved.get(2).getComponentId());
        assertEquals("سلام — اردو مثال", saved.get(2).getContent());
    }

    private List<ChapterComponent> seedStructure() throws SQLException {
        insertComponent(UUID.randomUUID().toString(), chapterId, ComponentType.EXAMPLES, 0, "سلام — اردو مثال");
        insertComponent(UUID.randomUUID().toString(), chapterId, ComponentType.PERSIAN_DIALOGUE, 1, "گفتگو");
        insertComponent(UUID.randomUUID().toString(), chapterId, ComponentType.GLOSSARY, 2, "");
        return dao.getComponentsByChapterId(chapterId);
    }

    private ChapterComponent reordered(ChapterComponent component, int index) {
        return new ChapterComponent(component.getComponentId(), component.getChapterId(),
                component.getType(), index, component.getContent());
    }

    private void assertStructureEquals(List<ChapterComponent> expected, List<ChapterComponent> actual) {
        assertEquals(expected.size(), actual.size());
        for (int index = 0; index < expected.size(); index++) {
            ChapterComponent left = expected.get(index);
            ChapterComponent right = actual.get(index);
            assertEquals(left.getComponentId(), right.getComponentId());
            assertEquals(left.getChapterId(), right.getChapterId());
            assertEquals(left.getType(), right.getType());
            assertEquals(left.getOrderIndex(), right.getOrderIndex());
            assertEquals(left.getContent(), right.getContent());
        }
    }

    private Connection pauseCommit(Connection connection, CountDownLatch beforeCommit,
                                   CountDownLatch allowCommit) {
        return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                new Class<?>[] {Connection.class}, (object, method, arguments) -> {
                    if ("commit".equals(method.getName())) {
                        beforeCommit.countDown();
                        try {
                            if (!allowCommit.await(10, TimeUnit.SECONDS)) {
                                throw new SQLException("Test timed out waiting to allow commit");
                            }
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            throw new SQLException("Test commit interrupted", e);
                        }
                    }
                    try {
                        return method.invoke(connection, arguments);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
    }

    private String createChapter() throws SQLException {
        String id = UUID.randomUUID().toString();
        fixtureChapterIds.add(id);
        try (PreparedStatement insert = fixtureConnection.prepareStatement(
                "INSERT INTO chapter (chapter_id, title) VALUES (?, ?)")) {
            insert.setString(1, id);
            insert.setString(2, "UC-02 integration " + id);
            insert.executeUpdate();
        }
        return id;
    }

    private void insertComponent(String componentId, String ownerId, ComponentType type,
                                 int orderIndex, String content) throws SQLException {
        String sql = "INSERT INTO chapter_component "
                + "(component_id, chapter_id, component_type, order_index, content) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement insert = fixtureConnection.prepareStatement(sql)) {
            insert.setString(1, componentId);
            insert.setString(2, ownerId);
            insert.setString(3, type.name());
            insert.setInt(4, orderIndex);
            insert.setString(5, content);
            insert.executeUpdate();
        }
    }
}
