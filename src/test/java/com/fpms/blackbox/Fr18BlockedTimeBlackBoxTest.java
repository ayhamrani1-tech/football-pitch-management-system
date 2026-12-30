package com.fpms.blackbox;

import com.fpms.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.StreamSupport;

import static com.fpms.support.Evidence.Kind.BVA;
import static com.fpms.support.Evidence.Kind.EP;

@DisplayName("FR-18 Maintenance and blocked time - black-box (EP & 2-BVA)")
class Fr18BlockedTimeBlackBoxTest extends ApiTestSupport {

    private static final String FR = "FR-18";

    private Map<String, Object> block(Long pitchId, String type, String start, String end, String reason, boolean cancel) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("pitchId", pitchId);
        m.put("type", type);
        m.put("start", start);
        m.put("end", end);
        m.put("reason", reason);
        m.put("cancelConflicting", cancel);
        return m;
    }

    private Res create(Map<String, Object> body) {
        return post("/api/admin/blocked-times", admin(), body);
    }

    private long falcon() {
        return pitchId("Falcon Arena");
    }

    @Test
    void ep01_maintenance() {
        bb(FR, EP, "EP-18-01", "Valid class: maintenance on a free period", "Falcon Arena 2026-11-11 09:00-12:00",
                "HTTP 201 - block created, no bookings cancelled",
                create(block(falcon(), "MAINTENANCE", "2026-11-11T09:00", "2026-11-11T12:00", "Goal net repair", false)), 201, null);
    }

    @Test
    void ep02_conflictRejected() {
        bookAsCustomer("Falcon Arena", "2026-11-11", "10:00", 60);
        bb(FR, EP, "EP-18-02", "Invalid class: period overlaps an active booking (no cancel flag)",
                "Falcon 2026-11-11 09:00-12:00, booking 10:00-11:00", "HTTP 409 - BLOCK_CONFLICTS_WITH_BOOKINGS",
                create(block(falcon(), "MAINTENANCE", "2026-11-11T09:00", "2026-11-11T12:00", "Goal net repair", false)),
                409, "BLOCK_CONFLICTS_WITH_BOOKINGS");
    }

    @Test
    void ep03_conflictCancelled() {
        String ref = bookAsCustomer("Falcon Arena", "2026-11-11", "10:00", 60);
        Res r = create(block(falcon(), "MAINTENANCE", "2026-11-11T09:00", "2026-11-11T12:00", "Goal net repair", true));
        boolean notified = StreamSupport.stream(get("/api/notifications", customer()).body().spliterator(), false)
                .anyMatch(n -> n.path("title").asText().contains("pitch unavailable"));
        bb(FR, EP, "EP-18-03", "Valid class: overlapping booking cancelled on request",
                "same period with cancelConflicting=true", "HTTP 201 - booking " + "cancelled and customer notified", r, 201, null,
                r.body().path("cancelledBookings").size() == 1 && r.body().path("cancelledBookings").get(0).asText().equals(ref) && notified);
    }

    @Test
    void ep04_holiday() {
        Res r = create(block(null, "HOLIDAY", "2026-11-18T00:00", "2026-11-19T00:00", "National holiday", false));
        Res booking = book(customer(), "Royal Stadium", "2026-11-18", "10:00", 60);
        bb(FR, EP, "EP-18-04", "Valid class: facility-wide holiday", "HOLIDAY 2026-11-18 (all pitches)",
                "HTTP 201 - holiday created; booking any pitch that day returns HTTP 409 SLOT_BLOCKED", r, 201, null,
                booking.status() == 409 && "SLOT_BLOCKED".equals(booking.code()));
    }

    @Test
    void ep05_holidayForOnePitch() {
        bb(FR, EP, "EP-18-05", "Invalid class: holiday restricted to one pitch", "HOLIDAY with pitchId",
                "HTTP 400 - VALIDATION_FAILED (pitchId)",
                create(block(falcon(), "HOLIDAY", "2026-11-18T00:00", "2026-11-19T00:00", "National holiday", false)), 400, "VALIDATION_FAILED");
    }

    @Test
    void ep06_endBeforeStart() {
        bb(FR, EP, "EP-18-06", "Invalid class: end before start", "start 2026-11-11 12:00, end 09:00",
                "HTTP 400 - VALIDATION_FAILED (end)",
                create(block(falcon(), "BLOCKED", "2026-11-11T12:00", "2026-11-11T09:00", "Private event", false)), 400, "VALIDATION_FAILED");
    }

    @Test
    void ep07_deleteBlock() {
        long eagle = pitchId("Eagle Park");
        long id = get("/api/admin/blocked-times", admin()).body().get(0).path("id").asLong();
        Res r = delete("/api/admin/blocked-times/" + id, admin());
        Res booking = book(customer(), "Eagle Park", "2026-11-12", "10:00", 60);
        bb(FR, EP, "EP-18-07", "Valid class: remove a maintenance period", "DELETE seeded Eagle Park maintenance (pitch " + eagle + ")",
                "HTTP 204 - removed; the slot can be booked (HTTP 201)", r, 204, null, booking.status() == 201);
    }

    @Test
    void ep08_pastPeriod() {
        bb(FR, EP, "EP-18-08", "Invalid class: period entirely in the past", "2026-11-01 09:00-12:00",
                "HTTP 400 - VALIDATION_FAILED (end)",
                create(block(falcon(), "BLOCKED", "2026-11-01T09:00", "2026-11-01T12:00", "Old event", false)), 400, "VALIDATION_FAILED");
    }

    @Test
    void ep09_missingReason() {
        bb(FR, EP, "EP-18-09", "Invalid class: reason missing", "reason=null",
                "HTTP 400 - VALIDATION_FAILED (reason)",
                create(block(falcon(), "BLOCKED", "2026-11-11T09:00", "2026-11-11T12:00", null, false)), 400, "VALIDATION_FAILED");
    }

    @Test
    void ep10_employeeWithoutPermission() {
        bb(FR, EP, "EP-18-10", "Invalid class: employee without MANAGE_SCHEDULE", "reception@fpms.local creates a block",
                "HTTP 403 - FORBIDDEN", post("/api/admin/blocked-times", login(RECEPTION, RECEPTION_PW),
                        block(falcon(), "BLOCKED", "2026-11-11T09:00", "2026-11-11T12:00", "Private event", false)), 403, "FORBIDDEN");
    }

    @Test
    void bva01_31Days() {
        bb(FR, BVA, "BVA-18-01", "Block length = 31 days (max)", "2026-11-20 00:00 to 2026-12-21 00:00",
                "HTTP 201 - created",
                create(block(falcon(), "MAINTENANCE", "2026-11-20T00:00", "2026-12-21T00:00", "Resurfacing", false)), 201, null);
    }

    @Test
    void bva02_31DaysPlus() {
        bb(FR, BVA, "BVA-18-02", "Block length = 31 days + 1 second", "2026-11-20 00:00 to 2026-12-21 00:00:01",
                "HTTP 400 - VALIDATION_FAILED (end)",
                create(block(falcon(), "MAINTENANCE", "2026-11-20T00:00", "2026-12-21T00:00:01", "Resurfacing", false)), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva03_reason2() {
        bb(FR, BVA, "BVA-18-03", "Reason length = 2 (min - 1)", "reason=ab", "HTTP 400 - VALIDATION_FAILED (reason)",
                create(block(falcon(), "BLOCKED", "2026-11-11T09:00", "2026-11-11T12:00", "ab", false)), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva04_reason3() {
        bb(FR, BVA, "BVA-18-04", "Reason length = 3 (min)", "reason=abc", "HTTP 201 - created",
                create(block(falcon(), "BLOCKED", "2026-11-11T09:00", "2026-11-11T12:00", "abc", false)), 201, null);
    }

    @Test
    void bva05_reason300() {
        bb(FR, BVA, "BVA-18-05", "Reason length = 300 (max)", "reason=300 chars", "HTTP 201 - created",
                create(block(falcon(), "BLOCKED", "2026-11-11T09:00", "2026-11-11T12:00", repeat('r', 300), false)), 201, null);
    }

    @Test
    void bva06_reason301() {
        bb(FR, BVA, "BVA-18-06", "Reason length = 301 (max + 1)", "reason=301 chars", "HTTP 400 - VALIDATION_FAILED (reason)",
                create(block(falcon(), "BLOCKED", "2026-11-11T09:00", "2026-11-11T12:00", repeat('r', 301), false)), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva07_endsAtNow() {
        bb(FR, BVA, "BVA-18-07", "Block end = now (2026-11-09 08:00)", "2026-11-09 07:00-08:00",
                "HTTP 400 - VALIDATION_FAILED (end)",
                create(block(falcon(), "BLOCKED", "2026-11-09T07:00", "2026-11-09T08:00", "Early event", false)), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva08_endsAfterNow() {
        bb(FR, BVA, "BVA-18-08", "Block end = now + 1 second", "2026-11-09 07:00-08:00:01",
                "HTTP 201 - created",
                create(block(falcon(), "BLOCKED", "2026-11-09T07:00", "2026-11-09T08:00:01", "Early event", false)), 201, null);
    }
}
