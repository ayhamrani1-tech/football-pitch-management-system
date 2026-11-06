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

/** Cancellation deadline: 24 hours before the start time. Now = 2026-11-09 08:00. */
@DisplayName("FR-12 Cancel a booking - black-box (EP & 2-BVA)")
class Fr12CancelBookingBlackBoxTest extends ApiTestSupport {

    private static final String FR = "FR-12";

    private Res cancel(String ref, String reason) {
        return post("/api/bookings/" + ref + "/cancel", customer(), reason == null ? null : Map.of("reason", reason));
    }

    @Test
    void ep01_cancelPending() {
        String ref = bookAsCustomer("Falcon Arena", "2026-11-12", "18:00", 60);
        Res r = cancel(ref, "Plans changed");
        bb(FR, EP, "EP-12-01", "Valid class: own pending booking, before the deadline",
                "Booking 2026-11-12 18:00 (PENDING)", "HTTP 200 - status CANCELLED", r, 200, null, "CANCELLED".equals(r.text("status")));
    }

    @Test
    void ep02_cancelConfirmed() {
        String ref = bookAsCustomer("Falcon Arena", "2026-11-12", "18:00", 60);
        post("/api/admin/bookings/" + bookingId(ref) + "/confirm", admin(), null);
        Res r = cancel(ref, null);
        bb(FR, EP, "EP-12-02", "Valid class: own confirmed booking, before the deadline, no reason",
                "Booking 2026-11-12 18:00 (CONFIRMED)", "HTTP 200 - status CANCELLED", r, 200, null, "CANCELLED".equals(r.text("status")));
    }

    @Test
    void ep03_alreadyCancelled() {
        String ref = bookAsCustomer("Falcon Arena", "2026-11-12", "18:00", 60);
        cancel(ref, null);
        bb(FR, EP, "EP-12-03", "Invalid class: booking already cancelled", "Cancel the same booking twice",
                "HTTP 409 - INVALID_STATUS_TRANSITION", cancel(ref, null), 409, "INVALID_STATUS_TRANSITION");
    }

    @Test
    void ep04_notOwner() {
        String ref = bookAsCustomer("Falcon Arena", "2026-11-12", "18:00", 60);
        bb(FR, EP, "EP-12-04", "Invalid class: booking belongs to another customer", "Lina cancels Ahmad's booking",
                "HTTP 404 - NOT_FOUND", post("/api/bookings/" + ref + "/cancel", login(CUSTOMER2, PLAYER_PW), null), 404, "NOT_FOUND");
    }

    @Test
    void ep05_deadlinePassed() {
        String ref = bookAsCustomer("Falcon Arena", "2026-11-09", "18:00", 60);
        bb(FR, EP, "EP-12-05", "Invalid class: less than 24 hours before start", "Booking today 18:00 (10 h ahead)",
                "HTTP 422 - CANCELLATION_DEADLINE_PASSED", cancel(ref, null), 422, "CANCELLATION_DEADLINE_PASSED");
    }

    @Test
    void ep06_completedBooking() {
        String ref = insertBooking(CUSTOMER, "Falcon Arena", LocalDateTime.of(2026, 11, 2, 18, 0), 60,
                BookingStatus.COMPLETED, PaymentStatus.PAID);
        bb(FR, EP, "EP-12-06", "Invalid class: booking already completed", "Completed booking from 2026-11-02",
                "HTTP 409 - INVALID_STATUS_TRANSITION", cancel(ref, null), 409, "INVALID_STATUS_TRANSITION");
    }

    @Test
    void ep07_slotFreedAfterCancel() {
        String ref = bookAsCustomer("Falcon Arena", "2026-11-12", "18:00", 60);
        cancel(ref, null);
        bb(FR, EP, "EP-12-07", "Valid class: cancelled slot can be booked again", "Lina books 2026-11-12 18:00 after cancellation",
                "HTTP 201 - booking created", book(login(CUSTOMER2, PLAYER_PW), "Falcon Arena", "2026-11-12", "18:00", 60), 201, null);
    }

    @Test
    void ep08_unknownReference() {
        bb(FR, EP, "EP-12-08", "Invalid class: unknown booking reference", "reference=FP-000000-XXXXX",
                "HTTP 404 - NOT_FOUND", cancel("FP-000000-XXXXX", null), 404, "NOT_FOUND");
    }

    @Test
    void bva01_exactlyAtDeadline() {
        String ref = bookAsCustomer("Falcon Arena", "2026-11-10", "08:00", 60);
        bb(FR, BVA, "BVA-12-01", "Time before start = 24 h (exactly the deadline)", "Booking 2026-11-10 08:00",
                "HTTP 200 - cancelled", cancel(ref, null), 200, null);
    }

    @Test
    void bva02_justInsideDeadline() {
        String ref = insertBooking(CUSTOMER, "Falcon Arena", LocalDateTime.of(2026, 11, 10, 7, 30), 60,
                BookingStatus.CONFIRMED, PaymentStatus.UNPAID);
        bb(FR, BVA, "BVA-12-02", "Time before start = 23 h 30 min (deadline - 30 min)", "Booking 2026-11-10 07:30",
                "HTTP 422 - CANCELLATION_DEADLINE_PASSED", cancel(ref, null), 422, "CANCELLATION_DEADLINE_PASSED");
    }

    @Test
    void bva03_justOutsideDeadline() {
        String ref = bookAsCustomer("Falcon Arena", "2026-11-10", "08:30", 60);
        bb(FR, BVA, "BVA-12-03", "Time before start = 24 h 30 min (deadline + 30 min)", "Booking 2026-11-10 08:30",
                "HTTP 200 - cancelled", cancel(ref, null), 200, null);
    }

    @Test
    void bva04_reason500() {
        String ref = bookAsCustomer("Falcon Arena", "2026-11-12", "18:00", 60);
        bb(FR, BVA, "BVA-12-04", "Reason length = 500 (max)", "reason=500 chars",
                "HTTP 200 - cancelled", cancel(ref, repeat('r', 500)), 200, null);
    }

    @Test
    void bva05_reason501() {
        String ref = bookAsCustomer("Falcon Arena", "2026-11-12", "18:00", 60);
        bb(FR, BVA, "BVA-12-05", "Reason length = 501 (max + 1)", "reason=501 chars",
                "HTTP 400 - VALIDATION_FAILED (reason)", cancel(ref, repeat('r', 501)), 400, "VALIDATION_FAILED");
    }
}
