package com.wildbite.dto;

import java.math.BigDecimal;
import java.util.Map;

public final class AdminDtos {

    private AdminDtos() {
    }

    public record AdminStatsDto(
            long totalUsers,
            long totalDestinations,
            long totalAnimals,
            long totalSafariBookings,
            long activeSafariBookings,
            long totalFoodOrders,
            long openEmergencyAlerts,
            long activeOffers,
            BigDecimal safariRevenue,
            BigDecimal cafeRevenue,
            BigDecimal totalRevenue
    ) {
    }

    public record AdminReportDto(
            BigDecimal safariRevenue,
            BigDecimal cafeRevenue,
            BigDecimal totalRevenue,
            Map<String, Long> bookingsByStatus,
            Map<String, Long> ordersByStatus,
            Map<String, Long> alertsByStatus,
            Map<String, Long> bookingsByDestination
    ) {
    }

    public record AdminUserUpdateRequest(
            Boolean active,
            String roleName
    ) {
    }
}
