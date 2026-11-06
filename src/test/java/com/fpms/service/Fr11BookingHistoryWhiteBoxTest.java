package com.fpms.service;

import com.fpms.domain.Booking;
import com.fpms.domain.BookingStatus;
import com.fpms.domain.Pitch;
import com.fpms.domain.Role;
import com.fpms.domain.User;
import com.fpms.dto.BookingDtos.BookingDto;
import com.fpms.service.BookingService.Scope;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import static com.fpms.support.Evidence.Kind.BRANCH;
import static com.fpms.support.Evidence.Kind.STATEMENT;
import static com.fpms.support.WhiteBox.NOW;
import static com.fpms.support.WhiteBox.booking;
import static com.fpms.support.WhiteBox.check;
import static com.fpms.support.WhiteBox.pitch;
import static com.fpms.support.WhiteBox.user;
import static org.mockito.Mockito.when;

/** FR-11 Booking history - white-box tests of BookingService.classify, myBookings and myBooking. */
class Fr11BookingHistoryWhiteBoxTest {

    private static final String FR = "FR-11";

    private ServiceFixture f;
    private User me;
    private Pitch p;

    @BeforeEach
    void setUp() {
        f = new ServiceFixture();
        me = user(4, Role.CUSTOMER);
        p = pitch(1, "25.00", "08:00", "23:00");
        when(f.bookings.findByCustomerId(4L)).thenReturn(List.of(
                booking(1, me, p, NOW.plusDays(3), 60, BookingStatus.CONFIRMED),
                booking(2, me, p, NOW.plusDays(1), 60, BookingStatus.PENDING),
                booking(3, me, p, NOW.minusDays(2), 60, BookingStatus.COMPLETED),
                booking(4, me, p, NOW.plusDays(2), 60, BookingStatus.CANCELLED),
                booking(5, me, p, NOW.minusDays(5), 60, BookingStatus.REJECTED)));
    }

    private String refs(Scope scope) {
        return f.bookingService.myBookings(4L, scope).stream().map(BookingDto::id).map(String::valueOf)
                .collect(Collectors.joining(","));
    }

    private Scope classify(BookingStatus status, int minutesFromNowToEnd) {
        Booking b = booking(9, me, p, NOW.plusMinutes(minutesFromNowToEnd - 60L), 60, status);
        return BookingService.classify(b, NOW);
    }

    // ------------------------------------------------------------------ statement coverage

    @Test
    void sc01_allBookings() {
        check(FR, STATEMENT, "SC-11-01", "myBookings: loop adds every booking for scope ALL", "scope ALL, 5 bookings",
                "returns 1,2,3,4,5", () -> refs(Scope.ALL));
    }

    @Test
    void sc02_upcomingSorted() {
        check(FR, STATEMENT, "SC-11-02", "myBookings: UPCOMING filter and sort statements", "scope UPCOMING",
                "returns 2,1", () -> refs(Scope.UPCOMING));
    }

    @Test
    void sc03_ownBookingByReference() {
        Booking b = booking(1, me, p, NOW.plusDays(3), 60, BookingStatus.CONFIRMED);
        when(f.bookings.findByReference("FP-261110-T0001")).thenReturn(Optional.of(b));
        check(FR, STATEMENT, "SC-11-03", "myBooking: findOwned + mapping statements", "' fp-261110-t0001 ' (own booking)",
                "returns FP-261110-T0001 CONFIRMED cancellable=true",
                () -> {
                    BookingDto d = f.bookingService.myBooking(4L, " fp-261110-t0001 ");
                    return d.reference() + " " + d.status() + " cancellable=" + d.cancellable();
                });
    }

    // ------------------------------------------------------------------ branch coverage

    @Test
    void bc01_scopeNull() {
        check(FR, BRANCH, "BC-11-01", "myBookings: scope == null -> ALL", "scope null", "returns 5 item(s)",
                () -> f.bookingService.myBookings(4L, null));
    }

    @Test
    void bc02_pastScope() {
        check(FR, BRANCH, "BC-11-02", "myBookings: classify == PAST filter, no sorting", "scope PAST", "returns 3",
                () -> refs(Scope.PAST));
    }

    @Test
    void bc03_cancelledScope() {
        check(FR, BRANCH, "BC-11-03", "myBookings: classify == CANCELLED filter", "scope CANCELLED", "returns 4,5",
                () -> refs(Scope.CANCELLED));
    }

    @Test
    void bc04_cancelledStatus() {
        check(FR, BRANCH, "BC-11-04", "classify: status == CANCELLED -> TRUE", "CANCELLED, future", "returns CANCELLED",
                () -> classify(BookingStatus.CANCELLED, 120));
    }

    @Test
    void bc05_rejectedStatus() {
        check(FR, BRANCH, "BC-11-05", "classify: status == REJECTED -> TRUE", "REJECTED, future", "returns CANCELLED",
                () -> classify(BookingStatus.REJECTED, 120));
    }

    @Test
    void bc06_completedStatus() {
        check(FR, BRANCH, "BC-11-06", "classify: status == COMPLETED -> TRUE", "COMPLETED, future end", "returns PAST",
                () -> classify(BookingStatus.COMPLETED, 120));
    }

    @Test
    void bc07_endedAtNow() {
        check(FR, BRANCH, "BC-11-07", "classify: end.isAfter(now) -> FALSE (end == now)", "CONFIRMED ending exactly now",
                "returns PAST", () -> classify(BookingStatus.CONFIRMED, 0));
    }

    @Test
    void bc08_endsOneMinuteLater() {
        check(FR, BRANCH, "BC-11-08", "classify: end.isAfter(now) -> TRUE", "PENDING ending now + 1 min", "returns UPCOMING",
                () -> classify(BookingStatus.PENDING, 1));
    }

    @Test
    void bc09_otherCustomersBooking() {
        when(f.bookings.findByReference("FP-261110-T0007"))
                .thenReturn(Optional.of(booking(7, user(5, Role.CUSTOMER), p, NOW.plusDays(1), 60, BookingStatus.PENDING)));
        check(FR, BRANCH, "BC-11-09", "findOwned: owner != customer -> NOT_FOUND (existence not revealed)",
                "reference owned by customer 5", "throws 404 NOT_FOUND", () -> f.bookingService.myBooking(4L, "FP-261110-T0007"));
    }

    @Test
    void bc10_nullReference() {
        check(FR, BRANCH, "BC-11-10", "findOwned: reference == null -> searched as '' -> NOT_FOUND", "reference null",
                "throws 404 NOT_FOUND", () -> f.bookingService.myBooking(4L, null));
    }
}
