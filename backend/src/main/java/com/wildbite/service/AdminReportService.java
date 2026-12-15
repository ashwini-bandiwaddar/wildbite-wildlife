package com.wildbite.service;

import com.wildbite.dto.AdminDtos.AdminReportDto;
import com.wildbite.dto.AdminDtos.AdminStatsDto;
import com.wildbite.model.EmergencyAlert;
import com.wildbite.model.FoodOrder;
import com.wildbite.model.SafariBooking;
import com.wildbite.repository.AnimalRepository;
import com.wildbite.repository.DestinationRepository;
import com.wildbite.repository.EmergencyAlertRepository;
import com.wildbite.repository.FoodOrderRepository;
import com.wildbite.repository.OfferRepository;
import com.wildbite.repository.SafariBookingRepository;
import com.wildbite.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Aggregates real-time operational statistics and reports for the Admin Dashboard.
 */
@Service
public class AdminReportService {

    private final UserRepository userRepository;
    private final DestinationRepository destinationRepository;
    private final AnimalRepository animalRepository;
    private final SafariBookingRepository bookingRepository;
    private final FoodOrderRepository orderRepository;
    private final EmergencyAlertRepository alertRepository;
    private final OfferRepository offerRepository;

    public AdminReportService(
            UserRepository userRepository,
            DestinationRepository destinationRepository,
            AnimalRepository animalRepository,
            SafariBookingRepository bookingRepository,
            FoodOrderRepository orderRepository,
            EmergencyAlertRepository alertRepository,
            OfferRepository offerRepository
    ) {
        this.userRepository = userRepository;
        this.destinationRepository = destinationRepository;
        this.animalRepository = animalRepository;
        this.bookingRepository = bookingRepository;
        this.orderRepository = orderRepository;
        this.alertRepository = alertRepository;
        this.offerRepository = offerRepository;
    }

    @Transactional(readOnly = true)
    public AdminStatsDto getStats() {
        List<SafariBooking> bookings = bookingRepository.findAll();
        List<FoodOrder> orders = orderRepository.findAll();

        BigDecimal safariRevenue = bookings.stream()
                .filter(b -> !"CANCELLED".equals(b.getStatus()))
                .map(SafariBooking::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal cafeRevenue = orders.stream()
                .filter(o -> !"CANCELLED".equals(o.getStatus()))
                .map(FoodOrder::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        return new AdminStatsDto(
                userRepository.count(),
                destinationRepository.count(),
                animalRepository.count(),
                bookings.size(),
                bookingRepository.countByStatus("CONFIRMED"),
                orders.size(),
                alertRepository.countByStatus("OPEN"),
                offerRepository.findCurrentlyValid(LocalDate.now()).size(),
                safariRevenue,
                cafeRevenue,
                safariRevenue.add(cafeRevenue).setScale(2, RoundingMode.HALF_UP)
        );
    }

    @Transactional(readOnly = true)
    public AdminReportDto getReports() {
        AdminStatsDto stats = getStats();
        List<SafariBooking> bookings = bookingRepository.findAll();
        List<FoodOrder> orders = orderRepository.findAll();
        List<EmergencyAlert> alerts = alertRepository.findAll();

        Map<String, Long> bookingsByStatus = new LinkedHashMap<>();
        for (SafariBooking b : bookings) {
            bookingsByStatus.merge(b.getStatus(), 1L, Long::sum);
        }

        Map<String, Long> ordersByStatus = new LinkedHashMap<>();
        for (FoodOrder o : orders) {
            ordersByStatus.merge(o.getStatus(), 1L, Long::sum);
        }

        Map<String, Long> alertsByStatus = new LinkedHashMap<>();
        for (EmergencyAlert a : alerts) {
            alertsByStatus.merge(a.getStatus(), 1L, Long::sum);
        }

        Map<String, Long> bookingsByDestination = new LinkedHashMap<>();
        for (SafariBooking b : bookings) {
            bookingsByDestination.merge(b.getDestination().getName(), 1L, Long::sum);
        }

        return new AdminReportDto(
                stats.safariRevenue(),
                stats.cafeRevenue(),
                stats.totalRevenue(),
                bookingsByStatus,
                ordersByStatus,
                alertsByStatus,
                bookingsByDestination
        );
    }
}
