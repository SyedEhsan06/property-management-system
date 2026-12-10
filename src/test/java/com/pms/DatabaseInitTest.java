package com.pms;

import com.pms.database.DatabaseConnection;
import com.pms.database.DatabaseInitializer;
import com.pms.database.DemoDataSeeder;
import com.pms.util.PasswordUtils;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Verifies schema creation, seeding and password hashing. */
class DatabaseInitTest {

    private static final List<String> TABLES = List.of(
            "users", "owners", "properties", "renters", "rents",
            "payments", "sales", "repairs", "activities");

    @BeforeAll
    static void setUp() throws Exception {
        DatabaseInitializer.initialize();
        DemoDataSeeder.ensureDefaultUser();
        DemoDataSeeder.seed();
    }

    @Test
    @DisplayName("All required tables exist")
    void tablesExist() throws Exception {
        for (String table : TABLES) {
            assertEquals(1, count("SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name='" + table + "'"),
                    "Missing table: " + table);
        }
    }

    @Test
    @DisplayName("Foreign keys are enforced on the connection")
    void foreignKeysEnabled() throws Exception {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("PRAGMA foreign_keys");
             ResultSet rs = ps.executeQuery()) {
            assertTrue(rs.next());
            assertEquals(1, rs.getInt(1), "PRAGMA foreign_keys must be ON");
        }
    }

    @Test
    @DisplayName("Demo data is seeded with realistic row counts")
    void demoDataSeeded() throws Exception {
        assertTrue(count("SELECT COUNT(*) FROM users") >= 1, "default user missing");
        assertTrue(count("SELECT COUNT(*) FROM owners") >= 5, "owners missing");
        assertTrue(count("SELECT COUNT(*) FROM properties") >= 10, "properties missing");
        assertTrue(count("SELECT COUNT(*) FROM renters") >= 5, "renters missing");
        assertTrue(count("SELECT COUNT(*) FROM rents") >= 5, "rents missing");
        assertTrue(count("SELECT COUNT(*) FROM payments") >= 10, "payments missing");
        assertTrue(count("SELECT COUNT(*) FROM sales") >= 1, "sales missing");
        assertTrue(count("SELECT COUNT(*) FROM repairs") >= 5, "repairs missing");
        assertTrue(count("SELECT COUNT(*) FROM activities") >= 5, "activities missing");
    }

    @Test
    @DisplayName("Exactly one ACTIVE rent per property (data integrity)")
    void noDuplicateActiveRents() throws Exception {
        assertEquals(0, count("SELECT COUNT(*) FROM (SELECT property_id FROM rents "
                + "WHERE status='Active' GROUP BY property_id HAVING COUNT(*) > 1)"));
    }

    @Test
    @DisplayName("Sold properties never carry an active rent")
    void soldPropertiesHaveNoActiveRent() throws Exception {
        assertEquals(0, count("SELECT COUNT(*) FROM properties p JOIN rents r ON r.property_id = p.id "
                + "WHERE p.status='Sold' AND r.status='Active'"));
    }

    @Test
    @DisplayName("Password is stored hashed, never in plain text")
    void passwordNeverStoredPlain() throws Exception {
        assertEquals(0, count("SELECT COUNT(*) FROM users WHERE password_hash = 'admin123'"),
                "plain text password found");
        String salt = null;
        String hash = null;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT salt, password_hash FROM users WHERE username='admin'");
             ResultSet rs = ps.executeQuery()) {
            assertTrue(rs.next());
            salt = rs.getString(1);
            hash = rs.getString(2);
        }
        assertTrue(PasswordUtils.verify("admin123", salt, hash), "stored hash does not match admin123");
    }

    private int count(String sql) throws Exception {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
