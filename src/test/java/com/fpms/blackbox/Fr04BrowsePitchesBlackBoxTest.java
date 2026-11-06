package com.fpms.blackbox;

import com.fasterxml.jackson.databind.JsonNode;
import com.fpms.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.stream.StreamSupport;

import static com.fpms.support.Evidence.Kind.BVA;
import static com.fpms.support.Evidence.Kind.EP;

@DisplayName("FR-04 Browse pitches - black-box (EP & 2-BVA)")
class Fr04BrowsePitchesBlackBoxTest extends ApiTestSupport {

    private static final String FR = "FR-04";

    private static boolean containsName(JsonNode list, String name) {
        return StreamSupport.stream(list.spliterator(), false).anyMatch(n -> name.equals(n.path("name").asText()));
    }

    @Test
    void ep01_browseAnonymous() {
        Res r = get("/api/pitches", null);
        bb(FR, EP, "EP-04-01", "Valid class: anonymous visitor, no filters",
                "GET /api/pitches", "HTTP 200 - 5 active pitches", r, 200, null, r.body().size() == 5);
    }

    @Test
    void ep02_inactiveHidden() {
        Res r = get("/api/pitches", null);
        bb(FR, EP, "EP-04-02", "Valid class: inactive pitch exists (Training Ground B)",
                "GET /api/pitches", "HTTP 200 - Training Ground B not listed", r, 200, null,
                !containsName(r.body(), "Training Ground B"));
    }

    @Test
    void ep03_browseWithDate() {
        Res r = get("/api/pitches?date=2026-11-10", null);
        boolean allHaveSlots = StreamSupport.stream(r.body().spliterator(), false)
                .allMatch(n -> n.path("availableSlots").asInt() > 0);
        bb(FR, EP, "EP-04-03", "Valid class: browse for a specific open date",
                "date=2026-11-10", "HTTP 200 - each pitch shows its number of free slots", r, 200, null, allHaveSlots);
    }

    @Test
    void ep04_invalidDate() {
        bb(FR, EP, "EP-04-04", "Invalid class: malformed date",
                "date=2026-13-01", "HTTP 400 - MALFORMED_REQUEST",
                get("/api/pitches?date=2026-13-01", null), 400, "MALFORMED_REQUEST");
    }

    @Test
    void ep05_deactivatedPitchDisappears() {
        patch("/api/admin/pitches/" + pitchId("Olive Grove Pitch") + "/status", admin(), Map.of("enabled", false));
        Res r = get("/api/pitches", null);
        bb(FR, EP, "EP-04-05", "Valid class: a pitch is deactivated by the admin",
                "Deactivate Olive Grove Pitch, then GET /api/pitches", "HTTP 200 - 4 pitches", r, 200, null,
                r.body().size() == 4);
    }

    @Test
    void ep06_closedDayOnlyAvailable() {
        put("/api/admin/working-hours", admin(), java.util.List.of(
                Map.of("day", "TUESDAY", "open", false, "openTime", "08:00", "closeTime", "23:00")));
        Res r = get("/api/pitches?date=2026-11-10&onlyAvailable=true", null);
        bb(FR, EP, "EP-04-06", "Valid class: facility closed on the chosen day, only available pitches requested",
                "Tuesday closed; date=2026-11-10, onlyAvailable=true", "HTTP 200 - 0 pitches", r, 200, null,
                r.body().size() == 0);
    }

    @Test
    void bva01_today() {
        Res r = get("/api/pitches?date=2026-11-09&onlyAvailable=true", null);
        bb(FR, BVA, "BVA-04-01", "Date = today (first bookable day)",
                "date=2026-11-09, onlyAvailable=true", "HTTP 200 - 5 pitches with free slots", r, 200, null,
                r.body().size() == 5);
    }

    @Test
    void bva02_yesterday() {
        Res r = get("/api/pitches?date=2026-11-08&onlyAvailable=true", null);
        bb(FR, BVA, "BVA-04-02", "Date = yesterday (today - 1)",
                "date=2026-11-08, onlyAvailable=true", "HTTP 200 - 0 pitches (all slots in the past)", r, 200, null,
                r.body().size() == 0);
    }

    @Test
    void bva03_horizonLastDay() {
        Res r = get("/api/pitches?date=2026-12-09&onlyAvailable=true", null);
        bb(FR, BVA, "BVA-04-03", "Date = today + 30 days (max advance)",
                "date=2026-12-09, onlyAvailable=true", "HTTP 200 - 5 pitches", r, 200, null, r.body().size() == 5);
    }

    @Test
    void bva04_beyondHorizon() {
        Res r = get("/api/pitches?date=2026-12-10&onlyAvailable=true", null);
        bb(FR, BVA, "BVA-04-04", "Date = today + 31 days (max advance + 1)",
                "date=2026-12-10, onlyAvailable=true", "HTTP 200 - 0 pitches (beyond booking horizon)", r, 200, null,
                r.body().size() == 0);
    }
}
