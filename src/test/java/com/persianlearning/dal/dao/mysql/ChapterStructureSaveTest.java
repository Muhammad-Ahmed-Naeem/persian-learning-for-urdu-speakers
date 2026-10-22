package com.persianlearning.dal.dao.mysql;

import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.model.ChapterComponent;
import com.persianlearning.model.ComponentType;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ChapterStructureSaveTest {

    @Test
    public void missingChapterIdIsRejectedBeforeOpeningConnection() {
        assertFalse(noConnectionDao().saveStructure(null, validStructure()));
        assertFalse(noConnectionDao().saveStructure(" \t ", validStructure()));
    }

    @Test
    public void missingOrEmptyStructureIsRejectedBeforeOpeningConnection() {
        assertFalse(noConnectionDao().saveStructure("chapter-1", null));
        assertFalse(noConnectionDao().saveStructure("chapter-1", Collections.<ChapterComponent>emptyList()));
    }

    @Test
    public void nullComponentIsRejectedBeforeOpeningConnection() {
        assertFalse(noConnectionDao().saveStructure("chapter-1", Collections.singletonList(null)));
    }

    @Test
    public void invalidComponentIdentityOrOwnerIsRejectedBeforeOpeningConnection() {
        for (ChapterComponent component : Arrays.asList(
                component(null, "chapter-1", ComponentType.GLOSSARY, 0),
                component(" ", "chapter-1", ComponentType.GLOSSARY, 0),
                component("component-1", "other-chapter", ComponentType.GLOSSARY, 0),
                component("component-1", "chapter-1", null, 0))) {
            assertFalse(noConnectionDao().saveStructure("chapter-1", Collections.singletonList(component)));
        }
    }

    @Test
    public void duplicateIdsOrTypesAreRejectedBeforeOpeningConnection() {
        assertFalse(noConnectionDao().saveStructure("chapter-1", Arrays.asList(
                component("same-id", "chapter-1", ComponentType.EXAMPLES, 0),
                component("same-id", "chapter-1", ComponentType.GLOSSARY, 1))));
        assertFalse(noConnectionDao().saveStructure("chapter-1", Arrays.asList(
                component("component-1", "chapter-1", ComponentType.GLOSSARY, 0),
                component("component-2", "chapter-1", ComponentType.GLOSSARY, 1))));
    }

    @Test
    public void nonContiguousOrNegativeOrderIsRejectedBeforeOpeningConnection() {
        assertFalse(noConnectionDao().saveStructure("chapter-1", Collections.singletonList(
                component("component-1", "chapter-1", ComponentType.GLOSSARY, -1))));
        assertFalse(noConnectionDao().saveStructure("chapter-1", Collections.singletonList(
                component("component-1", "chapter-1", ComponentType.GLOSSARY, 1))));
    }

    @Test
    public void connectionFailureIsReportedAsDataAccessFailure() {
        ChapterComponentMySQLDAO unavailable = new ChapterComponentMySQLDAO() {
            @Override
            protected Connection getConnection() throws SQLException {
                throw new SQLException("Test connection failure");
            }
        };

        assertThrows(DataAccessException.class, () -> unavailable.saveStructure("chapter-1", validStructure()));
    }

    @Test
    public void successfulSaveCommitsAndClosesItsSingleConnection() {
        TransactionJdbcStub jdbc = new TransactionJdbcStub();

        assertTrue(daoUsing(jdbc).saveStructure("chapter-1", validStructure()));

        assertTrue(jdbc.autoCommitDisabled);
        assertTrue(jdbc.commitCalled);
        assertFalse(jdbc.rollbackCalled);
        assertEquals(1, jdbc.updates);
        assertEquals(1, jdbc.connectionsOpened);
        assertTrue(jdbc.closed);
    }

    @Test
    public void missingChapterRollsBackWithoutWriting() {
        TransactionJdbcStub jdbc = new TransactionJdbcStub();
        jdbc.chapterExists = false;

        assertFalse(daoUsing(jdbc).saveStructure("chapter-1", validStructure()));

        assertTrue(jdbc.rollbackCalled);
        assertFalse(jdbc.commitCalled);
        assertEquals(0, jdbc.updates);
        assertTrue(jdbc.closed);
    }

    @Test
    public void writeFailureRollsBackAndClosesConnection() {
        TransactionJdbcStub jdbc = new TransactionJdbcStub();
        jdbc.writeFailure = new SQLException("Test write failure");

        DataAccessException failure = assertThrows(DataAccessException.class,
                () -> daoUsing(jdbc).saveStructure("chapter-1", validStructure()));

        assertSame(jdbc.writeFailure, failure.getCause());
        assertTrue(jdbc.rollbackCalled);
        assertFalse(jdbc.commitCalled);
        assertTrue(jdbc.closed);
    }

    @Test
    public void commitFailureAttemptsRollbackAndClosesConnection() {
        TransactionJdbcStub jdbc = new TransactionJdbcStub();
        jdbc.commitFailure = new SQLException("Test commit failure");

        DataAccessException failure = assertThrows(DataAccessException.class,
                () -> daoUsing(jdbc).saveStructure("chapter-1", validStructure()));

        assertSame(jdbc.commitFailure, failure.getCause());
        assertTrue(jdbc.commitCalled);
        assertTrue(jdbc.rollbackCalled);
        assertTrue(jdbc.closed);
    }

    @Test
    public void rollbackFailureDoesNotHideOriginalWriteFailure() {
        TransactionJdbcStub jdbc = new TransactionJdbcStub();
        jdbc.writeFailure = new SQLException("Original write failure");
        jdbc.rollbackFailure = new SQLException("Test rollback failure");

        DataAccessException failure = assertThrows(DataAccessException.class,
                () -> daoUsing(jdbc).saveStructure("chapter-1", validStructure()));

        assertSame(jdbc.writeFailure, failure.getCause());
        assertArrayEquals(new Throwable[] {jdbc.rollbackFailure}, failure.getCause().getSuppressed());
        assertTrue(jdbc.closed);
    }

    private List<ChapterComponent> validStructure() {
        return Collections.singletonList(component("component-1", "chapter-1", ComponentType.GLOSSARY, 0));
    }

    private ChapterComponent component(String id, String owner, ComponentType type, int order) {
        return new ChapterComponent(id, owner, type, order, "");
    }

    private ChapterComponentMySQLDAO noConnectionDao() {
        return new ChapterComponentMySQLDAO() {
            @Override
            protected Connection getConnection() {
                throw new AssertionError("Invalid input must not open a database connection");
            }
        };
    }

    private ChapterComponentMySQLDAO daoUsing(final TransactionJdbcStub jdbc) {
        return new ChapterComponentMySQLDAO() {
            @Override
            protected Connection getConnection() {
                jdbc.connectionsOpened++;
                return jdbc.connection;
            }
        };
    }

    private static class TransactionJdbcStub {
        private final Connection connection;
        private boolean chapterExists = true;
        private boolean autoCommitDisabled;
        private boolean commitCalled;
        private boolean rollbackCalled;
        private boolean closed;
        private int connectionsOpened;
        private int updates;
        private SQLException writeFailure;
        private SQLException commitFailure;
        private SQLException rollbackFailure;

        TransactionJdbcStub() {
            connection = proxy(Connection.class, (object, method, arguments) -> {
                switch (method.getName()) {
                    case "setAutoCommit":
                        autoCommitDisabled = Boolean.FALSE.equals(arguments[0]);
                        return null;
                    case "prepareStatement":
                        return statement((String) arguments[0]);
                    case "commit":
                        commitCalled = true;
                        if (commitFailure != null) { throw commitFailure; }
                        return null;
                    case "rollback":
                        rollbackCalled = true;
                        if (rollbackFailure != null) { throw rollbackFailure; }
                        return null;
                    case "close":
                        closed = true;
                        return null;
                    default:
                        throw new AssertionError("Unexpected connection call: " + method.getName());
                }
            });
        }

        private PreparedStatement statement(final String sql) {
            return proxy(PreparedStatement.class, (object, method, arguments) -> {
                switch (method.getName()) {
                    case "setString":
                    case "setInt":
                    case "close":
                        return null;
                    case "executeQuery":
                        return rows(sql.contains("FROM chapter WHERE") && chapterExists);
                    case "executeUpdate":
                        updates++;
                        if (writeFailure != null) { throw writeFailure; }
                        return 1;
                    default:
                        throw new AssertionError("Unexpected statement call: " + method.getName());
                }
            });
        }

        private ResultSet rows(final boolean hasChapter) {
            final boolean[] visited = {false};
            return proxy(ResultSet.class, (object, method, arguments) -> {
                if ("next".equals(method.getName())) {
                    boolean available = hasChapter && !visited[0];
                    visited[0] = true;
                    return available;
                }
                if ("close".equals(method.getName())) { return null; }
                throw new AssertionError("Unexpected result-set call: " + method.getName());
            });
        }

        private static <T> T proxy(Class<T> type, InvocationHandler handler) {
            return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler));
        }
    }
}
