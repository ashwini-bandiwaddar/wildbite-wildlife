package com.wildbite.repository;

import com.wildbite.model.FoodOrder;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FoodOrderRepository extends JpaRepository<FoodOrder, Long> {
    Optional<FoodOrder> findByOrderCode(String orderCode);
    List<FoodOrder> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<FoodOrder> findAllByOrderByCreatedAtDesc();
    long countByStatus(String status);
}
