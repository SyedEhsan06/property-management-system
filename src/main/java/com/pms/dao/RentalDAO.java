package com.pms.dao;

import com.pms.database.DatabaseConnection;
import com.pms.model.Rental;
import com.pms.util.DateUtils;
import com.pms.util.ValidationUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** CRUD for rent agreements. Writes participate in service level transactions. */
public class RentalDAO {

    private static final String BASE_SELECT =
            "SELECT r.*, p.property_code, p.property_name, p.city AS property_city, "
                    + "t.full_name AS tenant_name, t.phone AS tenant_phone "
                    + "FROM rents r "
                    + "JOIN properties p ON p.id = r.property_id "
                    + "JOIN renters t  ON t.id = r.tenant_id ";

    public int create(Connection conn, Rental r) throws SQLException {
        String sql = "INSERT INTO rents (property_id, tenant_id, start_date, end_date, monthly_rent, "
                + "security_deposit, rent_due_day, status, notes, created_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, date('now','localtime'))";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, r.getPropertyId());
            ps.setInt(2, r.getTenantId());
            ps.setString(3, DateUtils.toDb(r.getStartDate()));
            ps.setString(4, DateUtils.toDb(r.getEndDate()));
            ps.setDouble(5, r.getMonthlyRent());
            ps.setDouble(6, r.getSecurityDeposit());
            ps.setInt(7, r.getRentDueDay());
            ps.setString(8, r.getStatus());
            ps.setString(9, ValidationUtils.nullIfBlank(r.getNotes()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    r.setId(id);
                    return id;
                }
            }
        }
        throw new SQLException("Unable to save this rent record.");
    }

    public void update(Connection conn, Rental r) throws SQLException {
        String sql = "UPDATE rents SET property_id=?, tenant_id=?, start_date=?, end_date=?, monthly_rent=?, "
                + "security_deposit=?, rent_due_day=?, status=?, notes=? WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, r.getPropertyId());
            ps.setInt(2, r.getTenantId());
            ps.setString(3, DateUtils.toDb(r.getStartDate()));
            ps.setString(4, DateUtils.toDb(r.getEndDate()));
            ps.setDouble(5, r.getMonthlyRent());
            ps.setDouble(6, r.getSecurityDeposit());
            ps.setInt(7, r.getRentDueDay());
            ps.setString(8, r.getStatus());
            ps.setString(9, ValidationUtils.nullIfBlank(r.getNotes()));
            ps.setInt(10, r.getId());
            ps.executeUpdate();
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM rents WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public Optional<Rental> findById(int id) throws SQLException {
        String sql = BASE_SELECT + "WHERE r.id = ?";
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

    /** A property may only ever have one rent in the Active state. */
    public boolean hasActiveRent(Connection conn, int propertyId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM rents WHERE property_id = ? AND status = 'Active'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, propertyId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public Optional<Rental> findActiveByProperty(int propertyId) throws SQLException {
        String sql = BASE_SELECT + "WHERE r.property_id = ? AND r.status = 'Active' ORDER BY r.id DESC LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, propertyId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(map(rs));
                }
            }
        }
        return Optional.empty();
    }

    public List<Rental> search(String keyword, String status) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT);
        List<String> params = new ArrayList<>();
        sql.append("WHERE 1=1 ");
        if (ValidationUtils.isRequired(keyword)) {
            sql.append("AND (p.property_name LIKE ? OR p.property_code LIKE ? OR t.full_name LIKE ? OR p.city LIKE ?) ");
            String like = "%" + keyword.trim() + "%";
            for (int i = 0; i < 4; i++) {
                params.add(like);
            }
        }
        if (ValidationUtils.isRequired(status) && !"All".equalsIgnoreCase(status)) {
            sql.append("AND r.status = ? ");
            params.add(status);
        }
        sql.append("ORDER BY r.id DESC");
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Rental> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        }
    }

    public List<Rental> findByTenant(int tenantId) throws SQLException {
        String sql = BASE_SELECT + "WHERE r.tenant_id = ? ORDER BY r.id DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tenantId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Rental> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        }
    }

    public int countByStatus(String status) throws SQLException {
        String sql = "SELECT COUNT(*) FROM rents WHERE status = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** Sum of the monthly rent of every active agreement. */
    public double sumActiveMonthlyRent() throws SQLException {
        String sql = "SELECT COALESCE(SUM(monthly_rent), 0) FROM rents WHERE status = 'Active'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0;
        }
    }

    private Rental map(ResultSet rs) throws SQLException {
        Rental r = new Rental();
        r.setId(rs.getInt("id"));
        r.setPropertyId(rs.getInt("property_id"));
        r.setTenantId(rs.getInt("tenant_id"));
        r.setStartDate(DateUtils.fromDb(rs.getString("start_date")));
        r.setEndDate(DateUtils.fromDb(rs.getString("end_date")));
        r.setMonthlyRent(rs.getDouble("monthly_rent"));
        r.setSecurityDeposit(rs.getDouble("security_deposit"));
        r.setRentDueDay(rs.getInt("rent_due_day"));
        r.setStatus(rs.getString("status"));
        r.setNotes(rs.getString("notes"));
        r.setCreatedDate(DateUtils.fromDb(rs.getString("created_date")));
        r.setPropertyCode(rs.getString("property_code"));
        r.setPropertyName(rs.getString("property_name"));
        r.setPropertyCity(rs.getString("property_city"));
        r.setTenantName(rs.getString("tenant_name"));
        r.setTenantPhone(rs.getString("tenant_phone"));
        return r;
    }
}
