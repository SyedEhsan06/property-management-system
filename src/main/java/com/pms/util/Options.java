package com.pms.util;

/**
 * Every drop-down list in the application.
 * Kept in one place so the UI and the database always agree.
 */
public final class Options {

    private Options() {
    }

    // ----- Property -----
    public static final String[] PROPERTY_TYPES = {
            "Apartment", "House", "Villa", "Commercial", "Office",
            "Shop", "Warehouse", "Land", "Other"
    };

    public static final String[] PROPERTY_STATUSES = {
            "Available", "Rented", "Sold", "Under Repair", "Reserved"
    };

    public static final String[] FURNISHED_STATUSES = {
            "Unfurnished", "Semi Furnished", "Fully Furnished"
    };

    // ----- Rent -----
    public static final String[] RENT_STATUSES = {"Active", "Expired", "Terminated", "Pending"};

    /** Matches how a status was written the first time (Active == ACTIVE). */
    public static boolean same(String a, String b) {
        return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
    }

    // ----- Payments -----
    public static final String[] PAYMENT_TYPES = {"Rent", "Security Deposit", "Repair", "Other"};
    public static final String[] PAYMENT_METHODS = {"Cash", "UPI", "Bank Transfer", "Card", "Other"};
    public static final String[] PAYMENT_STATUSES = {"Paid", "Pending", "Failed", "Refunded"};

    // ----- Repairs -----
    public static final String[] REPAIR_PRIORITIES = {"Low", "Medium", "High", "Urgent"};
    public static final String[] REPAIR_STATUSES = {"Open", "Assigned", "In Progress", "Completed", "Cancelled"};

    // ----- Sales -----
    public static final String[] SALE_PAYMENT_STATUSES = {"Paid", "Pending", "Partly Paid"};

    // ----- People -----
    public static final String[] ID_TYPES = {"Aadhaar Card", "PAN Card", "Driving Licence", "Voter ID", "Passport", "Other"};
    public static final String[] STATES = {"Bihar", "Jharkhand", "West Bengal", "Assam", "Odisha", "Uttar Pradesh", "Other"};

    public static final String[] FILTER_ALL = {"All"};

    /** Builds a "All + items" combo model for filters. */
    public static String[] withAll(String[] items) {
        String[] result = new String[items.length + 1];
        result[0] = "All";
        System.arraycopy(items, 0, result, 1, items.length);
        return result;
    }
}
