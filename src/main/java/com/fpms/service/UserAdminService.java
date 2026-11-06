package com.fpms.service;

import com.fpms.domain.Booking;
import com.fpms.domain.BookingStatus;
import com.fpms.domain.CustomerProfile;
import com.fpms.domain.PaymentStatus;
import com.fpms.domain.Permission;
import com.fpms.domain.Role;
import com.fpms.domain.User;
import com.fpms.dto.AdminDtos.CustomerDetailDto;
import com.fpms.dto.AdminDtos.CustomerSummaryDto;
import com.fpms.dto.AdminDtos.EmployeeRequest;
import com.fpms.dto.AdminDtos.EmployeeUpdateRequest;
import com.fpms.dto.AuthDtos.UserDto;
import com.fpms.exception.ApiException;
import com.fpms.repository.BookingRepository;
import com.fpms.repository.CustomerProfileRepository;
import com.fpms.repository.UserRepository;
import com.fpms.security.AppUserPrincipal;
import com.fpms.security.PermissionService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Customer and employee account administration. */
@Service
public class UserAdminService {

    private final UserRepository userRepository;
    private final CustomerProfileRepository profileRepository;
    private final BookingRepository bookingRepository;
    private final PasswordEncoder passwordEncoder;
    private final SettingsService settingsService;
    private final AuditService auditService;
    private final PermissionService permissionService;
    private final Clock clock;

    public UserAdminService(UserRepository userRepository, CustomerProfileRepository profileRepository,
                            BookingRepository bookingRepository, PasswordEncoder passwordEncoder,
                            SettingsService settingsService, AuditService auditService,
                            PermissionService permissionService, Clock clock) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.bookingRepository = bookingRepository;
        this.passwordEncoder = passwordEncoder;
        this.settingsService = settingsService;
        this.auditService = auditService;
        this.permissionService = permissionService;
        this.clock = clock;
    }

    // ------------------------------------------------------------ customers

    @Transactional(readOnly = true)
    public List<CustomerSummaryDto> customers(String q, AppUserPrincipal actor) {
        permissionService.require(actor, Permission.VIEW_CUSTOMERS);
        String query = q == null ? "" : q.trim().toLowerCase();
        return userRepository.search(Role.CUSTOMER, query).stream().map(u -> {
            List<Booking> bookings = bookingRepository.findByCustomerId(u.getId());
            LocalDateTime last = bookings.isEmpty() ? null : bookings.get(0).getStartTime();
            return new CustomerSummaryDto(u.getId(), u.getFullName(), u.getEmail(), u.getPhone(), u.isEnabled(),
                    u.getCreatedAt(), bookings.size(), last);
        }).toList();
    }

    @Transactional(readOnly = true)
    public CustomerDetailDto customer(Long id, AppUserPrincipal actor) {
        permissionService.require(actor, Permission.VIEW_CUSTOMERS);
        User u = userRepository.findById(id).filter(x -> x.getRole() == Role.CUSTOMER)
                .orElseThrow(() -> ApiException.notFound("Customer not found"));
        CustomerProfile cp = profileRepository.findById(id).orElse(null);
        List<Booking> bookings = bookingRepository.findByCustomerId(id);
        BookingPolicy policy = settingsService.getPolicy();
        LocalDateTime now = LocalDateTime.now(clock);
        long completed = bookings.stream().filter(b -> b.getStatus() == BookingStatus.COMPLETED).count();
        long cancelled = bookings.stream().filter(b -> b.getStatus() == BookingStatus.CANCELLED).count();
        BigDecimal paid = bookings.stream()
                .filter(b -> b.getPayment() != null && b.getPayment().getStatus() == PaymentStatus.PAID)
                .map(b -> b.getPayment().getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CustomerDetailDto(DtoMapper.user(u), cp == null ? null : cp.getCity(),
                cp == null ? null : cp.getDateOfBirth(), cp == null ? null : cp.getPreferredPosition(),
                bookings.size(), completed, cancelled, paid,
                bookings.stream().map(b -> DtoMapper.booking(b, policy, now)).toList());
    }

    @Transactional
    public UserDto setCustomerEnabled(Long id, boolean enabled, AppUserPrincipal actor) {
        User u = userRepository.findById(id).filter(x -> x.getRole() == Role.CUSTOMER)
                .orElseThrow(() -> ApiException.notFound("Customer not found"));
        u.setEnabled(enabled);
        u.setUpdatedAt(LocalDateTime.now(clock));
        auditService.log(actor, enabled ? "CUSTOMER_ACTIVATED" : "CUSTOMER_DEACTIVATED", "User", id, u.getEmail());
        return DtoMapper.user(u);
    }

    // ------------------------------------------------------------ employees

    @Transactional(readOnly = true)
    public List<UserDto> staff() {
        return userRepository.findByRoleInOrderByFullNameAsc(List.of(Role.ADMIN, Role.EMPLOYEE)).stream()
                .map(DtoMapper::user).toList();
    }

    @Transactional
    public UserDto createEmployee(EmployeeRequest req, AppUserPrincipal actor) {
        if (req == null) {
            throw ApiException.badRequest("MALFORMED_REQUEST", "Request body is required");
        }
        Map<String, String> errors = ValidationRules.validateRegistration(req.fullName(), req.email(), req.phone(),
                req.password(), req.password());
        validateStaffRole(req.role(), errors);
        validateJobTitle(req.jobTitle(), errors);
        if (!errors.isEmpty()) {
            throw ApiException.validation(errors);
        }
        String email = ValidationRules.normalizeEmail(req.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("EMAIL_IN_USE", "An account with this email already exists");
        }
        User u = new User(email, passwordEncoder.encode(req.password()), req.fullName().trim(),
                ValidationRules.normalizePhone(req.phone()), req.role(), LocalDateTime.now(clock));
        u.setJobTitle(blankToNull(req.jobTitle()));
        u.setPermissions(permissionsFor(req.role(), req.permissions()));
        userRepository.save(u);
        auditService.log(actor, "EMPLOYEE_CREATED", "User", u.getId(), email + " as " + req.role());
        return DtoMapper.user(u);
    }

    @Transactional
    public UserDto updateEmployee(Long id, EmployeeUpdateRequest req, AppUserPrincipal actor) {
        User u = findStaff(id);
        if (req == null) {
            throw ApiException.badRequest("MALFORMED_REQUEST", "Request body is required");
        }
        Map<String, String> errors = new LinkedHashMap<>();
        ValidationRules.putIfError(errors, "fullName", ValidationRules.validateName(req.fullName()));
        ValidationRules.putIfError(errors, "phone", ValidationRules.validatePhone(req.phone()));
        validateStaffRole(req.role(), errors);
        validateJobTitle(req.jobTitle(), errors);
        if (u.getId().equals(actor.id()) && req.role() != Role.ADMIN) {
            errors.put("role", "You cannot remove your own administrator role");
        }
        if (!errors.isEmpty()) {
            throw ApiException.validation(errors);
        }
        u.setFullName(req.fullName().trim());
        u.setPhone(ValidationRules.normalizePhone(req.phone()));
        u.setRole(req.role());
        u.setJobTitle(blankToNull(req.jobTitle()));
        u.getPermissions().clear();
        u.getPermissions().addAll(permissionsFor(req.role(), req.permissions()));
        u.setUpdatedAt(LocalDateTime.now(clock));
        auditService.log(actor, "EMPLOYEE_UPDATED", "User", id, u.getEmail() + " role=" + u.getRole() + " perms=" + u.getPermissions());
        return DtoMapper.user(u);
    }

    @Transactional
    public UserDto setStaffEnabled(Long id, boolean enabled, AppUserPrincipal actor) {
        User u = findStaff(id);
        if (u.getId().equals(actor.id()) && !enabled) {
            throw ApiException.rule("CANNOT_DEACTIVATE_SELF", "You cannot deactivate your own account");
        }
        u.setEnabled(enabled);
        u.setUpdatedAt(LocalDateTime.now(clock));
        auditService.log(actor, enabled ? "EMPLOYEE_ACTIVATED" : "EMPLOYEE_DEACTIVATED", "User", id, u.getEmail());
        return DtoMapper.user(u);
    }

    private User findStaff(Long id) {
        return userRepository.findById(id).filter(x -> x.getRole() != Role.CUSTOMER)
                .orElseThrow(() -> ApiException.notFound("Employee not found"));
    }

    private static void validateStaffRole(Role role, Map<String, String> errors) {
        if (role == null || role == Role.CUSTOMER) {
            errors.put("role", "Role must be EMPLOYEE or ADMIN");
        }
    }

    private static void validateJobTitle(String jobTitle, Map<String, String> errors) {
        if (jobTitle != null && jobTitle.trim().length() > 80) {
            errors.put("jobTitle", "Job title must not exceed 80 characters");
        }
    }

    static Set<Permission> permissionsFor(Role role, Set<Permission> requested) {
        if (role == Role.ADMIN || requested == null || requested.isEmpty()) {
            return EnumSet.noneOf(Permission.class);
        }
        return EnumSet.copyOf(requested);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
