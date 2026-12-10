package com.pms.util;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Money and number helpers. Values are stored as plain numbers, formatted only for display. */
public final class NumberUtils {

    private static final DecimalFormatSymbols IN_SYMBOLS =
            new DecimalFormatSymbols(Locale.US);

    /** Indian grouping: 45,00,000 */
    private static final DecimalFormat INR_FORMAT;

    static {
        INR_FORMAT = new DecimalFormat("#,##,##0.##", IN_SYMBOLS);
        INR_FORMAT.setGroupingSize(3);
        INR_FORMAT.setRoundingMode(RoundingMode.HALF_UP);
        // force the Indian lakh/crore grouping
        INR_FORMAT.setGroupingUsed(true);
    }

    private NumberUtils() {
    }

    /** Formats a number in Indian style: 45,00,000 */
    public static String formatGrouping(double value) {
        return indianFormat(value);
    }

    /** Formats money as Indian Rupees: Rs. 45,00,000 (ASCII rupee sign kept safe for CSV). */
    public static String formatRupees(double value) {
        return "\u20B9" + indianFormat(value);
    }

    private static String indianFormat(double value) {
        boolean negative = value < 0;
        double abs = Math.abs(value);
        long whole = (long) Math.floor(abs);
        double fraction = abs - whole;

        String digits = String.valueOf(whole);
        String wholePart;
        int n = digits.length();
        if (n <= 3) {
            wholePart = digits;
        } else {
            // last 3 digits form the first group, the rest are read in pairs from the right
            java.util.List<String> groups = new java.util.ArrayList<>();
            groups.add(digits.substring(n - 3));
            int end = n - 3;
            while (end > 0) {
                int start = Math.max(0, end - 2);
                groups.add(0, digits.substring(start, end));
                end = start;
            }
            wholePart = String.join(",", groups);
        }
        String result = wholePart;
        if (fraction > 0.0001) {
            String frac = new DecimalFormat("0.##", IN_SYMBOLS).format(fraction);
            result = wholePart + frac.substring(frac.indexOf('.'));
        }
        return (negative ? "-" : "") + result;
    }

    /** Parses a numeric field typed by the user; returns Double.NaN when not a number. */
    public static double parseNumber(String text) {
        if (text == null || text.isBlank()) {
            return Double.NaN;
        }
        String cleaned = text.trim().replace(",", "")
                .replace("\u20B9", "")
                .replace("Rs.", "")
                .replace("₹", "");
        try {
            return Double.parseDouble(cleaned);
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    /** Parses an integer field typed by the user; returns Integer.MIN_VALUE when not a number. */
    public static int parseInt(String text) {
        if (text == null || text.isBlank()) {
            return Integer.MIN_VALUE;
        }
        try {
            return Integer.parseInt(text.trim().replace(",", ""));
        } catch (NumberFormatException e) {
            return Integer.MIN_VALUE;
        }
    }

    public static boolean isPositive(double value) {
        return !Double.isNaN(value) && value >= 0;
    }
}
