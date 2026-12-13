package com.mediflow.controller;

import com.mediflow.exception.AuthenticationException;
import com.mediflow.exception.ForbiddenException;
import com.mediflow.model.EmergencyAlert;
import com.mediflow.model.User;
import com.mediflow.service.AlertService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/alerts")
public class AlertRestController {

    private static final String SESSION_KEY = "user";   // <-- must match LoginController

    private final AlertService alertService;

    public AlertRestController(AlertService alertService) {
        this.alertService = alertService;
    }

    private User sessionUser(HttpSession session) {
        Object u = session.getAttribute(SESSION_KEY);
        if (!(u instanceof User user)) throw new AuthenticationException("Please sign in.");
        return user;
    }

    record RaiseRequest(String message, Integer patientId) {}

    @GetMapping("/active")
    public List<EmergencyAlert> active(HttpSession session) {
        User user = sessionUser(session);
        if (user.getRole() != User.Role.DOCTOR && user.getRole() != User.Role.RECEPTIONIST) {
            throw new ForbiddenException("Alerts are for doctors and reception.");
        }
        return alertService.active();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EmergencyAlert raise(@RequestBody RaiseRequest r, HttpSession session) {
        return alertService.raise(sessionUser(session), r.message(), r.patientId());
    }

    @PostMapping("/{id}/acknowledge")
    public EmergencyAlert acknowledge(@PathVariable int id, HttpSession session) {
        return alertService.acknowledge(sessionUser(session), id);
    }

    @PostMapping("/{id}/resolve")
    public EmergencyAlert resolve(@PathVariable int id, HttpSession session) {
        return alertService.resolve(sessionUser(session), id);
    }
}