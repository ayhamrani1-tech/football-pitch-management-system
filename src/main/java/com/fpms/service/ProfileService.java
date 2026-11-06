package com.fpms.service;

import com.fpms.domain.BookingStatus;
import com.fpms.domain.CustomerProfile;
import com.fpms.domain.User;
import com.fpms.dto.AuthDtos.ChangePasswordRequest;
import com.fpms.dto.AuthDtos.ProfileDto;
import com.fpms.dto.AuthDtos.UpdateProfileRequest;
import com.fpms.exception.ApiException;
import com.fpms.repository.BookingRepository;
import com.fpms.repository.CustomerProfileRepository;
import com.fpms.repository.NotificationRepository;
import com.fpms.repository.UserRepository;
import com.fpms.security.AppUserPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class ProfileService {

    public static final int CITY_MAX = 60;
    public static final int POSITION_MAX = 30;
    public static final int MIN_AGE = 10;
    public static final int MAX_AGE = 100;

    private final UserRepository userRepository;
    private final CustomerProfileRepository profileRepository;
    private final BookingRepository bookingRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final Clock clock;

    public ProfileService(UserRepository userRepository, CustomerProfileRepository profileRepository,
                          BookingRepository bookingRepository, NotificationRepository notificationRepository,
                          PasswordEncoder passwordEncoder, AuditService auditService, Clock clock) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.bookingRepository = bookingRepository;
        this.notificationRepository = notificationRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ProfileDto get(Long userId) {
        User u = findUser(userId);
        CustomerProfile cp = profileRepository.findById(userId).orElse(null);
        LocalDateTime now = LocalDateTime.now(clock);
        var bookings = bookingRepository.findByCustomerId(userId);
        long upcoming = bookings.stream()
                .filter(b -> BookingStatus.OPEN.contains(b.getStatus()) && b.getEndTime().isAfter(now)).count();
        return new ProfileDto(DtoMapper.user(u), cp == null ? null : cp.getCity(), cp == null ? null : cp.getDateOfBirth(),
                cp == null ? null : cp.getPreferredPosition(), bookings.size(), upcoming,
                notificationRepository.countByUserIdAndReadFalse(userId));
    }

    @Transactional
    public ProfileDto update(Long userId, UpdateProfileRequest req) {
        Map<String, String> errors = validateProfile(req, LocalDate.now(clock));
        if (!errors.isEmpty()) {
            throw ApiException.validation(errors);
        }
        User u = findUser(userId);
        u.setFullName(req.fullName().trim());
        u.setPhone(ValidationRules.normalizePhone(req.phone()));
        u.setUpdatedAt(LocalDateTime.now(clock));
        CustomerProfile cp = profileRepository.findById(userId).orElseGet(() -> new CustomerProfile(u));
        cp.setCity(blankToNull(req.city()));
        cp.setDateOfBirth(req.dateOfBirth());
        cp.setPreferredPosition(blankToNull(req.preferredPosition()));
        profileRepository.save(cp);
        auditService.log(AppUserPrincipal.from(u), "PROFILE_UPDATED", "User", userId, null);
        return get(userId);
    }

    static Map<String, String> validateProfile(UpdateProfileRequest req, LocalDate today) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (req == null) {
            errors.put("request", "Request body is required");
            return errors;
        }
        ValidationRules.putIfError(errors, "fullName", ValidationRules.validateName(req.fullName()));
        ValidationRules.putIfError(errors, "phone", ValidationRules.validatePhone(req.phone()));
        if (req.city() != null && req.city().trim().length() > CITY_MAX) {
            errors.put("city", "City must not exceed " + CITY_MAX + " characters");
        }
        if (req.preferredPosition() != null && req.preferredPosition().trim().length() > POSITION_MAX) {
            errors.put("preferredPosition", "Preferred position must not exceed " + POSITION_MAX + " characters");
        }
        if (req.dateOfBirth() != null) {
            int age = Period.between(req.dateOfBirth(), today).getYears();
            if (req.dateOfBirth().isAfter(today) || age < MIN_AGE || age > MAX_AGE) {
                errors.put("dateOfBirth", "Age must be between " + MIN_AGE + " and " + MAX_AGE + " years");
            }
        }
        return errors;
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        if (req == null || req.currentPassword() == null || req.currentPassword().isEmpty()) {
            throw ApiException.validation(Map.of("currentPassword", "Current password is required"));
        }
        User u = findUser(userId);
        if (!passwordEncoder.matches(req.currentPassword(), u.getPasswordHash())) {
            throw ApiException.validation(Map.of("currentPassword", "Current password is incorrect"));
        }
        String error = ValidationRules.validatePassword(req.newPassword());
        if (error != null) {
            throw ApiException.validation(Map.of("newPassword", error));
        }
        if (req.newPassword().equals(req.currentPassword())) {
            throw ApiException.validation(Map.of("newPassword", "New password must be different from the current password"));
        }
        if (!req.newPassword().equals(req.confirmPassword())) {
            throw ApiException.validation(Map.of("confirmPassword", "Password confirmation does not match"));
        }
        u.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        u.setUpdatedAt(LocalDateTime.now(clock));
        auditService.log(AppUserPrincipal.from(u), "PASSWORD_CHANGED", "User", userId, null);
    }

    private User findUser(Long id) {
        return userRepository.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
