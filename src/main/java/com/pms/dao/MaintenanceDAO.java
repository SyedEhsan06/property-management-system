package com.pms.dao;

import com.pms.database.DatabaseConnection;
import com.pms.model.MaintenanceRequest;
import com.pms.util.DateUtils;
import com.pms.util.ValidationUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Optional;

/** CRUD and statistics for repairs (maintenance requests). */
public class MaintenanceDAO {

    private static final String BASE_SELECT =
            "SELECT r.*, p.property_code, p.property_name, p.city AS property_city, t.full_name AS renter_name "
                    + "FROM repairs r "
                    + "JOIN properties p ON p.id = r.property_id "
                    + "LEFT JOIN renters t ON t.id = r.tenant_id ";

    public int create(MaintenanceRequest m) throws SQLException {
        String sql = "INSERT INTO repairs (property_id, tenant_id, issue, description, request_date, priority, "
                + "status, assigned_staff, estimated_cost, actual_cost, completion_date, notes, created_date, updated_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, date('now','localtime'), date('now','localtime'))";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindForWrite(ps, m);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    m.setId(id);
                    return id;
                }
            }
        }
        throw new SQLException("Unable to save this repair.");
    }

    public void update(MaintenanceRequest m) throws SQLException {
        String sql = "UPDATE repairs SET property_id=?, tenant_id=?, issue=?, description=?, request_date=?, "
                + "priority=?, status=?, assigned_staff=?, estimated_cost=?, actual_cost=?, completion_date=?, "
                + "notes=?, updated_date=date('now','localtime') WHERE id=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindForWrite(ps, m);
            ps.setInt(13, m.getId());
            ps.executeUpdate();
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM repairs WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public Optional<MaintenanceRequest> findById(int id) throws SQLException {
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

    public List<MaintenanceRequest> search(String keyword, String status, String priority) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT);
        List<String> params = new ArrayList<>();
        sql.append("WHERE 1=1 ");
        if (ValidationUtils.isRequired(keyword)) {
            sql.append("AND (r.issue LIKE ? OR p.property_name LIKE ? OR p.property_code LIKE ? "
                    + "OR t.full_name LIKE ? OR r.assigned_staff LIKE ?) ");
            String like = "%" + keyword.trim() + "%";
            for (int i = 0; i < 5; i++) {
                params.add(like);
            }
        }
        if (ValidationUtils.isRequired(status) && !"All".equalsIgnoreCase(status)) {
            sql.append("AND r.status = ? ");
            params.add(status);
        }
        if (ValidationUtils.isRequired(priority) && !"All".equalsIgnoreCase(priority)) {
            sql.append("AND r.priority = ? ");
            params.add(priority);
        }
        sql.append("ORDER BY CASE r.priority WHEN 'Urgent' THEN 0 WHEN 'High' THEN 1 WHEN 'Medium' THEN 2 ELSE 3 END, r.id DESC");
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<MaintenanceRequest> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        }
    }

    public List<MaintenanceRequest> findByProperty(int propertyId) throws SQLException {
        String sql = BASE_SELECT + "WHERE r.property_id = ? ORDER BY r.id DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, propertyId);
            try (ResultSet rs = ps.executeQuery()) {
                List<MaintenanceRequest> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        }
    }

    /** Repairs that still need work: Open, Assigned, In Progress. */
    public int countPending() throws SQLException {
        String sql = "SELECT COUNT(*) FROM repairs WHERE status IN ('Open','Assigned','In Progress')";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public int countByStatus(String status) throws SQLException {
        String sql = "SELECT COUNT(*) FROM repairs WHERE status = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM repairs";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public double sumActualCost() throws SQLException {
        String sql = "SELECT COALESCE(SUM(actual_cost),0) FROM repairs";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0;
        }
    }

    public double sumEstimatedCost() throws SQLException {
        String sql = "SELECT COALESCE(SUM(estimated_cost),0) FROM repairs";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0;
        }
    }

    public Map<String, Integer> countByStatusGroup() throws SQLException {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (String s : new String[]{"Open", "Assigned", "In Progress", "Completed", "Cancelled"}) {
            map.put(s, 0);
        }
        String sql = "SELECT status, COUNT(*) FROM repairs GROUP BY status";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.merge(rs.getString(1), rs.getInt(2), Integer::sum);
            }
        }
        return map;
    }

    private void bindForWrite(PreparedStatement ps, MaintenanceRequest m) throws SQLException {
        ps.setInt(1, m.getPropertyId());
        ps.setObject(2, m.getTenantId());
        ps.setString(3, m.getIssue());
        ps.setString(4, ValidationUtils.nullIfBlank(m.getDescription()));
        ps.setString(5, DateUtils.toDb(m.getRequestDate()));
        ps.setString(6, m.getPriority());
        ps.setString(7, m.getStatus());
        ps.setString(8, ValidationUtils.nullIfBlank(m.getAssignedStaff()));
        ps.setDouble(9, m.getEstimatedCost());
        ps.setDouble(10, m.getActualCost());
        ps.setString(11, DateUtils.toDb(m.getCompletionDate()));
        ps.setString(12, ValidationUtils.nullIfBlank(m.getNotes()));
    }

    private MaintenanceRequest map(ResultSet rs) throws SQLException {
        MaintenanceRequest m = new MaintenanceRequest();
        m.setId(rs.getInt("id"));
        m.setPropertyId(rs.getInt("property_id"));
        int tenantId = rs.getInt("tenant_id");
        m.setTenantId(rs.wasNull() ? null : tenantId);
        m.setIssue(rs.getString("issue"));
        m.setDescription(rs.getString("description"));
        m.setRequestDate(DateUtils.fromDb(rs.getString("request_date")));
        m.setPriority(rs.getString("priority"));
        m.setStatus(rs.getString("status"));
        m.setAssignedStaff(rs.getString("assigned_staff"));
        m.setEstimatedCost(rs.getDouble("estimated_cost"));
        m.setActualCost(rs.getDouble("actual_cost"));
        m.setCompletionDate(DateUtils.fromDb(rs.getString("completion_date")));
        m.setNotes(rs.getString("notes"));
        m.setCreatedDate(DateUtils.fromDb(rs.getString("created_date")));
        m.setUpdatedDate(DateUtils.fromDb(rs.getString("updated_date")));
        m.setPropertyCode(rs.getString("property_code"));
        m.setPropertyName(rs.getString("property_name"));
        m.setPropertyCity(rs.getString("property_city"));
        m.setRenterName(rs.getString("renter_name"));
        return m;
    }
}
