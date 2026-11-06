package com.fpms.blackbox;

import com.fpms.domain.BookingStatus;
import com.fpms.domain.PaymentStatus;
import com.fpms.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Map;

import static com.fpms.support.Evidence.Kind.BVA;
import static com.fpms.support.Evidence.Kind.EP;

/** Cash at the facility or manual bank transfer only; a payment becomes PAID only when staff confirm it. */
@DisplayName("FR-19 Payments - black-box (EP & 2-BVA)")
class Fr19PaymentsBlackBoxTest extends ApiTestSupport {

    private static final String FR = "FR-19";

    private String booked() {
        return bookAsCustomer("Falcon Arena", "2026-11-12", "18:00", 60);
    }

    private Res confirmPayment(String ref, String token) {
        return post("/api/admin/payments/" + paymentId(ref) + "/confirm", token, Map.of("method", "CASH_AT_FACILITY", "note", "Paid at desk"));
    }

    private Res report(String ref, String note) {
        return post("/api/bookings/" + ref + "/payment", customer(), Map.of("note", note));
    }

    @Test
    void ep01_newBookingUnpaid() {
        Res r = book(customer(), "Falcon Arena", "2026-11-12", "18:00", 60);
        bb(FR, EP, "EP-19-01", "Valid class: new booking", "Create booking",
                "HTTP 201 - payment UNPAID, method CASH_AT_FACILITY", r, 201, null,
                "UNPAID".equals(r.body().path("payment").path("status").asText())
                        && "CASH_AT_FACILITY".equals(r.body().path("payment").path("method").asText()));
    }

    @Test
    void ep02_staffConfirmsCash() {
        Res r = confirmPayment(booked(), login(STAFF, STAFF_PW));
        bb(FR, EP, "EP-19-02", "Valid class: staff with CONFIRM_PAYMENTS confirms cash", "staff@fpms.local confirms",
                "HTTP 200 - status PAID, confirmedBy Rami Khalil", r, 200, null,
                "PAID".equals(r.text("status")) && "Rami Khalil".equals(r.text("confirmedBy")));
    }

    @Test
    void ep03_confirmTwice() {
        String ref = booked();
        confirmPayment(ref, admin());
        bb(FR, EP, "EP-19-03", "Invalid class: payment already confirmed", "confirm the same payment twice",
                "HTTP 409 - ALREADY_PAID", confirmPayment(ref, admin()), 409, "ALREADY_PAID");
    }

    @Test
    void ep04_customerReportsTransfer() {
        Res r = report(booked(), "TRX-778812");
        bb(FR, EP, "EP-19-04", "Valid class: customer reports a bank transfer", "note=TRX-778812",
                "HTTP 200 - status PENDING_VERIFICATION, method MANUAL_TRANSFER", r, 200, null,
                "PENDING_VERIFICATION".equals(r.text("status")) && "MANUAL_TRANSFER".equals(r.text("method")));
    }

    @Test
    void ep05_customerCannotConfirm() {
        bb(FR, EP, "EP-19-05", "Invalid class: customer tries to mark a payment as paid", "customer calls admin confirm",
                "HTTP 403 - FORBIDDEN", confirmPayment(booked(), customer()), 403, "FORBIDDEN");
    }

    @Test
    void ep06_cancelledNotPayable() {
        String ref = booked();
        post("/api/bookings/" + ref + "/cancel", customer(), null);
        bb(FR, EP, "EP-19-06", "Invalid class: booking cancelled", "confirm payment of a cancelled booking",
                "HTTP 422 - BOOKING_NOT_PAYABLE", confirmPayment(ref, admin()), 422, "BOOKING_NOT_PAYABLE");
    }

    @Test
    void ep07_refundCancelled() {
        String ref = booked();
        confirmPayment(ref, admin());
        post("/api/admin/bookings/" + bookingId(ref) + "/cancel", admin(), Map.of("reason", "Pitch flooded"));
        Res r = post("/api/admin/payments/" + paymentId(ref) + "/refund", admin(), Map.of("reason", "Cash returned"));
        bb(FR, EP, "EP-19-07", "Valid class: refund a paid payment of a cancelled booking", "paid, then cancelled by staff, refund",
                "HTTP 200 - status REFUNDED", r, 200, null, "REFUNDED".equals(r.text("status")));
    }

    @Test
    void ep08_refundActive() {
        String ref = booked();
        confirmPayment(ref, admin());
        bb(FR, EP, "EP-19-08", "Invalid class: refund while booking still active", "paid, booking PENDING",
                "HTTP 422 - BOOKING_STILL_ACTIVE", post("/api/admin/payments/" + paymentId(ref) + "/refund", admin(), null),
                422, "BOOKING_STILL_ACTIVE");
    }

    @Test
    void ep09_refundUnpaid() {
        bb(FR, EP, "EP-19-09", "Invalid class: refund an unpaid payment", "UNPAID payment",
                "HTTP 409 - PAYMENT_NOT_PAID", post("/api/admin/payments/" + paymentId(booked()) + "/refund", admin(), null),
                409, "PAYMENT_NOT_PAID");
    }

    @Test
    void ep10_filterPending() {
        report(booked(), "TRX-1001");
        insertBooking(CUSTOMER, "Royal Stadium", LocalDateTime.of(2026, 11, 2, 10, 0), 60, BookingStatus.COMPLETED, PaymentStatus.PAID);
        Res r = get("/api/admin/payments?status=PENDING_VERIFICATION", admin());
        bb(FR, EP, "EP-19-10", "Valid class: list payments awaiting verification", "status=PENDING_VERIFICATION",
                "HTTP 200 - 1 payment", r, 200, null, r.body().size() == 1);
    }

    @Test
    void ep11_reportTwice() {
        String ref = booked();
        report(ref, "TRX-1001");
        bb(FR, EP, "EP-19-11", "Invalid class: transfer already reported", "report the same booking twice",
                "HTTP 409 - PAYMENT_NOT_UNPAID", report(ref, "TRX-1002"), 409, "PAYMENT_NOT_UNPAID");
    }

    @Test
    void bva01_note3() {
        bb(FR, BVA, "BVA-19-01", "Transfer note length = 3 (min 4 - 1)", "note=TRX",
                "HTTP 400 - VALIDATION_FAILED (note)", report(booked(), "TRX"), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva02_note4() {
        bb(FR, BVA, "BVA-19-02", "Transfer note length = 4 (min)", "note=TRX1",
                "HTTP 200 - PENDING_VERIFICATION", report(booked(), "TRX1"), 200, null);
    }

    @Test
    void bva03_note300() {
        bb(FR, BVA, "BVA-19-03", "Transfer note length = 300 (max)", "note=300 chars",
                "HTTP 200 - PENDING_VERIFICATION", report(booked(), repeat('n', 300)), 200, null);
    }

    @Test
    void bva04_note301() {
        bb(FR, BVA, "BVA-19-04", "Transfer note length = 301 (max + 1)", "note=301 chars",
                "HTTP 400 - VALIDATION_FAILED (note)", report(booked(), repeat('n', 301)), 400, "VALIDATION_FAILED");
    }
}
