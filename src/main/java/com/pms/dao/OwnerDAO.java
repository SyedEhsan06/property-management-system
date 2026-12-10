package com.pms.dao;

import com.pms.database.DatabaseConnection;
import com.pms.model.Owner;
import com.pms.util.ValidationUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** CRUD for property owners. */
public class OwnerDAO {

    private static final String BASE_SELECT =
            "SELECT o.*, (SELECT COUNT(*) FROM properties p WHERE p.owner_id = o.id) AS property_count "
                    + "FROM owners o ";

    public int create(Owner owner) throws SQLException {
        String sql = "INSERT INTO owners (full_name, phone, email, address, city, state, pin, id_type, id_number, notes, created_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, date('now','localtime'))";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindForWrite(ps, owner);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    owner.setId(id);
                    return id;
                }
            }
        }
        throw new SQLException("Unable to save this owner.");
    }

    public void update(Owner owner) throws SQLException {
        String sql = "UPDATE owners SET full_name=?, phone=?, email=?, address=?, city=?, state=?, pin=?, "
                + "id_type=?, id_number=?, notes=? WHERE id=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindForWrite(ps, owner);
            ps.setInt(11, owner.getId());
            ps.executeUpdate();
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM owners WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public int countProperties(int ownerId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM properties WHERE owner_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, ownerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public Optional<Owner> findById(int id) throws SQLException {
        String sql = BASE_SELECT + "WHERE o.id = ?";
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

    /** All owners, optionally filtered by a free-text search. */
    public List<Owner> search(String keyword) throws SQLException {
        String sql = BASE_SELECT;
        List<String> params = new ArrayList<>();
        if (ValidationUtils.isRequired(keyword)) {
            sql += "WHERE (o.full_name LIKE ? OR o.phone LIKE ? OR o.city LIKE ? OR o.email LIKE ? OR o.id_number LIKE ?) ";
            String like = "%" + keyword.trim() + "%";
            for (int i = 0; i < 5; i++) {
                params.add(like);
            }
        }
        sql += "ORDER BY o.full_name COLLATE NOCASE";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Owner> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        }
    }

    private void bindForWrite(PreparedStatement ps, Owner o) throws SQLException {
        ps.setString(1, ValidationUtils.nullIfBlank(o.getFullName()));
        ps.setString(2, ValidationUtils.nullIfBlank(o.getPhone()));
        ps.setString(3, ValidationUtils.nullIfBlank(o.getEmail()));
        ps.setString(4, ValidationUtils.nullIfBlank(o.getAddress()));
        ps.setString(5, ValidationUtils.nullIfBlank(o.getCity()));
        ps.setString(6, ValidationUtils.nullIfBlank(o.getState()));
        ps.setString(7, ValidationUtils.nullIfBlank(o.getPin()));
        ps.setString(8, ValidationUtils.nullIfBlank(o.getIdType()));
        ps.setString(9, ValidationUtils.nullIfBlank(o.getIdNumber()));
        ps.setString(10, ValidationUtils.nullIfBlank(o.getNotes()));
    }

    private Owner map(ResultSet rs) throws SQLException {
        Owner o = new Owner();
        o.setId(rs.getInt("id"));
        o.setFullName(rs.getString("full_name"));
        o.setPhone(rs.getString("phone"));
        o.setEmail(rs.getString("email"));
        o.setAddress(rs.getString("address"));
        o.setCity(rs.getString("city"));
        o.setState(rs.getString("state"));
        o.setPin(rs.getString("pin"));
        o.setIdType(rs.getString("id_type"));
        o.setIdNumber(rs.getString("id_number"));
        o.setNotes(rs.getString("notes"));
        String created = rs.getString("created_date");
        if (created != null) {
            o.setCreatedDate(java.time.LocalDate.parse(created));
        }
        try {
            o.setPropertyCount(rs.getInt("property_count"));
        } catch (SQLException ignored) {
            o.setPropertyCount(0);
        }
        return o;
    }
}
