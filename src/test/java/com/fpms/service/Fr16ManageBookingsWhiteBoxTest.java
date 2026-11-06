package com.fpms.service;

import com.fpms.domain.Booking;
import com.fpms.domain.BookingStatus;
import com.fpms.domain.NotificationType;
import com.fpms.domain.Payment;
import com.fpms.domain.PaymentStatus;
import com.fpms.domain.Permission;
import com.fpms.domain.Pitch;
import com.fpms.domain.Role;
import com.fpms.dto.BookingDtos.BookingDto;
import com.fpms.dto.BookingDtos.PageDto;
import com.fpms.dto.BookingDtos.RescheduleRequest;
import com.fpms.security.AppUserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static com.fpms.support.Evidence.Kind.BRANCH;
import static com.fpms.support.Evidence.Kind.STATEMENT;
import static com.fpms.support.WhiteBox.NOW;
import static com.fpms.support.WhiteBox.booking;
import static com.fpms.support.WhiteBox.check;
import static com.fpms.support.WhiteBox.payment;
import static com.fpms.support.WhiteBox.pitch;
import static com.fpms.support.WhiteBox.principal;
import static com.fpms.support.WhiteBox.user;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** FR-16 Manage booking requests - white-box tests of the staff operations in BookingService and the status machine. */
class Fr16ManageBookingsWhiteBoxTest {

    private static final String FR = "FR-16";
    private static final LocalDate TUESDAY = NOW.toLocalDate().plusDays(1);

    private ServiceFixture f;
    private Pitch falcon;
    private Booking b;
    private final AppUserPrincipal admin = principal(Role.ADMIN);

    @BeforeEach
    void setUp() {
        f = new ServiceFixture();
        falcon = pitch(1, "25.00", "08:00", "23:00");
        b = booking(1, user(4, Role.CUSTOMER), falcon, TUESDAY.atTime(14, 0), 60, BookingStatus.PENDING);
        when(f.bookings.findById(1L)).thenReturn(Optional.of(b));
        when(f.pitches.findByIdForUpdate(1L)).thenReturn(Optional.of(falcon));
    }

    private NotificationType notified() {
        ArgumentCaptor<NotificationType> type = ArgumentCaptor.forClass(NotificationType.class);
        verify(f.notifier).notify(eq(4L), type.capture(), anyString(), anyString(), anyString());
        return type.getValue();
    }

    private static String can(BookingStatus from, BookingStatus to) {
        return String.valueOf(from.canTransitionTo(to));
    }

    private BookingDto reschedule(String time, int duration) {
        return f.bookingService.reschedule(1L, new RescheduleRequest(TUESDAY, LocalTime.parse(time), duration), admin);
    }

    // ------------------------------------------------------------------ statement coverage

    @Test
    void sc01_confirm() {
        check(FR, STATEMENT, "SC-16-01", "confirm: permission, transition, notification, audit", "PENDING booking 1",
                "returns CONFIRMED BOOKING_CONFIRMED", () -> f.bookingService.confirm(1L, admin).status() + " " + notified());
    }

    @Test
    void sc02_reject() {
        check(FR, STATEMENT, "SC-16-02", "reject: reason validated and stored, customer notified", "reason ' League fixture '",
                "returns REJECTED League fixture BOOKING_REJECTED", () -> {
                    BookingDto d = f.bookingService.reject(1L, " League fixture ", admin);
                    return d.status() + " " + d.statusReason() + " " + notified();
                });
    }

    @Test
    void sc03_cancelByStaff() {
        b.setStatus(BookingStatus.CONFIRMED);
        check(FR, STATEMENT, "SC-16-03", "cancelByStaff: transition and notification statements", "CONFIRMED booking, reason 'Storm'",
                "returns CANCELLED Storm BOOKING_CANCELLED", () -> {
                    BookingDto d = f.bookingService.cancelByStaff(1L, "Storm", admin);
                    return d.status() + " " + d.statusReason() + " " + notified();
                });
    }

    @Test
    void sc04_complete() {
        b.setStatus(BookingStatus.CONFIRMED);
        b.setStartTime(NOW.minusHours(1));
        check(FR, STATEMENT, "SC-16-04", "complete: started confirmed booking completed and customer thanked",
                "CONFIRMED booking that started 1 h ago", "returns COMPLETED BOOKING_COMPLETED",
                () -> f.bookingService.complete(1L, admin).status() + " " + notified());
    }

    @Test
    void sc05_reschedule() {
        check(FR, STATEMENT, "SC-16-05", "reschedule: validation, re-pricing and notification statements", "move to 19:00 for 90 min",
                "returns 2026-11-10T19:00 90 43.13 BOOKING_CHANGED", () -> {
                    when(f.rules.findActiveRules()).thenReturn(List.of(com.fpms.support.WhiteBox.rule("Peak",
                            com.fpms.domain.PricingRuleType.PEAK_HOUR, "15", null, LocalTime.of(18, 0), LocalTime.of(22, 0))));
                    BookingDto d = reschedule("19:00", 90);
                    return d.startTime() + " " + d.durationMinutes() + " " + d.totalPrice() + " " + notified();
                });
    }

    @Test
    void sc06_permissionDenied() {
        check(FR, STATEMENT, "SC-16-06", "permissionService.require statement rejects staff without MANAGE_BOOKINGS",
                "EMPLOYEE {VIEW_BOOKINGS} confirms", "throws 403 FORBIDDEN",
                () -> f.bookingService.confirm(1L, principal(Role.EMPLOYEE, Permission.VIEW_BOOKINGS)));
    }

    @Test
    void sc07_searchAndGet() {
        when(f.bookings.findAll(any(Specification.class), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(b)));
        check(FR, STATEMENT, "SC-16-07", "search + get statements", "page 0 size 20, then get booking 1",
                "returns items=1 page=0 size=20 total=1 get=FP-261110-T0001", () -> {
                    PageDto<BookingDto> page = f.bookingService.search(null, null, null, null, null, 0, 20);
                    return "items=" + page.items().size() + " page=" + page.page() + " size=" + page.size() + " total="
                            + page.totalItems() + " get=" + f.bookingService.get(1L).reference();
                });
    }

    // ------------------------------------------------------------------ branch coverage

    @Test
    void bc01_pendingTransitions() {
        check(FR, BRANCH, "BC-16-01", "canTransitionTo from PENDING: CONFIRMED/REJECTED/CANCELLED true, COMPLETED false",
                "PENDING -> CONFIRMED, REJECTED, CANCELLED, COMPLETED", "returns true,true,true,false",
                () -> can(BookingStatus.PENDING, BookingStatus.CONFIRMED) + "," + can(BookingStatus.PENDING, BookingStatus.REJECTED)
                        + "," + can(BookingStatus.PENDING, BookingStatus.CANCELLED) + "," + can(BookingStatus.PENDING, BookingStatus.COMPLETED));
    }

    @Test
    void bc02_confirmedTransitions() {
        check(FR, BRANCH, "BC-16-02", "canTransitionTo from CONFIRMED: CANCELLED/COMPLETED true, REJECTED false",
                "CONFIRMED -> CANCELLED, COMPLETED, REJECTED", "returns true,true,false",
                () -> can(BookingStatus.CONFIRMED, BookingStatus.CANCELLED) + "," + can(BookingStatus.CONFIRMED, BookingStatus.COMPLETED)
                        + "," + can(BookingStatus.CONFIRMED, BookingStatus.REJECTED));
    }

    @Test
    void bc03_finalStates() {
        check(FR, BRANCH, "BC-16-03", "canTransitionTo default branch: CANCELLED/COMPLETED/REJECTED are final",
                "CANCELLED -> CONFIRMED, COMPLETED -> CANCELLED, REJECTED -> CONFIRMED", "returns false,false,false",
                () -> can(BookingStatus.CANCELLED, BookingStatus.CONFIRMED) + "," + can(BookingStatus.COMPLETED, BookingStatus.CANCELLED)
                        + "," + can(BookingStatus.REJECTED, BookingStatus.CONFIRMED));
    }

    @Test
    void bc04_invalidTransition() {
        b.setStatus(BookingStatus.CANCELLED);
        check(FR, BRANCH, "BC-16-04", "transition: !canTransitionTo -> INVALID_STATUS_TRANSITION", "confirm a CANCELLED booking",
                "throws 409 INVALID_STATUS_TRANSITION", () -> f.bookingService.confirm(1L, admin));
    }

    @Test
    void bc05_rejectWithoutReason() {
        check(FR, BRANCH, "BC-16-05", "validateReason(required): blank -> TRUE", "reason '  '",
                "throws 400 VALIDATION_FAILED [reason]", () -> f.bookingService.reject(1L, "  ", admin));
    }

    @Test
    void bc06_cancelReasonTooLong() {
        check(FR, BRANCH, "BC-16-06", "validateReason: length > 500 -> TRUE", "reason 501 chars",
                "throws 400 VALIDATION_FAILED [reason]", () -> f.bookingService.cancelByStaff(1L, "r".repeat(501), admin));
    }

    @Test
    void bc07_completeBeforeStart() {
        b.setStatus(BookingStatus.CONFIRMED);
        check(FR, BRANCH, "BC-16-07", "complete: CONFIRMED && start after now -> TRUE", "CONFIRMED booking tomorrow",
                "throws 422 BOOKING_NOT_STARTED", () -> f.bookingService.complete(1L, admin));
    }

    @Test
    void bc08_completePending() {
        check(FR, BRANCH, "BC-16-08", "complete: status != CONFIRMED -> guard FALSE, transition rejects PENDING", "PENDING booking",
                "throws 409 INVALID_STATUS_TRANSITION", () -> f.bookingService.complete(1L, admin));
    }

    @Test
    void bc09_completeAtStartTime() {
        b.setStatus(BookingStatus.CONFIRMED);
        b.setStartTime(NOW);
        check(FR, BRANCH, "BC-16-09", "complete: start.isAfter(now) -> FALSE when start == now", "CONFIRMED booking starting now",
                "returns COMPLETED", () -> f.bookingService.complete(1L, admin).status());
    }

    @Test
    void bc10_rescheduleClosedBooking() {
        b.setStatus(BookingStatus.COMPLETED);
        check(FR, BRANCH, "BC-16-10", "reschedule: status not open -> INVALID_STATUS_TRANSITION", "COMPLETED booking",
                "throws 409 INVALID_STATUS_TRANSITION", () -> reschedule("16:00", 60));
    }

    @Test
    void bc11_rescheduleMissingInputs() {
        check(FR, BRANCH, "BC-16-11", "reschedule: req == null -> every input missing except pitch", "req = null",
                "throws 400 VALIDATION_FAILED [date, durationMinutes, startTime]", () -> f.bookingService.reschedule(1L, null, admin));
    }

    @Test
    void bc12_rescheduleUnpaidAmountUpdated() {
        Payment p = payment(1, b, PaymentStatus.UNPAID);
        check(FR, BRANCH, "BC-16-12", "reschedule: payment not PAID/REFUNDED -> amount re-priced", "UNPAID 50.00, new duration 90 min",
                "returns payment=37.50", () -> {
                    reschedule("16:00", 90);
                    return "payment=" + p.getAmount();
                });
    }

    @Test
    void bc13_reschedulePaidAmountKept() {
        Payment p = payment(1, b, PaymentStatus.PAID);
        p.setAmount(new java.math.BigDecimal("25.00"));
        check(FR, BRANCH, "BC-16-13", "reschedule: payment PAID -> amount unchanged", "PAID 25.00, new duration 120 min",
                "returns payment=25.00 total=50.00", () -> {
                    BookingDto d = reschedule("16:00", 120);
                    return "payment=" + p.getAmount() + " total=" + d.totalPrice();
                });
    }

    @Test
    void bc14_rescheduleRefundedAmountKept() {
        Payment p = payment(1, b, PaymentStatus.REFUNDED);
        p.setAmount(new java.math.BigDecimal("25.00"));
        check(FR, BRANCH, "BC-16-14", "reschedule: payment REFUNDED -> amount unchanged", "REFUNDED 25.00",
                "returns payment=25.00", () -> {
                    reschedule("16:00", 120);
                    return "payment=" + p.getAmount();
                });
    }

    @Test
    void bc15_rescheduleOntoItself() {
        when(f.bookings.findOverlapping(eq(1L), any(), any(), any())).thenReturn(List.of(b));
        check(FR, BRANCH, "BC-16-15", "reschedule: overlap only with itself is excluded", "move 14:00 -> 14:30 (overlaps own slot)",
                "returns 2026-11-10T14:30", () -> reschedule("14:30", 60).startTime());
    }

    @Test
    void bc16_pageClamping() {
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        when(f.bookings.findAll(any(Specification.class), any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));
        check(FR, BRANCH, "BC-16-16", "search: size < 1 -> 1, size > 100 -> 100, page < 0 -> 0", "(page -1, size 0), (page 2, size 500)",
                "returns 0/1|2/100", () -> {
                    PageDto<BookingDto> a = f.bookingService.search(null, null, null, null, null, -1, 0);
                    PageDto<BookingDto> c = f.bookingService.search(" x ", TUESDAY, TUESDAY, 1L, BookingStatus.PENDING, 2, 500);
                    verify(f.bookings, org.mockito.Mockito.times(2)).findAll(any(Specification.class), pageable.capture());
                    return a.page() + "/" + a.size() + "|" + c.page() + "/" + pageable.getValue().getPageSize();
                });
    }

    @Test
    void bc17_unknownBooking() {
        check(FR, BRANCH, "BC-16-17", "find: booking id not found", "booking 99", "throws 404 NOT_FOUND",
                () -> f.bookingService.confirm(99L, admin));
    }

    @Test
    void bc18_staffCancelPaidRefundNote() {
        b.setStatus(BookingStatus.CONFIRMED);
        payment(1, b, PaymentStatus.PAID);
        check(FR, BRANCH, "BC-16-18", "cancelByStaff: paidNote for PAID booking", "CONFIRMED + PAID, reason 'Storm'",
                "returns true", () -> {
                    f.bookingService.cancelByStaff(1L, "Storm", admin);
                    ArgumentCaptor<String> msg = ArgumentCaptor.forClass(String.class);
                    verify(f.notifier).notify(eq(4L), any(), anyString(), msg.capture(), anyString());
                    return msg.getValue().contains("will be refunded at the facility");
                });
    }
}
