package com.wildbite.repository;

import com.wildbite.model.CafeMenuItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CafeMenuItemRepository extends JpaRepository<CafeMenuItem, Long> {

    List<CafeMenuItem> findAllByOrderByCategoryDisplayOrderAscNameAsc();

    @Query("""
            SELECT m FROM CafeMenuItem m
            WHERE (:onlyAvailable = false OR m.available = true)
              AND (:categoryId IS NULL OR m.category.id = :categoryId)
              AND (:q IS NULL OR LOWER(m.name) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(m.description) LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:vegOnly = false OR m.vegetarian = true)
            ORDER BY m.category.displayOrder ASC, m.name ASC
            """)
    List<CafeMenuItem> searchMenu(
            @Param("categoryId") Long categoryId,
            @Param("q") String query,
            @Param("vegOnly") boolean vegOnly,
            @Param("onlyAvailable") boolean onlyAvailable
    );
}
