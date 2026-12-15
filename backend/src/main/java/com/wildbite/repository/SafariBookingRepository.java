package com.wildbite.repository;

import com.wildbite.model.SafariBooking;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SafariBookingRepository extends JpaRepository<SafariBooking, Long> {

    Optional<SafariBooking> findByBookingCode(String bookingCode);

    List<SafariBooking> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<SafariBooking> findAllByOrderByCreatedAtDesc();

    @Query("""
            SELECT COALESCE(SUM(b.visitorsCount), 0) FROM SafariBooking b
            WHERE b.destination.id = :destinationId
              AND b.safariDate = :safariDate
              AND b.timeSlot = :timeSlot
              AND b.status <> 'CANCELLED'
            """)
    int sumBookedVisitors(
            @Param("destinationId") Long destinationId,
            @Param("safariDate") LocalDate safariDate,
            @Param("timeSlot") String timeSlot
    );

    long countByStatus(String status);
}
