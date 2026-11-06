package com.fpms.service;

import com.fpms.config.AppProperties;
import com.fpms.domain.CustomerProfile;
import com.fpms.domain.NotificationType;
import com.fpms.domain.Role;
import com.fpms.domain.User;
import com.fpms.dto.AuthDtos.AuthResponse;
import com.fpms.dto.AuthDtos.LoginRequest;
import com.fpms.dto.AuthDtos.RegisterRequest;
import com.fpms.exception.ApiException;
import com.fpms.repository.CustomerProfileRepository;
import com.fpms.repository.UserRepository;
import com.fpms.security.AppUserPrincipal;
import com.fpms.security.JwtService;
import com.fpms.security.TokenRevocationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

@Service
public class AuthService {

    public static final String INVALID_CREDENTIALS = "Invalid email or password";

    private final UserRepository userRepository;
    private final CustomerProfileRepository profileRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenRevocationService revocationService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final Clock clock;
    private final int maxFailedLogins;
    private final int lockoutMinutes;

    public AuthService(UserRepository userRepository, CustomerProfileRepository profileRepository,
                       PasswordEncoder passwordEncoder, JwtService jwtService, TokenRevocationService revocationService,
                       NotificationService notificationService, AuditService auditService, Clock clock,
                       AppProperties props) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.revocationService = revocationService;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.clock = clock;
        this.maxFailedLogins = props.security() == null ? 5 : props.security().maxFailedLogins();
        this.lockoutMinutes = props.security() == null ? 15 : props.security().lockoutMinutes();
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (req == null) {
            throw ApiException.badRequest("MALFORMED_REQUEST", "Request body is required");
        }
        Map<String, String> errors = ValidationRules.validateRegistration(req.fullName(), req.email(), req.phone(),
                req.password(), req.confirmPassword());
        if (!errors.isEmpty()) {
            throw ApiException.validation(errors);
        }
        String email = ValidationRules.normalizeEmail(req.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("EMAIL_IN_USE", "An account with this email already exists");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        User user = new User(email, passwordEncoder.encode(req.password()), req.fullName().trim(),
                ValidationRules.normalizePhone(req.phone()), Role.CUSTOMER, now);
        userRepository.save(user);
        profileRepository.save(new CustomerProfile(user));
        notificationService.notify(user.getId(), NotificationType.WELCOME, "Welcome to the pitch!",
                "Your account is ready. Browse our pitches and book your first game.", null);
        auditService.log(AppUserPrincipal.from(user), "USER_REGISTERED", "User", user.getId(), email);
        return new AuthResponse(jwtService.generate(user), jwtService.getExpirationSeconds(), DtoMapper.user(user));
    }

    /**
     * Authenticates a user. After {@code maxFailedLogins} consecutive wrong passwords the account
     * is locked for {@code lockoutMinutes}. Failed-attempt counters are committed even though the
     * method ends with an exception.
     */
    @Transactional(noRollbackFor = ApiException.class, propagation = Propagation.REQUIRED)
    public AuthResponse login(LoginRequest req) {
        if (req == null || req.email() == null || req.email().isBlank() || req.password() == null || req.password().isEmpty()) {
            throw ApiException.badRequest("CREDENTIALS_REQUIRED", "Email and password are required");
        }
        Optional<User> found = userRepository.findByEmailIgnoreCase(req.email().trim());
        if (found.isEmpty()) {
            throw ApiException.unauthorized(INVALID_CREDENTIALS);
        }
        User user = found.get();
        LocalDateTime now = LocalDateTime.now(clock);
        if (user.isLocked(now)) {
            throw new ApiException(HttpStatus.LOCKED, "ACCOUNT_LOCKED",
                    "Too many failed attempts. The account is locked until " + user.getLockedUntil().toLocalTime().withNano(0) + ".");
        }
        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);
            if (attempts >= maxFailedLogins) {
                user.setLockedUntil(now.plusMinutes(lockoutMinutes));
                user.setFailedLoginAttempts(0);
                auditService.log(AppUserPrincipal.from(user), "ACCOUNT_LOCKED", "User", user.getId(), "Too many failed logins");
            }
            throw ApiException.unauthorized(INVALID_CREDENTIALS);
        }
        if (!user.isEnabled()) {
            throw ApiException.forbidden("This account has been deactivated. Please contact the facility.");
        }
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        auditService.log(AppUserPrincipal.from(user), "USER_LOGIN", "User", user.getId(), null);
        return new AuthResponse(jwtService.generate(user), jwtService.getExpirationSeconds(), DtoMapper.user(user));
    }

    public void logout(String tokenId, Instant expiresAt) {
        revocationService.revoke(tokenId, expiresAt);
    }
}
