package com.fpms.service;

import com.fpms.domain.BookingStatus;
import com.fpms.domain.Pitch;
import com.fpms.domain.PitchSize;
import com.fpms.domain.Role;
import com.fpms.domain.SurfaceType;
import com.fpms.dto.PitchDtos.PitchFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static com.fpms.support.Evidence.Kind.BRANCH;
import static com.fpms.support.Evidence.Kind.STATEMENT;
import static com.fpms.support.WhiteBox.NOW;
import static com.fpms.support.WhiteBox.booking;
import static com.fpms.support.WhiteBox.check;
import static com.fpms.support.WhiteBox.pitch;
import static com.fpms.support.WhiteBox.user;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/** FR-05 Search and filter - white-box tests of PitchService.validateFilter, matchesFilter and the slot filter. */
class Fr05SearchFilterWhiteBoxTest {

    private static final String FR = "FR-05";
    private static final LocalDate TUESDAY = NOW.toLocalDate().plusDays(1);

    private ServiceFixture f;
    private Pitch falcon;

    @BeforeEach
    void setUp() {
        f = new ServiceFixture();
        falcon = pitch(1, "25.00", "08:00", "23:00");
        falcon.setName("Falcon Arena");
        falcon.setLocation("North Wing");
        falcon.setDescription("Floodlit cage with rebound boards");
        when(f.pitches.findByActiveTrueOrderByNameAsc()).thenReturn(List.of(falcon));
    }

    private static PitchFilter q(String text) {
        return new PitchFilter(text, null, null, null, null, null, null, null, false);
    }

    private static PitchFilter price(String min, String max) {
        return new PitchFilter(null, null, null, null, min == null ? null : new BigDecimal(min),
                max == null ? null : new BigDecimal(max), null, null, false);
    }

    private static PitchFilter slot(LocalDate date, LocalTime time, Integer duration) {
        return new PitchFilter(null, date, time, duration, null, null, null, null, false);
    }

    private static String validate(PitchFilter filter) {
        PitchService.validateFilter(filter);
        return "valid";
    }

    // ------------------------------------------------------------------ statement coverage

    @Test
    void sc01_validFilter() {
        check(FR, STATEMENT, "SC-05-01", "validateFilter: no throw statement reached (all checks pass)",
                "min 20, max 50, date 2026-11-10 14:00, 60 min", "returns valid",
                () -> validate(new PitchFilter(null, TUESDAY, LocalTime.of(14, 0), 60, new BigDecimal("20"),
                        new BigDecimal("50"), null, null, false)));
    }

    @Test
    void sc02_negativeMinPrice() {
        check(FR, STATEMENT, "SC-05-02", "validateFilter: negative minimum price statement", "minPrice -1",
                "throws 400 VALIDATION_FAILED [minPrice]", () -> validate(price("-1", null)));
    }

    @Test
    void sc03_negativeMaxPrice() {
        check(FR, STATEMENT, "SC-05-03", "validateFilter: negative maximum price statement", "maxPrice -1",
                "throws 400 VALIDATION_FAILED [maxPrice]", () -> validate(price(null, "-1")));
    }

    @Test
    void sc04_minAboveMax() {
        check(FR, STATEMENT, "SC-05-04", "validateFilter: min > max statement", "min 50, max 20",
                "throws 400 VALIDATION_FAILED [minPrice]", () -> validate(price("50", "20")));
    }

    @Test
    void sc05_timeWithoutDate() {
        check(FR, STATEMENT, "SC-05-05", "validateFilter: start time without date statement", "startTime 14:00, date null",
                "throws 400 VALIDATION_FAILED [date]", () -> validate(slot(null, LocalTime.of(14, 0), null)));
    }

    @Test
    void sc06_invalidDuration() {
        check(FR, STATEMENT, "SC-05-06", "validateFilter: invalid duration statement", "duration 0",
                "throws 400 VALIDATION_FAILED [duration]", () -> validate(slot(null, null, 0)));
    }

    @Test
    void sc07_matchesAllCriteria() {
        check(FR, STATEMENT, "SC-05-07", "matchesFilter: every criterion evaluated and satisfied",
                "q 'falcon', 5-a-side, artificial turf, 20-30", "returns true",
                () -> PitchService.matchesFilter(falcon, new PitchFilter("falcon", null, null, null, new BigDecimal("20"),
                        new BigDecimal("30"), PitchSize.FIVE_A_SIDE, SurfaceType.ARTIFICIAL_TURF, false)));
    }

    @Test
    void sc08_requestedSlotFree() {
        check(FR, STATEMENT, "SC-05-08", "browse -> isRequestedSlotFree: validateBooking succeeds, 'return true'",
                "2026-11-10 14:00, 60 min, slot free", "returns true",
                () -> f.pitchService.browse(slot(TUESDAY, LocalTime.of(14, 0), 60)).get(0).availableForRequest());
    }

    @Test
    void sc09_requestedSlotTaken() {
        when(f.bookings.findOverlapping(eq(1L), eq(TUESDAY.atTime(14, 0)), any(), any()))
                .thenReturn(List.of(booking(7, user(5, Role.CUSTOMER), falcon, TUESDAY.atTime(14, 0), 60, BookingStatus.CONFIRMED)));
        check(FR, STATEMENT, "SC-05-09", "browse -> isRequestedSlotFree: ApiException caught, 'return false'",
                "2026-11-10 14:00, 60 min, slot booked", "returns false",
                () -> f.pitchService.browse(slot(TUESDAY, LocalTime.of(14, 0), 60)).get(0).availableForRequest());
    }

    // ------------------------------------------------------------------ branch coverage

    @Test
    void bc01_textBlankIgnored() {
        check(FR, BRANCH, "BC-05-01", "matchesFilter: q blank -> text check skipped", "q '  '", "returns true",
                () -> PitchService.matchesFilter(falcon, q("  ")));
    }

    @Test
    void bc02_textMatchesLocation() {
        check(FR, BRANCH, "BC-05-02", "matchesFilter: name FALSE, location TRUE", "q 'north'", "returns true",
                () -> PitchService.matchesFilter(falcon, q("north")));
    }

    @Test
    void bc03_textMatchesDescription() {
        check(FR, BRANCH, "BC-05-03", "matchesFilter: name FALSE, location FALSE, description TRUE", "q 'rebound'",
                "returns true", () -> PitchService.matchesFilter(falcon, q("rebound")));
    }

    @Test
    void bc04_textNoMatch() {
        check(FR, BRANCH, "BC-05-04", "matchesFilter: !text -> TRUE (return false)", "q 'stadium'", "returns false",
                () -> PitchService.matchesFilter(falcon, q("stadium")));
    }

    @Test
    void bc05_sizeMismatch() {
        check(FR, BRANCH, "BC-05-05", "matchesFilter: size != filter size -> TRUE", "size ELEVEN_A_SIDE", "returns false",
                () -> PitchService.matchesFilter(falcon, new PitchFilter(null, null, null, null, null, null,
                        PitchSize.ELEVEN_A_SIDE, null, false)));
    }

    @Test
    void bc06_surfaceMismatch() {
        check(FR, BRANCH, "BC-05-06", "matchesFilter: surface != filter surface -> TRUE", "surface NATURAL_GRASS",
                "returns false", () -> PitchService.matchesFilter(falcon, new PitchFilter(null, null, null, null, null, null,
                        null, SurfaceType.NATURAL_GRASS, false)));
    }

    @Test
    void bc07_belowMinPrice() {
        check(FR, BRANCH, "BC-05-07", "matchesFilter: price < minPrice -> TRUE", "min 25.01 (price 25.00)", "returns false",
                () -> PitchService.matchesFilter(falcon, price("25.01", null)));
    }

    @Test
    void bc08_aboveMaxPrice() {
        check(FR, BRANCH, "BC-05-08", "matchesFilter: price <= maxPrice -> FALSE", "max 24.99 (price 25.00)", "returns false",
                () -> PitchService.matchesFilter(falcon, price(null, "24.99")));
    }

    @Test
    void bc09_priceEqualsBounds() {
        check(FR, BRANCH, "BC-05-09", "matchesFilter: price == min and price == max -> both checks pass", "min 25.00, max 25.00",
                "returns true", () -> PitchService.matchesFilter(falcon, price("25.00", "25.00")));
    }

    @Test
    void bc10_minEqualsMaxValid() {
        check(FR, BRANCH, "BC-05-10", "validateFilter: min > max -> FALSE when equal", "min 25, max 25", "returns valid",
                () -> validate(price("25", "25")));
    }

    @Test
    void bc11_durationAboveMax() {
        check(FR, BRANCH, "BC-05-11", "validateFilter: duration > 480 -> TRUE", "duration 481",
                "throws 400 VALIDATION_FAILED [duration]", () -> validate(slot(null, null, 481)));
    }

    @Test
    void bc12_durationAtMax() {
        check(FR, BRANCH, "BC-05-12", "validateFilter: duration <= 0 FALSE and > 480 FALSE", "duration 480", "returns valid",
                () -> validate(slot(TUESDAY, LocalTime.of(14, 0), 480)));
    }

    @Test
    void bc13_defaultDurationFromPolicy() {
        when(f.bookings.findOverlapping(eq(1L), eq(TUESDAY.atTime(14, 30)), any(), any()))
                .thenReturn(List.of(booking(8, user(5, Role.CUSTOMER), falcon, TUESDAY.atTime(15, 0), 60, BookingStatus.PENDING)));
        check(FR, BRANCH, "BC-05-13", "browse: duration == null -> policy minimum (60 min) used for the slot check",
                "2026-11-10 14:30, no duration, booking at 15:00", "returns false",
                () -> f.pitchService.browse(slot(TUESDAY, LocalTime.of(14, 30), null)).get(0).availableForRequest());
    }

    @Test
    void bc14_requestAvailabilityOverridesSlotCount() {
        check(FR, BRANCH, "BC-05-14", "browse: requestAvailable != null -> used instead of slot count (rule violation)",
                "2026-11-10 22:30, 60 min (past closing)", "returns false",
                () -> f.pitchService.browse(slot(TUESDAY, LocalTime.of(22, 30), 60)).get(0).availableForRequest());
    }

    @Test
    void bc15_durationNeedsStartTime() {
        check(FR, BRANCH, "BC-05-15", "validateFilter: valid duration without startTime -> error",
                "date 2026-11-10, duration 60, no start time", "throws 400 VALIDATION_FAILED [startTime]",
                () -> validate(slot(TUESDAY, null, 60)));
    }
}
