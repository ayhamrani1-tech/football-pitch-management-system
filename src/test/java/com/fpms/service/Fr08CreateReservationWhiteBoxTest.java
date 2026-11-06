package com.fpms.service;

import com.fpms.domain.Booking;
import com.fpms.domain.NotificationType;
import com.fpms.domain.Pitch;
import com.fpms.domain.Role;
import com.fpms.domain.User;
import com.fpms.dto.BookingDtos.BookingDto;
import com.fpms.dto.BookingDtos.CreateBookingRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

import static com.fpms.support.Evidence.Kind.BRANCH;
import static com.fpms.support.Evidence.Kind.STATEMENT;
import static com.fpms.support.WhiteBox.NOW;
import static com.fpms.support.WhiteBox.check;
import static com.fpms.support.WhiteBox.hours;
import static com.fpms.support.WhiteBox.pitch;
import static com.fpms.support.WhiteBox.user;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** FR-08 Create reservation - white-box tests of BookingService.create and AvailabilityService.validateRules. */
class Fr08CreateReservationWhiteBoxTest {

    private static final String FR = "FR-08";
    private static final LocalDate TUESDAY = NOW.toLocalDate().plusDays(1);

    private ServiceFixture f;
    private Pitch falcon;
    private User customer;

    @BeforeEach
    void setUp() {
        f = new ServiceFixture();
        falcon = pitch(1, "25.00", "08:00", "23:00");
        customer = user(4, Role.CUSTOMER);
        when(f.users.findById(4L)).thenReturn(Optional.of(customer));
        when(f.pitches.findByIdForUpdate(1L)).thenReturn(Optional.of(falcon));
    }

    private static CreateBookingRequest req(LocalDate date, String time, Integer duration, String notes) {
        return new CreateBookingRequest(1L, date, time == null ? null : LocalTime.parse(time), duration, notes);
    }

    private BookingDto create(CreateBookingRequest r) {
        return f.bookingService.create(4L, r);
    }

    private String rules(LocalDateTime start, int duration) {
        f.availability.validateRules(falcon, start, duration, f.policy);
        return "valid";
    }

    // ------------------------------------------------------------------ statement coverage

    @Test
    void sc01_createSuccess() {
        check(FR, STATEMENT, "SC-08-01", "create: every success statement (booking, payment, notification, audit)",
                "Falcon 2026-11-10 14:00, 60 min, notes 'Bring bibs'",
                "returns PENDING 25.00 UNPAID CASH_AT_FACILITY ref=true notes=Bring bibs notified=BOOKING_CREATED", () -> {
                    BookingDto d = create(req(TUESDAY, "14:00", 60, " Bring bibs "));
                    ArgumentCaptor<NotificationType> type = ArgumentCaptor.forClass(NotificationType.class);
                    verify(f.notifier).notify(eq(4L), type.capture(), anyString(), anyString(), anyString());
                    verify(f.payments).save(any());
                    return d.status() + " " + d.totalPrice() + " " + d.payment().status() + " " + d.payment().method()
                            + " ref=" + d.reference().matches("FP-261110-[A-Z2-9]{5}") + " notes=" + d.notes()
                            + " notified=" + type.getValue();
                });
    }

    @Test
    void sc02_missingInputs() {
        check(FR, STATEMENT, "SC-08-02", "requireBookingInputs: every 'errors.put' statement", "pitchId/date/startTime/duration all null",
                "throws 400 VALIDATION_FAILED [date, durationMinutes, pitchId, startTime]",
                () -> create(new CreateBookingRequest(null, null, null, null, null)));
    }

    @Test
    void sc03_notesTooLong() {
        check(FR, STATEMENT, "SC-08-03", "create: notes > 500 statement", "notes 501 chars",
                "throws 400 VALIDATION_FAILED [notes]", () -> create(req(TUESDAY, "14:00", 60, "n".repeat(501))));
    }

    @Test
    void sc04_unknownCustomer() {
        check(FR, STATEMENT, "SC-08-04", "create: customer not found statement", "customerId 99", "throws 404 NOT_FOUND",
                () -> f.bookingService.create(99L, req(TUESDAY, "14:00", 60, null)));
    }

    @Test
    void sc05_unknownPitch() {
        check(FR, STATEMENT, "SC-08-05", "create: pitch not found statement", "pitchId 42", "throws 404 NOT_FOUND",
                () -> create(new CreateBookingRequest(42L, TUESDAY, LocalTime.of(14, 0), 60, null)));
    }

    @Test
    void sc06_ruleViolationStopsCreation() {
        check(FR, STATEMENT, "SC-08-06", "create: validateBooking throws before any save", "duration 30 (< 60)",
                "throws 400 INVALID_DURATION", () -> {
                    try {
                        return create(req(TUESDAY, "14:00", 30, null));
                    } finally {
                        verify(f.bookings, never()).saveAndFlush(any());
                    }
                });
    }

    // ------------------------------------------------------------------ branch coverage

    @Test
    void bc01_nullRequest() {
        check(FR, BRANCH, "BC-08-01", "create: req == null -> TRUE for every input", "req = null",
                "throws 400 VALIDATION_FAILED [date, durationMinutes, pitchId, startTime]", () -> create(null));
    }

    @Test
    void bc02_blankNotesStoredAsNull() {
        check(FR, BRANCH, "BC-08-02", "create: notes non-null but empty after trim -> stored as null", "notes '   '",
                "returns notes=null", () -> "notes=" + create(req(TUESDAY, "14:00", 60, "   ")).notes());
    }

    @Test
    void bc03_disabledCustomer() {
        customer.setEnabled(false);
        check(FR, BRANCH, "BC-08-03", "create: customer.isEnabled() -> FALSE", "deactivated customer",
                "throws 403 FORBIDDEN", () -> create(req(TUESDAY, "14:00", 60, null)));
    }

    @Test
    void bc04_nonCustomerRole() {
        customer.setRole(Role.EMPLOYEE);
        check(FR, BRANCH, "BC-08-04", "create: role != CUSTOMER -> TRUE", "employee account",
                "throws 403 FORBIDDEN", () -> create(req(TUESDAY, "14:00", 60, null)));
    }

    @Test
    void bc05_autoConfirm() {
        f.policy = new BookingPolicy(30, 60, 180, 30, 30, 24, true, "JOD");
        check(FR, BRANCH, "BC-08-05", "create: policy.autoConfirm() -> TRUE (CONFIRMED + confirmation notice)",
                "auto-confirm enabled", "returns CONFIRMED BOOKING_CONFIRMED", () -> {
                    BookingDto d = create(req(TUESDAY, "14:00", 60, null));
                    ArgumentCaptor<NotificationType> type = ArgumentCaptor.forClass(NotificationType.class);
                    verify(f.notifier).notify(eq(4L), type.capture(), anyString(), anyString(), anyString());
                    return d.status() + " " + type.getValue();
                });
    }

    @Test
    void bc06_inactivePitch() {
        falcon.setActive(false);
        check(FR, BRANCH, "BC-08-06", "validateRules: !pitch.isActive() -> TRUE", "inactive pitch",
                "throws 422 PITCH_INACTIVE", () -> rules(TUESDAY.atTime(14, 0), 60));
    }

    @Test
    void bc07_durationAboveMax() {
        check(FR, BRANCH, "BC-08-07", "validateRules: duration > max (180) -> TRUE", "210 min",
                "throws 400 INVALID_DURATION", () -> rules(TUESDAY.atTime(14, 0), 210));
    }

    @Test
    void bc08_durationNotMultipleOfStep() {
        check(FR, BRANCH, "BC-08-08", "validateRules: duration % 30 != 0 -> TRUE", "75 min",
                "throws 400 INVALID_DURATION", () -> rules(TUESDAY.atTime(14, 0), 75));
    }

    @Test
    void bc09_startMinuteNotAligned() {
        check(FR, BRANCH, "BC-08-09", "validateRules: start minute % 30 != 0 -> TRUE", "14:15",
                "throws 400 INVALID_START_TIME", () -> rules(TUESDAY.atTime(14, 15), 60));
    }

    @Test
    void bc10_startHasSeconds() {
        check(FR, BRANCH, "BC-08-10", "validateRules: start second != 0 -> TRUE", "14:00:30",
                "throws 400 INVALID_START_TIME", () -> rules(TUESDAY.atTime(14, 0, 30), 60));
    }

    @Test
    void bc11_startHasNanos() {
        check(FR, BRANCH, "BC-08-11", "validateRules: start nano != 0 -> TRUE", "14:00:00.000000001",
                "throws 400 INVALID_START_TIME", () -> rules(TUESDAY.atTime(14, 0, 0, 1), 60));
    }

    @Test
    void bc12_insideLeadTime() {
        check(FR, BRANCH, "BC-08-12", "validateRules: start before now + 30 min -> TRUE", "today 08:00 (now 08:00)",
                "throws 422 BOOKING_IN_PAST", () -> rules(NOW, 60));
    }

    @Test
    void bc13_exactlyAtLeadTime() {
        check(FR, BRANCH, "BC-08-13", "validateRules: start == now + 30 min -> FALSE (allowed)", "today 08:30",
                "returns valid", () -> rules(NOW.plusMinutes(30), 60));
    }

    @Test
    void bc14_beyondHorizon() {
        check(FR, BRANCH, "BC-08-14", "validateRules: date after today + 30 days -> TRUE", "2026-12-10",
                "throws 422 BEYOND_HORIZON", () -> rules(NOW.toLocalDate().plusDays(31).atTime(14, 0), 60));
    }

    @Test
    void bc15_facilityClosed() {
        when(f.hours.findByDayOfWeek(DayOfWeek.TUESDAY)).thenReturn(Optional.of(hours(DayOfWeek.TUESDAY, false, "08:00", "23:00")));
        check(FR, BRANCH, "BC-08-15", "validateRules: operatingWindow empty -> FACILITY_CLOSED", "Tuesday closed",
                "throws 422 FACILITY_CLOSED", () -> rules(TUESDAY.atTime(14, 0), 60));
    }

    @Test
    void bc16_startBeforeOpening() {
        falcon.setOpenTime(LocalTime.of(10, 0));
        check(FR, BRANCH, "BC-08-16", "validateRules: start before window open -> TRUE", "pitch opens 10:00, start 09:30",
                "throws 422 OUTSIDE_OPERATING_HOURS", () -> rules(TUESDAY.atTime(9, 30), 60));
    }

    @Test
    void bc17_endAfterClosing() {
        check(FR, BRANCH, "BC-08-17", "validateRules: end after window close -> TRUE", "22:30 + 60 min (close 23:00)",
                "throws 422 OUTSIDE_OPERATING_HOURS", () -> rules(TUESDAY.atTime(22, 30), 60));
    }

    @Test
    void bc18_endOnNextDay() {
        check(FR, BRANCH, "BC-08-18", "validateRules: end date != start date -> TRUE", "22:30 + 120 min (ends 00:30)",
                "throws 422 OUTSIDE_OPERATING_HOURS", () -> rules(TUESDAY.atTime(22, 30), 120));
    }

    @Test
    void bc19_endsExactlyAtClosing() {
        check(FR, BRANCH, "BC-08-19", "validateRules: end == close -> all window conditions FALSE", "22:00 + 60 min",
                "returns valid", () -> rules(TUESDAY.atTime(22, 0), 60));
    }

    @Test
    void bc20_referenceRetry() {
        when(f.bookings.existsByReference(anyString())).thenReturn(true, false);
        check(FR, BRANCH, "BC-08-20", "generateReference: existsByReference TRUE then FALSE -> second candidate returned",
                "first candidate already used", "returns true",
                () -> f.bookingService.generateReference(TUESDAY).startsWith("FP-261110-"));
    }

    @Test
    void bc21_referenceExhausted() {
        when(f.bookings.existsByReference(anyString())).thenReturn(true);
        check(FR, BRANCH, "BC-08-21", "generateReference: 10 collisions -> loop exits and throws", "every candidate used",
                "throws IllegalStateException", () -> f.bookingService.generateReference(TUESDAY));
    }

    @Test
    void bc22_savedBookingFields() {
        check(FR, BRANCH, "BC-08-22", "create: booking entity end time and duration derived from request", "14:00, 90 min",
                "returns 2026-11-10T15:30 90", () -> {
                    create(req(TUESDAY, "14:00", 90, null));
                    ArgumentCaptor<Booking> saved = ArgumentCaptor.forClass(Booking.class);
                    verify(f.bookings).saveAndFlush(saved.capture());
                    return saved.getValue().getEndTime() + " " + saved.getValue().getDurationMinutes();
                });
    }
}
