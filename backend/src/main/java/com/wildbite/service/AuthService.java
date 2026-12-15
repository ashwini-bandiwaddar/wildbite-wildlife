package com.wildbite.service;

import com.wildbite.dto.AdminDtos.AdminUserUpdateRequest;
import com.wildbite.dto.AuthDtos.AuthResponse;
import com.wildbite.dto.AuthDtos.ChangePasswordRequest;
import com.wildbite.dto.AuthDtos.LoginRequest;
import com.wildbite.dto.AuthDtos.RegisterRequest;
import com.wildbite.dto.AuthDtos.UpdateProfileRequest;
import com.wildbite.dto.AuthDtos.UserProfileResponse;
import com.wildbite.exception.ApiException;
import com.wildbite.model.Role;
import com.wildbite.model.User;
import com.wildbite.repository.RoleRepository;
import com.wildbite.repository.UserRepository;
import com.wildbite.security.JwtTokenProvider;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles registration, authentication, session revocation, profile settings, and admin user management.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final NotificationService notificationService;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            NotificationService notificationService
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.notificationService = notificationService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }

        Role userRole = roleRepository.findByName("ROLE_USER")
                .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Default user role is missing"));

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPhone(request.phone().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(userRole);
        user.setActive(true);
        user.setNotificationsEnabled(true);

        User saved = userRepository.save(user);
        notificationService.notifyUser(
                saved,
                "Welcome to Smart WildBite",
                "Your explorer account is active. You can now book wildlife safaris and order from WildBite Cafe.",
                "ACCOUNT"
        );
        String token = jwtTokenProvider.generateToken(saved);
        return new AuthResponse(token, toProfile(saved));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Your account is currently deactivated. Contact admin.");
        }

        String token = jwtTokenProvider.generateToken(user);
        return new AuthResponse(token, toProfile(user));
    }

    public void logout(String authorizationHeader) {
        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            jwtTokenProvider.revokeToken(authorizationHeader.substring(7).trim());
        }
    }

    @Transactional(readOnly = true)
    public User getRequiredUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(Long userId) {
        return toProfile(getRequiredUser(userId));
    }

    @Transactional
    public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = getRequiredUser(userId);
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone().trim());
        user.setNotificationsEnabled(request.notificationsEnabled());
        return toProfile(userRepository.save(user));
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = getRequiredUser(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        notificationService.notifyUser(
                user,
                "Password Updated",
                "Your WildBite account password was updated successfully.",
                "SECURITY"
        );
    }

    @Transactional(readOnly = true)
    public List<UserProfileResponse> listAllUsers() {
        return userRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toProfile)
                .toList();
    }

    @Transactional
    public UserProfileResponse adminUpdateUser(Long targetUserId, Long actingAdminId, AdminUserUpdateRequest request) {
        User target = getRequiredUser(targetUserId);
        if (request.active() != null) {
            if (target.getId().equals(actingAdminId) && !request.active()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot deactivate your own admin account");
            }
            target.setActive(request.active());
        }
        if (request.roleName() != null && !request.roleName().isBlank()) {
            Role role = roleRepository.findByName(request.roleName().trim().toUpperCase())
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid role: " + request.roleName()));
            if (target.getId().equals(actingAdminId) && !"ROLE_ADMIN".equals(role.getName())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot remove your own admin role");
            }
            target.setRole(role);
        }
        return toProfile(userRepository.save(target));
    }

    public UserProfileResponse toProfile(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole().getName(),
                user.isActive(),
                user.isNotificationsEnabled(),
                user.getCreatedAt()
        );
    }
}
