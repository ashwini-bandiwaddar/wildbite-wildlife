package com.wildbite.service;

import com.wildbite.dto.SafariDtos.SafariBookingRequest;
import com.wildbite.dto.SafariDtos.SafariBookingResponse;
import com.wildbite.dto.SafariDtos.SafariSlotAvailabilityDto;
import com.wildbite.exception.ApiException;
import com.wildbite.model.Destination;
import com.wildbite.model.Offer;
import com.wildbite.model.SafariBooking;
import com.wildbite.model.User;
import com.wildbite.repository.DestinationRepository;
import com.wildbite.repository.SafariBookingRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages safari time-slot availability, booking creation, cancellations, and admin status updates.
 */
@Service
public class SafariBookingService {

    public static final int MAX_SLOT_CAPACITY = 24;
    private static final BigDecimal TAX_RATE = new BigDecimal("0.05");
    private static final Set<String> VALID_STATUSES = Set.of("CONFIRMED", "COMPLETED", "CANCELLED");

    private static final Map<String, String> SLOT_LABELS = new LinkedHashMap<>();

    static {
        SLOT_LABELS.put("MORNING_06_00", "Early Morning (06:00 AM - 09:00 AM)");
        SLOT_LABELS.put("FORENOON_09_30", "Forenoon Trail (09:30 AM - 12:30 PM)");
        SLOT_LABELS.put("AFTERNOON_15_00", "Sunset Safari (03:00 PM - 06:00 PM)");
    }

    private final SafariBookingRepository bookingRepository;
    private final DestinationRepository destinationRepository;
    private final AuthService authService;
    private final OfferService offerService;
    private final NotificationService notificationService;

    public SafariBookingService(
            SafariBookingRepository bookingRepository,
            DestinationRepository destinationRepository,
            AuthService authService,
            OfferService offerService,
            NotificationService notificationService
    ) {
        this.bookingRepository = bookingRepository;
        this.destinationRepository = destinationRepository;
        this.authService = authService;
        this.offerService = offerService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<SafariSlotAvailabilityDto> getSlotAvailability(Long destinationId, LocalDate date) {
        if (!destinationRepository.existsById(destinationId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Destination not found");
        }
        return SLOT_LABELS.entrySet().stream()
                .map(entry -> {
                    int booked = bookingRepository.sumBookedVisitors(destinationId, date, entry.getKey());
                    int remaining = Math.max(0, MAX_SLOT_CAPACITY - booked);
                    return new SafariSlotAvailabilityDto(
                            entry.getKey(),
                            entry.getValue(),
                            MAX_SLOT_CAPACITY,
                            booked,
                            remaining
                    );
                })
                .toList();
    }

    @Transactional
    public SafariBookingResponse createBooking(Long userId, SafariBookingRequest request) {
        String slot = request.timeSlot().trim().toUpperCase();
        if (!SLOT_LABELS.containsKey(slot)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid safari time slot");
        }

        User user = authService.getRequiredUser(userId);
        Destination destination = destinationRepository.findById(request.destinationId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Destination not found"));
        if (!destination.isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Selected destination is currently unavailable");
        }

        int booked = bookingRepository.sumBookedVisitors(destination.getId(), request.safariDate(), slot);
        if (booked + request.visitorsCount() > MAX_SLOT_CAPACITY) {
            int remaining = Math.max(0, MAX_SLOT_CAPACITY - booked);
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "Only " + remaining + " spot(s) left for this slot on " + request.safariDate()
            );
        }

        BigDecimal perVisitor = destination.getSafariPricePerPerson()
                .add(destination.getEntryFee())
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal subtotal = perVisitor.multiply(BigDecimal.valueOf(request.visitorsCount()))
                .setScale(2, RoundingMode.HALF_UP);

        Offer offer = offerService.validateApplicableOffer(request.offerCode(), "SAFARI");
        BigDecimal discount = offerService.computeDiscount(subtotal, offer);
        BigDecimal taxable = subtotal.subtract(discount).max(BigDecimal.ZERO);
        BigDecimal tax = taxable.multiply(TAX_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = taxable.add(tax).setScale(2, RoundingMode.HALF_UP);

        SafariBooking booking = new SafariBooking();
        booking.setBookingCode("WB-SAF-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        booking.setUser(user);
        booking.setDestination(destination);
        booking.setSafariDate(request.safariDate());
        booking.setTimeSlot(slot);
        booking.setVisitorsCount(request.visitorsCount());
        booking.setPricePerVisitor(perVisitor);
        booking.setSubtotal(subtotal);
        booking.setDiscountAmount(discount);
        booking.setTaxAmount(tax);
        booking.setTotalAmount(total);
        booking.setOfferCode(offer != null ? offer.getCode() : null);
        booking.setStatus("CONFIRMED");
        booking.setSpecialRequests(request.specialRequests() != null ? request.specialRequests().trim() : null);

        SafariBooking saved = bookingRepository.save(booking);
        notificationService.notifyUser(
                user,
                "Safari Booking Confirmed",
                "Booking " + saved.getBookingCode() + " for " + destination.getName()
                        + " on " + saved.getSafariDate() + " (" + SLOT_LABELS.get(slot) + ") is confirmed.",
                "SAFARI"
        );
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<SafariBookingResponse> getUserBookings(Long userId) {
        return bookingRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public SafariBookingResponse cancelUserBooking(Long userId, Long bookingId) {
        SafariBooking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Safari booking not found"));
        if (!booking.getUser().getId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot cancel another user's booking");
        }
        if ("CANCELLED".equals(booking.getStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Booking is already cancelled");
        }
        if ("COMPLETED".equals(booking.getStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Completed safari bookings cannot be cancelled");
        }
        booking.setStatus("CANCELLED");
        SafariBooking saved = bookingRepository.save(booking);
        notificationService.notifyUser(
                booking.getUser(),
                "Safari Booking Cancelled",
                "Your booking " + saved.getBookingCode() + " has been cancelled.",
                "SAFARI"
        );
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<SafariBookingResponse> getAllBookingsAdmin() {
        return bookingRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public SafariBookingResponse adminUpdateStatus(Long bookingId, String status) {
        String normalized = status.trim().toUpperCase();
        if (!VALID_STATUSES.contains(normalized)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid booking status: " + status);
        }
        SafariBooking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Safari booking not found"));
        booking.setStatus(normalized);
        SafariBooking saved = bookingRepository.save(booking);
        notificationService.notifyUser(
                booking.getUser(),
                "Safari Booking Updated",
                "Booking " + saved.getBookingCode() + " status is now " + normalized + ".",
                "SAFARI"
        );
        return toResponse(saved);
    }

    private SafariBookingResponse toResponse(SafariBooking b) {
        return new SafariBookingResponse(
                b.getId(),
                b.getBookingCode(),
                b.getUser().getId(),
                b.getUser().getFullName(),
                b.getUser().getEmail(),
                b.getDestination().getId(),
                b.getDestination().getName(),
                b.getDestination().getLocation() + ", " + b.getDestination().getState(),
                b.getSafariDate(),
                b.getTimeSlot(),
                b.getVisitorsCount(),
                b.getPricePerVisitor(),
                b.getSubtotal(),
                b.getDiscountAmount(),
                b.getTaxAmount(),
                b.getTotalAmount(),
                b.getOfferCode(),
                b.getStatus(),
                b.getSpecialRequests(),
                b.getCreatedAt()
        );
    }
}
