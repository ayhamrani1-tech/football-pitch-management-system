package com.fpms.blackbox;

import com.fpms.domain.BookingStatus;
import com.fpms.domain.PaymentStatus;
import com.fpms.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static com.fpms.support.Evidence.Kind.BVA;
import static com.fpms.support.Evidence.Kind.EP;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@DisplayName("FR-20 Reports - black-box (EP & 2-BVA)")
class Fr20ReportsBlackBoxTest extends ApiTestSupport {

    private static final String FR = "FR-20";

    /** Two completed+paid (50.00 each), one cancelled, one confirmed unpaid in the first week of November. */
    private void data() {
        insertBooking(CUSTOMER, "Falcon Arena", LocalDateTime.of(2026, 11, 2, 18, 0), 60, BookingStatus.COMPLETED, PaymentStatus.PAID);
        insertBooking(CUSTOMER2, "Royal Stadium", LocalDateTime.of(2026, 11, 3, 18, 0), 120, BookingStatus.COMPLETED, PaymentStatus.PAID);
        insertBooking(CUSTOMER, "Falcon Arena", LocalDateTime.of(2026, 11, 4, 18, 0), 60, BookingStatus.CANCELLED, PaymentStatus.UNPAID);
        insertBooking(CUSTOMER2, "Eagle Park", LocalDateTime.of(2026, 11, 5, 18, 0), 60, BookingStatus.CONFIRMED, PaymentStatus.UNPAID);
    }

    private Res report(String query) {
        return super.get("/api/admin/reports?" + query, admin());
    }

    @Test
    void ep01_daily() {
        data();
        Res r = report("from=2026-11-01&to=2026-11-07&granularity=DAILY");
        var t = r.body().path("totals");
        bb(FR, EP, "EP-20-01", "Valid class: daily report for a week with data", "from=2026-11-01, to=2026-11-07, DAILY",
                "HTTP 200 - 4 bookings, 1 cancelled, revenue 100.00, 7 daily rows", r, 200, null,
                t.path("totalBookings").asInt() == 4 && t.path("cancelled").asInt() == 1
                        && new BigDecimal(t.path("revenue").asText()).compareTo(new BigDecimal("100.00")) == 0
                        && r.body().path("trend").size() == 7);
    }

    @Test
    void ep02_weekly() {
        data();
        Res r = report("from=2026-11-01&to=2026-11-14&granularity=WEEKLY");
        bb(FR, EP, "EP-20-02", "Valid class: weekly grouping", "from=2026-11-01, to=2026-11-14, WEEKLY",
                "HTTP 200 - 3 weekly rows starting 'Week of'", r, 200, null,
                r.body().path("trend").size() == 3 && r.body().path("trend").get(0).path("period").asText().startsWith("Week of"));
    }

    @Test
    void ep03_monthly() {
        data();
        Res r = report("from=2026-10-01&to=2026-11-30&granularity=MONTHLY");
        bb(FR, EP, "EP-20-03", "Valid class: monthly grouping", "from=2026-10-01, to=2026-11-30, MONTHLY",
                "HTTP 200 - 2 rows (2026-10, 2026-11)", r, 200, null,
                r.body().path("trend").size() == 2 && r.body().path("trend").get(1).path("period").asText().equals("2026-11"));
    }

    @Test
    void ep04_reversedRange() {
        bb(FR, EP, "EP-20-04", "Invalid class: end date before start date", "from=2026-11-07, to=2026-11-01",
                "HTTP 400 - VALIDATION_FAILED (to)", report("from=2026-11-07&to=2026-11-01"), 400, "VALIDATION_FAILED");
    }

    @Test
    void ep05_missingDates() {
        bb(FR, EP, "EP-20-05", "Invalid class: required dates missing", "no from/to",
                "HTTP 400 - MALFORMED_REQUEST", report(""), 400, "MALFORMED_REQUEST");
    }

    @Test
    void ep06_noPermission() {
        bb(FR, EP, "EP-20-06", "Invalid class: employee without VIEW_REPORTS", "staff@fpms.local",
                "HTTP 403 - FORBIDDEN", super.get("/api/admin/reports?from=2026-11-01&to=2026-11-07", login(STAFF, STAFF_PW)), 403, "FORBIDDEN");
    }

    @Test
    void ep07_csvExport() throws Exception {
        data();
        MvcResult m = mvc.perform(MockMvcRequestBuilders.get("/api/admin/reports/export.csv?from=2026-11-01&to=2026-11-07")
                .header("Authorization", "Bearer " + admin())).andReturn();
        String csv = m.getResponse().getContentAsString(StandardCharsets.UTF_8);
        long lines = csv.lines().count();
        Res r = new Res(m.getResponse().getStatus(), null,
                m.getResponse().getContentType() + ", " + lines + " lines (header + " + (lines - 1) + " bookings)");
        bb(FR, EP, "EP-20-07", "Valid class: CSV export", "GET /api/admin/reports/export.csv for 2026-11-01..07",
                "HTTP 200 - text/csv with header + 4 rows", r, 200, null,
                m.getResponse().getContentType().startsWith("text/csv") && lines == 5);
    }

    @Test
    void ep08_utilizationAndTopPitch() {
        data();
        Res r = report("from=2026-11-01&to=2026-11-07");
        var top = r.body().path("topPitches").get(0);
        bb(FR, EP, "EP-20-08", "Valid class: most booked pitch and utilisation", "from=2026-11-01, to=2026-11-07",
                "HTTP 200 - utilisation for 6 pitches; top pitch has the most occupying bookings", r, 200, null,
                r.body().path("utilization").size() == 6 && top.path("bookings").asInt() >= 1);
    }

    @Test
    void bva01_366Days() {
        bb(FR, BVA, "BVA-20-01", "Range = 366 days (max)", "from=2026-01-01, to=2027-01-01",
                "HTTP 200 - report", report("from=2026-01-01&to=2027-01-01&granularity=MONTHLY"), 200, null);
    }

    @Test
    void bva02_367Days() {
        bb(FR, BVA, "BVA-20-02", "Range = 367 days (max + 1)", "from=2026-01-01, to=2027-01-02",
                "HTTP 400 - VALIDATION_FAILED (to)", report("from=2026-01-01&to=2027-01-02&granularity=MONTHLY"), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva03_oneDay() {
        data();
        Res r = report("from=2026-11-02&to=2026-11-02");
        bb(FR, BVA, "BVA-20-03", "Range = 1 day (min, from = to)", "from=2026-11-02, to=2026-11-02",
                "HTTP 200 - 1 booking, 1 daily row", r, 200, null,
                r.body().path("totals").path("totalBookings").asInt() == 1 && r.body().path("trend").size() == 1);
    }

    @Test
    void bva04_emptyRange() {
        Res r = report("from=2026-10-01&to=2026-10-01");
        bb(FR, BVA, "BVA-20-04", "Range with 0 bookings (minimum data)", "from=2026-10-01, to=2026-10-01",
                "HTTP 200 - totals 0, cancellation rate 0.0", r, 200, null,
                r.body().path("totals").path("totalBookings").asInt() == 0
                        && r.body().path("totals").path("cancellationRatePercent").asDouble() == 0.0);
    }
}
