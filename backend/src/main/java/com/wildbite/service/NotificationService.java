package com.wildbite.service;

import com.wildbite.dto.EmergencyDtos.NotificationDto;
import com.wildbite.exception.ApiException;
import com.wildbite.model.Notification;
import com.wildbite.model.User;
import com.wildbite.repository.NotificationRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages persistent user notifications across bookings, cafe orders, and alerts.
 */
@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void notifyUser(User user, String title, String message, String category) {
        if (user == null || !user.isNotificationsEnabled()) {
            return;
        }
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setCategory(category);
        notification.setRead(false);
        notificationRepository.save(notification);
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> getUserNotifications(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(n -> new NotificationDto(
                        n.getId(),
                        n.getTitle(),
                        n.getMessage(),
                        n.getCategory(),
                        n.isRead(),
                        n.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    public NotificationDto markRead(Long userId, Long notificationId) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification not found"));
        if (!n.getUser().getId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not allowed to update this notification");
        }
        n.setRead(true);
        Notification saved = notificationRepository.save(n);
        return new NotificationDto(
                saved.getId(),
                saved.getTitle(),
                saved.getMessage(),
                saved.getCategory(),
                saved.isRead(),
                saved.getCreatedAt()
        );
    }

    @Transactional
    public void markAllRead(Long userId) {
        List<Notification> items = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        for (Notification item : items) {
            item.setRead(true);
        }
        notificationRepository.saveAll(items);
    }
}
