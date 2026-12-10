package com.pms.database;

import com.pms.config.AppConfig;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Opens SQLite connections for the local database file.
 * Every connection has {@code PRAGMA foreign_keys = ON} applied.
 */
public final class DatabaseConnection {

    private DatabaseConnection() {
    }

    /** Creates the database folder if needed and returns a fresh connection. */
    public static Connection getConnection() throws SQLException {
        try {
            Path folder = AppConfig.databaseFolder();
            Files.createDirectories(folder);
        } catch (Exception e) {
            throw new SQLException("Unable to create database folder: " + AppConfig.databaseFolder(), e);
        }

        Connection connection = DriverManager.getConnection(AppConfig.jdbcUrl());
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON");
        }
        return connection;
    }

    /**
     * Runs the given work inside a transaction.
     * Commits on success, rolls back on any failure so the database is never
     * half-updated. Business exceptions (such as a broken rule) travel back to
     * the caller unchanged after the rollback.
     */
    @FunctionalInterface
    public interface TransactionWork<T> {
        T run(Connection connection) throws Exception;
    }

    public static <T> T inTransaction(TransactionWork<T> work) throws Exception {
        try (Connection connection = getConnection()) {
            connection.setAutoCommit(false);
            try {
                T result = work.run(connection);
                connection.commit();
                return result;
            } catch (Exception e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    e.addSuppressed(rollbackFailure);
                }
                throw e;
            }
        }
    }
}
