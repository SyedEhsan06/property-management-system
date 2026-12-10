package com.pms.database;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Creates every table, index and constraint on first launch.
 * Safe to call repeatedly - all statements use IF NOT EXISTS.
 */
public final class DatabaseInitializer {

    private DatabaseInitializer() {
    }

    public static void initialize() throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            executeAll(connection, SCHEMA);
        }
    }

    /**
     * SQLite JDBC executes one statement at a time, so the script is split
     * before it is sent to the driver.
     */
    private static void executeAll(Connection connection, String script) throws SQLException {
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON");
            for (String raw : script.split(";")) {
                String sql = raw.trim();
                if (sql.isEmpty()) {
                    continue;
                }
                stmt.execute(sql);
            }
        }
    }

    private static final String SCHEMA = """
            CREATE TABLE IF NOT EXISTS users (
                id            INTEGER PRIMARY KEY AUTOINCREMENT,
                username      TEXT    NOT NULL UNIQUE,
                password_hash TEXT    NOT NULL,
                salt          TEXT    NOT NULL,
                full_name     TEXT    NOT NULL,
                role          TEXT    NOT NULL DEFAULT 'STAFF',
                created_date  TEXT    NOT NULL DEFAULT (date('now','localtime'))
            );

            CREATE TABLE IF NOT EXISTS owners (
                id           INTEGER PRIMARY KEY AUTOINCREMENT,
                full_name    TEXT    NOT NULL,
                phone        TEXT,
                email        TEXT,
                address      TEXT,
                city         TEXT,
                state        TEXT,
                pin          TEXT,
                id_type      TEXT,
                id_number    TEXT,
                notes        TEXT,
                created_date TEXT    NOT NULL DEFAULT (date('now','localtime'))
            );

            CREATE TABLE IF NOT EXISTS renters (
                id               INTEGER PRIMARY KEY AUTOINCREMENT,
                full_name        TEXT    NOT NULL,
                phone            TEXT,
                email            TEXT,
                address          TEXT,
                city             TEXT,
                state            TEXT,
                pin              TEXT,
                occupation       TEXT,
                id_type          TEXT,
                id_number        TEXT,
                emergency_contact TEXT,
                emergency_phone  TEXT,
                notes            TEXT,
                created_date     TEXT    NOT NULL DEFAULT (date('now','localtime'))
            );

            CREATE TABLE IF NOT EXISTS properties (
                id                INTEGER PRIMARY KEY AUTOINCREMENT,
                property_code     TEXT    NOT NULL UNIQUE,
                property_name     TEXT    NOT NULL,
                property_type     TEXT    NOT NULL,
                owner_id          INTEGER NOT NULL,
                address           TEXT,
                city              TEXT,
                state             TEXT,
                pin_code          TEXT,
                area              REAL    NOT NULL DEFAULT 0,
                bedrooms          INTEGER NOT NULL DEFAULT 0,
                bathrooms         INTEGER NOT NULL DEFAULT 0,
                floor             TEXT,
                furnished_status  TEXT    NOT NULL DEFAULT 'Unfurnished',
                property_value    REAL    NOT NULL DEFAULT 0,
                monthly_rent      REAL    NOT NULL DEFAULT 0,
                security_deposit  REAL    NOT NULL DEFAULT 0,
                status            TEXT    NOT NULL DEFAULT 'Available',
                description       TEXT,
                created_date      TEXT    NOT NULL,
                updated_date      TEXT    NOT NULL,
                FOREIGN KEY (owner_id) REFERENCES owners(id) ON DELETE RESTRICT
            );

            CREATE TABLE IF NOT EXISTS rents (
                id               INTEGER PRIMARY KEY AUTOINCREMENT,
                property_id      INTEGER NOT NULL,
                tenant_id        INTEGER NOT NULL,
                start_date       TEXT    NOT NULL,
                end_date         TEXT    NOT NULL,
                monthly_rent     REAL    NOT NULL,
                security_deposit REAL    NOT NULL DEFAULT 0,
                rent_due_day     INTEGER NOT NULL DEFAULT 5,
                status           TEXT    NOT NULL DEFAULT 'Pending',
                notes            TEXT,
                created_date     TEXT    NOT NULL,
                FOREIGN KEY (property_id) REFERENCES properties(id) ON DELETE RESTRICT,
                FOREIGN KEY (tenant_id)   REFERENCES renters(id)    ON DELETE RESTRICT
            );

            CREATE TABLE IF NOT EXISTS payments (
                id               INTEGER PRIMARY KEY AUTOINCREMENT,
                rent_id          INTEGER,
                tenant_id        INTEGER,
                property_id      INTEGER,
                amount           REAL    NOT NULL,
                payment_date     TEXT    NOT NULL,
                payment_type     TEXT    NOT NULL,
                payment_method   TEXT    NOT NULL,
                reference_number TEXT,
                status           TEXT    NOT NULL DEFAULT 'Paid',
                notes            TEXT,
                created_date     TEXT    NOT NULL DEFAULT (date('now','localtime')),
                FOREIGN KEY (rent_id)    REFERENCES rents(id)      ON DELETE SET NULL,
                FOREIGN KEY (tenant_id)  REFERENCES renters(id)    ON DELETE SET NULL,
                FOREIGN KEY (property_id) REFERENCES properties(id) ON DELETE SET NULL
            );

            CREATE TABLE IF NOT EXISTS sales (
                id             INTEGER PRIMARY KEY AUTOINCREMENT,
                property_id    INTEGER NOT NULL,
                buyer_name     TEXT    NOT NULL,
                buyer_phone    TEXT,
                buyer_email    TEXT,
                sale_price     REAL    NOT NULL,
                sale_date      TEXT    NOT NULL,
                staff_name     TEXT    NOT NULL,
                payment_status TEXT    NOT NULL DEFAULT 'Paid',
                notes          TEXT,
                created_date   TEXT    NOT NULL DEFAULT (date('now','localtime')),
                FOREIGN KEY (property_id) REFERENCES properties(id) ON DELETE RESTRICT
            );

            CREATE TABLE IF NOT EXISTS repairs (
                id              INTEGER PRIMARY KEY AUTOINCREMENT,
                property_id     INTEGER NOT NULL,
                tenant_id       INTEGER,
                issue           TEXT    NOT NULL,
                description     TEXT,
                request_date    TEXT    NOT NULL,
                priority        TEXT    NOT NULL DEFAULT 'Medium',
                status          TEXT    NOT NULL DEFAULT 'Open',
                assigned_staff  TEXT,
                estimated_cost  REAL    NOT NULL DEFAULT 0,
                actual_cost     REAL    NOT NULL DEFAULT 0,
                completion_date TEXT,
                notes           TEXT,
                created_date    TEXT    NOT NULL DEFAULT (date('now','localtime')),
                updated_date    TEXT,
                FOREIGN KEY (property_id) REFERENCES properties(id) ON DELETE RESTRICT,
                FOREIGN KEY (tenant_id)   REFERENCES renters(id)    ON DELETE SET NULL
            );

            CREATE TABLE IF NOT EXISTS activities (
                id           INTEGER PRIMARY KEY AUTOINCREMENT,
                user_id      INTEGER,
                actor        TEXT,
                action       TEXT    NOT NULL,
                entity_type  TEXT,
                entity_id    INTEGER,
                message      TEXT    NOT NULL,
                created_date TEXT    NOT NULL DEFAULT (datetime('now','localtime')),
                FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
            );

            CREATE INDEX IF NOT EXISTS idx_properties_owner    ON properties(owner_id);
            CREATE INDEX IF NOT EXISTS idx_properties_status   ON properties(status);
            CREATE INDEX IF NOT EXISTS idx_properties_city     ON properties(city);
            CREATE INDEX IF NOT EXISTS idx_properties_code     ON properties(property_code);
            CREATE INDEX IF NOT EXISTS idx_rents_property      ON rents(property_id);
            CREATE INDEX IF NOT EXISTS idx_rents_tenant        ON rents(tenant_id);
            CREATE INDEX IF NOT EXISTS idx_rents_status        ON rents(status);
            CREATE INDEX IF NOT EXISTS idx_payments_date       ON payments(payment_date);
            CREATE INDEX IF NOT EXISTS idx_payments_status     ON payments(status);
            CREATE INDEX IF NOT EXISTS idx_payments_renter     ON payments(tenant_id);
            CREATE INDEX IF NOT EXISTS idx_sales_property      ON sales(property_id);
            CREATE INDEX IF NOT EXISTS idx_repairs_property    ON repairs(property_id);
            CREATE INDEX IF NOT EXISTS idx_repairs_status      ON repairs(status);
            CREATE INDEX IF NOT EXISTS idx_activities_created  ON activities(created_date);
            """;
}
