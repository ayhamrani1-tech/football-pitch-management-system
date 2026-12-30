package com.fpms.blackbox;

import com.fasterxml.jackson.databind.JsonNode;
import com.fpms.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.StreamSupport;

import static com.fpms.support.Evidence.Kind.BVA;
import static com.fpms.support.Evidence.Kind.EP;

@DisplayName("FR-07 View available time slots - black-box (EP & 2-BVA)")
class Fr07ViewSlotsBlackBoxTest extends ApiTestSupport {

    private static final String FR = "FR-07";

    private Res slots(String pitch, String date) {
        return get("/api/pitches/" + pitchId(pitch) + "/availability?date=" + date, null);
    }

    private static long countStatus(Res r, String status) {
        return StreamSupport.stream(r.body().path("slots").spliterator(), false)
                .filter(s -> status.equals(s.path("status").asText())).count();
    }

    private static String statusAt(Res r, String time) {
        return StreamSupport.stream(r.body().path("slots").spliterator(), false)
                .filter(s -> s.path("start").asText().startsWith(time))
                .map(s -> s.path("status").asText()).findFirst().orElse("none");
    }

    @Test
    void ep01_openFutureDay() {
        Res r = slots("Falcon Arena", "2026-11-10");
        bb(FR, EP, "EP-07-01", "Valid class: open future day without bookings",
                "Falcon Arena, date=2026-11-10", "HTTP 200 - 30 slots (08:00-23:00), all AVAILABLE", r, 200, null,
                r.body().path("slots").size() == 30 && countStatus(r, "AVAILABLE") == 30);
    }

    @Test
    void ep02_bookedSlots() {
        bookAsCustomer("Falcon Arena", "2026-11-10", "18:00", 90);
        Res r = slots("Falcon Arena", "2026-11-10");
        bb(FR, EP, "EP-07-02", "Valid class: day with an existing 90-minute booking",
                "Booking 18:00-19:30 exists; Falcon Arena, date=2026-11-10", "HTTP 200 - 3 slots BOOKED, 27 AVAILABLE",
                r, 200, null, countStatus(r, "BOOKED") == 3 && countStatus(r, "AVAILABLE") == 27);
    }

    @Test
    void ep03_maintenanceSlots() {
        Res r = slots("Eagle Park", "2026-11-12");
        bb(FR, EP, "EP-07-03", "Valid class: day with a maintenance period",
                "Eagle Park, date=2026-11-12 (maintenance 09:00-13:00)", "HTTP 200 - 8 slots BLOCKED", r, 200, null,
                countStatus(r, "BLOCKED") == 8);
    }

    @Test
    void ep04_closedDay() {
        put("/api/admin/working-hours", admin(),
                List.of(Map.of("day", "SUNDAY", "open", false, "openTime", "08:00", "closeTime", "23:00")));
        Res r = slots("Falcon Arena", "2026-11-15");
        bb(FR, EP, "EP-07-04", "Valid class: facility closed that weekday",
                "Sunday closed; Falcon Arena, date=2026-11-15", "HTTP 200 - open=false, no slots", r, 200, null,
                !r.body().path("open").asBoolean() && r.body().path("slots").size() == 0);
    }

    @Test
    void ep05_missingDate() {
        bb(FR, EP, "EP-07-05", "Invalid class: date parameter missing", "GET /api/pitches/{id}/availability",
                "HTTP 400 - MALFORMED_REQUEST", get("/api/pitches/" + pitchId("Falcon Arena") + "/availability", null),
                400, "MALFORMED_REQUEST");
    }

    @Test
    void ep06_inactivePitch() {
        bb(FR, EP, "EP-07-06", "Invalid class: inactive pitch", "Training Ground B, date=2026-11-10",
                "HTTP 404 - NOT_FOUND", slots("Training Ground B", "2026-11-10"), 404, "NOT_FOUND");
    }

    @Test
    void bva01_leadTimeBoundary() {
        Res r = slots("Falcon Arena", "2026-11-09");
        bb(FR, BVA, "BVA-07-01", "Slot start = now (08:00) vs now + 30 min lead time (08:30)",
                "Falcon Arena, date=2026-11-09, now=08:00", "HTTP 200 - 08:00 PAST, 08:30 AVAILABLE", r, 200, null,
                statusAt(r, "08:00").equals("PAST") && statusAt(r, "08:30").equals("AVAILABLE"));
    }

    @Test
    void bva02_yesterday() {
        Res r = slots("Falcon Arena", "2026-11-08");
        bb(FR, BVA, "BVA-07-02", "Date = yesterday (today - 1)", "Falcon Arena, date=2026-11-08",
                "HTTP 200 - every slot PAST", r, 200, null, countStatus(r, "PAST") == r.body().path("slots").size());
    }

    @Test
    void bva03_lastBookableDay() {
        Res r = slots("Falcon Arena", "2026-12-09");
        bb(FR, BVA, "BVA-07-03", "Date = today + 30 days (max advance)", "Falcon Arena, date=2026-12-09",
                "HTTP 200 - slots AVAILABLE", r, 200, null, countStatus(r, "AVAILABLE") > 0);
    }

    @Test
    void bva04_beyondHorizon() {
        Res r = slots("Falcon Arena", "2026-12-10");
        JsonNode first = r.body().path("slots").get(0);
        bb(FR, BVA, "BVA-07-04", "Date = today + 31 days (max advance + 1)", "Falcon Arena, date=2026-12-10",
                "HTTP 200 - every slot PAST (beyond the booking horizon)", r, 200, null,
                countStatus(r, "AVAILABLE") == 0 && first.path("reason").asText().contains("horizon"));
    }

    @Test
    void bva05_firstAndLastSlot() {
        Res r = slots("Falcon Arena", "2026-11-10");
        JsonNode list = r.body().path("slots");
        JsonNode last = list.get(list.size() - 1);
        bb(FR, BVA, "BVA-07-05", "First slot = opening time, last slot ends at closing time",
                "Falcon Arena (08:00-23:00), date=2026-11-10", "HTTP 200 - first slot 08:00, last slot 22:30-23:00",
                r, 200, null, list.get(0).path("start").asText().startsWith("08:00")
                        && last.path("start").asText().startsWith("22:30") && last.path("end").asText().startsWith("23:00"));
    }

    @Test
    void bva06_peakRateBeginsAtTheFirstPeakSlot() {
        Res result = slots("Falcon Arena", "2026-11-10");
        BigDecimal before = slotRateAt(result, "17:30");
        BigDecimal at = slotRateAt(result, "18:00");
        bb(FR, BVA, "BVA-07-06", "Last slot before peak and first slot at peak start",
                "Falcon Arena on Tuesday; peak begins at 18:00",
                "HTTP 200 - 17:30 rate 25.00; 18:00 rate 28.75", result, 200, null,
                before.compareTo(new BigDecimal("25.00")) == 0 && at.compareTo(new BigDecimal("28.75")) == 0,
                "17:30 rate " + before + "; 18:00 rate " + at);
    }

    private static BigDecimal slotRateAt(Res result, String time) {
        return StreamSupport.stream(result.body().path("slots").spliterator(), false)
                .filter(slot -> slot.path("start").asText().startsWith(time)).findFirst().orElseThrow()
                .path("hourlyRate").decimalValue();
    }
}
