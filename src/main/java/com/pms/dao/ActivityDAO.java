package com.pms.dao;

import com.pms.database.DatabaseConnection;
import com.pms.model.Activity;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Reads and writes the activity log. */
public class ActivityDAO {

    public void insert(Activity activity) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            insert(conn, activity);
        }
    }

    /** Insert that can be reused inside a bigger transaction. */
    public void insert(Connection conn, Activity activity) throws SQLException {
        String sql = "INSERT INTO activities (user_id, actor, action, entity_type, entity_id, message, created_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, datetime('now','localtime'))";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setObject(1, activity.getUserId());
            ps.setString(2, activity.getActor());
            ps.setString(3, activity.getAction());
            ps.setString(4, activity.getEntityType());
            ps.setObject(5, activity.getEntityId());
            ps.setString(6, activity.getMessage());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    activity.setId(keys.getInt(1));
                }
            }
        }
    }

    /** Convenience helper used by services. */
    public void log(String actor, String action, String entityType, Integer entityId, String message) {
        Activity activity = new Activity();
        activity.setActor(actor);
        activity.setAction(action);
        activity.setEntityType(entityType);
        activity.setEntityId(entityId);
        activity.setMessage(message);
        try {
            insert(activity);
        } catch (SQLException e) {
            // A failed log entry must never break the main operation.
            System.err.println("Activity log skipped: " + e.getMessage());
        }
    }

    public List<Activity> recent(int limit) throws SQLException {
        List<Activity> list = new ArrayList<>();
        String sql = "SELECT * FROM activities ORDER BY id DESC LIMIT ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    public int count() throws SQLException {
        String sql = "SELECT COUNT(*) FROM activities";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private Activity map(ResultSet rs) throws SQLException {
        Activity a = new Activity();
        a.setId(rs.getInt("id"));
        int userId = rs.getInt("user_id");
        a.setUserId(rs.wasNull() ? null : userId);
        a.setActor(rs.getString("actor"));
        a.setAction(rs.getString("action"));
        a.setEntityType(rs.getString("entity_type"));
        int entityId = rs.getInt("entity_id");
        a.setEntityId(rs.wasNull() ? null : entityId);
        a.setMessage(rs.getString("message"));
        a.setCreatedDate(rs.getString("created_date"));
        return a;
    }
}
