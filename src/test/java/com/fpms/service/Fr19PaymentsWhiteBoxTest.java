package com.fpms.service;

import com.fpms.domain.Booking;
import com.fpms.domain.BookingStatus;
import com.fpms.domain.Payment;
import com.fpms.domain.PaymentMethod;
import com.fpms.domain.PaymentStatus;
import com.fpms.domain.Permission;
import com.fpms.domain.Pitch;
import com.fpms.domain.Role;
import com.fpms.domain.User;
import com.fpms.dto.BookingDtos.PaymentDto;
import com.fpms.security.AppUserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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

/** FR-19 Payments (cash / manual confirmation) - white-box tests of PaymentService. */
class Fr19PaymentsWhiteBoxTest {

    private static final String FR = "FR-19";
    private static final String REF = "FP-261110-T0001";

    private ServiceFixture f;
    private Booking b;
    private Payment p;
    private final AppUserPrincipal admin = principal(Role.ADMIN);

    @BeforeEach
    void setUp() {
        f = new ServiceFixture();
        User customer = user(4, Role.CUSTOMER);
        Pitch falcon = pitch(1, "25.00", "08:00", "23:00");
        b = booking(1, customer, falcon, NOW.plusDays(1), 60, BookingStatus.CONFIRMED);
        p = payment(1, b, PaymentStatus.UNPAID);
        when(f.payments.findById(1L)).thenReturn(Optional.of(p));
        when(f.users.findById(1L)).thenReturn(Optional.of(user(1, Role.ADMIN)));
        when(f.bookings.findByReference(REF)).thenReturn(Optional.of(b));
    }

    private PaymentDto confirm(PaymentMethod method, String note) {
        return f.paymentService.confirm(1L, method, note, admin);
    }

    private PaymentDto submit(String ref, String note) {
        return f.paymentService.submitManualPayment(4L, ref, note);
    }

    private PaymentDto refund(String note) {
        return f.paymentService.refund(1L, note, admin);
    }

    // ------------------------------------------------------------------ statement coverage

    @Test
    void sc01_confirmCash() {
        check(FR, STATEMENT, "SC-19-01", "confirm: PAID, method, paidAt, confirmedBy, note, notification, audit",
                "UNPAID cash payment, method CASH_AT_FACILITY, note ' Paid at desk '",
                "returns PAID CASH_AT_FACILITY 2026-11-09T08:00 User 1 Paid at desk", () -> {
                    PaymentDto d = confirm(PaymentMethod.CASH_AT_FACILITY, " Paid at desk ");
                    verify(f.notifier).notify(eq(4L), any(), anyString(), anyString(), eq(REF));
                    return d.status() + " " + d.method() + " " + d.paidAt() + " " + d.confirmedBy() + " " + d.note();
                });
    }

    @Test
    void sc02_submitTransfer() {
        check(FR, STATEMENT, "SC-19-02", "submitManualPayment: PENDING_VERIFICATION + MANUAL_TRANSFER + note",
                "own booking, note ' TRX-12345 '", "returns PENDING_VERIFICATION MANUAL_TRANSFER TRX-12345", () -> {
                    PaymentDto d = submit(REF, " TRX-12345 ");
                    return d.status() + " " + d.method() + " " + d.note();
                });
    }

    @Test
    void sc03_refund() {
        p.setStatus(PaymentStatus.PAID);
        b.setStatus(BookingStatus.CANCELLED);
        check(FR, STATEMENT, "SC-19-03", "refund: REFUNDED status, note and notification", "PAID payment of a cancelled booking",
                "returns REFUNDED Weather refund", () -> {
                    PaymentDto d = refund("Weather refund");
                    return d.status() + " " + d.note();
                });
    }

    @Test
    void sc04_listPayments() {
        when(f.payments.findAllWithBooking(PaymentStatus.UNPAID)).thenReturn(List.of(p));
        check(FR, STATEMENT, "SC-19-04", "list: repository query mapped to DTOs", "status UNPAID", "returns 1 item(s)",
                () -> f.paymentService.list(PaymentStatus.UNPAID));
    }

    // ------------------------------------------------------------------ branch coverage

    @Test
    void bc01_alreadyPaid() {
        p.setStatus(PaymentStatus.PAID);
        check(FR, BRANCH, "BC-19-01", "confirm: status == PAID -> TRUE", "PAID payment", "throws 409 ALREADY_PAID",
                () -> confirm(null, null));
    }

    @Test
    void bc02_refundedCannotBeConfirmed() {
        p.setStatus(PaymentStatus.REFUNDED);
        check(FR, BRANCH, "BC-19-02", "confirm: status == REFUNDED -> TRUE", "REFUNDED payment", "throws 409 PAYMENT_REFUNDED",
                () -> confirm(null, null));
    }

    @Test
    void bc03_cancelledBookingNotPayable() {
        b.setStatus(BookingStatus.CANCELLED);
        check(FR, BRANCH, "BC-19-03", "confirm: booking CANCELLED -> TRUE", "cancelled booking", "throws 422 BOOKING_NOT_PAYABLE",
                () -> confirm(null, null));
    }

    @Test
    void bc04_rejectedBookingNotPayable() {
        b.setStatus(BookingStatus.REJECTED);
        check(FR, BRANCH, "BC-19-04", "confirm: booking REJECTED -> TRUE", "rejected booking", "throws 422 BOOKING_NOT_PAYABLE",
                () -> confirm(null, null));
    }

    @Test
    void bc05_methodNullNoteBlank() {
        p.setMethod(PaymentMethod.MANUAL_TRANSFER);
        p.setStatus(PaymentStatus.PENDING_VERIFICATION);
        p.setNote("TRX-555");
        check(FR, BRANCH, "BC-19-05", "confirm: method == null keeps method; note blank keeps note", "PENDING_VERIFICATION transfer, method null, note '  '",
                "returns PAID MANUAL_TRANSFER TRX-555", () -> {
                    PaymentDto d = confirm(null, "  ");
                    return d.status() + " " + d.method() + " " + d.note();
                });
    }

    @Test
    void bc06_noteTooLong() {
        check(FR, BRANCH, "BC-19-06", "validateNote: note > 300 -> TRUE", "note 301 chars",
                "throws 400 VALIDATION_FAILED [note]", () -> confirm(null, "n".repeat(301)));
    }

    @Test
    void bc07_paymentNotFound() {
        check(FR, BRANCH, "BC-19-07", "find: payment not found", "payment 99", "throws 404 NOT_FOUND",
                () -> f.paymentService.confirm(99L, null, null, admin));
    }

    @Test
    void bc08_staffAccountMissing() {
        check(FR, BRANCH, "BC-19-08", "confirm: staff user not found", "actor id 2 not in repository", "throws 404 NOT_FOUND",
                () -> f.paymentService.confirm(1L, null, null, principal(Role.EMPLOYEE, Permission.CONFIRM_PAYMENTS)));
    }

    @Test
    void bc09_customerCannotConfirm() {
        check(FR, BRANCH, "BC-19-09", "confirm: require(CONFIRM_PAYMENTS) fails for a customer", "CUSTOMER principal",
                "throws 403 FORBIDDEN", () -> f.paymentService.confirm(1L, null, null, principal(Role.CUSTOMER)));
    }

    @Test
    void bc10_submitNoteMissing() {
        check(FR, BRANCH, "BC-19-10", "submitManualPayment: note == null -> TRUE", "note null",
                "throws 400 VALIDATION_FAILED [note]", () -> submit(REF, null));
    }

    @Test
    void bc11_submitNoteTooShort() {
        check(FR, BRANCH, "BC-19-11", "submitManualPayment: trimmed note < 4 -> TRUE", "note ' abc '",
                "throws 400 VALIDATION_FAILED [note]", () -> submit(REF, " abc "));
    }

    @Test
    void bc12_submitOtherCustomersBooking() {
        when(f.bookings.findByReference("FP-261110-T0002"))
                .thenReturn(Optional.of(booking(2, user(5, Role.CUSTOMER), b.getPitch(), NOW.plusDays(1), 60, BookingStatus.PENDING)));
        check(FR, BRANCH, "BC-19-12", "submitManualPayment: owner filter -> empty -> NOT_FOUND", "booking of customer 5",
                "throws 404 NOT_FOUND", () -> submit("FP-261110-T0002", "TRX-12345"));
    }

    @Test
    void bc13_submitNullReference() {
        check(FR, BRANCH, "BC-19-13", "submitManualPayment: reference == null -> '' -> NOT_FOUND", "reference null",
                "throws 404 NOT_FOUND", () -> submit(null, "TRX-12345"));
    }

    @Test
    void bc14_submitWithoutPayment() {
        b.setPayment(null);
        check(FR, BRANCH, "BC-19-14", "submitManualPayment: payment == null -> TRUE", "booking without payment record",
                "throws 409 PAYMENT_NOT_UNPAID", () -> submit(REF, "TRX-12345"));
    }

    @Test
    void bc15_submitAlreadyPending() {
        p.setStatus(PaymentStatus.PENDING_VERIFICATION);
        check(FR, BRANCH, "BC-19-15", "submitManualPayment: status != UNPAID -> TRUE", "PENDING_VERIFICATION payment",
                "throws 409 PAYMENT_NOT_UNPAID", () -> submit(REF, "TRX-12345"));
    }

    @Test
    void bc16_submitClosedBooking() {
        b.setStatus(BookingStatus.COMPLETED);
        check(FR, BRANCH, "BC-19-16", "submitManualPayment: booking not open -> TRUE", "COMPLETED booking",
                "throws 422 BOOKING_NOT_PAYABLE", () -> submit(REF, "TRX-12345"));
    }

    @Test
    void bc17_submitLowercaseReference() {
        check(FR, BRANCH, "BC-19-17", "submitManualPayment: reference trimmed and upper-cased", "' fp-261110-t0001 '",
                "returns PENDING_VERIFICATION", () -> submit(" fp-261110-t0001 ", "TRX-12345").status());
    }

    @Test
    void bc18_refundUnpaid() {
        b.setStatus(BookingStatus.CANCELLED);
        check(FR, BRANCH, "BC-19-18", "refund: status != PAID -> TRUE", "UNPAID payment", "throws 409 PAYMENT_NOT_PAID",
                () -> refund(null));
    }

    @Test
    void bc19_refundActiveBooking() {
        p.setStatus(PaymentStatus.PAID);
        check(FR, BRANCH, "BC-19-19", "refund: booking neither CANCELLED nor REJECTED -> TRUE", "PAID, booking CONFIRMED",
                "throws 422 BOOKING_STILL_ACTIVE", () -> refund(null));
    }

    @Test
    void bc20_refundRejectedDefaultNote() {
        p.setStatus(PaymentStatus.PAID);
        b.setStatus(BookingStatus.REJECTED);
        check(FR, BRANCH, "BC-19-20", "refund: REJECTED booking allowed; note blank -> default text", "PAID, booking REJECTED, note null",
                "returns REFUNDED Refunded at facility", () -> {
                    PaymentDto d = refund(null);
                    return d.status() + " " + d.note();
                });
    }
}
