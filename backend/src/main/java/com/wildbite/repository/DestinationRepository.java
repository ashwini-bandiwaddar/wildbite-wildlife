package com.wildbite.repository;

import com.wildbite.model.Destination;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DestinationRepository extends JpaRepository<Destination, Long> {

    List<Destination> findByActiveTrueOrderByFeaturedDescNameAsc();

    List<Destination> findAllByOrderByCreatedAtDesc();

    @Query("""
            SELECT d FROM Destination d
            WHERE d.active = true
              AND (:q IS NULL OR LOWER(d.name) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(d.location) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(d.state) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(d.activities) LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:state IS NULL OR LOWER(d.state) = LOWER(:state))
            ORDER BY d.featured DESC, d.name ASC
            """)
    List<Destination> searchActive(@Param("q") String query, @Param("state") String state);
}
