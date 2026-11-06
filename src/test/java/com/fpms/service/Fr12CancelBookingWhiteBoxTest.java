package com.fpms.service;

import com.fpms.domain.Booking;
import com.fpms.domain.BookingStatus;
import com.fpms.domain.NotificationType;
import com.fpms.domain.PaymentStatus;
import com.fpms.domain.Pitch;
import com.fpms.domain.Role;
import com.fpms.domain.User;
import com.fpms.dto.BookingDtos.BookingDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.Optional;

import static com.fpms.support.Evidence.Kind.BRANCH;
import static com.fpms.support.Evidence.Kind.STATEMENT;
import static com.fpms.support.WhiteBox.NOW;
import static com.fpms.support.WhiteBox.booking;
import static com.fpms.support.WhiteBox.check;
import static com.fpms.support.WhiteBox.payment;
import static com.fpms.support.WhiteBox.pitch;
import static com.fpms.support.WhiteBox.user;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** FR-12 Cancel booking - white-box tests of BookingService.cancelByCustomer and the cancellation window. */
class Fr12CancelBookingWhiteBoxTest {

    private static final String FR = "FR-12";
    private static final String REF = "FP-261110-T0001";

    private ServiceFixture f;
    private User me;
    private Booking b;

    @BeforeEach
    void setUp() {
        f = new ServiceFixture();
        me = user(4, Role.CUSTOMER);
        Pitch p = pitch(1, "25.00", "08:00", "23:00");
        b = booking(1, me, p, NOW.plusDays(2), 60, BookingStatus.CONFIRMED);
        when(f.bookings.findByReference(REF)).thenReturn(Optional.of(b));
    }

    private BookingDto cancel(String reason) {
        return f.bookingService.cancelByCustomer(4L, REF, reason);
    }

    private String message() {
        ArgumentCaptor<String> msg = ArgumentCaptor.forClass(String.class);
        verify(f.notifier).notify(eq(4L), eq(NotificationType.BOOKING_CANCELLED), any(), msg.capture(), eq(REF));
        return msg.getValue();
    }

    private static String window(LocalDateTime start, LocalDateTime now) {
        return String.valueOf(BookingService.isWithinCancellationWindow(start, now, 24));
    }

    // ------------------------------------------------------------------ statement coverage

    @Test
    void sc01_cancelSuccess() {
        check(FR, STATEMENT, "SC-12-01", "cancelByCustomer: success statements (status, reason, notification, audit)",
                "confirmed booking in 48 h, reason null", "returns CANCELLED Cancelled by customer notified=true", () -> {
                    BookingDto d = cancel(null);
                    return d.status() + " " + d.statusReason() + " notified=" + message().contains("has been cancelled");
                });
    }

    @Test
    void sc02_notOpen() {
        b.setStatus(BookingStatus.COMPLETED);
        check(FR, STATEMENT, "SC-12-02", "cancelByCustomer: status not open statement", "COMPLETED booking",
                "throws 409 INVALID_STATUS_TRANSITION", () -> cancel(null));
    }

    @Test
    void sc03_deadlinePassed() {
        b.setStartTime(NOW.plusHours(23));
        check(FR, STATEMENT, "SC-12-03", "cancelByCustomer: deadline statement", "start in 23 h (deadline 24 h)",
                "throws 422 CANCELLATION_DEADLINE_PASSED", () -> cancel(null));
    }

    @Test
    void sc04_reasonTooLong() {
        check(FR, STATEMENT, "SC-12-04", "validateReason: reason > 500 statement", "reason 501 chars",
                "throws 400 VALIDATION_FAILED [reason]", () -> cancel("r".repeat(501)));
    }

    // ------------------------------------------------------------------ branch coverage

    @Test
    void bc01_windowExactDeadline() {
        check(FR, BRANCH, "BC-12-01", "isWithinCancellationWindow: now == start - 24 h -> TRUE", "start now + 24 h",
                "returns true", () -> window(NOW.plusHours(24), NOW));
    }

    @Test
    void bc02_windowOneMinuteLate() {
        check(FR, BRANCH, "BC-12-02", "isWithinCancellationWindow: now after deadline -> FALSE", "start now + 23 h 59 min",
                "returns false", () -> window(NOW.plusHours(24).minusMinutes(1), NOW));
    }

    @Test
    void bc03_pendingCancellable() {
        b.setStatus(BookingStatus.PENDING);
        check(FR, BRANCH, "BC-12-03", "cancelByCustomer: OPEN.contains(PENDING) -> TRUE", "PENDING booking",
                "returns CANCELLED", () -> cancel(null).status());
    }

    @Test
    void bc04_reasonStoredTrimmed() {
        check(FR, BRANCH, "BC-12-04", "blankToNull: reason not blank -> trimmed reason stored", "reason '  Team cancelled  '",
                "returns Team cancelled", () -> cancel("  Team cancelled  ").statusReason());
    }

    @Test
    void bc05_blankReasonDefault() {
        check(FR, BRANCH, "BC-12-05", "blankToNull: reason blank -> default text", "reason '   '",
                "returns Cancelled by customer", () -> cancel("   ").statusReason());
    }

    @Test
    void bc06_paidBookingRefundNote() {
        payment(1, b, PaymentStatus.PAID);
        check(FR, BRANCH, "BC-12-06", "paidNote: payment PAID -> refund sentence appended", "booking paid 50.00",
                "returns true", () -> {
                    cancel(null);
                    return message().contains("Your payment of 50.00 will be refunded at the facility.");
                });
    }

    @Test
    void bc07_unpaidBookingNoNote() {
        payment(1, b, PaymentStatus.UNPAID);
        check(FR, BRANCH, "BC-12-07", "paidNote: payment UNPAID -> no refund sentence", "booking unpaid",
                "returns false", () -> {
                    cancel(null);
                    return message().contains("refunded");
                });
    }

    @Test
    void bc08_rejectedNotCancellable() {
        b.setStatus(BookingStatus.REJECTED);
        check(FR, BRANCH, "BC-12-08", "cancelByCustomer: OPEN.contains(REJECTED) -> FALSE", "REJECTED booking",
                "throws 409 INVALID_STATUS_TRANSITION", () -> cancel(null));
    }

    @Test
    void bc09_cancellableFlagAfterDeadline() {
        b.setStartTime(NOW.plusHours(10));
        check(FR, BRANCH, "BC-12-09", "DtoMapper.booking: open status but now after deadline -> cancellable=false",
                "CONFIRMED booking in 10 h", "returns cancellable=false deadline=2026-11-08T18:00",
                () -> {
                    BookingDto d = DtoMapper.booking(b, f.policy, NOW);
                    return "cancellable=" + d.cancellable() + " deadline=" + d.cancellationDeadline();
                });
    }

    @Test
    void bc10_reasonAtLimit() {
        check(FR, BRANCH, "BC-12-10", "validateReason: reason length == 500 -> allowed", "reason 500 chars",
                "returns CANCELLED", () -> cancel("r".repeat(500)).status());
    }
}
