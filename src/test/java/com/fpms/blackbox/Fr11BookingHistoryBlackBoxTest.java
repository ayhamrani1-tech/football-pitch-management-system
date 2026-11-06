package com.fpms.blackbox;

import com.fpms.domain.BookingStatus;
import com.fpms.domain.PaymentStatus;
import com.fpms.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static com.fpms.support.Evidence.Kind.BVA;
import static com.fpms.support.Evidence.Kind.EP;

@DisplayName("FR-11 Booking history - black-box (EP & 2-BVA)")
class Fr11BookingHistoryBlackBoxTest extends ApiTestSupport {

    private static final String FR = "FR-11";

    /** Ahmad: one upcoming (pending), one completed (last week), one cancelled. */
    private void history() {
        bookAsCustomer("Falcon Arena", "2026-11-11", "18:00", 60);
        insertBooking(CUSTOMER, "Royal Stadium", LocalDateTime.of(2026, 11, 2, 18, 0), 90,
                BookingStatus.COMPLETED, PaymentStatus.PAID);
        insertBooking(CUSTOMER, "Eagle Park", LocalDateTime.of(2026, 11, 20, 10, 0), 60,
                BookingStatus.CANCELLED, PaymentStatus.UNPAID);
    }

    private Res scope(String scope) {
        return get("/api/bookings/my?scope=" + scope, customer());
    }

    private void listCount(String id, boolean boundary, String condition, String input, Res r, int expected) {
        bb(FR, boundary ? BVA : EP, id, condition, input, "HTTP 200 - " + expected + " booking(s)", r, 200, null,
                r.body() != null && r.body().size() == expected);
    }

    @Test
    void ep01_all() {
        history();
        listCount("EP-11-01", false, "Valid class: all bookings", "scope=ALL (3 bookings exist)", scope("ALL"), 3);
    }

    @Test
    void ep02_upcoming() {
        history();
        listCount("EP-11-02", false, "Valid class: upcoming bookings", "scope=UPCOMING", scope("UPCOMING"), 1);
    }

    @Test
    void ep03_past() {
        history();
        listCount("EP-11-03", false, "Valid class: previous bookings", "scope=PAST", scope("PAST"), 1);
    }

    @Test
    void ep04_cancelled() {
        history();
        listCount("EP-11-04", false, "Valid class: cancelled bookings", "scope=CANCELLED", scope("CANCELLED"), 1);
    }

    @Test
    void ep05_otherCustomersBooking() {
        String ref = bookAsCustomer("Falcon Arena", "2026-11-11", "18:00", 60);
        bb(FR, EP, "EP-11-05", "Invalid class: another customer's booking reference",
                "Lina requests Ahmad's reference", "HTTP 404 - NOT_FOUND (existence not revealed)",
                get("/api/bookings/" + ref, login(CUSTOMER2, PLAYER_PW)), 404, "NOT_FOUND");
    }

    @Test
    void ep06_invalidScope() {
        bb(FR, EP, "EP-11-06", "Invalid class: unknown scope value", "scope=FUTURE",
                "HTTP 400 - MALFORMED_REQUEST", scope("FUTURE"), 400, "MALFORMED_REQUEST");
    }

    @Test
    void ep07_unauthenticated() {
        bb(FR, EP, "EP-11-07", "Invalid class: not logged in", "GET /api/bookings/my without token",
                "HTTP 401 - UNAUTHORIZED", get("/api/bookings/my", null), 401, "UNAUTHORIZED");
    }

    @Test
    void ep08_ownBookingDetails() {
        String ref = bookAsCustomer("Falcon Arena", "2026-11-11", "18:00", 60);
        bb(FR, EP, "EP-11-08", "Valid class: own booking by reference (lower case)",
                "GET /api/bookings/" + ref.toLowerCase(), "HTTP 200 - booking details with payment",
                get("/api/bookings/" + ref.toLowerCase(), customer()), 200, null);
    }

    @Test
    void bva01_endsExactlyNow() {
        insertBooking(CUSTOMER, "Falcon Arena", LocalDateTime.of(2026, 11, 9, 7, 0), 60,
                BookingStatus.CONFIRMED, PaymentStatus.UNPAID);
        listCount("BVA-11-01", true, "Confirmed booking ends exactly now (07:00-08:00, now 08:00)",
                "scope=PAST", scope("PAST"), 1);
    }

    @Test
    void bva02_endsAfterNow() {
        insertBooking(CUSTOMER, "Falcon Arena", LocalDateTime.of(2026, 11, 9, 7, 30), 60,
                BookingStatus.CONFIRMED, PaymentStatus.UNPAID);
        listCount("BVA-11-02", true, "Confirmed booking ends 30 min after now (07:30-08:30)",
                "scope=UPCOMING", scope("UPCOMING"), 1);
    }

    @Test
    void bva03_noBookings() {
        listCount("BVA-11-03", true, "Customer with zero bookings (minimum)", "Lina, scope=ALL",
                get("/api/bookings/my?scope=ALL", login(CUSTOMER2, PLAYER_PW)), 0);
    }

    @Test
    void bva04_oneBooking() {
        bookAsCustomer("Falcon Arena", "2026-11-11", "18:00", 60);
        listCount("BVA-11-04", true, "Customer with exactly one booking (minimum + 1)", "Ahmad, scope=ALL", scope("ALL"), 1);
    }
}
