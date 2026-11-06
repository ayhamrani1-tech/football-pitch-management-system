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

@DisplayName("FR-16 Manage booking requests - black-box (EP & 2-BVA)")
class Fr16ManageBookingRequestsBlackBoxTest extends ApiTestSupport {

    private static final String FR = "FR-16";

    private String pending() {
        return bookAsCustomer("Falcon Arena", "2026-11-12", "18:00", 60);
    }

    private Res action(String ref, String action, Object body) {
        return post("/api/admin/bookings/" + bookingId(ref) + "/" + action, admin(), body);
    }

    @Test
    void ep01_confirm() {
        Res r = action(pending(), "confirm", null);
        bb(FR, EP, "EP-16-01", "Valid class: confirm a pending booking", "POST confirm (PENDING)",
                "HTTP 200 - status CONFIRMED", r, 200, null, "CONFIRMED".equals(r.text("status")));
    }

    @Test
    void ep02_rejectWithReason() {
        Res r = action(pending(), "reject", Map.of("reason", "Pitch reserved for a tournament"));
        bb(FR, EP, "EP-16-02", "Valid class: reject a pending booking with a reason", "POST reject reason=Pitch reserved...",
                "HTTP 200 - status REJECTED", r, 200, null, "REJECTED".equals(r.text("status")));
    }

    @Test
    void ep03_rejectWithoutReason() {
        bb(FR, EP, "EP-16-03", "Invalid class: reject without a reason", "POST reject (no body)",
                "HTTP 400 - VALIDATION_FAILED (reason)", action(pending(), "reject", null), 400, "VALIDATION_FAILED");
    }

    @Test
    void ep04_confirmCancelled() {
        String ref = pending();
        post("/api/bookings/" + ref + "/cancel", customer(), null);
        bb(FR, EP, "EP-16-04", "Invalid class: confirm a cancelled booking", "POST confirm (CANCELLED)",
                "HTTP 409 - INVALID_STATUS_TRANSITION", action(ref, "confirm", null), 409, "INVALID_STATUS_TRANSITION");
    }

    @Test
    void ep05_staffCancel() {
        String ref = pending();
        action(ref, "confirm", null);
        Res r = action(ref, "cancel", Map.of("reason", "Floodlight failure"));
        bb(FR, EP, "EP-16-05", "Valid class: staff cancels a confirmed booking with a reason", "POST cancel reason=Floodlight failure",
                "HTTP 200 - status CANCELLED", r, 200, null, "CANCELLED".equals(r.text("status")));
    }

    @Test
    void ep06_completeFuture() {
        String ref = pending();
        action(ref, "confirm", null);
        bb(FR, EP, "EP-16-06", "Invalid class: complete a booking that has not started", "POST complete (starts 2026-11-12)",
                "HTTP 422 - BOOKING_NOT_STARTED", action(ref, "complete", null), 422, "BOOKING_NOT_STARTED");
    }

    @Test
    void ep07_completePast() {
        String ref = insertBooking(CUSTOMER, "Falcon Arena", LocalDateTime.of(2026, 11, 8, 18, 0), 60,
                BookingStatus.CONFIRMED, PaymentStatus.PAID);
        Res r = action(ref, "complete", null);
        bb(FR, EP, "EP-16-07", "Valid class: complete a confirmed booking that took place", "POST complete (2026-11-08 18:00)",
                "HTTP 200 - status COMPLETED", r, 200, null, "COMPLETED".equals(r.text("status")));
    }

    @Test
    void ep08_searchByReference() {
        String ref = pending();
        Res r = get("/api/admin/bookings?q=" + ref, admin());
        bb(FR, EP, "EP-16-08", "Valid class: search by booking reference", "q=" + ref,
                "HTTP 200 - totalItems=1", r, 200, null, r.body().path("totalItems").asInt() == 1);
    }

    @Test
    void ep09_filterByStatus() {
        pending();
        bookAsCustomer("Royal Stadium", "2026-11-12", "18:00", 60);
        Res r = get("/api/admin/bookings?status=PENDING", admin());
        bb(FR, EP, "EP-16-09", "Valid class: filter by status", "status=PENDING (2 pending bookings)",
                "HTTP 200 - totalItems=2", r, 200, null, r.body().path("totalItems").asInt() == 2);
    }

    @Test
    void ep10_rescheduleFree() {
        Res r = action(pending(), "reschedule", Map.of("date", "2026-11-12", "startTime", "14:00", "durationMinutes", 90));
        bb(FR, EP, "EP-16-10", "Valid class: reschedule to a free slot", "new time 2026-11-12 14:00, 90 min",
                "HTTP 200 - new time, totalPrice=37.50", r, 200, null,
                r.text("startTime").startsWith("2026-11-12T14:00") && "37.5".equals(r.body().path("totalPrice").asText().replaceAll("0+$", "")));
    }

    @Test
    void ep11_rescheduleConflict() {
        String ref = pending();
        bookAsCustomer("Falcon Arena", "2026-11-12", "20:00", 60);
        bb(FR, EP, "EP-16-11", "Invalid class: reschedule into an occupied slot", "move to 2026-11-12 20:00 (taken)",
                "HTTP 409 - SLOT_UNAVAILABLE", action(ref, "reschedule", Map.of("date", "2026-11-12", "startTime", "20:00", "durationMinutes", 60)),
                409, "SLOT_UNAVAILABLE");
    }

    @Test
    void ep12_unknownBooking() {
        bb(FR, EP, "EP-16-12", "Invalid class: booking id does not exist", "POST /api/admin/bookings/9999/confirm",
                "HTTP 404 - NOT_FOUND", post("/api/admin/bookings/9999/confirm", admin(), null), 404, "NOT_FOUND");
    }

    @Test
    void bva01_pageSize0() {
        Res r = get("/api/admin/bookings?size=0", admin());
        bb(FR, BVA, "BVA-16-01", "Page size = 0 (min 1 - 1)", "size=0", "HTTP 200 - size clamped to 1", r, 200, null,
                r.body().path("size").asInt() == 1);
    }

    @Test
    void bva02_pageSize100() {
        Res r = get("/api/admin/bookings?size=100", admin());
        bb(FR, BVA, "BVA-16-02", "Page size = 100 (max)", "size=100", "HTTP 200 - size 100", r, 200, null,
                r.body().path("size").asInt() == 100);
    }

    @Test
    void bva03_pageSize101() {
        Res r = get("/api/admin/bookings?size=101", admin());
        bb(FR, BVA, "BVA-16-03", "Page size = 101 (max + 1)", "size=101", "HTTP 200 - size clamped to 100", r, 200, null,
                r.body().path("size").asInt() == 100);
    }

    @Test
    void bva04_completeAtStart() {
        String ref = insertBooking(CUSTOMER, "Falcon Arena", LocalDateTime.of(2026, 11, 9, 8, 0), 60,
                BookingStatus.CONFIRMED, PaymentStatus.UNPAID);
        bb(FR, BVA, "BVA-16-04", "Complete when start time = now (08:00)", "booking 2026-11-09 08:00",
                "HTTP 200 - COMPLETED", action(ref, "complete", null), 200, null);
    }

    @Test
    void bva05_completeBeforeStart() {
        String ref = insertBooking(CUSTOMER, "Falcon Arena", LocalDateTime.of(2026, 11, 9, 8, 30), 60,
                BookingStatus.CONFIRMED, PaymentStatus.UNPAID);
        bb(FR, BVA, "BVA-16-05", "Complete when start time = now + 30 min", "booking 2026-11-09 08:30",
                "HTTP 422 - BOOKING_NOT_STARTED", action(ref, "complete", null), 422, "BOOKING_NOT_STARTED");
    }

    @Test
    void bva06_reason500() {
        bb(FR, BVA, "BVA-16-06", "Reject reason length = 500 (max)", "reason=500 chars",
                "HTTP 200 - REJECTED", action(pending(), "reject", Map.of("reason", repeat('x', 500))), 200, null);
    }

    @Test
    void bva07_reason501() {
        bb(FR, BVA, "BVA-16-07", "Reject reason length = 501 (max + 1)", "reason=501 chars",
                "HTTP 400 - VALIDATION_FAILED", action(pending(), "reject", Map.of("reason", repeat('x', 501))), 400, "VALIDATION_FAILED");
    }
}
