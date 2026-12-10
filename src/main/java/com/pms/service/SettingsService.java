package com.pms.service;

import com.pms.database.DatabaseConnection;
import com.pms.database.DemoDataSeeder;

import java.sql.SQLException;

/**
 * Settings actions: reset the fictional demo records back to the first-run state.
 * User accounts (including the admin login) are kept.
 */
public class SettingsService {

    public void resetDemoData() throws SQLException {
        try {
            // Delete in child-first order so foreign keys stay happy.
            DatabaseConnection.inTransaction(conn -> {
                try (var stmt = conn.createStatement()) {
                    stmt.execute("DELETE FROM activities");
                    stmt.execute("DELETE FROM payments");
                    stmt.execute("DELETE FROM repairs");
                    stmt.execute("DELETE FROM sales");
                    stmt.execute("DELETE FROM rents");
                    stmt.execute("DELETE FROM properties");
                    stmt.execute("DELETE FROM renters");
                    stmt.execute("DELETE FROM owners");
                    // AUTOINCREMENT keeps counting after a DELETE, so the
                    // re-seeded rows would get ids 6, 7, ... while the seeder
                    // still references ids 1..n - the foreign keys would then
                    // fail. Clearing the counters makes the demo rows start
                    // at id 1 again, exactly like a first launch.
                    stmt.execute("DELETE FROM sqlite_sequence WHERE name IN ("
                            + "'owners', 'renters', 'properties', 'rents', "
                            + "'payments', 'sales', 'repairs', 'activities')");
                }
                return null;
            });
            DemoDataSeeder.seed();
        } catch (SQLException e) {
            throw e;
        } catch (Exception e) {
            throw new SQLException("Unable to reset the demo data", e);
        }
    }
}
