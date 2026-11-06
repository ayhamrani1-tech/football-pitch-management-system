package com.fpms.service;

import com.fpms.domain.Booking;
import com.fpms.domain.BookingStatus;
import com.fpms.domain.NotificationType;
import com.fpms.domain.Payment;
import com.fpms.domain.PaymentMethod;
import com.fpms.domain.PaymentStatus;
import com.fpms.domain.Permission;
import com.fpms.domain.User;
import com.fpms.dto.BookingDtos.PaymentDto;
import com.fpms.exception.ApiException;
import com.fpms.repository.BookingRepository;
import com.fpms.repository.PaymentRepository;
import com.fpms.repository.UserRepository;
import com.fpms.security.AppUserPrincipal;
import com.fpms.security.PermissionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Payment records for cash-at-facility and manual (bank transfer) payments. There is no online
 * payment gateway: a payment only becomes PAID when an authorised staff member confirms it.
 */
@Service
public class PaymentService {

    public static final int NOTE_MAX = 300;

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final PermissionService permissionService;
    private final Clock clock;

    public PaymentService(PaymentRepository paymentRepository, BookingRepository bookingRepository,
                          UserRepository userRepository, NotificationService notificationService,
                          AuditService auditService, PermissionService permissionService, Clock clock) {
        this.paymentRepository = paymentRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.permissionService = permissionService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<PaymentDto> list(PaymentStatus status) {
        return paymentRepository.findAllWithBooking(status).stream().map(DtoMapper::payment).toList();
    }

    /** Staff confirms that money was received (cash at the desk or a verified manual transfer). */
    @Transactional
    public PaymentDto confirm(Long paymentId, PaymentMethod method, String note, AppUserPrincipal actor) {
        permissionService.require(actor, Permission.CONFIRM_PAYMENTS);
        validateNote(note);
        Payment payment = find(paymentId);
        Booking booking = payment.getBooking();
        if (payment.getStatus() == PaymentStatus.PAID) {
            throw ApiException.conflict("ALREADY_PAID", "This payment has already been confirmed");
        }
        if (payment.getStatus() == PaymentStatus.REFUNDED) {
            throw ApiException.conflict("PAYMENT_REFUNDED", "A refunded payment cannot be confirmed");
        }
        if (booking.getStatus() == BookingStatus.CANCELLED || booking.getStatus() == BookingStatus.REJECTED) {
            throw ApiException.rule("BOOKING_NOT_PAYABLE", "Payments cannot be confirmed for cancelled or rejected bookings");
        }
        User staff = userRepository.findById(actor.id()).orElseThrow(() -> ApiException.notFound("User not found"));
        LocalDateTime now = LocalDateTime.now(clock);
        payment.setStatus(PaymentStatus.PAID);
        payment.setMethod(method == null ? payment.getMethod() : method);
        payment.setPaidAt(now);
        payment.setConfirmedBy(staff);
        if (note != null && !note.isBlank()) {
            payment.setNote(note.trim());
        }
        payment.setUpdatedAt(now);
        notificationService.notify(booking.getCustomer().getId(), NotificationType.PAYMENT_UPDATE, "Payment received",
                "We have received your payment of " + payment.getAmount() + " for booking " + booking.getReference() + ".",
                booking.getReference());
        auditService.log(actor, "PAYMENT_CONFIRMED", "Payment", payment.getId(),
                booking.getReference() + " " + payment.getAmount() + " via " + payment.getMethod());
        return DtoMapper.payment(payment);
    }

    /** Customer reports a manual bank transfer; staff must verify it before it counts as paid. */
    @Transactional
    public PaymentDto submitManualPayment(Long customerId, String reference, String note) {
        if (note == null || note.trim().length() < 4) {
            throw ApiException.validation(Map.of("note", "Please provide the transfer reference (at least 4 characters)"));
        }
        validateNote(note);
        Booking booking = bookingRepository.findByReference(reference == null ? "" : reference.trim().toUpperCase())
                .filter(b -> b.getCustomer().getId().equals(customerId))
                .orElseThrow(() -> ApiException.notFound("Booking not found"));
        Payment payment = booking.getPayment();
        if (payment == null || payment.getStatus() != PaymentStatus.UNPAID) {
            throw ApiException.conflict("PAYMENT_NOT_UNPAID", "Only unpaid bookings can be reported as paid");
        }
        if (!BookingStatus.OPEN.contains(booking.getStatus())) {
            throw ApiException.rule("BOOKING_NOT_PAYABLE", "This booking is no longer payable");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        payment.setStatus(PaymentStatus.PENDING_VERIFICATION);
        payment.setMethod(PaymentMethod.MANUAL_TRANSFER);
        payment.setNote(note.trim());
        payment.setUpdatedAt(now);
        auditService.log(AppUserPrincipal.from(booking.getCustomer()), "PAYMENT_SUBMITTED", "Payment", payment.getId(),
                booking.getReference());
        return DtoMapper.payment(payment);
    }

    @Transactional
    public PaymentDto refund(Long paymentId, String note, AppUserPrincipal actor) {
        permissionService.require(actor, Permission.CONFIRM_PAYMENTS);
        validateNote(note);
        Payment payment = find(paymentId);
        Booking booking = payment.getBooking();
        if (payment.getStatus() != PaymentStatus.PAID) {
            throw ApiException.conflict("PAYMENT_NOT_PAID", "Only paid payments can be refunded");
        }
        if (booking.getStatus() != BookingStatus.CANCELLED && booking.getStatus() != BookingStatus.REJECTED) {
            throw ApiException.rule("BOOKING_STILL_ACTIVE", "Refunds are only recorded for cancelled or rejected bookings");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setNote(note == null || note.isBlank() ? "Refunded at facility" : note.trim());
        payment.setUpdatedAt(now);
        notificationService.notify(booking.getCustomer().getId(), NotificationType.PAYMENT_UPDATE, "Refund recorded",
                "A refund of " + payment.getAmount() + " for booking " + booking.getReference() + " has been recorded.",
                booking.getReference());
        auditService.log(actor, "PAYMENT_REFUNDED", "Payment", payment.getId(), booking.getReference());
        return DtoMapper.payment(payment);
    }

    private Payment find(Long id) {
        return paymentRepository.findById(id).orElseThrow(() -> ApiException.notFound("Payment not found"));
    }

    private static void validateNote(String note) {
        if (note != null && note.trim().length() > NOTE_MAX) {
            throw ApiException.validation(Map.of("note", "Note must not exceed " + NOTE_MAX + " characters"));
        }
    }
}
