package com.wildbite.repository;

import com.wildbite.model.CartItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    List<CartItem> findByUserIdOrderByCreatedAtAsc(Long userId);
    Optional<CartItem> findByUserIdAndMenuItemId(Long userId, Long menuItemId);
    void deleteByUserId(Long userId);
}
