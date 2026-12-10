package com.pms.util;

import java.time.LocalDate;
import java.util.regex.Pattern;

/**
 * Reusable input checks shared by every dialog and service.
 * Each method returns true when the value is acceptable.
 */
public final class ValidationUtils {

    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^[0-9]{10}$");
    private static final Pattern PIN = Pattern.compile("^[0-9]{6}$");
    private static final Pattern ALPHANUMERIC_CODE = Pattern.compile("^[A-Za-z0-9-]+$");

    private ValidationUtils() {
    }

    public static boolean isRequired(String value) {
        return value != null && !value.trim().isEmpty();
    }

    public static boolean isEmail(String value) {
        if (!isRequired(value)) {
            return false;
        }
        return EMAIL.matcher(value.trim()).matches();
    }

    /** Email is optional - blank is treated as valid. */
    public static boolean isEmailOrBlank(String value) {
        return !isRequired(value) || isEmail(value);
    }

    public static boolean isPhone(String value) {
        return isRequired(value) && PHONE.matcher(value.trim()).matches();
    }

    public static boolean isPhoneOrBlank(String value) {
        return !isRequired(value) || isPhone(value);
    }

    public static boolean isPin(String value) {
        return isRequired(value) && PIN.matcher(value.trim()).matches();
    }

    public static boolean isPinOrBlank(String value) {
        return !isRequired(value) || isPin(value);
    }

    public static boolean isPositiveNumber(double value) {
        return !Double.isNaN(value) && value >= 0;
    }

    public static boolean isStrictlyPositive(double value) {
        return !Double.isNaN(value) && value > 0;
    }

    public static boolean isDate(String value) {
        return DateUtils.parseFlexible(value) != null;
    }

    public static boolean isDateOrBlank(String value) {
        return !isRequired(value) || DateUtils.parseFlexible(value) != null;
    }

    public static boolean isValidCode(String value) {
        return isRequired(value) && ALPHANUMERIC_CODE.matcher(value.trim()).matches();
    }

    public static boolean isDateRange(LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            return false;
        }
        return !end.isBefore(start);
    }

    public static boolean isLengthAtMost(String value, int max) {
        return value == null || value.trim().length() <= max;
    }

    /** Trims and returns null instead of an empty string (keeps the database tidy). */
    public static String nullIfBlank(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /** Returns the trimmed value or the given fallback when blank. */
    public static String valueOr(String value, String fallback) {
        if (isRequired(value)) {
            return value.trim();
        }
        return fallback;
    }
}
