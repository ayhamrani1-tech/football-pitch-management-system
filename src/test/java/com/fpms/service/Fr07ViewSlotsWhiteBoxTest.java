package com.fpms.service;

import com.fpms.domain.BookingStatus;
import com.fpms.domain.Pitch;
import com.fpms.domain.Role;
import com.fpms.dto.PitchDtos.AvailabilityDto;
import com.fpms.dto.PitchDtos.TimeSlotDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import static com.fpms.support.Evidence.Kind.BRANCH;
import static com.fpms.support.Evidence.Kind.STATEMENT;
import static com.fpms.support.WhiteBox.NOW;
import static com.fpms.support.WhiteBox.block;
import static com.fpms.support.WhiteBox.booking;
import static com.fpms.support.WhiteBox.check;
import static com.fpms.support.WhiteBox.hours;
import static com.fpms.support.WhiteBox.pitch;
import static com.fpms.support.WhiteBox.user;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/** FR-07 View available time slots - white-box tests of AvailabilityService.availability / operatingWindow. */
class Fr07ViewSlotsWhiteBoxTest {

    private static final String FR = "FR-07";
    private static final LocalDate TODAY = NOW.toLocalDate();

    private ServiceFixture f;
    private Pitch small;

    @BeforeEach
    void setUp() {
        f = new ServiceFixture();
        small = pitch(1, "25.00", "08:00", "11:00");
        when(f.pitches.findById(1L)).thenReturn(Optional.of(small));
    }

    private static String statuses(AvailabilityDto d) {
        return d.slots().stream().map(TimeSlotDto::status).collect(Collectors.joining(","));
    }

    private void facility(DayOfWeek day, boolean open, String from, String to) {
        when(f.hours.findByDayOfWeek(day)).thenReturn(Optional.of(hours(day, open, from, to)));
    }

    private String window(LocalDate date) {
        return f.availability.operatingWindow(small, date).map(w -> w.open() + "-" + w.close()).orElse("no window");
    }

    // ------------------------------------------------------------------ statement coverage

    @Test
    void sc01_closedDay() {
        facility(DayOfWeek.MONDAY, false, "08:00", "23:00");
        check(FR, STATEMENT, "SC-07-01", "availability: closed-day statements (open=false, message)", "Monday 2026-11-09, facility closed",
                "returns open=false slots=0 The facility is closed on this day", () -> {
                    AvailabilityDto d = f.availability.availability(small, TODAY);
                    return "open=" + d.open() + " slots=" + d.slots().size() + " " + d.message();
                });
    }

    @Test
    void sc02_slotStatusesForTheDay() {
        when(f.bookings.findOverlapping(eq(1L), any(), any(), any())).thenReturn(List.of(
                booking(1, user(5, Role.CUSTOMER), small, TODAY.atTime(9, 0), 60, BookingStatus.CONFIRMED)));
        when(f.blocks.findOverlapping(eq(1L), any(), any())).thenReturn(List.of(block(small, TODAY.atTime(10, 0), TODAY.atTime(10, 30))));
        check(FR, STATEMENT, "SC-07-02", "availability: slot loop statements for every status",
                "today 08:00-11:00, now 08:00, booking 09:00-10:00, maintenance 10:00-10:30",
                "returns PAST,AVAILABLE,BOOKED,BOOKED,BLOCKED,AVAILABLE", () -> statuses(f.availability.availability(small, TODAY)));
    }

    @Test
    void sc03_publicAvailabilityDateRequired() {
        check(FR, STATEMENT, "SC-07-03", "PitchService.availability: date == null statement", "pitch 1, date null",
                "throws 400 VALIDATION_FAILED [date]", () -> f.pitchService.availability(1L, null));
    }

    @Test
    void sc04_publicAvailabilityInactivePitch() {
        small.setActive(false);
        check(FR, STATEMENT, "SC-07-04", "PitchService.availability: inactive pitch filtered -> NOT_FOUND", "inactive pitch 1",
                "throws 404 NOT_FOUND", () -> f.pitchService.availability(1L, TODAY.plusDays(1)));
    }

    @Test
    void sc05_publicAvailabilitySuccess() {
        check(FR, STATEMENT, "SC-07-05", "PitchService.availability: delegates to AvailabilityService", "pitch 1, 2026-11-10",
                "returns 6 item(s)", () -> f.pitchService.availability(1L, TODAY.plusDays(1)).slots());
    }

    // ------------------------------------------------------------------ branch coverage

    @Test
    void bc01_noWorkingHoursRow() {
        when(f.hours.findByDayOfWeek(DayOfWeek.MONDAY)).thenReturn(Optional.empty());
        check(FR, BRANCH, "BC-07-01", "operatingWindow: working-hours row missing -> empty", "no row for Monday",
                "returns no window", () -> window(TODAY));
    }

    @Test
    void bc02_windowsDoNotOverlap() {
        facility(DayOfWeek.MONDAY, true, "12:00", "20:00");
        check(FR, BRANCH, "BC-07-02", "operatingWindow: close.isAfter(open) -> FALSE", "facility 12:00-20:00, pitch 08:00-11:00",
                "returns no window", () -> window(TODAY));
    }

    @Test
    void bc03_facilityNarrower() {
        facility(DayOfWeek.MONDAY, true, "09:00", "10:00");
        check(FR, BRANCH, "BC-07-03", "operatingWindow: max/min choose facility times", "facility 09:00-10:00, pitch 08:00-11:00",
                "returns 09:00-10:00", () -> window(TODAY));
    }

    @Test
    void bc04_pitchNarrower() {
        check(FR, BRANCH, "BC-07-04", "operatingWindow: max/min choose pitch times", "facility 08:00-23:00, pitch 08:00-11:00",
                "returns 08:00-11:00", () -> window(TODAY));
    }

    @Test
    void bc05_beyondHorizon() {
        check(FR, BRANCH, "BC-07-05", "availability: beyondHorizon -> TRUE (all slots PAST with horizon reason)",
                "date today + 31 days", "returns 6 x PAST: Beyond the booking horizon", () -> {
                    AvailabilityDto d = f.availability.availability(small, TODAY.plusDays(31));
                    long past = d.slots().stream().filter(s -> "PAST".equals(s.status())).count();
                    return past + " x PAST: " + d.slots().get(0).reason();
                });
    }

    @Test
    void bc06_pastSlotReason() {
        check(FR, BRANCH, "BC-07-06", "availability: s.isBefore(earliest) -> TRUE, beyondHorizon FALSE", "today 08:00 slot (lead 30 min)",
                "returns PAST No longer bookable", () -> {
                    TimeSlotDto s = f.availability.availability(small, TODAY).slots().get(0);
                    return s.status() + " " + s.reason();
                });
    }

    @Test
    void bc07_blockedSlotReason() {
        when(f.blocks.findOverlapping(eq(1L), any(), any())).thenReturn(List.of(block(small, TODAY.atTime(10, 0), TODAY.atTime(11, 0))));
        check(FR, BRANCH, "BC-07-07", "availability: block != null -> BLOCKED with type and reason", "maintenance 10:00-11:00",
                "returns BLOCKED MAINTENANCE: Turf repair", () -> {
                    TimeSlotDto s = f.availability.availability(small, TODAY).slots().get(4);
                    return s.status() + " " + s.reason();
                });
    }

    @Test
    void bc08_noAvailableSlotsMessage() {
        when(f.bookings.findOverlapping(eq(1L), any(), any(), any())).thenReturn(List.of(
                booking(1, user(5, Role.CUSTOMER), small, TODAY.plusDays(1).atTime(8, 0), 180, BookingStatus.PENDING)));
        check(FR, BRANCH, "BC-07-08", "availability: anyMatch(AVAILABLE) -> FALSE (fully booked message)",
                "2026-11-10 fully booked 08:00-11:00", "returns No available slots on this day",
                () -> f.availability.availability(small, TODAY.plusDays(1)).message());
    }

    @Test
    void bc09_availableSlotsNoMessage() {
        check(FR, BRANCH, "BC-07-09", "availability: anyMatch(AVAILABLE) -> TRUE (message null), slot rate from pricing",
                "2026-11-10 free day", "returns message=null rate=25.00", () -> {
                    AvailabilityDto d = f.availability.availability(small, TODAY.plusDays(1));
                    return "message=" + d.message() + " rate=" + d.slots().get(0).hourlyRate();
                });
    }

    @Test
    void bc10_overlapHelper() {
        check(FR, BRANCH, "BC-07-10", "overlaps: touching intervals -> FALSE, intersecting -> TRUE",
                "[09:00,10:00) vs [10:00,11:00) and [09:30,10:30)", "returns false|true",
                () -> AvailabilityService.overlaps(TODAY.atTime(9, 0), TODAY.atTime(10, 0), TODAY.atTime(10, 0), TODAY.atTime(11, 0))
                        + "|" + AvailabilityService.overlaps(TODAY.atTime(9, 0), TODAY.atTime(10, 0), TODAY.atTime(9, 30), TODAY.atTime(10, 30)));
    }
}
