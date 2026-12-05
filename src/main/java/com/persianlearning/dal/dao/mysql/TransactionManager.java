package com.persianlearning.dal.dao.mysql;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;

// WP-02: ThreadLocal JDBC transaction manager for multi-client server concurrency (AR-DB-09, AR-CC-01)
public final class TransactionManager {

    private static final ThreadLocal<Connection> ACTIVE_CONNECTION = new ThreadLocal<>();

    private TransactionManager() {
    }

    public static void begin() throws SQLException {
        if (ACTIVE_CONNECTION.get() != null) {
            return;
        }
        Connection conn = MySQLConnectionFactory.openNewConnection();
        conn.setAutoCommit(false);
        ACTIVE_CONNECTION.set(conn);
    }

    public static void commit() throws SQLException {
        Connection conn = ACTIVE_CONNECTION.get();
        if (conn == null) {
            return;
        }
        try {
            conn.commit();
        } finally {
            cleanup(conn);
        }
    }

    public static void rollback() {
        Connection conn = ACTIVE_CONNECTION.get();
        if (conn == null) {
            return;
        }
        try {
            conn.rollback();
        } catch (SQLException ignored) {
        } finally {
            cleanup(conn);
        }
    }

    public static boolean isTransactionActive() {
        return ACTIVE_CONNECTION.get() != null;
    }

    // Returns a non-closing Connection proxy so existing DAO try-with-resources blocks
    // participate in the active transaction without closing the shared ThreadLocal connection early.
    static Connection getActiveConnectionProxy() {
        final Connection real = ACTIVE_CONNECTION.get();
        if (real == null) {
            return null;
        }
        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[] { Connection.class },
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                        if ("close".equals(method.getName())) {
                            return null;
                        }
                        return method.invoke(real, args);
                    }
                }
        );
    }

    private static void cleanup(Connection conn) {
        ACTIVE_CONNECTION.remove();
        try {
            conn.setAutoCommit(true);
        } catch (SQLException ignored) {
        }
        try {
            conn.close();
        } catch (SQLException ignored) {
        }
    }
}
