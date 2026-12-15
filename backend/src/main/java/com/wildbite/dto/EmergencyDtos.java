package com.wildbite.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDateTime;

public final class EmergencyDtos {

    private EmergencyDtos() {
    }

    public record EmergencyAlertRequest(
            @NotBlank(message = "Reporter name is required") String reporterName,
            @NotBlank(message = "Contact phone is required")
            @Pattern(regexp = "^[0-9+\\-\\s]{7,20}$", message = "Enter a valid phone number")
            String reporterPhone,
            @NotBlank(message = "Location details are required") String locationDetails,
            @NotBlank(message = "Emergency type is required") String emergencyType,
            @NotBlank(message = "Severity is required") String severity,
            @NotBlank(message = "Description is required") String description
    ) {
    }

    public record EmergencyAlertResponse(
            Long id,
            String alertCode,
            Long userId,
            String reporterName,
            String reporterPhone,
            String locationDetails,
            String emergencyType,
            String severity,
            String description,
            String status,
            String adminNotes,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }

    public record EmergencyStatusUpdateRequest(
            @NotBlank(message = "Status is required") String status,
            String adminNotes
    ) {
    }

    public record NotificationDto(
            Long id,
            String title,
            String message,
            String category,
            boolean read,
            LocalDateTime createdAt
    ) {
    }
}
