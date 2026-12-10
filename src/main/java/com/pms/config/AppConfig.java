package com.pms.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Central configuration for the Property Management System.
 * Everything is local and offline - no server, no cloud.
 */
public final class AppConfig {

    public static final String APP_NAME = "Property Management System";
    public static final String APP_VERSION = "1.0.0";

    /** Base folder where the SQLite database file lives. */
    private static final String DATABASE_FOLDER = "database";
    private static final String DATABASE_FILE = "property_management.db";

    /** Folder where CSV reports are written. */
    public static final String REPORTS_FOLDER = "reports";

    /**
     * Optional system properties that point the app at another folder.
     * The desktop app never sets them; the automated tests use them so they
     * run against a throw-away database instead of the demo data.
     */
    private static final String DATABASE_FOLDER_PROPERTY = "pms.database.folder";
    private static final String REPORTS_FOLDER_PROPERTY = "pms.reports.folder";

    private AppConfig() {
    }

    public static Path databaseFolder() {
        return folder(DATABASE_FOLDER_PROPERTY, DATABASE_FOLDER);
    }

    public static Path databaseFile() {
        return databaseFolder().resolve(DATABASE_FILE);
    }

    /** JDBC URL for the local SQLite file. Foreign keys are enabled per connection. */
    public static String jdbcUrl() {
        return "jdbc:sqlite:" + databaseFile();
    }

    public static Path reportsFolder() {
        return folder(REPORTS_FOLDER_PROPERTY, REPORTS_FOLDER);
    }

    /**
     * Resolves a data folder.
     *
     * <ol>
     *   <li>the system property, when set (used by the tests),</li>
     *   <li>otherwise a sub folder of the folder the program was started in -
     *       {@code ./database} when you run {@code java -jar} next to the
     *       project,</li>
     *   <li>otherwise a folder in the home directory. A double-clicked app
     *       starts in a folder it is not allowed to write to (on macOS that is
     *       {@code /}, on Windows that can be {@code Program Files}), so the
     *       data then goes to {@code ~/Property Management System/}.</li>
     * </ol>
     */
    private static Path folder(String property, String name) {
        String value = System.getProperty(property);
        if (value != null && !value.isBlank()) {
            return Paths.get(value).toAbsolutePath().normalize();
        }

        Path startFolder = Paths.get("").toAbsolutePath().normalize();
        if (Files.isWritable(startFolder)) {
            return startFolder.resolve(name);
        }

        Path home = Paths.get(System.getProperty("user.home", ".")).resolve(APP_NAME);
        return home.resolve(name).normalize();
    }

    /** Human readable place where the data of this installation lives. */
    public static Path dataRoot() {
        Path folder = databaseFolder();
        return folder.getParent() == null ? folder : folder.getParent();
    }
}
