package com.wildbite.controller;

import com.wildbite.dto.AuthDtos.ChangePasswordRequest;
import com.wildbite.dto.AuthDtos.UpdateProfileRequest;
import com.wildbite.dto.AuthDtos.UserProfileResponse;
import com.wildbite.dto.EmergencyDtos.NotificationDto;
import com.wildbite.security.WildBiteUserPrincipal;
import com.wildbite.service.AuthService;
import com.wildbite.service.NotificationService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Authenticated user profile, account settings, and dashboard notifications endpoints.
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final AuthService authService;
    private final NotificationService notificationService;

    public UserController(AuthService authService, NotificationService notificationService) {
        this.authService = authService;
        this.notificationService = notificationService;
    }

    @GetMapping("/me")
    public UserProfileResponse getProfile(@AuthenticationPrincipal WildBiteUserPrincipal principal) {
        return authService.getProfile(principal.getUserId());
    }

    @PutMapping("/me")
    public UserProfileResponse updateProfile(
            @AuthenticationPrincipal WildBiteUserPrincipal principal,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        return authService.updateProfile(principal.getUserId(), request);
    }

    @PutMapping("/me/password")
    public ResponseEntity<Map<String, String>> changePassword(
            @AuthenticationPrincipal WildBiteUserPrincipal principal,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        authService.changePassword(principal.getUserId(), request);
        return ResponseEntity.ok(Map.of("message", "Password updated successfully"));
    }

    @GetMapping("/me/notifications")
    public List<NotificationDto> getNotifications(@AuthenticationPrincipal WildBiteUserPrincipal principal) {
        return notificationService.getUserNotifications(principal.getUserId());
    }

    @PatchMapping("/me/notifications/{id}/read")
    public NotificationDto markNotificationRead(
            @AuthenticationPrincipal WildBiteUserPrincipal principal,
            @PathVariable Long id
    ) {
        return notificationService.markRead(principal.getUserId(), id);
    }

    @PatchMapping("/me/notifications/read-all")
    public ResponseEntity<Map<String, String>> markAllRead(
            @AuthenticationPrincipal WildBiteUserPrincipal principal
    ) {
        notificationService.markAllRead(principal.getUserId());
        return ResponseEntity.ok(Map.of("message", "All notifications marked as read"));
    }
}
