package com.mediflow.model;

import java.time.LocalDateTime;

public class EmergencyAlert {
    public enum Status { ACTIVE, ACKNOWLEDGED, RESOLVED }

    private int alertId;
    private int createdByUserId;
    private String createdByName;
    private String message;
    private Integer patientId;                 // optional
    private Status status;
    private LocalDateTime createdAt;
    private Integer acknowledgedByUserId;      // null until a doctor responds
    private String acknowledgedByName;

    public int getAlertId() {return alertId; }
    public void setAlertId(int alertId) { this.alertId = alertId; }
    public int getCreatedByUserId() { return createdByUserId; }
    public void setCreatedByUserId(int v) { this.createdByUserId = v; }
    public String getCreatedByName() { return createdByName; }
    public void setCreatedByName(String v) { this.createdByName = v; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public Integer getPatientId() { return patientId; }
    public void setPatientId(Integer patientId) { this.patientId = patientId; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public Integer getAcknowledgedByUserId() { return acknowledgedByUserId; }
    public void setAcknowledgedByUserId(Integer v) { this.acknowledgedByUserId = v; }
    public String getAcknowledgedByName() { return acknowledgedByName; }
    public void setAcknowledgedByName(String v) { this.acknowledgedByName = v; }
}