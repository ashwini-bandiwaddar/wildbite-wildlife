package com.wildbite.service;

import com.wildbite.dto.EmergencyDtos.EmergencyAlertRequest;
import com.wildbite.dto.EmergencyDtos.EmergencyAlertResponse;
import com.wildbite.dto.EmergencyDtos.EmergencyStatusUpdateRequest;
import com.wildbite.exception.ApiException;
import com.wildbite.model.EmergencyAlert;
import com.wildbite.model.User;
import com.wildbite.repository.EmergencyAlertRepository;
import com.wildbite.repository.UserRepository;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records emergency assistance alerts, provides safety protocols, and lets admins dispatch/resolve alerts.
 * Note: Alerts are persisted in MySQL for the ranger/admin dashboard; no external SMS/WhatsApp gateway is invoked.
 */
@Service
public class EmergencyAlertService {

    private static final Set<String> VALID_STATUSES = Set.of("OPEN", "ACKNOWLEDGED", "RESOLVED");

    private final EmergencyAlertRepository alertRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public EmergencyAlertService(
            EmergencyAlertRepository alertRepository,
            UserRepository userRepository,
            NotificationService notificationService
    ) {
        this.alertRepository = alertRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    public Map<String, Object> getEmergencyContactsAndSafety() {
        return Map.of(
                "contacts", List.of(
                        Map.of("label", "Park Ranger Control Room", "phone", "1800-11-9453", "hours", "24x7"),
                        Map.of("label", "Wildlife Medical & Rescue", "phone", "108 / +91-11-2436-7890", "hours", "24x7"),
                        Map.of("label", "Forest Emergency Helpline", "phone", "1926", "hours", "24x7")
                ),
                "safetyInstructions", List.of(
                        "Stay inside your safari vehicle unless cleared by an authorized forest guide.",
                        "Keep flash photography and loud noises turned off near wildlife.",
                        "Do not attempt to feed, approach, or block the path of any wild animal.",
                        "Share your zone/trail marker and booking code when submitting an emergency request."
                ),
                "channelNotice", "Alerts submitted here are logged directly to the Smart WildBite Admin Command Dashboard (no external SMS/WhatsApp service is enabled)."
        );
    }

    @Transactional
    public EmergencyAlertResponse createAlert(Long optionalUserId, EmergencyAlertRequest request) {
        User user = optionalUserId != null ? userRepository.findById(optionalUserId).orElse(null) : null;

        EmergencyAlert alert = new EmergencyAlert();
        alert.setAlertCode("WB-EMG-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        alert.setUser(user);
        alert.setReporterName(request.reporterName().trim());
        alert.setReporterPhone(request.reporterPhone().trim());
        alert.setLocationDetails(request.locationDetails().trim());
        alert.setEmergencyType(request.emergencyType().trim().toUpperCase());
        alert.setSeverity(request.severity().trim().toUpperCase());
        alert.setDescription(request.description().trim());
        alert.setStatus("OPEN");

        EmergencyAlert saved = alertRepository.save(alert);
        if (user != null) {
            notificationService.notifyUser(
                    user,
                    "Emergency Request Logged",
                    "Alert " + saved.getAlertCode() + " has been recorded for the WildBite response team.",
                    "EMERGENCY"
            );
        }
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<EmergencyAlertResponse> getUserAlerts(Long userId) {
        return alertRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EmergencyAlertResponse> getAllAlertsAdmin() {
        return alertRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public EmergencyAlertResponse adminUpdateAlert(Long alertId, EmergencyStatusUpdateRequest request) {
        String normalized = request.status().trim().toUpperCase();
        if (!VALID_STATUSES.contains(normalized)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid alert status: " + request.status());
        }
        EmergencyAlert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Emergency alert not found"));
        alert.setStatus(normalized);
        if (request.adminNotes() != null) {
            alert.setAdminNotes(request.adminNotes().trim());
        }
        EmergencyAlert saved = alertRepository.save(alert);
        if (saved.getUser() != null) {
            notificationService.notifyUser(
                    saved.getUser(),
                    "Emergency Alert " + normalized,
                    "Alert " + saved.getAlertCode() + " status changed to " + normalized
                            + (saved.getAdminNotes() != null && !saved.getAdminNotes().isBlank()
                                    ? ": " + saved.getAdminNotes()
                                    : "."),
                    "EMERGENCY"
            );
        }
        return toResponse(saved);
    }

    private EmergencyAlertResponse toResponse(EmergencyAlert a) {
        return new EmergencyAlertResponse(
                a.getId(),
                a.getAlertCode(),
                a.getUser() != null ? a.getUser().getId() : null,
                a.getReporterName(),
                a.getReporterPhone(),
                a.getLocationDetails(),
                a.getEmergencyType(),
                a.getSeverity(),
                a.getDescription(),
                a.getStatus(),
                a.getAdminNotes(),
                a.getCreatedAt(),
                a.getUpdatedAt()
        );
    }
}
