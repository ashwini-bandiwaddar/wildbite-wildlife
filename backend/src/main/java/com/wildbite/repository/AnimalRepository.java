package com.wildbite.repository;

import com.wildbite.model.Animal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AnimalRepository extends JpaRepository<Animal, Long> {

    List<Animal> findAllByOrderByFeaturedDescNameAsc();

    @Query("""
            SELECT a FROM Animal a
            WHERE (:q IS NULL OR LOWER(a.name) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(a.species) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(a.habitat) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(a.foodHabits) LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:status IS NULL OR LOWER(a.conservationStatus) = LOWER(:status))
            ORDER BY a.featured DESC, a.name ASC
            """)
    List<Animal> searchAnimals(@Param("q") String query, @Param("status") String status);
}
