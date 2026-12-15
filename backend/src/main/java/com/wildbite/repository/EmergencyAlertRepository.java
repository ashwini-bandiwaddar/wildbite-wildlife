package com.wildbite.repository;

import com.wildbite.model.EmergencyAlert;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmergencyAlertRepository extends JpaRepository<EmergencyAlert, Long> {
    List<EmergencyAlert> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<EmergencyAlert> findAllByOrderByCreatedAtDesc();
    long countByStatus(String status);
}
