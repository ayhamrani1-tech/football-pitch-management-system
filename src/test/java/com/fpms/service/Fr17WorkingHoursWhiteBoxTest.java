package com.fpms.service;

import com.fpms.domain.BlockedTime;
import com.fpms.domain.BookingStatus;
import com.fpms.domain.Permission;
import com.fpms.domain.Pitch;
import com.fpms.domain.Role;
import com.fpms.domain.WorkingHours;
import com.fpms.dto.AdminDtos.ScheduleEventDto;
import com.fpms.dto.AdminDtos.WorkingHoursDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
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
import static com.fpms.support.WhiteBox.principal;
import static com.fpms.support.WhiteBox.user;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** FR-17 Working hours and schedules - white-box tests of ScheduleService working hours and calendar events. */
class Fr17WorkingHoursWhiteBoxTest {

    private static final String FR = "FR-17";
    private static final LocalDate MONDAY = NOW.toLocalDate();

    private ServiceFixture f;
    private Pitch falcon;
    private Pitch royal;

    @BeforeEach
    void setUp() {
        f = new ServiceFixture();
        falcon = pitch(1, "25.00", "08:00", "23:00");
        falcon.setName("Falcon Arena");
        royal = pitch(2, "120.00", "08:00", "23:00");
        royal.setName("Royal Stadium");
    }

    private static WorkingHoursDto day(DayOfWeek d, boolean open, String from, String to) {
        return new WorkingHoursDto(d, open, from == null ? null : LocalTime.parse(from), to == null ? null : LocalTime.parse(to));
    }

    private static Object validate(WorkingHoursDto... days) {
        return ScheduleService.validateWorkingHours(days == null ? null : new ArrayList<>(Arrays.asList(days)));
    }

    private String events(LocalDate from, LocalDate to, Long pitchId) {
        return f.schedule.events(from, to, pitchId).stream().map(e -> e.kind() + ":" + e.pitchName())
                .collect(Collectors.joining(", "));
    }

    private void calendarData() {
        when(f.bookings.findStartingBetween(any(), any())).thenReturn(List.of(
                booking(1, user(4, Role.CUSTOMER), royal, MONDAY.atTime(18, 0), 60, BookingStatus.CONFIRMED),
                booking(2, user(5, Role.CUSTOMER), falcon, MONDAY.atTime(10, 0), 60, BookingStatus.PENDING)));
        BlockedTime holiday = block(null, MONDAY.atTime(8, 0), MONDAY.atTime(9, 0));
        BlockedTime maintenance = block(royal, MONDAY.atTime(12, 0), MONDAY.atTime(13, 0));
        when(f.blocks.findInRange(any(), any())).thenReturn(List.of(holiday, maintenance));
    }

    // ------------------------------------------------------------------ statement coverage

    @Test
    void sc01_validWeek() {
        check(FR, STATEMENT, "SC-17-01", "validateWorkingHours: loop completes without errors", "Mon 08:00-23:00, Fri closed (08:00-23:00)",
                "returns no errors", () -> validate(day(DayOfWeek.MONDAY, true, "08:00", "23:00"), day(DayOfWeek.FRIDAY, false, "08:00", "23:00")));
    }

    @Test
    void sc02_updateWorkingHours() {
        WorkingHours monday = hours(DayOfWeek.MONDAY, true, "08:00", "23:00");
        when(f.hours.findByDayOfWeek(DayOfWeek.MONDAY)).thenReturn(Optional.of(monday));
        when(f.hours.findAll()).thenReturn(List.of(monday));
        check(FR, STATEMENT, "SC-17-02", "updateWorkingHours: existing row updated and saved, list returned",
                "Monday -> 09:00-21:00", "returns MONDAY 09:00-21:00 open=true", () -> {
                    List<WorkingHoursDto> r = f.schedule.updateWorkingHours(List.of(day(DayOfWeek.MONDAY, true, "09:00", "21:00")),
                            principal(Role.ADMIN));
                    verify(f.hours).save(monday);
                    return r.get(0).day() + " " + r.get(0).openTime() + "-" + r.get(0).closeTime() + " open=" + r.get(0).open();
                });
    }

    @Test
    void sc03_updateRejected() {
        check(FR, STATEMENT, "SC-17-03", "updateWorkingHours: validation error statement", "Monday 22:00-08:00",
                "throws 400 VALIDATION_FAILED [MONDAY]",
                () -> f.schedule.updateWorkingHours(List.of(day(DayOfWeek.MONDAY, true, "22:00", "08:00")), principal(Role.ADMIN)));
    }

    @Test
    void sc04_calendarEvents() {
        calendarData();
        check(FR, STATEMENT, "SC-17-04", "events: bookings and blocks collected, sorted by start", "Monday, all pitches",
                "returns BLOCK:All pitches, BOOKING:Falcon Arena, BLOCK:Royal Stadium, BOOKING:Royal Stadium",
                () -> events(MONDAY, MONDAY, null));
    }

    @Test
    void sc05_calendarMissingDates() {
        check(FR, STATEMENT, "SC-17-05", "events: from/to null statement", "from null", "throws 400 VALIDATION_FAILED [from]",
                () -> f.schedule.events(null, MONDAY, null));
    }

    @Test
    void sc06_listWorkingHoursSorted() {
        when(f.hours.findAll()).thenReturn(List.of(hours(DayOfWeek.SUNDAY, true, "10:00", "20:00"),
                hours(DayOfWeek.MONDAY, true, "08:00", "23:00")));
        check(FR, STATEMENT, "SC-17-06", "workingHours: mapping and sorting statements", "rows Sunday, Monday",
                "returns MONDAY,SUNDAY", () -> f.schedule.workingHours().stream().map(w -> w.day().name()).collect(Collectors.joining(",")));
    }

    // ------------------------------------------------------------------ branch coverage

    @Test
    void bc01_nullOrEmptyRequest() {
        check(FR, BRANCH, "BC-17-01", "validateWorkingHours: request null / empty -> TRUE", "null and []",
                "returns errors [days]|errors [days]", () -> com.fpms.support.WhiteBox.render(ScheduleService.validateWorkingHours(null))
                        + "|" + com.fpms.support.WhiteBox.render(ScheduleService.validateWorkingHours(List.of())));
    }

    @Test
    void bc02_dayMissing() {
        check(FR, BRANCH, "BC-17-02", "validateWorkingHours: day == null -> TRUE ('continue')", "day null",
                "returns errors [day]", () -> validate(day(null, true, "08:00", "23:00")));
    }

    @Test
    void bc03_duplicateDay() {
        check(FR, BRANCH, "BC-17-03", "validateWorkingHours: seen.add(day) -> FALSE", "Monday twice",
                "returns errors [MONDAY]", () -> validate(day(DayOfWeek.MONDAY, true, "08:00", "23:00"),
                        day(DayOfWeek.MONDAY, true, "09:00", "22:00")));
    }

    @Test
    void bc04_timesMissing() {
        check(FR, BRANCH, "BC-17-04", "validateWorkingHours: open/close null -> TRUE", "Tuesday close null",
                "returns errors [TUESDAY]", () -> validate(day(DayOfWeek.TUESDAY, true, "08:00", null)));
    }

    @Test
    void bc05_notAligned() {
        check(FR, BRANCH, "BC-17-05", "validateWorkingHours: !isAligned -> TRUE", "Wednesday 08:10-23:00",
                "returns errors [WEDNESDAY]", () -> validate(day(DayOfWeek.WEDNESDAY, true, "08:10", "23:00")));
    }

    @Test
    void bc06_closeEqualsOpen() {
        check(FR, BRANCH, "BC-17-06", "validateWorkingHours: close.isAfter(open) -> FALSE", "Thursday 10:00-10:00",
                "returns errors [THURSDAY]", () -> validate(day(DayOfWeek.THURSDAY, true, "10:00", "10:00")));
    }

    @Test
    void bc07_shorterThanHour() {
        check(FR, BRANCH, "BC-17-07", "validateWorkingHours: open < 60 min -> TRUE", "Friday 10:00-10:30",
                "returns errors [FRIDAY]", () -> validate(day(DayOfWeek.FRIDAY, true, "10:00", "10:30")));
    }

    @Test
    void bc08_exactlyOneHour() {
        check(FR, BRANCH, "BC-17-08", "validateWorkingHours: open == 60 min -> FALSE", "Saturday 10:00-11:00",
                "returns no errors", () -> validate(day(DayOfWeek.SATURDAY, true, "10:00", "11:00")));
    }

    @Test
    void bc09_isAligned() {
        check(FR, BRANCH, "BC-17-09", "isAligned: seconds != 0 / nanos != 0 / minute 30 / minute 15",
                "10:00:30, 10:00:00.5, 10:30, 10:15", "returns false,false,true,false",
                () -> ScheduleService.isAligned(LocalTime.of(10, 0, 30)) + "," + ScheduleService.isAligned(LocalTime.of(10, 0, 0, 500))
                        + "," + ScheduleService.isAligned(LocalTime.of(10, 30)) + "," + ScheduleService.isAligned(LocalTime.of(10, 15)));
    }

    @Test
    void bc10_newRowCreated() {
        when(f.hours.findByDayOfWeek(DayOfWeek.SUNDAY)).thenReturn(Optional.empty());
        check(FR, BRANCH, "BC-17-10", "updateWorkingHours: row missing -> orElseGet creates a new WorkingHours", "Sunday closed 10:00-20:00",
                "returns SUNDAY open=false", () -> {
                    f.schedule.updateWorkingHours(List.of(day(DayOfWeek.SUNDAY, false, "10:00", "20:00")), principal(Role.ADMIN));
                    ArgumentCaptor<WorkingHours> saved = ArgumentCaptor.forClass(WorkingHours.class);
                    verify(f.hours, atLeastOnce()).save(saved.capture());
                    return saved.getValue().getDayOfWeek() + " open=" + saved.getValue().isOpen();
                });
    }

    @Test
    void bc11_updateNeedsPermission() {
        check(FR, BRANCH, "BC-17-11", "updateWorkingHours: employee lacking MANAGE_SCHEDULE", "EMPLOYEE {VIEW_SCHEDULE}",
                "throws 403 FORBIDDEN", () -> f.schedule.updateWorkingHours(List.of(), principal(Role.EMPLOYEE, Permission.VIEW_SCHEDULE)));
    }

    @Test
    void bc12_rangeReversed() {
        check(FR, BRANCH, "BC-17-12", "events: to before from -> TRUE", "from 11-09, to 11-08",
                "throws 400 VALIDATION_FAILED [to]", () -> f.schedule.events(MONDAY, MONDAY.minusDays(1), null));
    }

    @Test
    void bc13_rangeTooLong() {
        check(FR, BRANCH, "BC-17-13", "events: range > 62 days -> TRUE", "from 11-09, to + 63 days",
                "throws 400 VALIDATION_FAILED [to]", () -> f.schedule.events(MONDAY, MONDAY.plusDays(63), null));
    }

    @Test
    void bc14_rangeAtLimit() {
        check(FR, BRANCH, "BC-17-14", "events: range == 62 days -> FALSE", "from 11-09, to + 62 days",
                "returns 0 item(s)", () -> f.schedule.events(MONDAY, MONDAY.plusDays(62), null));
    }

    @Test
    void bc15_pitchFilter() {
        calendarData();
        check(FR, BRANCH, "BC-17-15", "events: pitchId filter keeps matching bookings/blocks and facility-wide blocks",
                "pitchId 1 (Falcon)", "returns BLOCK:All pitches, BOOKING:Falcon Arena", () -> events(MONDAY, MONDAY, 1L));
    }

    @Test
    void bc16_eventFields() {
        calendarData();
        check(FR, BRANCH, "BC-17-16", "events: block with pitch null -> pitchId null, title = reason, status = type",
                "facility-wide block", "returns null Turf repair MAINTENANCE", () -> {
                    ScheduleEventDto e = f.schedule.events(MONDAY, MONDAY, null).get(0);
                    return e.pitchId() + " " + e.title() + " " + e.status();
                });
    }
}
