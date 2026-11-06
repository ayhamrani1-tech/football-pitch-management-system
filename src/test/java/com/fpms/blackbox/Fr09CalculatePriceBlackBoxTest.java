package com.fpms.blackbox;

import com.fpms.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static com.fpms.support.Evidence.Kind.BVA;
import static com.fpms.support.Evidence.Kind.EP;

/**
 * Seeded pricing rules: Weekend +20% (Fri, Sat), Peak +15% (18:00-22:00, every day),
 * Morning saver -20% (Sun-Thu 08:00-12:00). Prices are calculated per 30-minute segment.
 */
@DisplayName("FR-09 Calculate booking price - black-box (EP & 2-BVA)")
class Fr09CalculatePriceBlackBoxTest extends ApiTestSupport {

    private static final String FR = "FR-09";

    private Res quote(String pitch, String date, String time, int duration) {
        return get("/api/pitches/" + pitchId(pitch) + "/quote?date=" + date + "&startTime=" + time + "&duration=" + duration, null);
    }

    private void price(String id, boolean boundary, String condition, String pitch, String date, String time,
                       int duration, String expected) {
        Res r = quote(pitch, date, time, duration);
        boolean ok = r.status() == 200 && new BigDecimal(r.text("totalPrice")).compareTo(new BigDecimal(expected)) == 0;
        bb(FR, boundary ? BVA : EP, id, condition, pitch + ", " + date + " " + time + ", " + duration + " min",
                "HTTP 200 - totalPrice=" + expected, r, 200, null, ok);
    }

    @Test
    void ep01_standard() {
        price("EP-09-01", false, "Valid class: weekday afternoon, no rule applies (standard rate 25.00/h)",
                "Falcon Arena", "2026-11-10", "14:00", 60, "25.00");
    }

    @Test
    void ep02_weekend() {
        price("EP-09-02", false, "Valid class: weekend rate (+20%)", "Falcon Arena", "2026-11-14", "14:00", 60, "30.00");
    }

    @Test
    void ep03_peak() {
        price("EP-09-03", false, "Valid class: peak hours (+15%)", "Falcon Arena", "2026-11-10", "19:00", 60, "28.75");
    }

    @Test
    void ep04_weekendAndPeak() {
        price("EP-09-04", false, "Valid class: weekend and peak combined (+35%)", "Falcon Arena", "2026-11-13", "19:00", 60, "33.75");
    }

    @Test
    void ep05_promotion() {
        price("EP-09-05", false, "Valid class: promotional discount (-20%)", "Falcon Arena", "2026-11-10", "09:00", 60, "20.00");
    }

    @Test
    void ep06_perPitchPrice() {
        price("EP-09-06", false, "Valid class: different pitch price (Royal Stadium 120.00/h), 2 hours",
                "Royal Stadium", "2026-11-10", "14:00", 120, "240.00");
    }

    @Test
    void ep07_invalidDuration() {
        bb(FR, EP, "EP-09-07", "Invalid class: duration not allowed", "Falcon Arena, 2026-11-10 14:00, 45 min",
                "HTTP 400 - INVALID_DURATION", quote("Falcon Arena", "2026-11-10", "14:00", 45), 400, "INVALID_DURATION");
    }

    @Test
    void ep08_bookingStoresPrice() {
        Res r = book(customer(), "Falcon Arena", "2026-11-13", "19:00", 60);
        bb(FR, EP, "EP-09-08", "Valid class: created booking stores the calculated price",
                "Book Falcon Arena, 2026-11-13 19:00, 60 min", "HTTP 201 - totalPrice=33.75 (same as quote)", r, 201, null,
                new BigDecimal(r.text("totalPrice")).compareTo(new BigDecimal("33.75")) == 0);
    }

    @Test
    void ep09_ruleAddedByAdmin() {
        java.util.Map<String, Object> rule = new java.util.LinkedHashMap<>();
        rule.put("name", "Falcon special");
        rule.put("type", "PROMOTION");
        rule.put("pitchId", pitchId("Falcon Arena"));
        rule.put("percentChange", 10);
        post("/api/admin/pricing-rules", admin(), rule);
        price("EP-09-09", false, "Valid class: pitch-specific rule added by admin (+10%)",
                "Falcon Arena", "2026-11-10", "14:00", 60, "27.50");
    }

    @Test
    void bva01_endsAtPeakStart() {
        price("BVA-09-01", true, "Ends exactly when peak starts (17:00-18:00)", "Falcon Arena", "2026-11-10", "17:00", 60, "25.00");
    }

    @Test
    void bva02_halfInPeak() {
        price("BVA-09-02", true, "Last 30 min inside peak (17:30-18:30)", "Falcon Arena", "2026-11-10", "17:30", 60, "26.88");
    }

    @Test
    void bva03_halfAfterPeak() {
        price("BVA-09-03", true, "First 30 min inside peak (21:30-22:30)", "Falcon Arena", "2026-11-10", "21:30", 60, "26.88");
    }

    @Test
    void bva04_startsAtPeakEnd() {
        price("BVA-09-04", true, "Starts exactly when peak ends (22:00-23:00)", "Falcon Arena", "2026-11-10", "22:00", 60, "25.00");
    }

    @Test
    void bva05_promoLastHalfHour() {
        price("BVA-09-05", true, "Promotion covers first 30 min only (11:30-12:30)", "Falcon Arena", "2026-11-10", "11:30", 60, "22.50");
    }

    @Test
    void bva06_promoEnded() {
        price("BVA-09-06", true, "Starts exactly when promotion ends (12:00-13:00)", "Falcon Arena", "2026-11-10", "12:00", 60, "25.00");
    }

    @Test
    void bva07_lastPromoDay() {
        price("BVA-09-07", true, "Thursday = last promotion weekday", "Falcon Arena", "2026-11-12", "10:00", 60, "20.00");
    }

    @Test
    void bva08_firstWeekendDay() {
        price("BVA-09-08", true, "Friday = first weekend day (weekend rate, no promotion)", "Falcon Arena", "2026-11-13", "10:00", 60, "30.00");
    }

    @Test
    void bva09_maxDuration() {
        price("BVA-09-09", true, "Duration = 180 (max), no rules", "Falcon Arena", "2026-11-10", "13:00", 180, "75.00");
    }

    @Test
    void bva10_minDuration() {
        price("BVA-09-10", true, "Duration = 60 (min), no rules", "Falcon Arena", "2026-11-10", "13:00", 60, "25.00");
    }
}
