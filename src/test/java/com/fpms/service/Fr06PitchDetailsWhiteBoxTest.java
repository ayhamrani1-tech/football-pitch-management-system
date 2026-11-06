package com.fpms.service;

import com.fpms.domain.Pitch;
import com.fpms.domain.PricingRule;
import com.fpms.domain.PricingRuleType;
import com.fpms.dto.PitchDtos.DayScheduleDto;
import com.fpms.dto.PitchDtos.PitchDetailDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import static com.fpms.support.Evidence.Kind.BRANCH;
import static com.fpms.support.Evidence.Kind.STATEMENT;
import static com.fpms.support.WhiteBox.NOW;
import static com.fpms.support.WhiteBox.check;
import static com.fpms.support.WhiteBox.hours;
import static com.fpms.support.WhiteBox.pitch;
import static com.fpms.support.WhiteBox.rule;
import static org.mockito.Mockito.when;

/** FR-06 Pitch details - white-box tests of PitchService.details, the weekly schedule and PricingService.rulesForPitch. */
class Fr06PitchDetailsWhiteBoxTest {

    private static final String FR = "FR-06";

    private ServiceFixture f;
    private Pitch eagle;

    @BeforeEach
    void setUp() {
        f = new ServiceFixture();
        eagle = pitch(3, "45.00", "09:00", "22:00");
        eagle.setName("Eagle Park");
        when(f.pitches.findById(3L)).thenReturn(Optional.of(eagle));
        when(f.hours.findAll()).thenReturn(List.of(
                hours(DayOfWeek.TUESDAY, true, "08:00", "23:00"),
                hours(DayOfWeek.MONDAY, true, "10:00", "21:00"),
                hours(DayOfWeek.WEDNESDAY, false, "08:00", "23:00"),
                hours(DayOfWeek.THURSDAY, true, "22:00", "23:30")));
    }

    private static String day(DayScheduleDto d) {
        return d.day().name().substring(0, 3) + (d.open() ? " " + d.openTime() + "-" + d.closeTime() : " closed");
    }

    private PitchDetailDto details() {
        return f.pitchService.details(3L, false);
    }

    private static PricingRule forPitch(PricingRule r, Pitch p) {
        r.setPitch(p);
        return r;
    }

    // ------------------------------------------------------------------ statement coverage

    @Test
    void sc01_activePitchDetails() {
        when(f.rules.findActiveRules()).thenReturn(List.of(rule("Peak", PricingRuleType.PEAK_HOUR, "15", null,
                LocalTime.of(18, 0), LocalTime.of(22, 0))));
        check(FR, STATEMENT, "SC-06-01", "details: all statements for an active pitch (schedule, rules, policy)", "pitch id 3",
                "returns Eagle Park 45.00 days=4 rules=1 cancelHours=24", () -> {
                    PitchDetailDto d = details();
                    return d.name() + " " + d.hourlyPrice() + " days=" + d.weeklySchedule().size() + " rules="
                            + d.pricingRules().size() + " cancelHours=" + d.policy().cancellationDeadlineHours();
                });
    }

    @Test
    void sc02_unknownPitch() {
        check(FR, STATEMENT, "SC-06-02", "details: orElseThrow NOT_FOUND statement", "pitch id 99", "throws 404 NOT_FOUND",
                () -> f.pitchService.details(99L, false));
    }

    @Test
    void sc03_inactiveHiddenFromPublic() {
        eagle.setActive(false);
        check(FR, STATEMENT, "SC-06-03", "details: inactive pitch statement throws NOT_FOUND", "inactive pitch, includeInactive false",
                "throws 404 NOT_FOUND", this::details);
    }

    @Test
    void sc04_weeklyScheduleSorted() {
        check(FR, STATEMENT, "SC-06-04", "details: schedule mapping statements, sorted Monday first", "4 working-hours rows",
                "returns MON 10:00-21:00, TUE 09:00-22:00, WED closed, THU closed",
                () -> details().weeklySchedule().stream().map(Fr06PitchDetailsWhiteBoxTest::day).collect(Collectors.joining(", ")));
    }

    // ------------------------------------------------------------------ branch coverage

    @Test
    void bc01_inactiveVisibleToAdmin() {
        eagle.setActive(false);
        check(FR, BRANCH, "BC-06-01", "details: !active && !includeInactive -> FALSE (admin view)", "inactive pitch, includeInactive true",
                "returns active=false", () -> "active=" + f.pitchService.details(3L, true).active());
    }

    @Test
    void bc02_pitchOpensLaterClosesEarlier() {
        check(FR, BRANCH, "BC-06-02", "schedule: pitch open after facility open -> pitch time; pitch close before facility close -> pitch time",
                "Tuesday facility 08:00-23:00, pitch 09:00-22:00", "returns TUE 09:00-22:00", () -> day(details().weeklySchedule().get(1)));
    }

    @Test
    void bc03_facilityNarrowerThanPitch() {
        check(FR, BRANCH, "BC-06-03", "schedule: facility open later / closes earlier -> facility times",
                "Monday facility 10:00-21:00, pitch 09:00-22:00", "returns MON 10:00-21:00", () -> day(details().weeklySchedule().get(0)));
    }

    @Test
    void bc04_facilityClosedDay() {
        check(FR, BRANCH, "BC-06-04", "schedule: w.isOpen() -> FALSE", "Wednesday closed", "returns WED closed",
                () -> day(details().weeklySchedule().get(2)));
    }

    @Test
    void bc05_noOverlapBetweenWindows() {
        check(FR, BRANCH, "BC-06-05", "schedule: close.isAfter(open) -> FALSE (windows do not overlap)",
                "Thursday facility 22:00-23:30, pitch closes 22:00", "returns THU closed", () -> day(details().weeklySchedule().get(3)));
    }

    @Test
    void bc06_rulesFilteredForPitch() {
        Pitch other = pitch(9, "30.00", "08:00", "23:00");
        PricingRule global = rule("Weekend", PricingRuleType.WEEKEND, "20", java.util.EnumSet.of(DayOfWeek.FRIDAY), null, null);
        PricingRule own = forPitch(rule("Eagle promo", PricingRuleType.PROMOTION, "-10", null, null, null), eagle);
        PricingRule foreign = forPitch(rule("Other promo", PricingRuleType.PROMOTION, "-10", null, null, null), other);
        PricingRule expired = rule("Old promo", PricingRuleType.PROMOTION, "-5", null, null, null);
        expired.setValidTo(NOW.toLocalDate().minusDays(1));
        PricingRule endsToday = rule("Last day", PricingRuleType.PROMOTION, "-5", null, null, null);
        endsToday.setValidTo(NOW.toLocalDate());
        when(f.rules.findActiveRules()).thenReturn(List.of(global, own, foreign, expired, endsToday));
        check(FR, BRANCH, "BC-06-06", "rulesForPitch: pitch null TRUE / same pitch TRUE / other pitch FALSE; validTo null / today kept, yesterday dropped",
                "5 active rules", "returns Weekend (All pitches), Eagle promo (Eagle Park), Last day (All pitches)",
                () -> f.pricing.rulesForPitch(3L).stream().map(r -> r.name() + " (" + r.pitchName() + ")")
                        .collect(Collectors.joining(", ")));
    }
}
