package com.fpms.service;

import com.fpms.domain.Booking;
import com.fpms.domain.BookingStatus;
import com.fpms.domain.PaymentStatus;
import com.fpms.domain.Pitch;
import com.fpms.domain.Role;
import com.fpms.domain.User;
import com.fpms.dto.ReportDtos.Granularity;
import com.fpms.dto.ReportDtos.ReportDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.fpms.support.Evidence.Kind.BRANCH;
import static com.fpms.support.Evidence.Kind.STATEMENT;
import static com.fpms.support.WhiteBox.NOW;
import static com.fpms.support.WhiteBox.booking;
import static com.fpms.support.WhiteBox.check;
import static com.fpms.support.WhiteBox.payment;
import static com.fpms.support.WhiteBox.pitch;
import static com.fpms.support.WhiteBox.user;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** FR-20 Reports - white-box tests of ReportService (range validation, aggregation, CSV export). */
class Fr20ReportsWhiteBoxTest {

    private static final String FR = "FR-20";
    private static final LocalDate FROM = LocalDate.of(2026, 11, 2);
    private static final LocalDate TO = LocalDate.of(2026, 11, 8);

    private ServiceFixture f;
    private Pitch falcon;
    private Pitch royal;
    private User ahmad;
    private User lina;
    private List<Booking> week;

    @BeforeEach
    void setUp() {
        f = new ServiceFixture();
        falcon = pitch(1, "25.00", "08:00", "23:00");
        falcon.setName("Falcon Arena");
        royal = pitch(2, "120.00", "08:00", "23:00");
        royal.setName("Royal Stadium");
        ahmad = user(4, Role.CUSTOMER);
        ahmad.setFullName("Ahmad Nasser");
        lina = user(5, Role.CUSTOMER);
        lina.setFullName("Lina Mansour");
        Booking b1 = booking(1, ahmad, falcon, FROM.atTime(18, 0), 60, BookingStatus.COMPLETED);
        payment(1, b1, PaymentStatus.PAID);
        Booking b2 = booking(2, ahmad, falcon, FROM.plusDays(1).atTime(18, 0), 90, BookingStatus.CANCELLED);
        payment(2, b2, PaymentStatus.REFUNDED);
        Booking b3 = booking(3, lina, royal, FROM.plusDays(2).atTime(10, 0), 120, BookingStatus.REJECTED);
        Booking b4 = booking(4, lina, falcon, FROM.plusDays(2).atTime(20, 0), 60, BookingStatus.CONFIRMED);
        payment(4, b4, PaymentStatus.UNPAID);
        week = List.of(b1, b2, b3, b4);
        when(f.pitches.findAllByOrderByNameAsc()).thenReturn(List.of(falcon, royal));
    }

    private ReportDto build(List<Booking> bookings, Map<Long, Double> hours, Granularity g) {
        return ReportService.build(FROM, TO, g, bookings, List.of(falcon, royal), hours, 3, "JOD");
    }

    private static String validate(LocalDate from, LocalDate to) {
        ReportService.validateRange(from, to);
        return "valid";
    }

    // ------------------------------------------------------------------ statement coverage

    @Test
    void sc01_buildTotals() {
        check(FR, STATEMENT, "SC-20-01", "build: every aggregation statement (totals, revenue, hours, customers)",
                "4 bookings: completed+paid, cancelled, rejected, confirmed+unpaid",
                "returns total=4 effective=2 completed=1 cancelled=1 rejected=1 rate=25.0 revenue=50.00 hours=2.0 new=3 active=2",
                () -> {
                    var t = build(week, Map.of(1L, 105.0, 2L, 105.0), Granularity.DAILY).totals();
                    return "total=" + t.totalBookings() + " effective=" + t.effectiveBookings() + " completed=" + t.completed()
                            + " cancelled=" + t.cancelled() + " rejected=" + t.rejected() + " rate=" + t.cancellationRatePercent()
                            + " revenue=" + t.revenue() + " hours=" + t.bookedHours() + " new=" + t.newCustomers()
                            + " active=" + t.activeCustomers();
                });
    }

    @Test
    void sc02_buildTables() {
        check(FR, STATEMENT, "SC-20-02", "build: trend, top pitches, utilisation and customer tables",
                "same 4 bookings, 105 h available per pitch",
                "returns trend=7 top=Falcon Arena(2) util=Falcon Arena 1.9% customers=Ahmad Nasser,Lina Mansour", () -> {
                    ReportDto r = build(week, Map.of(1L, 105.0, 2L, 105.0), Granularity.DAILY);
                    return "trend=" + r.trend().size() + " top=" + r.topPitches().get(0).pitchName() + "("
                            + r.topPitches().get(0).bookings() + ") util=" + r.utilization().get(0).pitchName() + " "
                            + r.utilization().get(0).utilizationPercent() + "% customers=" + r.customerActivity().get(0).customerName()
                            + "," + r.customerActivity().get(1).customerName();
                });
    }

    @Test
    void sc03_generate() {
        when(f.bookings.findStartingBetween(any(), any())).thenReturn(week);
        when(f.users.countByRoleAndCreatedAtBetween(any(), any(), any())).thenReturn(1L);
        check(FR, STATEMENT, "SC-20-03", "generate: data loaded, available hours from operating windows, build called",
                "2026-11-02..2026-11-08, granularity null", "returns DAILY JOD available=105.0 new=1", () -> {
                    ReportDto r = f.reports.generate(FROM, TO, null);
                    return r.granularity() + " " + r.currency() + " available=" + r.utilization().get(0).availableHours()
                            + " new=" + r.totals().newCustomers();
                });
    }

    @Test
    void sc04_exportCsv() {
        when(f.bookings.findStartingBetween(any(), any())).thenReturn(List.of(week.get(0), week.get(2)));
        check(FR, STATEMENT, "SC-20-04", "exportCsv: header and one row per booking", "2 bookings (one with payment, one without)",
                "returns lines=3 row1=FP-261110-T0001,Falcon Arena,Ahmad Nasser,user4@example.com,2026-11-02T18:00,2026-11-02T19:00,60,COMPLETED,50.00,PAID",
                () -> {
                    String[] lines = f.reports.exportCsv(FROM, TO).split("\n");
                    return "lines=" + lines.length + " row1=" + lines[1];
                });
    }

    @Test
    void sc05_invalidRange() {
        check(FR, STATEMENT, "SC-20-05", "validateRange: missing date statement", "from null", "throws 400 VALIDATION_FAILED [from]",
                () -> validate(null, TO));
    }

    // ------------------------------------------------------------------ branch coverage

    @Test
    void bc01_toBeforeFrom() {
        check(FR, BRANCH, "BC-20-01", "validateRange: to before from -> TRUE", "11-08..11-02",
                "throws 400 VALIDATION_FAILED [to]", () -> validate(TO, FROM));
    }

    @Test
    void bc02_rangeLimits() {
        check(FR, BRANCH, "BC-20-02", "validateRange: 366 days -> FALSE, 367 days -> TRUE", "2026-01-01..2027-01-01 / ..2027-01-02",
                "returns valid|throws 400 VALIDATION_FAILED [to]", () -> validate(LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1))
                        + "|" + com.fpms.support.WhiteBox.outcome(() -> validate(LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 2))));
    }

    @Test
    void bc03_periodKeys() {
        LocalDate thu = LocalDate.of(2026, 11, 5);
        check(FR, BRANCH, "BC-20-03", "periodKey: DAILY / WEEKLY / MONTHLY switch branches", "Thursday 2026-11-05",
                "returns 2026-11-05|Week of 2026-11-02|2026-11", () -> ReportService.periodKey(thu, Granularity.DAILY) + "|"
                        + ReportService.periodKey(thu, Granularity.WEEKLY) + "|" + ReportService.periodKey(thu, Granularity.MONTHLY));
    }

    @Test
    void bc04_paidAmount() {
        Booking none = booking(9, ahmad, falcon, NOW, 60, BookingStatus.PENDING);
        check(FR, BRANCH, "BC-20-04", "paidAmount: payment null / not PAID / PAID", "no payment, UNPAID, PAID 50.00",
                "returns 0|0|50.00", () -> ReportService.paidAmount(none) + "|" + ReportService.paidAmount(week.get(3)) + "|"
                        + ReportService.paidAmount(week.get(0)));
    }

    @Test
    void bc05_utilization() {
        check(FR, BRANCH, "BC-20-05", "utilizationPercent: available <= 0 -> 0; booked > available -> capped 100",
                "(5, 0), (12, 10), (3, 12)", "returns 0.0|100.0|25.0", () -> ReportService.utilizationPercent(5, 0) + "|"
                        + ReportService.utilizationPercent(12, 10) + "|" + ReportService.utilizationPercent(3, 12));
    }

    @Test
    void bc06_percent() {
        check(FR, BRANCH, "BC-20-06", "percent: total == 0 -> 0.0; otherwise rounded to 1 dp", "(0, 0), (1, 3)",
                "returns 0.0|33.3", () -> ReportService.percent(0, 0) + "|" + ReportService.percent(1, 3));
    }

    @Test
    void bc07_csvEscaping() {
        check(FR, BRANCH, "BC-20-07", "csv: null / formula prefix / comma / quote / newline / plain",
                "null, '=SUM(A1)', 'Smith, J', 'say \"hi\"', 'a\\nb', 'Plain'",
                "returns |'=SUM(A1)|\"Smith, J\"|\"say \"\"hi\"\"\"|\"a\nb\"|Plain", () -> ReportService.csv(null) + "|"
                        + ReportService.csv("=SUM(A1)") + "|" + ReportService.csv("Smith, J") + "|" + ReportService.csv("say \"hi\"")
                        + "|" + ReportService.csv("a\nb") + "|" + ReportService.csv("Plain"));
    }

    @Test
    void bc08_emptyRange() {
        check(FR, BRANCH, "BC-20-08", "build: no bookings -> zero totals, rate 0.0, utilisation 0.0", "no bookings",
                "returns total=0 rate=0.0 util=0.0 customers=0", () -> {
                    ReportDto r = build(List.of(), Map.of(), Granularity.WEEKLY);
                    return "total=" + r.totals().totalBookings() + " rate=" + r.totals().cancellationRatePercent() + " util="
                            + r.utilization().get(0).utilizationPercent() + " customers=" + r.customerActivity().size();
                });
    }

    @Test
    void bc09_bookingOutsideRangeAndUnknownPitch() {
        Pitch dome = pitch(4, "30.00", "10:00", "23:00");
        dome.setName("Night Owl Dome");
        Booking outside = booking(10, ahmad, dome, LocalDate.of(2026, 10, 30).atTime(12, 0), 60, BookingStatus.PENDING);
        check(FR, BRANCH, "BC-20-09", "build: period key not pre-filled and pitch not in list -> computeIfAbsent creates them",
                "PENDING booking on 2026-10-30 at a pitch missing from the list", "returns trend=8 pitches=3 first=2026-10-30", () -> {
                    ReportDto r = build(List.of(outside), Map.of(), Granularity.DAILY);
                    return "trend=" + r.trend().size() + " pitches=" + r.topPitches().size() + " first=" + r.trend().get(0).period();
                });
    }

    @Test
    void bc10_customerLastBooking() {
        Booking earlier = booking(11, ahmad, falcon, FROM.plusDays(3).atTime(9, 0), 60, BookingStatus.CONFIRMED);
        Booking later = booking(12, ahmad, falcon, FROM.plusDays(5).atTime(9, 0), 60, BookingStatus.CONFIRMED);
        check(FR, BRANCH, "BC-20-10", "build: last booking updated only when a later start is seen", "bookings 11-07 then 11-05",
                "returns 2026-11-07T09:00", () -> build(List.of(later, earlier), Map.of(), Granularity.DAILY)
                        .customerActivity().get(0).lastBooking());
    }

    @Test
    void bc11_customerListTrimmed() {
        List<Booking> many = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            User u = user(100 + i, Role.CUSTOMER);
            many.add(booking(200 + i, u, falcon, FROM.atTime(8, 0).plusHours(i), 60, BookingStatus.PENDING));
        }
        check(FR, BRANCH, "BC-20-11", "build: more than 10 customers -> list trimmed to 10", "11 customers, one booking each",
                "returns 10 item(s)", () -> build(many, Map.of(), Granularity.MONTHLY).customerActivity());
    }

    @Test
    void bc12_monthlyTrend() {
        check(FR, BRANCH, "BC-20-12", "build: MONTHLY granularity groups the week into one period", "4 bookings, MONTHLY",
                "returns 2026-11 total=4 confirmed=1 completed=1 cancelled=1 rejected=1 revenue=50.00", () -> {
                    var row = build(week, Map.of(), Granularity.MONTHLY).trend().get(0);
                    return row.period() + " total=" + row.total() + " confirmed=" + row.confirmed() + " completed=" + row.completed()
                            + " cancelled=" + row.cancelled() + " rejected=" + row.rejected() + " revenue=" + row.revenue();
                });
    }
}
