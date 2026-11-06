package com.fpms.dto;

import com.fpms.domain.Permission;
import com.fpms.domain.Role;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(String fullName, String email, String phone, String password, String confirmPassword) {
    }

    public record LoginRequest(String email, String password) {
    }

    public record AuthResponse(String token, long expiresInSeconds, UserDto user) {
    }

    public record UserDto(Long id, String email, String fullName, String phone, Role role, boolean enabled,
                          Set<Permission> permissions, String jobTitle, LocalDateTime createdAt) {
    }

    public record ProfileDto(UserDto user, String city, LocalDate dateOfBirth, String preferredPosition,
                             long totalBookings, long upcomingBookings, long unreadNotifications) {
    }

    public record UpdateProfileRequest(String fullName, String phone, String city, LocalDate dateOfBirth,
                                       String preferredPosition) {
    }

    public record ChangePasswordRequest(String currentPassword, String newPassword, String confirmPassword) {
    }
}
