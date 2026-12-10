package com.pms.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Dates are stored in SQLite as {@code YYYY-MM-DD} text and displayed the same way.
 */
public final class DateUtils {

    public static final DateTimeFormatter DB_DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    public static final DateTimeFormatter DB_DATETIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    public static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private DateUtils() {
    }

    /** Converts a LocalDate to the storage format, or null. */
    public static String toDb(LocalDate date) {
        return date == null ? null : date.format(DB_DATE);
    }

    /** Parses the storage format into a LocalDate, or null when blank/invalid. */
    public static LocalDate fromDb(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim(), DB_DATE);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Parses a user typed date such as "2026-09-30" or "30/09/2026". */
    public static LocalDate parseFlexible(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String text = value.trim();
        try {
            return LocalDate.parse(text, DB_DATE);
        } catch (DateTimeParseException ignored) {
            // fall through to the dd/MM/yyyy form
        }
        String[] parts = text.split("[/-]");
        if (parts.length == 3) {
            try {
                int day = Integer.parseInt(parts[0]);
                int month = Integer.parseInt(parts[1]);
                int year = Integer.parseInt(parts[2]);
                return LocalDate.of(year, month, day);
            } catch (RuntimeException e) {
                return null;
            }
        }
        return null;
    }

    public static String toDisplay(LocalDate date) {
        return date == null ? "" : date.format(DISPLAY);
    }

    public static String nowDateTime() {
        return LocalDateTime.now().format(DB_DATETIME);
    }

    public static LocalDate today() {
        return LocalDate.now();
    }

    public static String toDisplay(String dbValue) {
        return toDisplay(fromDb(dbValue));
    }
}
