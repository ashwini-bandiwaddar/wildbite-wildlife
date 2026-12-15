package com.wildbite.controller;

import com.wildbite.dto.EmergencyDtos.EmergencyAlertRequest;
import com.wildbite.dto.EmergencyDtos.EmergencyAlertResponse;
import com.wildbite.security.WildBiteUserPrincipal;
import com.wildbite.service.EmergencyAlertService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Emergency contacts, safety instructions, and emergency assistance logging endpoints.
 */
@RestController
@RequestMapping("/api/emergency-alerts")
public class EmergencyAlertController {

    private final EmergencyAlertService alertService;

    public EmergencyAlertController(EmergencyAlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping("/contacts")
    public Map<String, Object> getContactsAndSafety() {
        return alertService.getEmergencyContactsAndSafety();
    }

    @PostMapping
    public ResponseEntity<EmergencyAlertResponse> createAlert(
            @AuthenticationPrincipal WildBiteUserPrincipal principal,
            @Valid @RequestBody EmergencyAlertRequest request
    ) {
        Long userId = principal != null ? principal.getUserId() : null;
        return ResponseEntity.status(HttpStatus.CREATED).body(alertService.createAlert(userId, request));
    }

    @GetMapping("/my")
    public List<EmergencyAlertResponse> myAlerts(@AuthenticationPrincipal WildBiteUserPrincipal principal) {
        return alertService.getUserAlerts(principal.getUserId());
    }
}
