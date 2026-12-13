package com.mediflow.dao;

import com.mediflow.database.DatabaseConnection;
import com.mediflow.exception.DatabaseException;
import com.mediflow.model.EmergencyAlert;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class EmergencyAlertDAO {

    private static final String SELECT =
            "SELECT a.*, c.full_name AS creator_name, d.full_name AS ack_name " +
                    "FROM emergency_alerts a " +
                    "JOIN users c ON c.user_id = a.created_by_user_id " +
                    "LEFT JOIN users d ON d.user_id = a.acknowledged_by_user_id ";

    public int insert(int createdByUserId, String message, Integer patientId) {
        String sql = "INSERT INTO emergency_alerts (created_by_user_id, message, patient_id) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, createdByUserId);
            ps.setString(2, message);
            if (patientId == null) ps.setNull(3, Types.INTEGER); else ps.setInt(3, patientId);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to raise the alert", e);
        }
    }

    public List<EmergencyAlert> findActive() {
        String sql = SELECT + "WHERE a.status <> 'RESOLVED' ORDER BY a.created_at";
        List<EmergencyAlert> results = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) results.add(mapRow(rs));
            return results;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to load alerts", e);
        }
    }

    public Optional<EmergencyAlert> findById(int alertId) {
        String sql = SELECT + "WHERE a.alert_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, alertId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to load the alert", e);
        }
    }

    /** Only succeeds while the alert is still ACTIVE, so if two doctors click at the same moment, exactly one wins. */
    public boolean acknowledge(int alertId, int doctorUserId) {
        String sql = "UPDATE emergency_alerts SET status='ACKNOWLEDGED', acknowledged_by_user_id=?, acknowledged_at=NOW() " +
                "WHERE alert_id=? AND status='ACTIVE'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, doctorUserId);
            ps.setInt(2, alertId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to acknowledge the alert", e);
        }
    }

    public boolean resolve(int alertId) {
        String sql = "UPDATE emergency_alerts SET status='RESOLVED', resolved_at=NOW() WHERE alert_id=? AND status <> 'RESOLVED'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, alertId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to close the alert", e);
        }
    }

    private EmergencyAlert mapRow(ResultSet rs) throws SQLException {
        EmergencyAlert a = new EmergencyAlert();
        a.setAlertId(rs.getInt("alert_id"));
        a.setCreatedByUserId(rs.getInt("created_by_user_id"));
        a.setCreatedByName(rs.getString("creator_name"));
        a.setMessage(rs.getString("message"));
        int pid = rs.getInt("patient_id");
        a.setPatientId(rs.wasNull() ? null : pid);
        a.setStatus(EmergencyAlert.Status.valueOf(rs.getString("status")));
        a.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        int ackId = rs.getInt("acknowledged_by_user_id");
        a.setAcknowledgedByUserId(rs.wasNull() ? null : ackId);
        a.setAcknowledgedByName(rs.getString("ack_name"));
        return a;
    }
}