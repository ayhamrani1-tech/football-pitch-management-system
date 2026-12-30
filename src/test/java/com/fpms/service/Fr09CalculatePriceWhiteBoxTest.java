package com.fpms.service;

import com.fpms.domain.BookingStatus;
import com.fpms.domain.Pitch;
import com.fpms.domain.PricingRule;
import com.fpms.domain.PricingRuleType;
import com.fpms.domain.Role;
import com.fpms.dto.AdminDtos.PricingRuleRequest;
import com.fpms.dto.BookingDtos.PriceQuoteDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.fpms.support.Evidence.Kind.BRANCH;
import static com.fpms.support.Evidence.Kind.STATEMENT;
import static com.fpms.support.WhiteBox.NOW;
import static com.fpms.support.WhiteBox.booking;
import static com.fpms.support.WhiteBox.check;
import static com.fpms.support.WhiteBox.pitch;
import static com.fpms.support.WhiteBox.principal;
import static com.fpms.support.WhiteBox.rule;
import static com.fpms.support.WhiteBox.user;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** FR-09 Calculate price - white-box tests of PricingService (calculation, rule matching, rule management) and quotes. */
class Fr09CalculatePriceWhiteBoxTest {

    private static final String FR = "FR-09";
    private static final LocalDate TUESDAY = NOW.toLocalDate().plusDays(1);
    private static final LocalDate SATURDAY = NOW.toLocalDate().plusDays(5);

    private ServiceFixture f;
    private Pitch falcon;
    private PricingRule weekend;
    private PricingRule peak;

    @BeforeEach
    void setUp() {
        f = new ServiceFixture();
        falcon = pitch(1, "25.00", "08:00", "23:00");
        when(f.pitches.findById(1L)).thenReturn(Optional.of(falcon));
        weekend = rule("Weekend", PricingRuleType.WEEKEND, "20", EnumSet.of(DayOfWeek.FRIDAY, DayOfWeek.SATURDAY), null, null);
        peak = rule("Peak", PricingRuleType.PEAK_HOUR, "15", null, LocalTime.of(18, 0), LocalTime.of(22, 0));
    }

    private String price(LocalDateTime start, int minutes, PricingRule... rules) {
        PricingService.PriceBreakdown b = f.pricing.calculate(falcon, start, minutes, List.of(rules));
        return b.totalPrice() + " " + b.appliedRules();
    }

    private static PricingRuleRequest ruleReq(String name, PricingRuleType type, Set<DayOfWeek> days, String start, String end,
                                              LocalDate from, LocalDate to, String percent, Long pitchId, Boolean active) {
        return new PricingRuleRequest(name, type, pitchId, days, start == null ? null : LocalTime.parse(start),
                end == null ? null : LocalTime.parse(end), from, to, percent == null ? null : new BigDecimal(percent), active);
    }

    private static PricingRuleRequest promo(String percent) {
        return ruleReq("Promo", PricingRuleType.PROMOTION, null, null, null, null, null, percent, null, null);
    }

    // ------------------------------------------------------------------ statement coverage

    @Test
    void sc01_baseRate() {
        check(FR, STATEMENT, "SC-09-01", "calculate: segment loop without applicable rules", "Tuesday 14:00, 60 min, rules: weekend, peak",
                "returns 25.00 []", () -> price(TUESDAY.atTime(14, 0), 60, weekend, peak));
    }

    @Test
    void sc02_combinedRules() {
        check(FR, STATEMENT, "SC-09-02", "calculate: rule percentages summed and rule names collected",
                "Saturday 19:00, 60 min (weekend +20%, peak +15%)", "returns 33.75 [Weekend, Peak]",
                () -> price(SATURDAY.atTime(19, 0), 60, weekend, peak));
    }

    @Test
    void sc03_invalidDuration() {
        check(FR, STATEMENT, "SC-09-03", "calculate: duration <= 0 statement", "0 min", "throws 400 INVALID_DURATION",
                () -> price(TUESDAY.atTime(14, 0), 0));
    }

    @Test
    void sc04_quoteAvailable() {
        when(f.rules.findActiveRules()).thenReturn(List.of(peak));
        check(FR, STATEMENT, "SC-09-04", "BookingService.quote: all statements, slot free", "pitch 1, Tuesday 21:30, 60 min",
                "returns 26.88 base=25.00 adj=1.88 available=true JOD", () -> {
                    PriceQuoteDto q = f.bookingService.quote(1L, TUESDAY, LocalTime.of(21, 30), 60);
                    return q.totalPrice() + " base=" + q.baseAmount() + " adj=" + q.adjustmentAmount() + " available="
                            + q.available() + " " + q.currency();
                });
    }

    @Test
    void sc05_quoteUnavailable() {
        when(f.bookings.findOverlapping(eq(1L), eq(TUESDAY.atTime(14, 0)), any(), any())).thenReturn(List.of(
                booking(3, user(5, Role.CUSTOMER), falcon, TUESDAY.atTime(14, 0), 60, BookingStatus.CONFIRMED)));
        check(FR, STATEMENT, "SC-09-05", "BookingService.quote: conflict caught, available=false with message",
                "Tuesday 14:00, 60 min, slot booked", "returns available=false 25.00", () -> {
                    PriceQuoteDto q = f.bookingService.quote(1L, TUESDAY, LocalTime.of(14, 0), 60);
                    return "available=" + q.available() + " " + q.totalPrice();
                });
    }

    @Test
    void sc06_createRule() {
        check(FR, STATEMENT, "SC-09-06", "createRule/apply: rule saved with normalised values", "' Promo ', PROMOTION, -10.005 %",
                "returns Promo -10.01 active=true All pitches", () -> {
                    var d = f.pricing.createRule(ruleReq(" Promo ", PricingRuleType.PROMOTION, null, null, null, null, null,
                            "-10.005", null, null), principal(Role.ADMIN));
                    verify(f.rules).save(any());
                    return d.name() + " " + d.percentChange() + " active=" + d.active() + " " + d.pitchName();
                });
    }

    @Test
    void sc07_updateAndDeleteRule() {
        PricingRule stored = rule("Old", PricingRuleType.PROMOTION, "5", null, null, null);
        when(f.rules.findById(7L)).thenReturn(Optional.of(stored));
        check(FR, STATEMENT, "SC-09-07", "updateRule + deleteRule statements", "rule 7 -> 'Promo' -10 %, inactive; then delete",
                "returns Promo active=false deleted", () -> {
                    var d = f.pricing.updateRule(7L, ruleReq("Promo", PricingRuleType.PROMOTION, null, null, null, null, null,
                            "-10", 1L, false), principal(Role.ADMIN));
                    f.pricing.deleteRule(7L, principal(Role.ADMIN));
                    verify(f.rules).delete(stored);
                    return d.name() + " active=" + d.active() + " deleted";
                });
    }

    @Test
    void sc08_listRules() {
        when(f.rules.findAllWithPitch()).thenReturn(List.of(weekend, peak));
        check(FR, STATEMENT, "SC-09-08", "listRules: mapping statement", "2 stored rules", "returns 2 item(s)",
                () -> f.pricing.listRules());
    }

    // ------------------------------------------------------------------ branch coverage

    @Test
    void bc01_inactiveRule() {
        weekend.setActive(false);
        check(FR, BRANCH, "BC-09-01", "ruleApplies: !active -> TRUE", "inactive weekend rule, Saturday", "returns false",
                () -> PricingService.ruleApplies(weekend, 1L, SATURDAY.atTime(14, 0)));
    }

    @Test
    void bc02_otherPitchRule() {
        weekend.setPitch(pitch(2, "120.00", "08:00", "23:00"));
        check(FR, BRANCH, "BC-09-02", "ruleApplies: rule pitch != booking pitch -> TRUE", "rule for pitch 2, booking pitch 1",
                "returns false", () -> PricingService.ruleApplies(weekend, 1L, SATURDAY.atTime(14, 0)));
    }

    @Test
    void bc03_samePitchRule() {
        weekend.setPitch(falcon);
        check(FR, BRANCH, "BC-09-03", "ruleApplies: rule pitch == booking pitch -> FALSE (continue)", "rule for pitch 1, Saturday",
                "returns true", () -> PricingService.ruleApplies(weekend, 1L, SATURDAY.atTime(14, 0)));
    }

    @Test
    void bc04_dayNotInRule() {
        check(FR, BRANCH, "BC-09-04", "ruleApplies: days non-empty and day not contained -> TRUE", "weekend rule, Tuesday",
                "returns false", () -> PricingService.ruleApplies(weekend, 1L, TUESDAY.atTime(14, 0)));
    }

    @Test
    void bc05_beforeValidFrom() {
        weekend.setValidFrom(SATURDAY.plusDays(1));
        check(FR, BRANCH, "BC-09-05", "ruleApplies: date before validFrom -> TRUE", "validFrom 2026-11-15, Saturday 11-14",
                "returns false", () -> PricingService.ruleApplies(weekend, 1L, SATURDAY.atTime(14, 0)));
    }

    @Test
    void bc06_afterValidTo() {
        weekend.setValidTo(SATURDAY.minusDays(1));
        check(FR, BRANCH, "BC-09-06", "ruleApplies: date after validTo -> TRUE", "validTo 2026-11-13, Saturday 11-14",
                "returns false", () -> PricingService.ruleApplies(weekend, 1L, SATURDAY.atTime(14, 0)));
    }

    @Test
    void bc07_withinValidity() {
        weekend.setValidFrom(SATURDAY);
        weekend.setValidTo(SATURDAY);
        check(FR, BRANCH, "BC-09-07", "ruleApplies: validFrom/validTo set and date inside (both FALSE)", "validity 11-14..11-14",
                "returns true", () -> PricingService.ruleApplies(weekend, 1L, SATURDAY.atTime(14, 0)));
    }

    @Test
    void bc08_beforeWindowStart() {
        check(FR, BRANCH, "BC-09-08", "ruleApplies: time before window start", "peak 18-22, 17:30", "returns false",
                () -> PricingService.ruleApplies(peak, 1L, TUESDAY.atTime(17, 30)));
    }

    @Test
    void bc09_atWindowEnd() {
        check(FR, BRANCH, "BC-09-09", "ruleApplies: time == window end (exclusive)", "peak 18-22, 22:00", "returns false",
                () -> PricingService.ruleApplies(peak, 1L, TUESDAY.atTime(22, 0)));
    }

    @Test
    void bc10_atWindowStart() {
        check(FR, BRANCH, "BC-09-10", "ruleApplies: time == window start (inclusive)", "peak 18-22, 18:00", "returns true",
                () -> PricingService.ruleApplies(peak, 1L, TUESDAY.atTime(18, 0)));
    }

    @Test
    void bc11_halfWindowIgnored() {
        peak.setEndTime(null);
        check(FR, BRANCH, "BC-09-11", "ruleApplies: start set but end null -> window ignored", "start 18:00, end null, 09:00",
                "returns true", () -> PricingService.ruleApplies(peak, 1L, TUESDAY.atTime(9, 0)));
    }

    @Test
    void bc12_negativeFactorClamped() {
        PricingRule huge = rule("Free", PricingRuleType.PROMOTION, "-150", null, null, null);
        check(FR, BRANCH, "BC-09-12", "calculate: factor < 0 -> clamped to 0", "rule -150 %", "returns 0.00 [Free]",
                () -> price(TUESDAY.atTime(14, 0), 60, huge));
    }

    @Test
    void bc13_partialSegment() {
        check(FR, BRANCH, "BC-09-13", "calculate: last segment shorter than 30 min (min(30, remaining))", "45 min at 25.00/h",
                "returns 18.75 []", () -> price(TUESDAY.atTime(14, 0), 45));
    }

    @Test
    void bc14_ruleStartsMidBooking() {
        check(FR, BRANCH, "BC-09-14", "calculate: rule applies to some segments only", "Tuesday 17:30, 60 min, peak from 18:00",
                "returns 26.88 [Peak]", () -> price(TUESDAY.atTime(17, 30), 60, peak));
    }

    @Test
    void bc15_validateNullRule() {
        check(FR, BRANCH, "BC-09-15", "validateRule: req == null -> TRUE", "null", "returns errors [request]",
                () -> PricingService.validateRule(null));
    }

    @Test
    void bc16_validateMissingFields() {
        check(FR, BRANCH, "BC-09-16", "validateRule: name too short, type null, percent null", "name 'ab', type null, percent null",
                "returns errors [name, percentChange, type]",
                () -> PricingService.validateRule(ruleReq("ab", null, null, null, null, null, null, null, null, null)));
    }

    @Test
    void bc17_percentBelowMin() {
        check(FR, BRANCH, "BC-09-17", "validateRule: percent < -90 -> TRUE", "-91", "returns errors [percentChange]",
                () -> PricingService.validateRule(promo("-91")));
    }

    @Test
    void bc18_percentAboveMax() {
        check(FR, BRANCH, "BC-09-18", "validateRule: percent > 200 -> TRUE", "201", "returns errors [percentChange]",
                () -> PricingService.validateRule(promo("201")));
    }

    @Test
    void bc19_percentBounds() {
        check(FR, BRANCH, "BC-09-19", "validateRule: percent == -90 / 200 -> both range checks FALSE", "-90 and 200",
                "returns no errors|no errors", () -> com.fpms.support.WhiteBox.render(PricingService.validateRule(promo("-90")))
                        + "|" + com.fpms.support.WhiteBox.render(PricingService.validateRule(promo("200"))));
    }

    @Test
    void bc20_onlyStartTime() {
        check(FR, BRANCH, "BC-09-20", "validateRule: (start == null) != (end == null) -> TRUE", "start 18:00, end null",
                "returns errors [startTime]", () -> PricingService.validateRule(ruleReq("Promo", PricingRuleType.PROMOTION,
                        null, "18:00", null, null, null, "10", null, null)));
    }

    @Test
    void bc21_endNotAfterStart() {
        check(FR, BRANCH, "BC-09-21", "validateRule: end not after start -> TRUE", "18:00-18:00",
                "returns errors [endTime]", () -> PricingService.validateRule(ruleReq("Promo", PricingRuleType.PROMOTION,
                        null, "18:00", "18:00", null, null, "10", null, null)));
    }

    @Test
    void bc22_validToBeforeValidFrom() {
        check(FR, BRANCH, "BC-09-22", "validateRule: validTo before validFrom -> TRUE", "from 2026-12-01 to 2026-11-30",
                "returns errors [validTo]", () -> PricingService.validateRule(ruleReq("Promo", PricingRuleType.PROMOTION,
                        null, null, null, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 11, 30), "10", null, null)));
    }

    @Test
    void bc23_peakWithoutWindow() {
        check(FR, BRANCH, "BC-09-23", "validateRule: PEAK_HOUR && start == null -> TRUE", "PEAK_HOUR, no times",
                "returns errors [startTime]", () -> PricingService.validateRule(ruleReq("Peak", PricingRuleType.PEAK_HOUR,
                        null, null, null, null, null, "10", null, null)));
    }

    @Test
    void bc24_weekendWithoutDays() {
        check(FR, BRANCH, "BC-09-24", "validateRule: WEEKEND && days empty -> TRUE", "WEEKEND, days {}",
                "returns errors [days]", () -> PricingService.validateRule(ruleReq("Weekend", PricingRuleType.WEEKEND,
                        Set.of(), null, null, null, null, "10", null, null)));
    }

    @Test
    void bc25_completeValidRule() {
        check(FR, BRANCH, "BC-09-25", "validateRule: every optional field valid (all decisions FALSE)",
                "PEAK_HOUR 18-22, Fri+Sat, 2026-11-01..2026-12-31, +15 %", "returns no errors",
                () -> PricingService.validateRule(ruleReq("Peak", PricingRuleType.PEAK_HOUR, EnumSet.of(DayOfWeek.FRIDAY),
                        "18:00", "22:00", LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 31), "15", null, true)));
    }

    @Test
    void bc26_ruleForUnknownPitch() {
        check(FR, BRANCH, "BC-09-26", "apply: pitchId != null and pitch missing -> NOT_FOUND", "pitchId 42",
                "throws 404 NOT_FOUND", () -> f.pricing.createRule(ruleReq("Promo", PricingRuleType.PROMOTION, null, null, null,
                        null, null, "10", 42L, null), principal(Role.ADMIN)));
    }

    @Test
    void bc27_invalidRuleRejected() {
        check(FR, BRANCH, "BC-09-27", "apply: errors not empty -> VALIDATION_FAILED", "percent 500",
                "throws 400 VALIDATION_FAILED [percentChange]", () -> f.pricing.createRule(promo("500"), principal(Role.ADMIN)));
    }

    @Test
    void bc28_updateUnknownRule() {
        check(FR, BRANCH, "BC-09-28", "updateRule / deleteRule: rule not found", "rule 99", "throws 404 NOT_FOUND",
                () -> f.pricing.updateRule(99L, promo("10"), principal(Role.ADMIN)));
    }

    @Test
    void bc29_hourlyRateAt() {
        check(FR, BRANCH, "BC-09-29", "hourlyRateAt: weekend and peak rates both apply", "Friday 19:00",
                "returns 33.75", () -> f.pricing.hourlyRateAt(falcon, NOW.toLocalDate().plusDays(4).atTime(19, 0), List.of(weekend, peak)));
    }

    @Test
    void sc09_slotRateChangesExactlyAtPeakStart() {
        var date = NOW.toLocalDate().plusDays(1);
        check(FR, STATEMENT, "SC-09-09", "hourlyRateAt: apply only the rules at the slot start",
                "Tuesday 17:30 and 18:00 with peak starting at 18:00", "returns 25.00 then 28.75",
                () -> f.pricing.hourlyRateAt(falcon, date.atTime(17, 30), List.of(peak)) + " then "
                        + f.pricing.hourlyRateAt(falcon, date.atTime(18, 0), List.of(peak)));
    }
}
