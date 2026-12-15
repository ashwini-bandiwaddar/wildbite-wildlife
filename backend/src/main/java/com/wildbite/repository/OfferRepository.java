package com.wildbite.repository;

import com.wildbite.model.Offer;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OfferRepository extends JpaRepository<Offer, Long> {

    Optional<Offer> findByCodeIgnoreCase(String code);

    List<Offer> findAllByOrderByCreatedAtDesc();

    @Query("""
            SELECT o FROM Offer o
            WHERE o.active = true
              AND o.validFrom <= :today
              AND o.validUntil >= :today
            ORDER BY o.seasonal DESC, o.discountPercent DESC
            """)
    List<Offer> findCurrentlyValid(@Param("today") LocalDate today);
}
