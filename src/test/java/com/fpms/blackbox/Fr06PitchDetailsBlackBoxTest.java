package com.fpms.blackbox;

import com.fasterxml.jackson.databind.JsonNode;
import com.fpms.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.StreamSupport;

import static com.fpms.support.Evidence.Kind.BVA;
import static com.fpms.support.Evidence.Kind.EP;
import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("FR-06 Pitch details - black-box (EP & 2-BVA)")
class Fr06PitchDetailsBlackBoxTest extends ApiTestSupport {

    private static final String FR = "FR-06";

    @Test
    void ep01_activePitchDetails() {
        Res r = get("/api/pitches/" + pitchId("Falcon Arena"), null);
        JsonNode b = r.body();
        boolean complete = b.path("images").size() == 2 && b.path("facilities").size() == 4
                && b.path("weeklySchedule").size() == 7 && b.path("pricingRules").size() == 3
                && b.path("policy").path("cancellationDeadlineHours").asInt() == 24;
        bb(FR, EP, "EP-06-01", "Valid class: existing active pitch",
                "GET /api/pitches/{Falcon Arena}",
                "HTTP 200 - name, 2 images, 4 facilities, 7-day schedule, 3 pricing rules, 24h cancellation policy",
                r, 200, null, complete);
    }

    @Test
    void ep02_unknownPitch() {
        bb(FR, EP, "EP-06-02", "Invalid class: pitch id does not exist", "GET /api/pitches/999",
                "HTTP 404 - NOT_FOUND", get("/api/pitches/999", null), 404, "NOT_FOUND");
    }

    @Test
    void ep03_inactivePublic() {
        bb(FR, EP, "EP-06-03", "Invalid class: inactive pitch requested publicly",
                "GET /api/pitches/{Training Ground B}", "HTTP 404 - NOT_FOUND",
                get("/api/pitches/" + pitchId("Training Ground B"), null), 404, "NOT_FOUND");
    }

    @Test
    void ep04_inactiveAdmin() {
        bb(FR, EP, "EP-06-04", "Valid class: inactive pitch requested by administrator",
                "GET /api/admin/pitches/{Training Ground B} as admin", "HTTP 200 - details with active=false",
                get("/api/admin/pitches/" + pitchId("Training Ground B"), admin()), 200, null);
    }

    @Test
    void ep05_nonNumericId() {
        bb(FR, EP, "EP-06-05", "Invalid class: non-numeric id", "GET /api/pitches/abc",
                "HTTP 400 - MALFORMED_REQUEST", get("/api/pitches/abc", null), 400, "MALFORMED_REQUEST");
    }

    @Test
    void ep06_fridayScheduleIntersection() {
        Res r = get("/api/pitches/" + pitchId("Eagle Park"), null);
        JsonNode friday = StreamSupport.stream(r.body().path("weeklySchedule").spliterator(), false)
                .filter(d -> d.path("day").asText().equals("FRIDAY")).findFirst().orElseThrow();
        bb(FR, EP, "EP-06-06", "Valid class: weekly schedule combines pitch and facility hours",
                "GET /api/pitches/{Eagle Park} (pitch 09-22, facility Friday 10-23)",
                "HTTP 200 - Friday shown as 10:00-22:00", r, 200, null,
                friday.path("openTime").asText().startsWith("10:00") && friday.path("closeTime").asText().startsWith("22:00"));
    }

    @Test
    void seededPublicPitchResolvesById() {
        assertEquals("Falcon Arena", get("/api/pitches/1", null).text("name"));
    }

    @Test
    void zeroDoesNotIdentifyAPitch() {
        assertEquals(404, get("/api/pitches/0", null).status());
    }

    @Test
    void seededInactivePitchResolvesForAdmin() {
        assertEquals("Training Ground B", get("/api/admin/pitches/6", admin()).text("name"));
    }

    @Test
    void unassignedPitchIdReturnsNotFoundForAdmin() {
        assertEquals(404, get("/api/admin/pitches/7", admin()).status());
    }

    @Test
    void bva01_facilityClosesAtPitchOpening() {
        checkMondayHours("BVA-06-01", "Facility closes exactly as pitch opens", "08:00", "09:00", null, null);
    }

    @Test
    void bva02_facilityClosesOneSlotAfterPitchOpening() {
        checkMondayHours("BVA-06-02", "Facility closes one slot after pitch opens", "08:00", "09:30", "09:00", "09:30");
    }

    @Test
    void bva03_facilityOpensAtPitchClosing() {
        checkMondayHours("BVA-06-03", "Facility opens exactly as pitch closes", "22:00", "23:00", null, null);
    }

    @Test
    void bva04_facilityOpensOneSlotBeforePitchClosing() {
        checkMondayHours("BVA-06-04", "Facility opens one slot before pitch closes", "21:30", "23:00", "21:30", "22:00");
    }

    private void checkMondayHours(String id, String condition, String facilityOpen, String facilityClose,
                                  String expectedOpen, String expectedClose) {
        Res update = put("/api/admin/working-hours", admin(), List.of(Map.of("day", "MONDAY",
                "open", true, "openTime", facilityOpen, "closeTime", facilityClose)));
        assertEquals(200, update.status(), update.raw());
        Res details = get("/api/pitches/" + pitchId("Eagle Park"), null);
        JsonNode monday = StreamSupport.stream(details.body().path("weeklySchedule").spliterator(), false)
                .filter(row -> "MONDAY".equals(row.path("day").asText())).findFirst().orElseThrow();
        boolean matches = expectedOpen == null
                ? !monday.path("open").asBoolean(true) && monday.path("openTime").isNull() && monday.path("closeTime").isNull()
                : monday.path("open").asBoolean() && monday.path("openTime").asText().startsWith(expectedOpen)
                        && monday.path("closeTime").asText().startsWith(expectedClose);
        String actualHours = "Monday open=" + monday.path("open").asText()
                + ", opens=" + monday.path("openTime").asText() + ", closes=" + monday.path("closeTime").asText();
        bb(FR, BVA, id, condition, "Eagle Park 09:00-22:00; Monday facility " + facilityOpen + "-" + facilityClose,
                expectedOpen == null ? "HTTP 200 - Monday closed" : "HTTP 200 - Monday " + expectedOpen + "-" + expectedClose,
                details, 200, null, matches, actualHours);
    }
}
