package com.pms.dao;

import com.pms.database.DatabaseConnection;
import com.pms.model.Payment;
import com.pms.util.DateUtils;
import com.pms.util.ValidationUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** CRUD, filtering and revenue totals for payments. */
public class PaymentDAO {

    private static final String BASE_SELECT =
            "SELECT pm.*, t.full_name AS renter_name, p.property_name, p.property_code "
                    + "FROM payments pm "
                    + "LEFT JOIN renters t ON t.id = pm.tenant_id "
                    + "LEFT JOIN properties p ON p.id = pm.property_id ";

    public int create(Connection conn, Payment p) throws SQLException {
        String sql = "INSERT INTO payments (rent_id, tenant_id, property_id, amount, payment_date, payment_type, "
                + "payment_method, reference_number, status, notes, created_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, date('now','localtime'))";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindForWrite(ps, p);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    p.setId(id);
                    return id;
                }
            }
        }
        throw new SQLException("Unable to save this payment.");
    }

    public int create(Payment p) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return create(conn, p);
        }
    }

    public void update(Payment p) throws SQLException {
        String sql = "UPDATE payments SET rent_id=?, tenant_id=?, property_id=?, amount=?, payment_date=?, "
                + "payment_type=?, payment_method=?, reference_number=?, status=?, notes=? WHERE id=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindForWrite(ps, p);
            ps.setInt(11, p.getId());
            ps.executeUpdate();
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM payments WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public Optional<Payment> findById(int id) throws SQLException {
        String sql = BASE_SELECT + "WHERE pm.id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(map(rs));
                }
            }
        }
        return Optional.empty();
    }

    /** Filtered list: free text, date range, renter, property and status. */
    public List<Payment> search(String keyword, String from, String to, Integer tenantId,
                                Integer propertyId, String status) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT);
        List<Object> params = new ArrayList<>();
        sql.append("WHERE 1=1 ");
        if (ValidationUtils.isRequired(keyword)) {
            sql.append("AND (t.full_name LIKE ? OR p.property_name LIKE ? OR p.property_code LIKE ? "
                    + "OR pm.reference_number LIKE ? OR pm.payment_type LIKE ?) ");
            String like = "%" + keyword.trim() + "%";
            for (int i = 0; i < 5; i++) {
                params.add(like);
            }
        }
        if (ValidationUtils.isRequired(from)) {
            sql.append("AND pm.payment_date >= ? ");
            params.add(from.trim());
        }
        if (ValidationUtils.isRequired(to)) {
            sql.append("AND pm.payment_date <= ? ");
            params.add(to.trim());
        }
        if (tenantId != null) {
            sql.append("AND pm.tenant_id = ? ");
            params.add(tenantId);
        }
        if (propertyId != null) {
            sql.append("AND pm.property_id = ? ");
            params.add(propertyId);
        }
        if (ValidationUtils.isRequired(status) && !"All".equalsIgnoreCase(status)) {
            sql.append("AND pm.status = ? ");
            params.add(status);
        }
        sql.append("ORDER BY pm.payment_date DESC, pm.id DESC");

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Payment> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        }
    }

    public List<Payment> findByRent(int rentId) throws SQLException {
        String sql = BASE_SELECT + "WHERE pm.rent_id = ? ORDER BY pm.payment_date DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, rentId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Payment> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        }
    }

    /** Only PAID payments count as revenue. */
    public double totalPaid() throws SQLException {
        String sql = "SELECT COALESCE(SUM(amount),0) FROM payments WHERE status = 'Paid'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0;
        }
    }

    /** Revenue received in the current calendar month. */
    public double revenueThisMonth() throws SQLException {
        String sql = "SELECT COALESCE(SUM(amount),0) FROM payments "
                + "WHERE status = 'Paid' AND strftime('%Y-%m', payment_date) = strftime('%Y-%m', 'now','localtime')";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0;
        }
    }

    public double sumPaid(String from, String to) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COALESCE(SUM(amount),0) FROM payments WHERE status = 'Paid'");
        List<String> params = new ArrayList<>();
        if (ValidationUtils.isRequired(from)) {
            sql.append(" AND payment_date >= ?");
            params.add(from.trim());
        }
        if (ValidationUtils.isRequired(to)) {
            sql.append(" AND payment_date <= ?");
            params.add(to.trim());
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : 0;
            }
        }
    }

    public int countByStatus(String status) throws SQLException {
        String sql = "SELECT COUNT(*) FROM payments WHERE status = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM payments";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /** Paid amount per method - used by the payment report. */
    public Map<String, Double> paidByMethod() throws SQLException {
        Map<String, Double> map = new LinkedHashMap<>();
        String sql = "SELECT payment_method, COALESCE(SUM(amount),0) FROM payments WHERE status = 'Paid' "
                + "GROUP BY payment_method ORDER BY 2 DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString(1), rs.getDouble(2));
            }
        }
        return map;
    }

    /** Paid revenue for each of the last {@code months} calendar months (oldest first). */
    public Map<String, Double> revenueLastMonths(int months) throws SQLException {
        Map<String, Double> map = new LinkedHashMap<>();
        String sql = "SELECT strftime('%Y-%m', payment_date) AS ym, COALESCE(SUM(amount),0) "
                + "FROM payments WHERE status = 'Paid' AND payment_date >= date('now','localtime','start of month','-"
                + months + " months') "
                + "GROUP BY ym ORDER BY ym";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString(1), rs.getDouble(2));
            }
        }
        return map;
    }

    private void bindForWrite(PreparedStatement ps, Payment p) throws SQLException {
        ps.setObject(1, p.getRentId());
        ps.setObject(2, p.getTenantId());
        ps.setObject(3, p.getPropertyId());
        ps.setDouble(4, p.getAmount());
        ps.setString(5, DateUtils.toDb(p.getPaymentDate()));
        ps.setString(6, p.getPaymentType());
        ps.setString(7, p.getPaymentMethod());
        ps.setString(8, ValidationUtils.nullIfBlank(p.getReferenceNumber()));
        ps.setString(9, p.getStatus());
        ps.setString(10, ValidationUtils.nullIfBlank(p.getNotes()));
    }

    private Payment map(ResultSet rs) throws SQLException {
        Payment p = new Payment();
        p.setId(rs.getInt("id"));
        int rentId = rs.getInt("rent_id");
        p.setRentId(rs.wasNull() ? null : rentId);
        int tenantId = rs.getInt("tenant_id");
        p.setTenantId(rs.wasNull() ? null : tenantId);
        int propertyId = rs.getInt("property_id");
        p.setPropertyId(rs.wasNull() ? null : propertyId);
        p.setAmount(rs.getDouble("amount"));
        p.setPaymentDate(DateUtils.fromDb(rs.getString("payment_date")));
        p.setPaymentType(rs.getString("payment_type"));
        p.setPaymentMethod(rs.getString("payment_method"));
        p.setReferenceNumber(rs.getString("reference_number"));
        p.setStatus(rs.getString("status"));
        p.setNotes(rs.getString("notes"));
        p.setCreatedDate(DateUtils.fromDb(rs.getString("created_date")));
        p.setRenterName(rs.getString("renter_name"));
        p.setPropertyName(rs.getString("property_name"));
        p.setPropertyCode(rs.getString("property_code"));
        return p;
    }
}
