package com.fpms.blackbox;

import com.fpms.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.StreamSupport;

import static com.fpms.support.Evidence.Kind.BVA;
import static com.fpms.support.Evidence.Kind.EP;

@DisplayName("FR-17 Working hours and schedules - black-box (EP & 2-BVA)")
class Fr17WorkingHoursBlackBoxTest extends ApiTestSupport {

    private static final String FR = "FR-17";

    private static Map<String, Object> day(String day, boolean open, String from, String to) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("day", day);
        m.put("open", open);
        m.put("openTime", from);
        m.put("closeTime", to);
        return m;
    }

    private Res update(List<Map<String, Object>> days) {
        return put("/api/admin/working-hours", admin(), days);
    }

    @Test
    void ep01_list() {
        Res r = get("/api/admin/working-hours", admin());
        bb(FR, EP, "EP-17-01", "Valid class: view working hours", "GET /api/admin/working-hours",
                "HTTP 200 - 7 days", r, 200, null, r.body().size() == 7);
    }

    @Test
    void ep02_closeDay() {
        Res r = update(List.of(day("SUNDAY", false, "08:00", "23:00")));
        Res slots = get("/api/pitches/" + pitchId("Falcon Arena") + "/availability?date=2026-11-15", null);
        bb(FR, EP, "EP-17-02", "Valid class: close the facility on Sundays", "SUNDAY open=false",
                "HTTP 200 - Sunday closed; availability for 2026-11-15 shows open=false", r, 200, null,
                !slots.body().path("open").asBoolean());
    }

    @Test
    void ep03_closeBeforeOpen() {
        bb(FR, EP, "EP-17-03", "Invalid class: closing time before opening time", "MONDAY 20:00-08:00",
                "HTTP 400 - VALIDATION_FAILED (MONDAY)", update(List.of(day("MONDAY", true, "20:00", "08:00"))), 400, "VALIDATION_FAILED");
    }

    @Test
    void ep04_misaligned() {
        bb(FR, EP, "EP-17-04", "Invalid class: time not on the hour or half hour", "MONDAY 08:15-22:00",
                "HTTP 400 - VALIDATION_FAILED (MONDAY)", update(List.of(day("MONDAY", true, "08:15", "22:00"))), 400, "VALIDATION_FAILED");
    }

    @Test
    void ep05_duplicateDay() {
        bb(FR, EP, "EP-17-05", "Invalid class: same day listed twice", "MONDAY twice",
                "HTTP 400 - VALIDATION_FAILED (MONDAY)", update(List.of(day("MONDAY", true, "08:00", "22:00"),
                        day("MONDAY", true, "09:00", "22:00"))), 400, "VALIDATION_FAILED");
    }

    @Test
    void ep06_weeklySchedule() {
        bookAsCustomer("Falcon Arena", "2026-11-12", "18:00", 60);
        Res r = get("/api/admin/schedule?from=2026-11-09&to=2026-11-15", admin());
        long bookings = StreamSupport.stream(r.body().spliterator(), false).filter(e -> "BOOKING".equals(e.path("kind").asText())).count();
        long blocks = StreamSupport.stream(r.body().spliterator(), false).filter(e -> "BLOCK".equals(e.path("kind").asText())).count();
        bb(FR, EP, "EP-17-06", "Valid class: weekly calendar", "from=2026-11-09, to=2026-11-15",
                "HTTP 200 - 1 booking event and 1 maintenance event", r, 200, null, bookings == 1 && blocks == 1);
    }

    @Test
    void ep07_rangeReversed() {
        bb(FR, EP, "EP-17-07", "Invalid class: end date before start date", "from=2026-11-15, to=2026-11-09",
                "HTTP 400 - VALIDATION_FAILED (to)", get("/api/admin/schedule?from=2026-11-15&to=2026-11-09", admin()), 400, "VALIDATION_FAILED");
    }

    @Test
    void ep08_noManagePermission() {
        bb(FR, EP, "EP-17-08", "Invalid class: employee without MANAGE_SCHEDULE", "reception@fpms.local updates hours",
                "HTTP 403 - FORBIDDEN", put("/api/admin/working-hours", login(RECEPTION, RECEPTION_PW),
                        List.of(day("MONDAY", true, "08:00", "22:00"))), 403, "FORBIDDEN");
    }

    @Test
    void ep09_bookingRespectsNewHours() {
        update(List.of(day("TUESDAY", true, "12:00", "20:00")));
        bb(FR, EP, "EP-17-09", "Valid class: bookings follow the updated hours", "TUESDAY 12:00-20:00; book 2026-11-10 10:00",
                "HTTP 422 - OUTSIDE_OPERATING_HOURS", book(customer(), "Falcon Arena", "2026-11-10", "10:00", 60), 422, "OUTSIDE_OPERATING_HOURS");
    }

    @Test
    void ep10_monthlySchedule() {
        Res r = get("/api/admin/schedule?from=2026-11-01&to=2026-11-30&pitchId=" + pitchId("Eagle Park"), admin());
        bb(FR, EP, "EP-17-10", "Valid class: monthly calendar filtered by pitch", "from=2026-11-01, to=2026-11-30, pitch=Eagle Park",
                "HTTP 200 - 1 event (maintenance)", r, 200, null, r.body().size() == 1);
    }

    @Test
    void ep11_nullWorkingHoursEntry() {
        Res result = update(Collections.singletonList(null));
        bb(FR, EP, "EP-17-11", "Invalid class: weekday entry is null", "[null]",
                "HTTP 400 - VALIDATION_FAILED (day)", result, 400, "VALIDATION_FAILED",
                result.body() != null && result.body().path("fieldErrors").has("day"));
    }

    @Test
    void bva01_open30() {
        bb(FR, BVA, "BVA-17-01", "Open period = 30 min (min 60 - 30)", "MONDAY 08:00-08:30",
                "HTTP 400 - VALIDATION_FAILED", update(List.of(day("MONDAY", true, "08:00", "08:30"))), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva02_open60() {
        bb(FR, BVA, "BVA-17-02", "Open period = 60 min (min)", "MONDAY 08:00-09:00",
                "HTTP 200 - saved", update(List.of(day("MONDAY", true, "08:00", "09:00"))), 200, null);
    }

    @Test
    void bva03_range62() {
        bb(FR, BVA, "BVA-17-03", "Schedule range = 62 days (max)", "from=2026-11-01, to=2027-01-02",
                "HTTP 200 - events", get("/api/admin/schedule?from=2026-11-01&to=2027-01-02", admin()), 200, null);
    }

    @Test
    void bva04_range63() {
        bb(FR, BVA, "BVA-17-04", "Schedule range = 63 days (max + 1)", "from=2026-11-01, to=2027-01-03",
                "HTTP 400 - VALIDATION_FAILED (to)", get("/api/admin/schedule?from=2026-11-01&to=2027-01-03", admin()), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva05_fullDay() {
        bb(FR, BVA, "BVA-17-05", "Widest day 00:00-23:30 (max aligned closing time)", "MONDAY 00:00-23:30",
                "HTTP 200 - saved", update(List.of(day("MONDAY", true, "00:00", "23:30"))), 200, null);
    }

    @Test
    void bva06_singleDayRange() {
        bb(FR, BVA, "BVA-17-06", "Schedule range = 0 days (from = to, daily view)", "from=2026-11-12, to=2026-11-12",
                "HTTP 200 - events", get("/api/admin/schedule?from=2026-11-12&to=2026-11-12", admin()), 200, null);
    }
}
