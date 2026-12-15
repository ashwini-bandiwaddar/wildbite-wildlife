package com.wildbite.controller;

import com.wildbite.dto.AdminDtos.AdminReportDto;
import com.wildbite.dto.AdminDtos.AdminStatsDto;
import com.wildbite.dto.AdminDtos.AdminUserUpdateRequest;
import com.wildbite.dto.AuthDtos.UserProfileResponse;
import com.wildbite.dto.CafeDtos.CafeCategoryDto;
import com.wildbite.dto.CafeDtos.CafeCategoryRequest;
import com.wildbite.dto.CafeDtos.CafeMenuItemDto;
import com.wildbite.dto.CafeDtos.CafeMenuItemRequest;
import com.wildbite.dto.CafeDtos.FoodOrderResponse;
import com.wildbite.dto.CafeDtos.OrderStatusUpdateRequest;
import com.wildbite.dto.CatalogDtos.AnimalDto;
import com.wildbite.dto.CatalogDtos.AnimalRequest;
import com.wildbite.dto.CatalogDtos.DestinationDto;
import com.wildbite.dto.CatalogDtos.DestinationRequest;
import com.wildbite.dto.EmergencyDtos.EmergencyAlertResponse;
import com.wildbite.dto.EmergencyDtos.EmergencyStatusUpdateRequest;
import com.wildbite.dto.OfferDtos.OfferDto;
import com.wildbite.dto.OfferDtos.OfferRequest;
import com.wildbite.dto.SafariDtos.BookingStatusUpdateRequest;
import com.wildbite.dto.SafariDtos.SafariBookingResponse;
import com.wildbite.security.WildBiteUserPrincipal;
import com.wildbite.service.AdminReportService;
import com.wildbite.service.AuthService;
import com.wildbite.service.CafeService;
import com.wildbite.service.CatalogService;
import com.wildbite.service.EmergencyAlertService;
import com.wildbite.service.OfferService;
import com.wildbite.service.SafariBookingService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Role-protected Admin Dashboard endpoints for managing users, destinations, animals,
 * safari bookings, cafe catalog/orders, offers, emergency alerts, and reports.
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminReportService reportService;
    private final AuthService authService;
    private final CatalogService catalogService;
    private final SafariBookingService safariBookingService;
    private final CafeService cafeService;
    private final OfferService offerService;
    private final EmergencyAlertService alertService;

    public AdminController(
            AdminReportService reportService,
            AuthService authService,
            CatalogService catalogService,
            SafariBookingService safariBookingService,
            CafeService cafeService,
            OfferService offerService,
            EmergencyAlertService alertService
    ) {
        this.reportService = reportService;
        this.authService = authService;
        this.catalogService = catalogService;
        this.safariBookingService = safariBookingService;
        this.cafeService = cafeService;
        this.offerService = offerService;
        this.alertService = alertService;
    }

    @GetMapping("/stats")
    public AdminStatsDto getStats() {
        return reportService.getStats();
    }

    @GetMapping("/reports")
    public AdminReportDto getReports() {
        return reportService.getReports();
    }

    // --- Users ---
    @GetMapping("/users")
    public List<UserProfileResponse> listUsers() {
        return authService.listAllUsers();
    }

    @PatchMapping("/users/{id}")
    public UserProfileResponse updateUser(
            @AuthenticationPrincipal WildBiteUserPrincipal principal,
            @PathVariable Long id,
            @RequestBody AdminUserUpdateRequest request
    ) {
        return authService.adminUpdateUser(id, principal.getUserId(), request);
    }

    // --- Destinations ---
    @GetMapping("/destinations")
    public List<DestinationDto> listDestinations() {
        return catalogService.listAllDestinationsAdmin();
    }

    @PostMapping("/destinations")
    public ResponseEntity<DestinationDto> createDestination(@Valid @RequestBody DestinationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogService.createDestination(request));
    }

    @PutMapping("/destinations/{id}")
    public DestinationDto updateDestination(
            @PathVariable Long id,
            @Valid @RequestBody DestinationRequest request
    ) {
        return catalogService.updateDestination(id, request);
    }

    @DeleteMapping("/destinations/{id}")
    public ResponseEntity<Map<String, String>> deactivateDestination(@PathVariable Long id) {
        catalogService.deleteDestination(id);
        return ResponseEntity.ok(Map.of("message", "Destination deactivated"));
    }

    // --- Animals ---
    @PostMapping("/animals")
    public ResponseEntity<AnimalDto> createAnimal(@Valid @RequestBody AnimalRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogService.createAnimal(request));
    }

    @PutMapping("/animals/{id}")
    public AnimalDto updateAnimal(@PathVariable Long id, @Valid @RequestBody AnimalRequest request) {
        return catalogService.updateAnimal(id, request);
    }

    @DeleteMapping("/animals/{id}")
    public ResponseEntity<Map<String, String>> deleteAnimal(@PathVariable Long id) {
        catalogService.deleteAnimal(id);
        return ResponseEntity.ok(Map.of("message", "Animal deleted"));
    }

    // --- Safari Bookings ---
    @GetMapping("/bookings")
    public List<SafariBookingResponse> listBookings() {
        return safariBookingService.getAllBookingsAdmin();
    }

    @PatchMapping("/bookings/{id}/status")
    public SafariBookingResponse updateBookingStatus(
            @PathVariable Long id,
            @Valid @RequestBody BookingStatusUpdateRequest request
    ) {
        return safariBookingService.adminUpdateStatus(id, request.status());
    }

    // --- Cafe Categories & Menu ---
    @PostMapping("/cafe/categories")
    public ResponseEntity<CafeCategoryDto> createCategory(@Valid @RequestBody CafeCategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cafeService.createCategory(request));
    }

    @GetMapping("/cafe/menu")
    public List<CafeMenuItemDto> listAllMenu() {
        return cafeService.listMenu(null, null, false, false);
    }

    @PostMapping("/cafe/menu")
    public ResponseEntity<CafeMenuItemDto> createMenuItem(@Valid @RequestBody CafeMenuItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cafeService.createMenuItem(request));
    }

    @PutMapping("/cafe/menu/{id}")
    public CafeMenuItemDto updateMenuItem(
            @PathVariable Long id,
            @Valid @RequestBody CafeMenuItemRequest request
    ) {
        return cafeService.updateMenuItem(id, request);
    }

    @DeleteMapping("/cafe/menu/{id}")
    public ResponseEntity<Map<String, String>> deleteMenuItem(@PathVariable Long id) {
        cafeService.deleteMenuItem(id);
        return ResponseEntity.ok(Map.of("message", "Menu item deleted"));
    }

    // --- Food Orders ---
    @GetMapping("/orders")
    public List<FoodOrderResponse> listOrders() {
        return cafeService.getAllOrdersAdmin();
    }

    @PatchMapping("/orders/{id}/status")
    public FoodOrderResponse updateOrderStatus(
            @PathVariable Long id,
            @Valid @RequestBody OrderStatusUpdateRequest request
    ) {
        return cafeService.adminUpdateOrderStatus(id, request.status());
    }

    // --- Offers ---
    @GetMapping("/offers")
    public List<OfferDto> listOffers() {
        return offerService.listAllOffersAdmin();
    }

    @PostMapping("/offers")
    public ResponseEntity<OfferDto> createOffer(@Valid @RequestBody OfferRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(offerService.createOffer(request));
    }

    @PutMapping("/offers/{id}")
    public OfferDto updateOffer(@PathVariable Long id, @Valid @RequestBody OfferRequest request) {
        return offerService.updateOffer(id, request);
    }

    @DeleteMapping("/offers/{id}")
    public ResponseEntity<Map<String, String>> deleteOffer(@PathVariable Long id) {
        offerService.deleteOffer(id);
        return ResponseEntity.ok(Map.of("message", "Offer deleted"));
    }

    // --- Emergency Alerts ---
    @GetMapping("/emergency-alerts")
    public List<EmergencyAlertResponse> listAlerts() {
        return alertService.getAllAlertsAdmin();
    }

    @PatchMapping("/emergency-alerts/{id}")
    public EmergencyAlertResponse updateAlert(
            @PathVariable Long id,
            @Valid @RequestBody EmergencyStatusUpdateRequest request
    ) {
        return alertService.adminUpdateAlert(id, request);
    }
}
