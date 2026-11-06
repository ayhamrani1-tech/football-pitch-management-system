package com.fpms.service;

import com.fpms.domain.Booking;
import com.fpms.domain.BookingStatus;
import com.fpms.domain.NotificationType;
import com.fpms.domain.Payment;
import com.fpms.domain.PaymentMethod;
import com.fpms.domain.PaymentStatus;
import com.fpms.domain.Permission;
import com.fpms.domain.Pitch;
import com.fpms.domain.Role;
import com.fpms.domain.User;
import com.fpms.dto.BookingDtos.BookingDto;
import com.fpms.dto.BookingDtos.CreateBookingRequest;
import com.fpms.dto.BookingDtos.PageDto;
import com.fpms.dto.BookingDtos.PriceQuoteDto;
import com.fpms.dto.BookingDtos.RescheduleRequest;
import com.fpms.exception.ApiException;
import com.fpms.repository.BookingRepository;
import com.fpms.repository.PaymentRepository;
import com.fpms.repository.PitchRepository;
import com.fpms.repository.UserRepository;
import com.fpms.security.AppUserPrincipal;
import com.fpms.security.PermissionService;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class BookingService {

    public enum Scope { UPCOMING, PAST, CANCELLED, ALL }

    public static final int NOTES_MAX = 500;
    public static final int REASON_MAX = 500;
    private static final String REF_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final DateTimeFormatter REF_DATE = DateTimeFormatter.ofPattern("yyMMdd");
    private static final DateTimeFormatter HUMAN = DateTimeFormatter.ofPattern("EEE d MMM yyyy, HH:mm", Locale.ENGLISH);

    private final BookingRepository bookingRepository;
    private final PitchRepository pitchRepository;
    private final UserRepository userRepository;
    private final PaymentRepository paymentRepository;
    private final AvailabilityService availabilityService;
    private final PricingService pricingService;
    private final SettingsService settingsService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final PermissionService permissionService;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public BookingService(BookingRepository bookingRepository, PitchRepository pitchRepository,
                          UserRepository userRepository, PaymentRepository paymentRepository,
                          AvailabilityService availabilityService, PricingService pricingService,
                          SettingsService settingsService, NotificationService notificationService,
                          AuditService auditService, PermissionService permissionService, Clock clock) {
        this.bookingRepository = bookingRepository;
        this.pitchRepository = pitchRepository;
        this.userRepository = userRepository;
        this.paymentRepository = paymentRepository;
        this.availabilityService = availabilityService;
        this.pricingService = pricingService;
        this.settingsService = settingsService;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.permissionService = permissionService;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ customer operations

    @Transactional(readOnly = true)
    public PriceQuoteDto quote(Long pitchId, LocalDate date, LocalTime startTime, Integer duration) {
        requireBookingInputs(pitchId, date, startTime, duration);
        Pitch pitch = pitchRepository.findById(pitchId).orElseThrow(() -> ApiException.notFound("Pitch not found"));
        LocalDateTime start = date.atTime(startTime);
        BookingPolicy policy = settingsService.getPolicy();
        availabilityService.validateRules(pitch, start, duration, policy);
        boolean available = true;
        String message = "This slot is available";
        try {
            availabilityService.checkConflicts(pitchId, start, start.plusMinutes(duration), null);
        } catch (ApiException ex) {
            available = false;
            message = ex.getMessage();
        }
        PricingService.PriceBreakdown price = pricingService.calculate(pitch, start, duration);
        return new PriceQuoteDto(pitchId, start, start.plusMinutes(duration), duration, price.baseHourlyPrice(),
                price.baseAmount(), price.adjustmentAmount(), price.totalPrice(), price.appliedRules(),
                policy.currency(), available, message);
    }

    /**
     * Creates a reservation. The pitch row is locked (SELECT ... FOR UPDATE) for the rest of the
     * transaction, so two concurrent requests for the same pitch are processed one after the other
     * and the second one sees the first booking during its overlap check.
     */
    @Transactional
    public BookingDto create(Long customerId, CreateBookingRequest req) {
        requireBookingInputs(req == null ? null : req.pitchId(), req == null ? null : req.date(),
                req == null ? null : req.startTime(), req == null ? null : req.durationMinutes());
        String notes = req.notes() == null ? null : req.notes().trim();
        if (notes != null && notes.length() > NOTES_MAX) {
            throw ApiException.validation(Map.of("notes", "Notes must not exceed " + NOTES_MAX + " characters"));
        }
        User customer = userRepository.findById(customerId).orElseThrow(() -> ApiException.notFound("User not found"));
        if (!customer.isEnabled()) {
            throw ApiException.forbidden("Your account is deactivated");
        }
        if (customer.getRole() != Role.CUSTOMER) {
            throw ApiException.forbidden("Only customer accounts can create reservations");
        }
        Pitch pitch = pitchRepository.findByIdForUpdate(req.pitchId())
                .orElseThrow(() -> ApiException.notFound("Pitch not found"));
        LocalDateTime start = req.date().atTime(req.startTime());
        int duration = req.durationMinutes();
        availabilityService.validateBooking(pitch, start, duration, null);

        BookingPolicy policy = settingsService.getPolicy();
        PricingService.PriceBreakdown price = pricingService.calculate(pitch, start, duration);
        LocalDateTime now = LocalDateTime.now(clock);

        Booking booking = new Booking();
        booking.setReference(generateReference(start.toLocalDate()));
        booking.setCustomer(customer);
        booking.setPitch(pitch);
        booking.setStartTime(start);
        booking.setEndTime(start.plusMinutes(duration));
        booking.setDurationMinutes(duration);
        booking.setTotalPrice(price.totalPrice());
        booking.setStatus(policy.autoConfirm() ? BookingStatus.CONFIRMED : BookingStatus.PENDING);
        booking.setNotes(notes == null || notes.isEmpty() ? null : notes);
        booking.setCreatedAt(now);
        booking.setUpdatedAt(now);
        bookingRepository.saveAndFlush(booking);

        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setAmount(price.totalPrice());
        payment.setMethod(PaymentMethod.CASH_AT_FACILITY);
        payment.setStatus(PaymentStatus.UNPAID);
        payment.setCreatedAt(now);
        payment.setUpdatedAt(now);
        paymentRepository.save(payment);
        booking.setPayment(payment);

        boolean confirmed = booking.getStatus() == BookingStatus.CONFIRMED;
        notificationService.notify(customerId, confirmed ? NotificationType.BOOKING_CONFIRMED : NotificationType.BOOKING_CREATED,
                confirmed ? "Booking confirmed" : "Booking request received",
                "Your reservation " + booking.getReference() + " for " + pitch.getName() + " on "
                        + HUMAN.format(start) + " (" + duration + " min, " + price.totalPrice() + " " + policy.currency()
                        + ") is " + (confirmed ? "confirmed." : "awaiting confirmation by our staff."),
                booking.getReference());
        auditService.log(AppUserPrincipal.from(customer), "BOOKING_CREATED", "Booking", booking.getReference(),
                pitch.getName() + " " + start + " " + duration + "min");
        return DtoMapper.booking(booking, policy, now);
    }

    @Transactional(readOnly = true)
    public List<BookingDto> myBookings(Long customerId, Scope scope) {
        LocalDateTime now = LocalDateTime.now(clock);
        BookingPolicy policy = settingsService.getPolicy();
        Scope s = scope == null ? Scope.ALL : scope;
        List<Booking> all = bookingRepository.findByCustomerId(customerId);
        List<BookingDto> result = new ArrayList<>();
        for (Booking b : all) {
            if (s == Scope.ALL || classify(b, now) == s) {
                result.add(DtoMapper.booking(b, policy, now));
            }
        }
        if (s == Scope.UPCOMING) {
            result.sort((a, b) -> a.startTime().compareTo(b.startTime()));
        }
        return result;
    }

    /** Places a booking into exactly one history tab. */
    public static Scope classify(Booking booking, LocalDateTime now) {
        BookingStatus status = booking.getStatus();
        if (status == BookingStatus.CANCELLED || status == BookingStatus.REJECTED) {
            return Scope.CANCELLED;
        }
        if (status == BookingStatus.COMPLETED || !booking.getEndTime().isAfter(now)) {
            return Scope.PAST;
        }
        return Scope.UPCOMING;
    }

    @Transactional(readOnly = true)
    public BookingDto myBooking(Long customerId, String reference) {
        Booking b = findOwned(customerId, reference);
        return DtoMapper.booking(b, settingsService.getPolicy(), LocalDateTime.now(clock));
    }

    @Transactional
    public BookingDto cancelByCustomer(Long customerId, String reference, String reason) {
        Booking booking = findOwned(customerId, reference);
        BookingPolicy policy = settingsService.getPolicy();
        LocalDateTime now = LocalDateTime.now(clock);
        validateReason(reason, false);
        if (!BookingStatus.OPEN.contains(booking.getStatus())) {
            throw ApiException.conflict("INVALID_STATUS_TRANSITION",
                    "Only pending or confirmed bookings can be cancelled (current status: " + booking.getStatus() + ")");
        }
        if (!isWithinCancellationWindow(booking.getStartTime(), now, policy.cancellationDeadlineHours())) {
            throw ApiException.rule("CANCELLATION_DEADLINE_PASSED", "Bookings can only be cancelled at least "
                    + policy.cancellationDeadlineHours() + " hours before the start time. Please contact the facility.");
        }
        applyStatus(booking, BookingStatus.CANCELLED, blankToNull(reason, "Cancelled by customer"), now);
        notificationService.notify(customerId, NotificationType.BOOKING_CANCELLED, "Booking cancelled",
                "Your reservation " + booking.getReference() + " for " + booking.getPitch().getName() + " on "
                        + HUMAN.format(booking.getStartTime()) + " has been cancelled."
                        + paidNote(booking), booking.getReference());
        auditService.log(principalOf(booking.getCustomer()), "BOOKING_CANCELLED", "Booking", booking.getReference(),
                "Cancelled by customer");
        return DtoMapper.booking(booking, policy, now);
    }

    /** True when {@code now} is not later than {@code start - deadlineHours}. */
    public static boolean isWithinCancellationWindow(LocalDateTime start, LocalDateTime now, int deadlineHours) {
        return !now.isAfter(start.minusHours(deadlineHours));
    }

    // ------------------------------------------------------------------ staff operations

    @Transactional(readOnly = true)
    public PageDto<BookingDto> search(String q, LocalDate from, LocalDate to, Long pitchId, BookingStatus status,
                                      int page, int size) {
        int safeSize = Math.max(1, Math.min(size, 100));
        int safePage = Math.max(0, page);
        Specification<Booking> spec = buildSpec(q, from, to, pitchId, status);
        Page<Booking> result = bookingRepository.findAll(spec,
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "startTime")));
        BookingPolicy policy = settingsService.getPolicy();
        LocalDateTime now = LocalDateTime.now(clock);
        return new PageDto<>(result.getContent().stream().map(b -> DtoMapper.booking(b, policy, now)).toList(),
                safePage, safeSize, result.getTotalElements(), result.getTotalPages());
    }

    static Specification<Booking> buildSpec(String q, LocalDate from, LocalDate to, Long pitchId, BookingStatus status) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("startTime"), from.atStartOfDay()));
            }
            if (to != null) {
                predicates.add(cb.lessThan(root.get("startTime"), to.plusDays(1).atStartOfDay()));
            }
            if (pitchId != null) {
                predicates.add(cb.equal(root.get("pitch").get("id"), pitchId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase() + "%";
                Join<Booking, User> customer = root.join("customer");
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("reference")), like),
                        cb.like(cb.lower(customer.get("fullName")), like),
                        cb.like(cb.lower(customer.get("email")), like),
                        cb.like(customer.get("phone"), like)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    @Transactional(readOnly = true)
    public BookingDto get(Long id) {
        return DtoMapper.booking(find(id), settingsService.getPolicy(), LocalDateTime.now(clock));
    }

    @Transactional
    public BookingDto confirm(Long id, AppUserPrincipal actor) {
        permissionService.require(actor, Permission.MANAGE_BOOKINGS);
        Booking booking = find(id);
        LocalDateTime now = LocalDateTime.now(clock);
        transition(booking, BookingStatus.CONFIRMED, null, now);
        notificationService.notify(booking.getCustomer().getId(), NotificationType.BOOKING_CONFIRMED, "Booking confirmed",
                "Great news! Your reservation " + booking.getReference() + " for " + booking.getPitch().getName()
                        + " on " + HUMAN.format(booking.getStartTime()) + " is confirmed. Please pay "
                        + booking.getTotalPrice() + " at the facility.", booking.getReference());
        auditService.log(actor, "BOOKING_CONFIRMED", "Booking", booking.getReference(), null);
        return DtoMapper.booking(booking, settingsService.getPolicy(), now);
    }

    @Transactional
    public BookingDto reject(Long id, String reason, AppUserPrincipal actor) {
        permissionService.require(actor, Permission.MANAGE_BOOKINGS);
        validateReason(reason, true);
        Booking booking = find(id);
        LocalDateTime now = LocalDateTime.now(clock);
        transition(booking, BookingStatus.REJECTED, reason.trim(), now);
        notificationService.notify(booking.getCustomer().getId(), NotificationType.BOOKING_REJECTED, "Booking rejected",
                "Unfortunately your reservation " + booking.getReference() + " for " + booking.getPitch().getName()
                        + " on " + HUMAN.format(booking.getStartTime()) + " was rejected. Reason: " + reason.trim(),
                booking.getReference());
        auditService.log(actor, "BOOKING_REJECTED", "Booking", booking.getReference(), reason.trim());
        return DtoMapper.booking(booking, settingsService.getPolicy(), now);
    }

    @Transactional
    public BookingDto cancelByStaff(Long id, String reason, AppUserPrincipal actor) {
        permissionService.require(actor, Permission.MANAGE_BOOKINGS);
        validateReason(reason, true);
        Booking booking = find(id);
        LocalDateTime now = LocalDateTime.now(clock);
        transition(booking, BookingStatus.CANCELLED, reason.trim(), now);
        notificationService.notify(booking.getCustomer().getId(), NotificationType.BOOKING_CANCELLED, "Booking cancelled by the facility",
                "Your reservation " + booking.getReference() + " for " + booking.getPitch().getName() + " on "
                        + HUMAN.format(booking.getStartTime()) + " was cancelled by the facility. Reason: " + reason.trim()
                        + paidNote(booking), booking.getReference());
        auditService.log(actor, "BOOKING_CANCELLED", "Booking", booking.getReference(), reason.trim());
        return DtoMapper.booking(booking, settingsService.getPolicy(), now);
    }

    @Transactional
    public BookingDto complete(Long id, AppUserPrincipal actor) {
        permissionService.require(actor, Permission.MANAGE_BOOKINGS);
        Booking booking = find(id);
        LocalDateTime now = LocalDateTime.now(clock);
        if (booking.getStatus() == BookingStatus.CONFIRMED && booking.getStartTime().isAfter(now)) {
            throw ApiException.rule("BOOKING_NOT_STARTED", "A booking can only be completed after its start time");
        }
        transition(booking, BookingStatus.COMPLETED, null, now);
        notificationService.notify(booking.getCustomer().getId(), NotificationType.BOOKING_COMPLETED, "Thanks for playing!",
                "Your session " + booking.getReference() + " at " + booking.getPitch().getName()
                        + " has been marked as completed.", booking.getReference());
        auditService.log(actor, "BOOKING_COMPLETED", "Booking", booking.getReference(), null);
        return DtoMapper.booking(booking, settingsService.getPolicy(), now);
    }

    @Transactional
    public BookingDto reschedule(Long id, RescheduleRequest req, AppUserPrincipal actor) {
        permissionService.require(actor, Permission.MANAGE_BOOKINGS);
        Booking existing = find(id);
        requireBookingInputs(existing.getPitch().getId(), req == null ? null : req.date(),
                req == null ? null : req.startTime(), req == null ? null : req.durationMinutes());
        if (!BookingStatus.OPEN.contains(existing.getStatus())) {
            throw ApiException.conflict("INVALID_STATUS_TRANSITION", "Only pending or confirmed bookings can be rescheduled");
        }
        Pitch pitch = pitchRepository.findByIdForUpdate(existing.getPitch().getId())
                .orElseThrow(() -> ApiException.notFound("Pitch not found"));
        LocalDateTime start = req.date().atTime(req.startTime());
        int duration = req.durationMinutes();
        availabilityService.validateBooking(pitch, start, duration, existing.getId());
        LocalDateTime oldStart = existing.getStartTime();
        PricingService.PriceBreakdown price = pricingService.calculate(pitch, start, duration);
        LocalDateTime now = LocalDateTime.now(clock);
        existing.setStartTime(start);
        existing.setEndTime(start.plusMinutes(duration));
        existing.setDurationMinutes(duration);
        existing.setTotalPrice(price.totalPrice());
        existing.setUpdatedAt(now);
        Payment payment = existing.getPayment();
        if (payment != null && payment.getStatus() != PaymentStatus.PAID && payment.getStatus() != PaymentStatus.REFUNDED) {
            payment.setAmount(price.totalPrice());
            payment.setUpdatedAt(now);
        }
        notificationService.notify(existing.getCustomer().getId(), NotificationType.BOOKING_CHANGED, "Booking rescheduled",
                "Your reservation " + existing.getReference() + " was moved from " + HUMAN.format(oldStart) + " to "
                        + HUMAN.format(start) + " (" + duration + " min). New total: " + price.totalPrice() + ".",
                existing.getReference());
        auditService.log(actor, "BOOKING_RESCHEDULED", "Booking", existing.getReference(), oldStart + " -> " + start);
        return DtoMapper.booking(existing, settingsService.getPolicy(), now);
    }

    // ------------------------------------------------------------------ helpers

    /** Enforces the booking status state machine. */
    static void transition(Booking booking, BookingStatus target, String reason, LocalDateTime now) {
        if (!booking.getStatus().canTransitionTo(target)) {
            throw ApiException.conflict("INVALID_STATUS_TRANSITION",
                    "Cannot change booking status from " + booking.getStatus() + " to " + target);
        }
        applyStatus(booking, target, reason, now);
    }

    private static void applyStatus(Booking booking, BookingStatus target, String reason, LocalDateTime now) {
        booking.setStatus(target);
        if (reason != null) {
            booking.setStatusReason(reason);
        }
        booking.setUpdatedAt(now);
    }

    private static String paidNote(Booking booking) {
        Payment p = booking.getPayment();
        return p != null && p.getStatus() == PaymentStatus.PAID
                ? " Your payment of " + p.getAmount() + " will be refunded at the facility." : "";
    }

    static void requireBookingInputs(Long pitchId, LocalDate date, LocalTime start, Integer duration) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (pitchId == null) {
            errors.put("pitchId", "Pitch is required");
        }
        if (date == null) {
            errors.put("date", "Booking date is required");
        }
        if (start == null) {
            errors.put("startTime", "Start time is required");
        }
        if (duration == null) {
            errors.put("durationMinutes", "Duration is required");
        }
        if (!errors.isEmpty()) {
            throw ApiException.validation(errors);
        }
    }

    private static void validateReason(String reason, boolean required) {
        boolean blank = reason == null || reason.isBlank();
        if (required && blank) {
            throw ApiException.validation(Map.of("reason", "A reason is required"));
        }
        if (!blank && reason.trim().length() > REASON_MAX) {
            throw ApiException.validation(Map.of("reason", "Reason must not exceed " + REASON_MAX + " characters"));
        }
    }

    private static String blankToNull(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private Booking findOwned(Long customerId, String reference) {
        Booking b = bookingRepository.findByReference(reference == null ? "" : reference.trim().toUpperCase())
                .orElseThrow(() -> ApiException.notFound("Booking not found"));
        if (!b.getCustomer().getId().equals(customerId)) {
            // Do not reveal that the reference exists for someone else.
            throw ApiException.notFound("Booking not found");
        }
        return b;
    }

    private Booking find(Long id) {
        return bookingRepository.findById(id).orElseThrow(() -> ApiException.notFound("Booking not found"));
    }

    private static AppUserPrincipal principalOf(User u) {
        return AppUserPrincipal.from(u);
    }

    String generateReference(LocalDate date) {
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder sb = new StringBuilder("FP-").append(REF_DATE.format(date)).append('-');
            for (int i = 0; i < 5; i++) {
                sb.append(REF_ALPHABET.charAt(random.nextInt(REF_ALPHABET.length())));
            }
            String ref = sb.toString();
            if (!bookingRepository.existsByReference(ref)) {
                return ref;
            }
        }
        throw new IllegalStateException("Could not generate a unique booking reference");
    }
}
