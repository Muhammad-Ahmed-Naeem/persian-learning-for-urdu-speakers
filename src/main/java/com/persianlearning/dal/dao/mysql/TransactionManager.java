package com.persianlearning.dal.dao.mysql;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;

/** Owns the JDBC transaction for one server request on the current thread. */
public final class TransactionManager {

    private static final ThreadLocal<TransactionManager> ACTIVE = new ThreadLocal<>();

    private final Connection connection;
    private boolean rollbackOnly;

    private TransactionManager(Connection connection) {
        this.connection = connection;
    }

    public static void begin() throws SQLException {
        if (isTransactionActive()) {
            return;
        }
        Connection connection = MySQLConnectionFactory.openNewConnection();
        try {
            connection.setAutoCommit(false);
            ACTIVE.set(new TransactionManager(connection));
        } catch (SQLException failure) {
            try {
                connection.close();
            } catch (SQLException closeFailure) {
                failure.addSuppressed(closeFailure);
            }
            throw failure;
        }
    }

    public static void commit() throws SQLException {
        TransactionManager transaction = ACTIVE.get();
        if (transaction == null) {
            return;
        }
        try {
            if (transaction.rollbackOnly) {
                throw new SQLException("A participating DAO requested rollback.");
            }
            transaction.connection.commit();
        } catch (SQLException failure) {
            try {
                transaction.connection.rollback();
            } catch (SQLException rollbackFailure) {
                failure.addSuppressed(rollbackFailure);
            }
            throw failure;
        } finally {
            transaction.close();
        }
    }

    public static void rollback() {
        TransactionManager transaction = ACTIVE.get();
        if (transaction == null) {
            return;
        }
        try {
            transaction.connection.rollback();
        } catch (SQLException ignored) {
            // Always discard this dedicated connection.
        } finally {
            transaction.close();
        }
    }

    public static boolean isTransactionActive() {
        return ACTIVE.get() != null;
    }

    static Connection getActiveConnectionProxy() {
        TransactionManager transaction = ACTIVE.get();
        if (transaction == null) {
            return null;
        }
        return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                new Class<?>[] { Connection.class }, transaction::invokeBorrowed);
    }

    private Object invokeBorrowed(Object proxy, Method method, Object[] args) throws Throwable {
        // Standalone DAOs can manage their own transactions. Inside a server request
        // only the owner may finish the transaction or release its connection.
        switch (method.getName()) {
            case "close":
            case "setAutoCommit":
            case "commit":
                return null;
            case "rollback":
                if (method.getParameterCount() == 0) {
                    rollbackOnly = true;
                    return null;
                }
                break; // A rollback to a JDBC savepoint stays within the transaction.
            default:
                break;
        }
        try {
            return method.invoke(connection, args);
        } catch (InvocationTargetException failure) {
            throw failure.getCause();
        }
    }

    private void close() {
        ACTIVE.remove();
        try {
            connection.close();
        } catch (SQLException ignored) {
            // The connection is never pooled or reused.
        }
    }
}
