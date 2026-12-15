package com.wildbite.repository;

import com.wildbite.model.CafeCategory;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CafeCategoryRepository extends JpaRepository<CafeCategory, Long> {
    Optional<CafeCategory> findByNameIgnoreCase(String name);
    List<CafeCategory> findAllByOrderByDisplayOrderAscNameAsc();
}
