package com.pms.dao;

import com.pms.database.DatabaseConnection;
import com.pms.model.Sale;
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

/** CRUD and totals for property sales. */
public class SaleDAO {

    private static final String BASE_SELECT =
            "SELECT s.*, p.property_code, p.property_name, p.city AS property_city "
                    + "FROM sales s JOIN properties p ON p.id = s.property_id ";

    public int create(Connection conn, Sale s) throws SQLException {
        String sql = "INSERT INTO sales (property_id, buyer_name, buyer_phone, buyer_email, sale_price, sale_date, "
                + "staff_name, payment_status, notes, created_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, date('now','localtime'))";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, s.getPropertyId());
            ps.setString(2, s.getBuyerName());
            ps.setString(3, ValidationUtils.nullIfBlank(s.getBuyerPhone()));
            ps.setString(4, ValidationUtils.nullIfBlank(s.getBuyerEmail()));
            ps.setDouble(5, s.getSalePrice());
            ps.setString(6, DateUtils.toDb(s.getSaleDate()));
            ps.setString(7, s.getStaffName());
            ps.setString(8, s.getPaymentStatus());
            ps.setString(9, ValidationUtils.nullIfBlank(s.getNotes()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    s.setId(id);
                    return id;
                }
            }
        }
        throw new SQLException("Unable to save this sale.");
    }

    public void update(Sale s) throws SQLException {
        String sql = "UPDATE sales SET buyer_name=?, buyer_phone=?, buyer_email=?, sale_price=?, sale_date=?, "
                + "staff_name=?, payment_status=?, notes=? WHERE id=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, s.getBuyerName());
            ps.setString(2, ValidationUtils.nullIfBlank(s.getBuyerPhone()));
            ps.setString(3, ValidationUtils.nullIfBlank(s.getBuyerEmail()));
            ps.setDouble(4, s.getSalePrice());
            ps.setString(5, DateUtils.toDb(s.getSaleDate()));
            ps.setString(6, s.getStaffName());
            ps.setString(7, s.getPaymentStatus());
            ps.setString(8, ValidationUtils.nullIfBlank(s.getNotes()));
            ps.setInt(9, s.getId());
            ps.executeUpdate();
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM sales WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public Optional<Sale> findById(int id) throws SQLException {
        String sql = BASE_SELECT + "WHERE s.id = ?";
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

    public boolean existsForProperty(Connection conn, int propertyId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM sales WHERE property_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, propertyId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public List<Sale> search(String keyword, String from, String to) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT);
        List<String> params = new ArrayList<>();
        sql.append("WHERE 1=1 ");
        if (ValidationUtils.isRequired(keyword)) {
            sql.append("AND (s.buyer_name LIKE ? OR p.property_name LIKE ? OR p.property_code LIKE ?) ");
            String like = "%" + keyword.trim() + "%";
            for (int i = 0; i < 3; i++) {
                params.add(like);
            }
        }
        if (ValidationUtils.isRequired(from)) {
            sql.append("AND s.sale_date >= ? ");
            params.add(from.trim());
        }
        if (ValidationUtils.isRequired(to)) {
            sql.append("AND s.sale_date <= ? ");
            params.add(to.trim());
        }
        sql.append("ORDER BY s.sale_date DESC, s.id DESC");
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Sale> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        }
    }

    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM sales";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public double sumSaleValue() throws SQLException {
        String sql = "SELECT COALESCE(SUM(sale_price),0) FROM sales";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0;
        }
    }

    private Sale map(ResultSet rs) throws SQLException {
        Sale s = new Sale();
        s.setId(rs.getInt("id"));
        s.setPropertyId(rs.getInt("property_id"));
        s.setBuyerName(rs.getString("buyer_name"));
        s.setBuyerPhone(rs.getString("buyer_phone"));
        s.setBuyerEmail(rs.getString("buyer_email"));
        s.setSalePrice(rs.getDouble("sale_price"));
        s.setSaleDate(DateUtils.fromDb(rs.getString("sale_date")));
        s.setStaffName(rs.getString("staff_name"));
        s.setPaymentStatus(rs.getString("payment_status"));
        s.setNotes(rs.getString("notes"));
        s.setCreatedDate(DateUtils.fromDb(rs.getString("created_date")));
        s.setPropertyCode(rs.getString("property_code"));
        s.setPropertyName(rs.getString("property_name"));
        s.setPropertyCity(rs.getString("property_city"));
        return s;
    }
}
