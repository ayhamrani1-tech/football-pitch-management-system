package com.fpms.service;

import com.fpms.domain.Booking;
import com.fpms.domain.BookingStatus;
import com.fpms.domain.Pitch;
import com.fpms.domain.Role;
import com.fpms.domain.User;
import com.fpms.dto.BookingDtos.CreateBookingRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static com.fpms.support.Evidence.Kind.BRANCH;
import static com.fpms.support.Evidence.Kind.STATEMENT;
import static com.fpms.support.WhiteBox.NOW;
import static com.fpms.support.WhiteBox.block;
import static com.fpms.support.WhiteBox.booking;
import static com.fpms.support.WhiteBox.check;
import static com.fpms.support.WhiteBox.pitch;
import static com.fpms.support.WhiteBox.user;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** FR-10 Prevent double booking - white-box tests of AvailabilityService.checkConflicts / overlaps and the create path. */
class Fr10PreventOverlapWhiteBoxTest {

    private static final String FR = "FR-10";
    private static final LocalDate DAY = NOW.toLocalDate().plusDays(1);
    private static final LocalDateTime S = DAY.atTime(18, 0);
    private static final LocalDateTime E = DAY.atTime(19, 0);

    private ServiceFixture f;
    private Pitch falcon;
    private Booking existing;

    @BeforeEach
    void setUp() {
        f = new ServiceFixture();
        falcon = pitch(1, "25.00", "08:00", "23:00");
        User other = user(5, Role.CUSTOMER);
        existing = booking(11, other, falcon, S, 60, BookingStatus.CONFIRMED);
    }

    private void occupied() {
        when(f.bookings.findOverlapping(eq(1L), any(), any(), eq(BookingStatus.OCCUPYING))).thenReturn(List.of(existing));
    }

    private String conflicts(Long exclude) {
        f.availability.checkConflicts(1L, S, E, exclude);
        return "no conflict";
    }

    private static String ov(String a1, String a2, String b1, String b2) {
        return String.valueOf(AvailabilityService.overlaps(DAY.atTime(LocalTime.parse(a1)), DAY.atTime(LocalTime.parse(a2)),
                DAY.atTime(LocalTime.parse(b1)), DAY.atTime(LocalTime.parse(b2))));
    }

    // ------------------------------------------------------------------ statement coverage

    @Test
    void sc01_freeSlot() {
        check(FR, STATEMENT, "SC-10-01", "checkConflicts: both queries empty, method completes", "18:00-19:00, nothing stored",
                "returns no conflict", () -> conflicts(null));
    }

    @Test
    void sc02_bookingClash() {
        occupied();
        check(FR, STATEMENT, "SC-10-02", "checkConflicts: clash statement throws SLOT_UNAVAILABLE", "18:00-19:00 vs confirmed 18:00-19:00",
                "throws 409 SLOT_UNAVAILABLE", () -> conflicts(null));
    }

    @Test
    void sc03_blockedPeriod() {
        when(f.blocks.findOverlapping(eq(1L), any(), any())).thenReturn(List.of(block(falcon, S.minusHours(1), E)));
        check(FR, STATEMENT, "SC-10-03", "checkConflicts: block statement throws SLOT_BLOCKED", "18:00-19:00 inside maintenance 17:00-19:00",
                "throws 409 SLOT_BLOCKED", () -> conflicts(null));
    }

    @Test
    void sc04_createRejectsOverlap() {
        occupied();
        when(f.users.findById(4L)).thenReturn(Optional.of(user(4, Role.CUSTOMER)));
        when(f.pitches.findByIdForUpdate(1L)).thenReturn(Optional.of(falcon));
        check(FR, STATEMENT, "SC-10-04", "create: pitch row locked, overlap detected, nothing saved",
                "customer 4 books 18:30-19:30 over 18:00-19:00", "throws 409 SLOT_UNAVAILABLE", () -> {
                    try {
                        return f.bookingService.create(4L, new CreateBookingRequest(1L, DAY, LocalTime.of(18, 30), 60, null));
                    } finally {
                        verify(f.pitches).findByIdForUpdate(1L);
                        verify(f.bookings, never()).saveAndFlush(any());
                    }
                });
    }

    // ------------------------------------------------------------------ branch coverage

    @Test
    void bc01_excludeSelf() {
        occupied();
        check(FR, BRANCH, "BC-10-01", "checkConflicts: excludeBookingId equals overlapping id -> no clash (reschedule in place)",
                "exclude 11, overlapping booking 11", "returns no conflict", () -> conflicts(11L));
    }

    @Test
    void bc02_excludeOther() {
        occupied();
        check(FR, BRANCH, "BC-10-02", "checkConflicts: excludeBookingId differs -> clash", "exclude 12, overlapping booking 11",
                "throws 409 SLOT_UNAVAILABLE", () -> conflicts(12L));
    }

    @Test
    void bc03_endsWhenOtherStarts() {
        check(FR, BRANCH, "BC-10-03", "overlaps: aEnd.isAfter(bStart) -> FALSE (back-to-back)", "[17:00,18:00) vs [18:00,19:00)",
                "returns false", () -> ov("17:00", "18:00", "18:00", "19:00"));
    }

    @Test
    void bc04_startsWhenOtherEnds() {
        check(FR, BRANCH, "BC-10-04", "overlaps: aStart.isBefore(bEnd) -> FALSE", "[19:00,20:00) vs [18:00,19:00)",
                "returns false", () -> ov("19:00", "20:00", "18:00", "19:00"));
    }

    @Test
    void bc05_partialOverlap() {
        check(FR, BRANCH, "BC-10-05", "overlaps: both conditions TRUE (partial overlap)", "[18:30,19:30) vs [18:00,19:00)",
                "returns true", () -> ov("18:30", "19:30", "18:00", "19:00"));
    }

    @Test
    void bc06_containedInterval() {
        check(FR, BRANCH, "BC-10-06", "overlaps: interval inside another", "[18:00,18:30) vs [17:00,20:00)",
                "returns true", () -> ov("18:00", "18:30", "17:00", "20:00"));
    }

    @Test
    void bc07_onlyOccupyingStatusesQueried() {
        check(FR, BRANCH, "BC-10-07", "checkConflicts: query restricted to PENDING/CONFIRMED/COMPLETED", "18:00-19:00",
                "returns [PENDING, CONFIRMED, COMPLETED]", () -> {
                    conflicts(null);
                    verify(f.bookings).findOverlapping(1L, S, E, BookingStatus.OCCUPYING);
                    return BookingStatus.OCCUPYING.toString();
                });
    }

    @Test
    void bc08_validateBookingFullPath() {
        check(FR, BRANCH, "BC-10-08", "validateBooking: rules pass and no conflicts -> completes", "Falcon 18:00, 60 min",
                "returns valid", () -> {
                    f.availability.validateBooking(falcon, S, 60, null);
                    return "valid";
                });
    }
}
