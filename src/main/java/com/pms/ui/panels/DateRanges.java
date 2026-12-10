package com.pms.ui.panels;

import com.pms.util.DateUtils;

import java.time.LocalDate;

/**
 * The "All time / This month / ..." range filter shared by the Payments and
 * Sales pages, converted to the {@code YYYY-MM-DD} strings the services expect.
 */
final class DateRanges {

    static final String[] OPTIONS = {"All time", "This month", "Last 3 months", "This year"};

    private DateRanges() {
    }

    /** @return {from, to} where either entry may be null (meaning "no limit"). */
    static String[] bounds(int selectedIndex) {
        LocalDate today = DateUtils.today();
        LocalDate from = null;
        LocalDate to = null;
        switch (selectedIndex) {
            case 1 -> from = today.withDayOfMonth(1);
            case 2 -> from = today.minusMonths(3).withDayOfMonth(1);
            case 3 -> from = today.withDayOfYear(1);
            default -> {
                return new String[]{null, null};
            }
        }
        return new String[]{DateUtils.toDb(from), DateUtils.toDb(to)};
    }
}
