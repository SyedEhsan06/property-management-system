package com.pms.database;

import com.pms.dao.UserDAO;
import com.pms.util.DateUtils;
import com.pms.util.PasswordUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Seeds fictional Indian demo data on the very first launch so the office
 * dashboard looks populated during a demonstration.
 *
 * All names, phone numbers and addresses are invented.
 */
public final class DemoDataSeeder {

    private DemoDataSeeder() {
    }

    /** Returns true when the database already contains data. */
    public static boolean isSeeded() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM properties");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() && rs.getInt(1) > 0;
        }
    }

    /** Creates the default login account when no users exist yet. */
    public static void ensureDefaultUser() throws SQLException {
        UserDAO users = new UserDAO();
        if (users.count() == 0) {
            users.create("admin", "admin123", "Office Admin", "ADMIN");
        }
    }

    /** Seeds everything inside one transaction. Safe to run only once. */
    public static void seed() throws SQLException {
        if (isSeeded()) {
            return;
        }
        try {
            DatabaseConnection.inTransaction(conn -> {
                List<Integer> ownerIds = seedOwners(conn);
                List<Integer> renterIds = seedRenters(conn);
                List<Integer> propertyIds = seedProperties(conn, ownerIds);
                List<Integer> rentIds = seedRents(conn, propertyIds, renterIds);
                List<Integer> paymentIds = seedPayments(conn, rentIds, renterIds, propertyIds);
                List<Integer> saleIds = seedSales(conn, propertyIds);
                List<Integer> repairIds = seedRepairs(conn, propertyIds, renterIds);

                Map<String, List<Integer>> ids = new java.util.HashMap<>();
                ids.put("OWNER", ownerIds);
                ids.put("RENTER", renterIds);
                ids.put("PROPERTY", propertyIds);
                ids.put("RENT", rentIds);
                ids.put("PAYMENT", paymentIds);
                ids.put("SALE", saleIds);
                ids.put("REPAIR", repairIds);
                seedActivities(conn, ids);
                return null;
            });
        } catch (SQLException e) {
            throw e;
        } catch (Exception e) {
            throw new SQLException("Unable to seed the demo data", e);
        }
    }

    // ------------------------------------------------------------------ owners

    private static final String[][] OWNERS = {
            {"Ramesh Prasad", "9876543210", "ramesh.prasad@example.in", "12/1 Gandhi Maidan Road", "Patna", "Bihar", "800001", "Aadhaar Card", "4521 7896 3312"},
            {"Sunita Devi", "9876501234", "sunita.devi@example.in", "45 Bhikhna Pahari", "Purnia", "Bihar", "854301", "Aadhaar Card", "7788 2211 9034"},
            {"Mahesh Jha", "9876512345", "mahesh.jha@example.in", "7 Kutchery Road", "Bhagalpur", "Bihar", "812001", "PAN Card", "BJKPM4567K"},
            {"Anita Sharma", "9876523450", "anita.sharma@example.in", "3 Hill Cart Road", "Siliguri", "West Bengal", "734001", "Aadhaar Card", "3390 5567 1128"},
            {"Vijay Verma", "9876534501", "vijay.verma@example.in", "88 Boring Road", "Patna", "Bihar", "800001", "PAN Card", "AVRPV9876L"}
    };

    private static List<Integer> seedOwners(Connection conn) throws SQLException {
        String sql = "INSERT INTO owners (full_name, phone, email, address, city, state, pin, id_type, id_number, created_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        LocalDate created = monthsAgo(14);
        List<Integer> ids = new ArrayList<>();
        for (String[] o : OWNERS) {
            ids.add(insertOne(conn, sql, o[0], o[1], o[2], o[3], o[4], o[5], o[6], o[7], o[8],
                    DateUtils.toDb(created)));
        }
        return ids;
    }

    // ---------------------------------------------------------------- renters

    private static final String[][] RENTERS = {
            {"Amit Kumar", "9123456780", "amit.kumar@example.in", "24 Kankarbagh Colony", "Patna", "Bihar", "800020", "Student", "Aadhaar Card", "9012 3456 7781", "Suresh Kumar", "9123456781"},
            {"Priya Singh", "9123456781", "priya.singh@example.in", "6 Mahesh Nagar", "Purnia", "Bihar", "854302", "Teacher", "Aadhaar Card", "9012 3456 7782", "Ravi Singh", "9123456782"},
            {"Sandeep Yadav", "9123456782", "sandeep.yadav@example.in", "11 Tilka Manjhi Road", "Siliguri", "West Bengal", "734002", "Engineer", "PAN Card", "CYRPY1234M", "Manoj Yadav", "9123456783"},
            {"Nisha Raj", "9123456783", "nisha.raj@example.in", "3/2 Red Cross Road", "Patna", "Bihar", "800001", "Nurse", "Aadhaar Card", "9012 3456 7784", "Alok Raj", "9123456784"},
            {"Rahul Mehta", "9123456784", "rahul.mehta@example.in", "19 Jagdeo Path", "Patna", "Bihar", "800014", "Business", "Driving Licence", "BR01 20190012345", "Neha Mehta", "9123456785"},
            {"Farhan Alam", "9123456785", "farhan.alam@example.in", "2 Adampur Colony", "Bhagalpur", "Bihar", "812002", "Accountant", "Aadhaar Card", "9012 3456 7786", "Zoya Alam", "9123456786"}
    };

    private static List<Integer> seedRenters(Connection conn) throws SQLException {
        String sql = "INSERT INTO renters (full_name, phone, email, address, city, state, pin, occupation, id_type, "
                + "id_number, emergency_contact, emergency_phone, created_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        LocalDate created = monthsAgo(12);
        List<Integer> ids = new ArrayList<>();
        for (String[] t : RENTERS) {
            ids.add(insertOne(conn, sql, t[0], t[1], t[2], t[3], t[4], t[5], t[6], t[7], t[8], t[9], t[10],
                    t[11], DateUtils.toDb(created)));
        }
        return ids;
    }

    // ------------------------------------------------------------- properties

    // code, name, type, ownerId(1-based), address, city, state, pin, area, beds, baths,
    // floor, furnished, value, monthlyRent, deposit, status
    private static final String[][] PROPERTIES = {
            {"P-1001", "Ganga Residency 2BHK", "Apartment", "1", "Flat 302, Ganga Residency, Bypass Road", "Patna", "Bihar", "800001", "1050", "2", "2", "3rd", "Semi Furnished", "4500000", "18000", "50000", "Available"},
            {"P-1002", "Sunrise Villa", "Villa", "1", "Plot 7, Sunrise Enclave, Kankarbagh", "Patna", "Bihar", "800020", "2400", "4", "3", "Ground", "Fully Furnished", "12000000", "35000", "200000", "Rented"},
            {"P-1003", "Market Road Shop", "Shop", "2", "Shop 14, Market Road, Bihar More", "Purnia", "Bihar", "854301", "600", "0", "1", "Ground", "Unfurnished", "3000000", "22000", "150000", "Rented"},
            {"P-1004", "Ganges View Flat", "Apartment", "3", "Flat 105, Ganges View, Kamla Nagar", "Bhagalpur", "Bihar", "812001", "980", "2", "2", "1st", "Unfurnished", "3800000", "15000", "45000", "Available"},
            {"P-1005", "Station Road Office", "Office", "4", "2nd Floor, Station Road, Near Siliguri Junction", "Siliguri", "West Bengal", "734001", "1800", "0", "3", "2nd", "Fully Furnished", "9000000", "45000", "300000", "Rented"},
            {"P-1006", "Krishna House", "House", "2", "31 Krishna Nagar, Purnia", "Purnia", "Bihar", "854301", "1600", "3", "2", "Ground", "Semi Furnished", "5500000", "16000", "100000", "Sold"},
            {"P-1007", "City Mall Showroom", "Commercial", "5", "City Mall, Exhibition Road", "Patna", "Bihar", "800001", "3200", "0", "4", "1st", "Unfurnished", "25000000", "60000", "500000", "Under Repair"},
            {"P-1008", "Gandhi Nagar Plot", "Land", "3", "Ward 4, Gandhi Nagar", "Bhagalpur", "Bihar", "812002", "4500", "0", "0", "0", "Unfurnished", "2500000", "0", "0", "Available"},
            {"P-1009", "Lake Side Flat 3BHK", "Apartment", "4", "Flat 401, Lake Side Apartments", "Siliguri", "West Bengal", "734002", "1450", "3", "2", "4th", "Fully Furnished", "7200000", "28000", "200000", "Reserved"},
            {"P-1010", "Ranipur Warehouse", "Warehouse", "5", "Ranipur Industrial Area", "Patna", "Bihar", "800003", "5000", "0", "2", "Ground", "Unfurnished", "11000000", "40000", "400000", "Rented"},
            {"P-1011", "Nehru Colony 1BHK", "Apartment", "1", "Flat 12, Nehru Colony", "Patna", "Bihar", "800013", "620", "1", "1", "2nd", "Unfurnished", "2800000", "12000", "35000", "Sold"},
            {"P-1012", "Tulsi Park House", "House", "2", "Tulsi Park Road, Purnia", "Purnia", "Bihar", "854301", "1250", "3", "2", "Ground", "Semi Furnished", "4200000", "16000", "80000", "Available"}
    };

    private static List<Integer> seedProperties(Connection conn, List<Integer> ownerIds) throws SQLException {
        String sql = "INSERT INTO properties (property_code, property_name, property_type, owner_id, address, city, state, "
                + "pin_code, area, bedrooms, bathrooms, floor, furnished_status, property_value, monthly_rent, "
                + "security_deposit, status, description, created_date, updated_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < PROPERTIES.length; i++) {
            String[] p = PROPERTIES[i];
            ids.add(insertOne(conn, sql,
                    p[0], p[1], p[2], idOf(ownerIds, Integer.parseInt(p[3])),
                    p[4], p[5], p[6], p[7],
                    Double.parseDouble(p[8]), Integer.parseInt(p[9]), Integer.parseInt(p[10]),
                    p[11], p[12],
                    Double.parseDouble(p[13]), Double.parseDouble(p[14]), Double.parseDouble(p[15]),
                    p[16], "Fictional demo property added during project setup.",
                    DateUtils.toDb(monthsAgo(12 - Math.min(i, 11))),
                    DateUtils.toDb(monthsAgo(Math.max(0, 3 - i)))));
        }
        return ids;
    }

    // ------------------------------------------------------------------ rents

    private static List<Integer> seedRents(Connection conn, List<Integer> propertyIds,
                                           List<Integer> renterIds) throws SQLException {
        String sql = "INSERT INTO rents (property_id, tenant_id, start_date, end_date, monthly_rent, security_deposit, "
                + "rent_due_day, status, notes, created_date) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        // propertyIndex, renterIndex, start, end, rent, deposit, dueDay, status
        String[][] rents = {
                {"2", "1", DateUtils.toDb(monthsAgo(8)), DateUtils.toDb(monthsFromNow(4)), "35000", "200000", "5", "Active"},
                {"3", "2", DateUtils.toDb(monthsAgo(6)), DateUtils.toDb(monthsFromNow(6)), "22000", "150000", "7", "Active"},
                {"5", "3", DateUtils.toDb(monthsAgo(5)), DateUtils.toDb(monthsFromNow(7)), "45000", "300000", "1", "Active"},
                {"10", "4", DateUtils.toDb(monthsAgo(3)), DateUtils.toDb(monthsFromNow(9)), "40000", "400000", "10", "Active"},
                {"1", "5", DateUtils.toDb(monthsAgo(20)), DateUtils.toDb(monthsAgo(8)), "17000", "50000", "5", "Expired"},
                {"4", "6", DateUtils.toDb(monthsAgo(10)), DateUtils.toDb(monthsAgo(2)), "15000", "45000", "5", "Terminated"},
                {"12", "1", DateUtils.toDb(monthsFromNow(1)), DateUtils.toDb(monthsFromNow(13)), "16000", "80000", "5", "Pending"}
        };

        List<Integer> ids = new ArrayList<>();
        for (String[] r : rents) {
            ids.add(insertOne(conn, sql,
                    idOf(propertyIds, Integer.parseInt(r[0])), idOf(renterIds, Integer.parseInt(r[1])),
                    r[2], r[3], Double.parseDouble(r[4]), Double.parseDouble(r[5]),
                    Integer.parseInt(r[6]), r[7], "Demo rent agreement.", r[2]));
        }
        return ids;
    }

    // --------------------------------------------------------------- payments

    private static List<Integer> seedPayments(Connection conn, List<Integer> rentIds,
                                              List<Integer> renterIds, List<Integer> propertyIds) throws SQLException {
        String sql = "INSERT INTO payments (rent_id, tenant_id, property_id, amount, payment_date, payment_type, "
                + "payment_method, reference_number, status, notes, created_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        // rentIndex, tenantIndex, propertyIndex, amount, day, monthOffset, type, method, ref, status
        Object[][] payments = {
                {2, 1, 2, 35000.0, 5, 0, "Rent", "UPI", "UPI-908123", "Paid"},
                {2, 1, 2, 35000.0, 5, -1, "Rent", "UPI", "UPI-807114", "Paid"},
                {2, 1, 2, 35000.0, 5, -2, "Rent", "Cash", "CASH-5512", "Paid"},
                {3, 2, 3, 22000.0, 7, 0, "Rent", "Bank Transfer", "NEFT-77120", "Paid"},
                {3, 2, 3, 22000.0, 7, -1, "Rent", "Bank Transfer", "NEFT-76019", "Paid"},
                {4, 3, 5, 45000.0, 1, 0, "Rent", "UPI", "UPI-912455", "Paid"},
                {4, 3, 5, 45000.0, 1, -1, "Rent", "Card", "CARD-3342", "Paid"},
                {5, 4, 10, 40000.0, 10, 0, "Rent", "Bank Transfer", "IMPS-55219", "Pending"},
                {5, 4, 10, 40000.0, 10, -1, "Rent", "Cash", "CASH-6621", "Paid"},
                {2, 1, 2, 200000.0, 5, -8, "Security Deposit", "Bank Transfer", "NEFT-55100", "Paid"},
                {3, 2, 3, 150000.0, 7, -6, "Security Deposit", "UPI", "UPI-55210", "Paid"},
                {4, 3, 5, 300000.0, 1, -5, "Security Deposit", "Bank Transfer", "RTGS-88001", "Paid"},
                {5, 4, 10, 400000.0, 10, -3, "Security Deposit", "Bank Transfer", "RTGS-88456", "Paid"},
                {null, 5, 1, 17000.0, 5, -9, "Rent", "Cash", "CASH-4411", "Paid"},
                {null, 6, 4, 15000.0, 5, -4, "Rent", "UPI", "UPI-77112", "Refunded"},
                {null, null, 7, 25000.0, 12, 0, "Repair", "UPI", "UPI-99001", "Paid"},
                {null, null, 7, 18000.0, 20, -1, "Repair", "Bank Transfer", "NEFT-99112", "Failed"}
        };

        List<Integer> ids = new ArrayList<>();
        for (Object[] p : payments) {
            String day = DateUtils.toDb(dayInMonth((Integer) p[5], (Integer) p[4]));
            ids.add(insertOne(conn, sql,
                    idOf(rentIds, (Integer) p[0]), idOf(renterIds, (Integer) p[1]),
                    idOf(propertyIds, (Integer) p[2]), (Double) p[3], day,
                    (String) p[6], (String) p[7], (String) p[8], (String) p[9],
                    "Demo payment record.", day));
        }
        return ids;
    }

    // ------------------------------------------------------------------ sales

    private static List<Integer> seedSales(Connection conn, List<Integer> propertyIds) throws SQLException {
        String sql = "INSERT INTO sales (property_id, buyer_name, buyer_phone, buyer_email, sale_price, sale_date, "
                + "staff_name, payment_status, notes, created_date) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        Object[][] sales = {
                {6, "Deepak Mishra", "9334455661", "deepak.mishra@example.in", 5800000.0, DateUtils.toDb(monthsAgo(4)), "Anil Kumar", "Paid", "Full payment received."},
                {11, "Kavita Kumari", "9334455662", "kavita.kumari@example.in", 2950000.0, DateUtils.toDb(monthsAgo(1)), "Anil Kumar", "Partly Paid", "Balance due in 30 days."}
        };
        List<Integer> ids = new ArrayList<>();
        for (Object[] s : sales) {
            ids.add(insertOne(conn, sql,
                    idOf(propertyIds, (Integer) s[0]), (String) s[1], (String) s[2], (String) s[3],
                    (Double) s[4], (String) s[5], (String) s[6], (String) s[7], (String) s[8], (String) s[5]));
        }
        return ids;
    }

    // ---------------------------------------------------------------- repairs

    private static List<Integer> seedRepairs(Connection conn, List<Integer> propertyIds,
                                             List<Integer> renterIds) throws SQLException {
        String sql = "INSERT INTO repairs (property_id, tenant_id, issue, description, request_date, priority, status, "
                + "assigned_staff, estimated_cost, actual_cost, completion_date, notes, created_date, updated_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, date('now','localtime'), date('now','localtime'))";
        Object[][] repairs = {
                {7, null, "Water leakage in showroom ceiling", "Seepage near the main display area after the monsoon.",
                        monthsAgo(1), "Urgent", "In Progress", "Rakesh Painter", 45000.0, 0.0, null},
                {2, 1, "Air conditioner not cooling", "Bedroom AC stops cooling after 30 minutes.",
                        daysAgo(6), "High", "Open", null, 4500.0, 0.0, null},
                {5, 3, "Wi-Fi network drops frequently", "Internet disconnects during office hours.",
                        daysAgo(4), "Medium", "Assigned", "Amit Electrician", 2500.0, 0.0, null},
                {3, 2, "Shutter motor repair", "Rolling shutter does not open fully.",
                        daysAgo(20), "Low", "Completed", "Suresh Mechanics", 3500.0, 3200.0, daysAgo(14)},
                {10, 4, "Damaged floor tiles", "Two tiles cracked near the loading bay.",
                        daysAgo(30), "Medium", "Completed", "Rakesh Painter", 2800.0, 2800.0, daysAgo(22)},
                {1, null, "Broken window pane", "Kitchen window glass cracked.",
                        daysAgo(2), "High", "Open", null, 1800.0, 0.0, null},
                {5, 3, "Parking light bulb gone", "Basement light not working.",
                        daysAgo(40), "Low", "Cancelled", null, 500.0, 0.0, null}
        };
        List<Integer> ids = new ArrayList<>();
        for (Object[] r : repairs) {
            ids.add(insertOne(conn, sql,
                    idOf(propertyIds, (Integer) r[0]), idOf(renterIds, (Integer) r[1]),
                    (String) r[2], (String) r[3], DateUtils.toDb((LocalDate) r[4]),
                    (String) r[5], (String) r[6], (String) r[7],
                    (Double) r[8], (Double) r[9],
                    r[10] == null ? null : DateUtils.toDb((LocalDate) r[10]),
                    "Demo repair record."));
        }
        return ids;
    }

    // ------------------------------------------------------------- activities

    private static void seedActivities(Connection conn, Map<String, List<Integer>> ids) throws SQLException {
        String sql = "INSERT INTO activities (user_id, actor, action, entity_type, entity_id, message, created_date) "
                + "VALUES (1, ?, ?, ?, ?, ?, ?)";
        Object[][] rows = {
                {"Office Admin", "LOGIN", "USER", 1, "Office Admin logged in", dateTimeDaysAgo(0, 9, 15)},
                {"Anil Kumar", "CREATE", "PROPERTY", 12, "Property added: Tulsi Park House", dateTimeDaysAgo(1, 16, 40)},
                {"Anil Kumar", "CREATE", "REPAIR", 6, "Repair request created: Broken window pane", dateTimeDaysAgo(2, 11, 5)},
                {"Anil Kumar", "UPDATE", "RENT", 6, "Rent agreement marked as Terminated", dateTimeDaysAgo(2, 12, 30)},
                {"Office Admin", "PAYMENT", "PAYMENT", 16, "Payment received: \u20B925,000 for City Mall Showroom", dateTimeDaysAgo(3, 10, 20)},
                {"Anil Kumar", "CREATE", "SALE", 2, "Property sold: Nehru Colony 1BHK", dateTimeDaysAgo(5, 14, 10)},
                {"Anil Kumar", "UPDATE", "REPAIR", 4, "Repair completed: Shutter motor repair", dateTimeDaysAgo(6, 17, 0)},
                {"Office Admin", "CREATE", "RENTER", 6, "Renter added: Farhan Alam", dateTimeDaysAgo(9, 13, 45)},
                {"Anil Kumar", "CREATE", "RENT", 4, "Rent agreement created: Ranipur Warehouse", dateTimeDaysAgo(12, 10, 0)},
                {"Anil Kumar", "CREATE", "PROPERTY", 10, "Property added: Ranipur Warehouse", dateTimeDaysAgo(14, 15, 25)},
                {"Office Admin", "PAYMENT", "PAYMENT", 10, "Security deposit received: \u20B92,00,000", dateTimeDaysAgo(30, 9, 5)},
                {"Anil Kumar", "CREATE", "OWNER", 5, "Owner added: Vijay Verma", dateTimeDaysAgo(45, 11, 30)}
        };
        for (Object[] r : rows) {
            String type = (String) r[2];
            // user_id and entity "USER" always mean the seeded admin account
            Integer entity = "USER".equals(type)
                    ? (Integer) r[3]
                    : idOf(ids.getOrDefault(type, List.of()), (Integer) r[3]);
            insertOne(conn, sql, (String) r[0], (String) r[1], type, entity, (String) r[4], (String) r[5]);
        }
    }

    // ---------------------------------------------------------------- helpers

    /**
     * Inserts one row and returns its real id.
     *
     * <p>The demo data references other rows by position ("the 3rd property").
     * Using the id that the database actually handed out keeps the references
     * correct even when the id counters are not at 1 - after a data reset, for
     * example.</p>
     */
    private static Integer insertOne(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                Object value = params[i];
                if (value == null) {
                    ps.setObject(i + 1, null);
                } else if (value instanceof String text) {
                    ps.setString(i + 1, text);
                } else if (value instanceof Integer number) {
                    ps.setInt(i + 1, number);
                } else if (value instanceof Double number) {
                    ps.setDouble(i + 1, number);
                } else if (value instanceof LocalDate date) {
                    ps.setString(i + 1, DateUtils.toDb(date));
                } else {
                    ps.setObject(i + 1, value);
                }
            }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : null;
            }
        }
    }

    /** Maps a 1-based position in the demo arrays to the id the database gave. */
    private static Integer idOf(List<Integer> ids, Integer position) {
        if (position == null) {
            return null;
        }
        int index = position - 1;
        if (index < 0 || index >= ids.size()) {
            return null;
        }
        return ids.get(index);
    }

    private static LocalDate monthsAgo(int months) {
        return LocalDate.now().minusMonths(months);
    }

    private static LocalDate monthsFromNow(int months) {
        return LocalDate.now().plusMonths(months);
    }

    private static LocalDate daysAgo(int days) {
        return LocalDate.now().minusDays(days);
    }

    /** A date with the given day inside the month {@code monthOffset} months from now. */
    private static LocalDate dayInMonth(int monthOffset, int day) {
        LocalDate base = LocalDate.now().plusMonths(monthOffset);
        int safeDay = Math.min(Math.max(1, day), base.lengthOfMonth());
        return base.withDayOfMonth(safeDay);
    }

    private static String dateTimeDaysAgo(int days, int hour, int minute) {
        LocalDate d = LocalDate.now().minusDays(days);
        return String.format("%s %02d:%02d:00", DateUtils.toDb(d), hour, minute);
    }
}
