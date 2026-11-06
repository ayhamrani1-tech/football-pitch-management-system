package com.fpms.blackbox;

import com.fasterxml.jackson.databind.JsonNode;
import com.fpms.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.stream.StreamSupport;

import static com.fpms.support.Evidence.Kind.BVA;
import static com.fpms.support.Evidence.Kind.EP;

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
    void bva01_firstId() {
        bb(FR, BVA, "BVA-06-01", "Pitch id = 1 (lowest existing id)", "GET /api/pitches/1",
                "HTTP 200 - Falcon Arena", get("/api/pitches/1", null), 200, null);
    }

    @Test
    void bva02_idZero() {
        bb(FR, BVA, "BVA-06-02", "Pitch id = 0 (lowest id - 1)", "GET /api/pitches/0",
                "HTTP 404 - NOT_FOUND", get("/api/pitches/0", null), 404, "NOT_FOUND");
    }

    @Test
    void bva03_lastId() {
        bb(FR, BVA, "BVA-06-03", "Pitch id = 6 (highest existing id, inactive pitch) via admin",
                "GET /api/admin/pitches/6", "HTTP 200 - Training Ground B", get("/api/admin/pitches/6", admin()), 200, null);
    }

    @Test
    void bva04_idAfterLast() {
        bb(FR, BVA, "BVA-06-04", "Pitch id = 7 (highest id + 1) via admin", "GET /api/admin/pitches/7",
                "HTTP 404 - NOT_FOUND", get("/api/admin/pitches/7", admin()), 404, "NOT_FOUND");
    }
}
