package com.fpms.blackbox;

import com.fpms.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.fpms.support.Evidence.Kind.BVA;
import static com.fpms.support.Evidence.Kind.EP;

@DisplayName("FR-05 Search and filter pitches - black-box (EP & 2-BVA)")
class Fr05SearchFilterBlackBoxTest extends ApiTestSupport {

    private static final String FR = "FR-05";

    private Res search(String query) {
        return get("/api/pitches?" + query, null);
    }

    private void count(String id, String condition, String query, int expected, boolean boundary) {
        Res r = search(query);
        bb(FR, boundary ? BVA : EP, id, condition, query, "HTTP 200 - " + expected + " pitch(es)", r, 200, null,
                r.body() != null && r.body().size() == expected);
    }

    @Test
    void ep01_textMatch() {
        count("EP-05-01", "Valid class: text matches a pitch name", "q=falcon", 1, false);
    }

    @Test
    void ep02_textNoMatch() {
        count("EP-05-02", "Valid class: text matches nothing", "q=zzz", 0, false);
    }

    @Test
    void ep03_size() {
        count("EP-05-03", "Valid class: filter by size 5-a-side", "size=FIVE_A_SIDE", 2, false);
    }

    @Test
    void ep04_surface() {
        count("EP-05-04", "Valid class: filter by surface natural grass", "surface=NATURAL_GRASS", 1, false);
    }

    @Test
    void ep05_minAboveMax() {
        bb(FR, EP, "EP-05-05", "Invalid class: minimum price greater than maximum price",
                "minPrice=50&maxPrice=20", "HTTP 400 - VALIDATION_FAILED (minPrice)",
                search("minPrice=50&maxPrice=20"), 400, "VALIDATION_FAILED");
    }

    @Test
    void ep06_negativePrice() {
        bb(FR, EP, "EP-05-06", "Invalid class: negative minimum price",
                "minPrice=-1", "HTTP 400 - VALIDATION_FAILED (minPrice)", search("minPrice=-1"), 400, "VALIDATION_FAILED");
    }

    @Test
    void ep07_timeWithoutDate() {
        bb(FR, EP, "EP-05-07", "Invalid class: start time given without a date",
                "startTime=18:00", "HTTP 400 - VALIDATION_FAILED (date)", search("startTime=18:00"), 400, "VALIDATION_FAILED");
    }

    @Test
    void ep08_unknownSize() {
        bb(FR, EP, "EP-05-08", "Invalid class: unknown size value",
                "size=HUGE", "HTTP 400 - MALFORMED_REQUEST", search("size=HUGE"), 400, "MALFORMED_REQUEST");
    }

    @Test
    void ep09_availabilityAtTime() {
        count("EP-05-09", "Valid class: only pitches free at a date/time (Eagle Park under maintenance)",
                "date=2026-11-12&startTime=10:00&duration=60&onlyAvailable=true", 4, false);
    }

    @Test
    void ep10_combined() {
        count("EP-05-10", "Valid class: combined size + surface + price filters",
                "size=SEVEN_A_SIDE&surface=ARTIFICIAL_TURF&maxPrice=40", 1, false);
    }

    @Test
    void ep11_durationWithoutStartTime() {
        String query = "date=2026-11-10&duration=60";
        Res result = search(query);
        bb(FR, EP, "EP-05-11", "Invalid class: duration without a start time", query,
                "HTTP 400 - VALIDATION_FAILED (startTime)", result, 400, "VALIDATION_FAILED",
                result.body() != null && result.body().path("fieldErrors").has("startTime"));
    }

    @Test
    void bva01_maxBelowCheapest() {
        count("BVA-05-01", "Max price = 24.99 (cheapest pitch price - 0.01)", "maxPrice=24.99", 0, true);
    }

    @Test
    void bva02_maxAtCheapest() {
        count("BVA-05-02", "Max price = 25.00 (equal to cheapest pitch price)", "maxPrice=25.00", 1, true);
    }

    @Test
    void bva03_minAtMostExpensive() {
        count("BVA-05-03", "Min price = 120.00 (equal to most expensive pitch)", "minPrice=120.00", 1, true);
    }

    @Test
    void bva04_minAboveMostExpensive() {
        count("BVA-05-04", "Min price = 120.01 (most expensive + 0.01)", "minPrice=120.01", 0, true);
    }

    @Test
    void bva05_duration0() {
        bb(FR, BVA, "BVA-05-05", "Duration = 0 (min - 1)", "date=2026-11-10&startTime=10:00&duration=0",
                "HTTP 400 - VALIDATION_FAILED (duration)", search("date=2026-11-10&startTime=10:00&duration=0"), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva06_duration1() {
        bb(FR, BVA, "BVA-05-06", "Duration = 1 (min)", "date=2026-11-10&startTime=10:00&duration=1",
                "HTTP 200 - list returned", search("date=2026-11-10&startTime=10:00&duration=1"), 200, null);
    }

    @Test
    void bva07_duration480() {
        bb(FR, BVA, "BVA-05-07", "Duration = 480 (max)", "date=2026-11-10&startTime=10:00&duration=480",
                "HTTP 200 - list returned", search("date=2026-11-10&startTime=10:00&duration=480"), 200, null);
    }

    @Test
    void bva08_duration481() {
        bb(FR, BVA, "BVA-05-08", "Duration = 481 (max + 1)", "date=2026-11-10&startTime=10:00&duration=481",
                "HTTP 400 - VALIDATION_FAILED (duration)", search("date=2026-11-10&startTime=10:00&duration=481"), 400, "VALIDATION_FAILED");
    }
}
