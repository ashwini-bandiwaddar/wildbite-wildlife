package com.wildbite.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class SafariDtos {

    private SafariDtos() {
    }

    public record SafariSlotAvailabilityDto(
            String timeSlot,
            String label,
            int maxCapacity,
            int bookedVisitors,
            int remainingSpots
    ) {
    }

    public record SafariBookingRequest(
            @NotNull(message = "Destination is required") Long destinationId,
            @NotNull(message = "Safari date is required")
            @FutureOrPresent(message = "Safari date must be today or in the future")
            LocalDate safariDate,
            @NotBlank(message = "Time slot is required") String timeSlot,
            @Min(value = 1, message = "At least 1 visitor is required")
            @Max(value = 12, message = "Maximum 12 visitors per booking")
            int visitorsCount,
            String offerCode,
            String specialRequests
    ) {
    }

    public record SafariBookingResponse(
            Long id,
            String bookingCode,
            Long userId,
            String userName,
            String userEmail,
            Long destinationId,
            String destinationName,
            String destinationLocation,
            LocalDate safariDate,
            String timeSlot,
            int visitorsCount,
            BigDecimal pricePerVisitor,
            BigDecimal subtotal,
            BigDecimal discountAmount,
            BigDecimal taxAmount,
            BigDecimal totalAmount,
            String offerCode,
            String status,
            String specialRequests,
            LocalDateTime createdAt
    ) {
    }

    public record BookingStatusUpdateRequest(
            @NotBlank(message = "Status is required") String status
    ) {
    }
}
