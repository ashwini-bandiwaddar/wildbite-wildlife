package com.wildbite.controller;

import com.wildbite.dto.SafariDtos.SafariBookingRequest;
import com.wildbite.dto.SafariDtos.SafariBookingResponse;
import com.wildbite.dto.SafariDtos.SafariSlotAvailabilityDto;
import com.wildbite.security.WildBiteUserPrincipal;
import com.wildbite.service.SafariBookingService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Safari slot availability, booking creation, user history, and booking cancellation endpoints.
 */
@RestController
@RequestMapping("/api/safari")
public class SafariController {

    private final SafariBookingService safariBookingService;

    public SafariController(SafariBookingService safariBookingService) {
        this.safariBookingService = safariBookingService;
    }

    @GetMapping("/slots")
    public List<SafariSlotAvailabilityDto> getSlots(
            @RequestParam Long destinationId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return safariBookingService.getSlotAvailability(destinationId, date);
    }

    @PostMapping("/bookings")
    public ResponseEntity<SafariBookingResponse> createBooking(
            @AuthenticationPrincipal WildBiteUserPrincipal principal,
            @Valid @RequestBody SafariBookingRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(safariBookingService.createBooking(principal.getUserId(), request));
    }

    @GetMapping("/bookings/my")
    public List<SafariBookingResponse> myBookings(@AuthenticationPrincipal WildBiteUserPrincipal principal) {
        return safariBookingService.getUserBookings(principal.getUserId());
    }

    @PatchMapping("/bookings/{id}/cancel")
    public SafariBookingResponse cancelBooking(
            @AuthenticationPrincipal WildBiteUserPrincipal principal,
            @PathVariable Long id
    ) {
        return safariBookingService.cancelUserBooking(principal.getUserId(), id);
    }
}
