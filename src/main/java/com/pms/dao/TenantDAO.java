package com.pms.dao;

import com.pms.database.DatabaseConnection;
import com.pms.model.Tenant;
import com.pms.util.ValidationUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** CRUD for renters (internally called Tenant, shown as "Renter" in the UI). */
public class TenantDAO {

    private static final String BASE_SELECT = "SELECT t.* FROM renters t ";

    public int create(Tenant tenant) throws SQLException {
        String sql = "INSERT INTO renters (full_name, phone, email, address, city, state, pin, occupation, "
                + "id_type, id_number, emergency_contact, emergency_phone, notes, created_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, date('now','localtime'))";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindForWrite(ps, tenant);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    tenant.setId(id);
                    return id;
                }
            }
        }
        throw new SQLException("Unable to save this renter.");
    }

    public void update(Tenant tenant) throws SQLException {
        String sql = "UPDATE renters SET full_name=?, phone=?, email=?, address=?, city=?, state=?, pin=?, "
                + "occupation=?, id_type=?, id_number=?, emergency_contact=?, emergency_phone=?, notes=? WHERE id=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindForWrite(ps, tenant);
            ps.setInt(14, tenant.getId());
            ps.executeUpdate();
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM renters WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public Optional<Tenant> findById(int id) throws SQLException {
        String sql = BASE_SELECT + "WHERE t.id = ?";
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

    public List<Tenant> search(String keyword) throws SQLException {
        String sql = BASE_SELECT;
        List<String> params = new ArrayList<>();
        if (ValidationUtils.isRequired(keyword)) {
            sql += "WHERE (t.full_name LIKE ? OR t.phone LIKE ? OR t.city LIKE ? OR t.email LIKE ? OR t.occupation LIKE ?) ";
            String like = "%" + keyword.trim() + "%";
            for (int i = 0; i < 5; i++) {
                params.add(like);
            }
        }
        sql += "ORDER BY t.full_name COLLATE NOCASE";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Tenant> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        }
    }

    private void bindForWrite(PreparedStatement ps, Tenant t) throws SQLException {
        ps.setString(1, ValidationUtils.nullIfBlank(t.getFullName()));
        ps.setString(2, ValidationUtils.nullIfBlank(t.getPhone()));
        ps.setString(3, ValidationUtils.nullIfBlank(t.getEmail()));
        ps.setString(4, ValidationUtils.nullIfBlank(t.getAddress()));
        ps.setString(5, ValidationUtils.nullIfBlank(t.getCity()));
        ps.setString(6, ValidationUtils.nullIfBlank(t.getState()));
        ps.setString(7, ValidationUtils.nullIfBlank(t.getPin()));
        ps.setString(8, ValidationUtils.nullIfBlank(t.getOccupation()));
        ps.setString(9, ValidationUtils.nullIfBlank(t.getIdType()));
        ps.setString(10, ValidationUtils.nullIfBlank(t.getIdNumber()));
        ps.setString(11, ValidationUtils.nullIfBlank(t.getEmergencyContact()));
        ps.setString(12, ValidationUtils.nullIfBlank(t.getEmergencyPhone()));
        ps.setString(13, ValidationUtils.nullIfBlank(t.getNotes()));
    }

    private Tenant map(ResultSet rs) throws SQLException {
        Tenant t = new Tenant();
        t.setId(rs.getInt("id"));
        t.setFullName(rs.getString("full_name"));
        t.setPhone(rs.getString("phone"));
        t.setEmail(rs.getString("email"));
        t.setAddress(rs.getString("address"));
        t.setCity(rs.getString("city"));
        t.setState(rs.getString("state"));
        t.setPin(rs.getString("pin"));
        t.setOccupation(rs.getString("occupation"));
        t.setIdType(rs.getString("id_type"));
        t.setIdNumber(rs.getString("id_number"));
        t.setEmergencyContact(rs.getString("emergency_contact"));
        t.setEmergencyPhone(rs.getString("emergency_phone"));
        t.setNotes(rs.getString("notes"));
        String created = rs.getString("created_date");
        if (created != null) {
            t.setCreatedDate(java.time.LocalDate.parse(created));
        }
        return t;
    }
}
