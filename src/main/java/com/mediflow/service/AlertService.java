package com.mediflow.service;

import com.mediflow.dao.EmergencyAlertDAO;
import com.mediflow.dao.PatientDAO;
import com.mediflow.exception.AlertConflictException;
import com.mediflow.exception.ForbiddenException;
import com.mediflow.model.EmergencyAlert;
import com.mediflow.model.User;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AlertService {

    private final EmergencyAlertDAO alertDAO;
    private final PatientDAO patientDAO;

    public AlertService(EmergencyAlertDAO alertDAO, PatientDAO patientDAO) {
        this.alertDAO = alertDAO;
        this.patientDAO = patientDAO;
    }

    public List<EmergencyAlert> active() {
        return alertDAO.findActive();
    }

    public EmergencyAlert raise(User receptionist, String message, Integer patientId) {
        if (receptionist.getRole() != User.Role.RECEPTIONIST) {
            throw new ForbiddenException("Only reception can raise an emergency alert.");
        }
        String text = message == null ? "" : message.trim();
        if (text.isEmpty()) throw new IllegalArgumentException("Say briefly what is happening.");
        if (text.length() > 200) throw new IllegalArgumentException("Keep the message under 200 characters.");
        if (patientId != null && patientDAO.findById(patientId).isEmpty()) {
            throw new IllegalArgumentException("Patient not found.");
        }
        int id = alertDAO.insert(receptionist.getUserId(), text, patientId);
        return alertDAO.findById(id).orElseThrow();
    }

    public EmergencyAlert acknowledge(User doctor, int alertId) {
        if (doctor.getRole() != User.Role.DOCTOR) {
            throw new ForbiddenException("Only doctors can respond to an emergency alert.");
        }
        EmergencyAlert alert = alertDAO.findById(alertId)
                .orElseThrow(() -> new IllegalArgumentException("Alert not found."));
        if (!alertDAO.acknowledge(alertId, doctor.getUserId())) {
            // someone else got there first, or it was already closed
            EmergencyAlert now = alertDAO.findById(alertId).orElse(alert);
            if (now.getStatus() == EmergencyAlert.Status.RESOLVED) {
                throw new AlertConflictException("This alert has already been closed.");
            }
            throw new AlertConflictException(now.getAcknowledgedByName() + " is already responding.");
        }
        return alertDAO.findById(alertId).orElseThrow();
    }

    public EmergencyAlert resolve(User user, int alertId) {
        EmergencyAlert alert = alertDAO.findById(alertId)
                .orElseThrow(() -> new IllegalArgumentException("Alert not found."));
        boolean isReception = user.getRole() == User.Role.RECEPTIONIST;
        boolean isResponder = alert.getAcknowledgedByUserId() != null
                && alert.getAcknowledgedByUserId() == user.getUserId();
        if (!isReception && !isResponder) {
            throw new ForbiddenException("Only reception or the responding doctor can close this alert.");
        }
        if (!alertDAO.resolve(alertId)) {
            throw new AlertConflictException("This alert has already been closed.");
        }
        return alertDAO.findById(alertId).orElseThrow();
    }
}