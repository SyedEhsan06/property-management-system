package com.pms.dao;

import com.pms.database.DatabaseConnection;
import com.pms.model.Property;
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

/** CRUD and search for properties. */
public class PropertyDAO {

    private static final String BASE_SELECT =
            "SELECT p.*, o.full_name AS owner_name FROM properties p "
                    + "LEFT JOIN owners o ON o.id = p.owner_id ";

    public int create(Property p) throws SQLException {
        String sql = "INSERT INTO properties (property_code, property_name, property_type, owner_id, address, city, "
                + "state, pin_code, area, bedrooms, bathrooms, floor, furnished_status, property_value, monthly_rent, "
                + "security_deposit, status, description, created_date, updated_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindForWrite(ps, p);
            ps.setString(19, DateUtils.toDb(p.getCreatedDate()));
            ps.setString(20, DateUtils.toDb(p.getUpdatedDate()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    p.setId(id);
                    return id;
                }
            }
        }
        throw new SQLException("Unable to save this property.");
    }

    public void update(Property p) throws SQLException {
        String sql = "UPDATE properties SET property_code=?, property_name=?, property_type=?, owner_id=?, address=?, "
                + "city=?, state=?, pin_code=?, area=?, bedrooms=?, bathrooms=?, floor=?, furnished_status=?, "
                + "property_value=?, monthly_rent=?, security_deposit=?, status=?, description=?, updated_date=? "
                + "WHERE id=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindForWrite(ps, p);
            ps.setString(19, DateUtils.toDb(p.getUpdatedDate()));
            ps.setInt(20, p.getId());
            ps.executeUpdate();
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM properties WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public void updateStatus(Connection conn, int propertyId, String status) throws SQLException {
        String sql = "UPDATE properties SET status = ?, updated_date = date('now','localtime') WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, propertyId);
            ps.executeUpdate();
        }
    }

    public void updateStatus(int propertyId, String status) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            updateStatus(conn, propertyId, status);
        }
    }

    public Optional<Property> findById(int id) throws SQLException {
        String sql = BASE_SELECT + "WHERE p.id = ?";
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

    public Optional<Property> findByCode(String code) throws SQLException {
        String sql = BASE_SELECT + "WHERE p.property_code = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(map(rs));
                }
            }
        }
        return Optional.empty();
    }

    /** True when the property code is already used by a different property. */
    public boolean codeExists(String code, int ignoreId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM properties WHERE property_code = ? AND id <> ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            ps.setInt(2, ignoreId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    /** Search + filter + sort. Every user value goes through PreparedStatement. */
    public List<Property> search(String keyword, String status, String type, String city, String sort)
            throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT);
        List<String> params = new ArrayList<>();

        sql.append("WHERE 1=1 ");
        if (ValidationUtils.isRequired(keyword)) {
            sql.append("AND (p.property_name LIKE ? OR p.property_code LIKE ? OR p.city LIKE ? "
                    + "OR p.address LIKE ? OR p.property_type LIKE ? OR o.full_name LIKE ?) ");
            String like = "%" + keyword.trim() + "%";
            for (int i = 0; i < 6; i++) {
                params.add(like);
            }
        }
        if (ValidationUtils.isRequired(status) && !"All".equalsIgnoreCase(status)) {
            sql.append("AND p.status = ? ");
            params.add(status);
        }
        if (ValidationUtils.isRequired(type) && !"All".equalsIgnoreCase(type)) {
            sql.append("AND p.property_type = ? ");
            params.add(type);
        }
        if (ValidationUtils.isRequired(city) && !"All".equalsIgnoreCase(city)) {
            sql.append("AND p.city = ? ");
            params.add(city);
        }

        sql.append("ORDER BY ").append(sortClause(sort));

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Property> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        }
    }

    private String sortClause(String sort) {
        if (sort == null) {
            return "p.id DESC";
        }
        switch (sort.toLowerCase()) {
            case "name":
                return "p.property_name COLLATE NOCASE ASC";
            case "rent":
                return "p.monthly_rent DESC";
            case "value":
                return "p.property_value DESC";
            case "city":
                return "p.city COLLATE NOCASE ASC, p.property_name COLLATE NOCASE ASC";
            case "oldest":
                return "p.id ASC";
            default:
                return "p.id DESC";
        }
    }

    /** Distinct cities used by the city filter. */
    public List<String> distinctCities() throws SQLException {
        List<String> cities = new ArrayList<>();
        String sql = "SELECT DISTINCT city FROM properties WHERE city IS NOT NULL AND city <> '' ORDER BY city COLLATE NOCASE";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                cities.add(rs.getString(1));
            }
        }
        return cities;
    }

    /** Status -> count, used by the dashboard chart. */
    public Map<String, Integer> countByStatus() throws SQLException {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String s : new String[]{"Available", "Rented", "Sold", "Under Repair", "Reserved"}) {
            counts.put(s, 0);
        }
        String sql = "SELECT status, COUNT(*) FROM properties GROUP BY status";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String status = rs.getString(1);
                if (status != null) {
                    counts.merge(status, rs.getInt(2), Integer::sum);
                }
            }
        }
        return counts;
    }

    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM properties";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public List<Property> recent(int limit) throws SQLException {
        String sql = BASE_SELECT + "ORDER BY p.id DESC LIMIT ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<Property> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        }
    }

    public List<Property> findByOwner(int ownerId) throws SQLException {
        String sql = BASE_SELECT + "WHERE p.owner_id = ? ORDER BY p.id DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, ownerId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Property> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        }
    }

    private void bindForWrite(PreparedStatement ps, Property p) throws SQLException {
        ps.setString(1, p.getPropertyCode());
        ps.setString(2, p.getPropertyName());
        ps.setString(3, p.getPropertyType());
        ps.setInt(4, p.getOwnerId());
        ps.setString(5, ValidationUtils.nullIfBlank(p.getAddress()));
        ps.setString(6, ValidationUtils.nullIfBlank(p.getCity()));
        ps.setString(7, ValidationUtils.nullIfBlank(p.getState()));
        ps.setString(8, ValidationUtils.nullIfBlank(p.getPinCode()));
        ps.setDouble(9, p.getArea());
        ps.setInt(10, p.getBedrooms());
        ps.setInt(11, p.getBathrooms());
        ps.setString(12, ValidationUtils.nullIfBlank(p.getFloor()));
        ps.setString(13, p.getFurnishedStatus());
        ps.setDouble(14, p.getPropertyValue());
        ps.setDouble(15, p.getMonthlyRent());
        ps.setDouble(16, p.getSecurityDeposit());
        ps.setString(17, p.getStatus());
        ps.setString(18, ValidationUtils.nullIfBlank(p.getDescription()));
    }

    private Property map(ResultSet rs) throws SQLException {
        Property p = new Property();
        p.setId(rs.getInt("id"));
        p.setPropertyCode(rs.getString("property_code"));
        p.setPropertyName(rs.getString("property_name"));
        p.setPropertyType(rs.getString("property_type"));
        p.setOwnerId(rs.getInt("owner_id"));
        p.setAddress(rs.getString("address"));
        p.setCity(rs.getString("city"));
        p.setState(rs.getString("state"));
        p.setPinCode(rs.getString("pin_code"));
        p.setArea(rs.getDouble("area"));
        p.setBedrooms(rs.getInt("bedrooms"));
        p.setBathrooms(rs.getInt("bathrooms"));
        p.setFloor(rs.getString("floor"));
        p.setFurnishedStatus(rs.getString("furnished_status"));
        p.setPropertyValue(rs.getDouble("property_value"));
        p.setMonthlyRent(rs.getDouble("monthly_rent"));
        p.setSecurityDeposit(rs.getDouble("security_deposit"));
        p.setStatus(rs.getString("status"));
        p.setDescription(rs.getString("description"));
        p.setCreatedDate(DateUtils.fromDb(rs.getString("created_date")));
        p.setUpdatedDate(DateUtils.fromDb(rs.getString("updated_date")));
        try {
            p.setOwnerName(rs.getString("owner_name"));
        } catch (SQLException ignored) {
            p.setOwnerName(null);
        }
        return p;
    }
}
