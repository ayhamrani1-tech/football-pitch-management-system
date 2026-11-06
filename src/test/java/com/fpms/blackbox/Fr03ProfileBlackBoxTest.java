package com.fpms.blackbox;

import com.fpms.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.fpms.support.Evidence.Kind.BVA;
import static com.fpms.support.Evidence.Kind.EP;

@DisplayName("FR-03 Profile management - black-box (EP & 2-BVA)")
class Fr03ProfileBlackBoxTest extends ApiTestSupport {

    private static final String FR = "FR-03";

    private Map<String, Object> profile(String phone, String city, String dob, String position) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("fullName", "Ahmad Nasser");
        m.put("phone", phone);
        m.put("city", city);
        m.put("dateOfBirth", dob);
        m.put("preferredPosition", position);
        return m;
    }

    private Res update(String city, String dob, String position) {
        return put("/api/profile", customer(), profile("0791110001", city, dob, position));
    }

    private Res changePassword(String current, String next, String confirm) {
        return put("/api/profile/password", customer(),
                Map.of("currentPassword", current, "newPassword", next, "confirmPassword", confirm));
    }

    @Test
    void ep01_viewProfile() {
        bb(FR, EP, "EP-03-01", "Valid class: authenticated customer views profile",
                "GET /api/profile with customer token", "HTTP 200 - profile with account and statistics",
                get("/api/profile", customer()), 200, null);
    }

    @Test
    void ep02_viewWithoutToken() {
        bb(FR, EP, "EP-03-02", "Invalid class: no authentication token",
                "GET /api/profile without token", "HTTP 401 - UNAUTHORIZED",
                get("/api/profile", null), 401, "UNAUTHORIZED");
    }

    @Test
    void ep03_validUpdate() {
        bb(FR, EP, "EP-03-03", "Valid class: all profile fields valid",
                "phone=0791110001, city=Irbid, dateOfBirth=1995-05-10, position=Goalkeeper",
                "HTTP 200 - profile updated", update("Irbid", "1995-05-10", "Goalkeeper"), 200, null);
    }

    @Test
    void ep04_invalidPhone() {
        bb(FR, EP, "EP-03-04", "Invalid class: phone not numeric",
                "phone=abc", "HTTP 400 - VALIDATION_FAILED (phone)",
                put("/api/profile", customer(), profile("abc", "Amman", null, null)), 400, "VALIDATION_FAILED");
    }

    @Test
    void ep05_changePasswordValid() {
        Res r = changePassword(CUSTOMER_PW, "NewPass123", "NewPass123");
        Res relogin = post("/api/auth/login", null, Map.of("email", CUSTOMER, "password", "NewPass123"));
        bb(FR, EP, "EP-03-05", "Valid class: correct current password, valid new password",
                "current=Customer@123, new=NewPass123, confirm=NewPass123",
                "HTTP 200 - password changed; login with new password succeeds", r, 200, null, relogin.status() == 200);
    }

    @Test
    void ep06_wrongCurrentPassword() {
        bb(FR, EP, "EP-03-06", "Invalid class: current password incorrect",
                "current=Wrong123, new=NewPass123", "HTTP 400 - VALIDATION_FAILED (currentPassword)",
                changePassword("Wrong123", "NewPass123", "NewPass123"), 400, "VALIDATION_FAILED");
    }

    @Test
    void ep07_newEqualsCurrent() {
        bb(FR, EP, "EP-03-07", "Invalid class: new password equals current password",
                "current=Customer@123, new=Customer@123", "HTTP 400 - VALIDATION_FAILED (newPassword)",
                changePassword(CUSTOMER_PW, CUSTOMER_PW, CUSTOMER_PW), 400, "VALIDATION_FAILED");
    }

    @Test
    void ep08_birthDateInFuture() {
        bb(FR, EP, "EP-03-08", "Invalid class: date of birth in the future",
                "dateOfBirth=2027-01-01", "HTTP 400 - VALIDATION_FAILED (dateOfBirth)",
                update("Amman", "2027-01-01", null), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva01_age9() {
        bb(FR, BVA, "BVA-03-01", "Age = 9 years 364 days (min - 1 day), today 2026-11-09",
                "dateOfBirth=2016-11-10", "HTTP 400 - VALIDATION_FAILED", update(null, "2016-11-10", null), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva02_age10() {
        bb(FR, BVA, "BVA-03-02", "Age = exactly 10 years (min)",
                "dateOfBirth=2016-11-09", "HTTP 200 - profile updated", update(null, "2016-11-09", null), 200, null);
    }

    @Test
    void bva03_age100() {
        bb(FR, BVA, "BVA-03-03", "Age = 100 years (max)",
                "dateOfBirth=1926-11-08", "HTTP 200 - profile updated", update(null, "1926-11-08", null), 200, null);
    }

    @Test
    void bva04_age101() {
        bb(FR, BVA, "BVA-03-04", "Age = 101 years (max + 1)",
                "dateOfBirth=1925-11-09", "HTTP 400 - VALIDATION_FAILED", update(null, "1925-11-09", null), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva05_city60() {
        bb(FR, BVA, "BVA-03-05", "City length = 60 (max)", "city=60 x 'a'",
                "HTTP 200 - profile updated", update(repeat('a', 60), null, null), 200, null);
    }

    @Test
    void bva06_city61() {
        bb(FR, BVA, "BVA-03-06", "City length = 61 (max + 1)", "city=61 x 'a'",
                "HTTP 400 - VALIDATION_FAILED", update(repeat('a', 61), null, null), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva07_position30() {
        bb(FR, BVA, "BVA-03-07", "Preferred position length = 30 (max)", "position=30 x 'b'",
                "HTTP 200 - profile updated", update(null, null, repeat('b', 30)), 200, null);
    }

    @Test
    void bva08_position31() {
        bb(FR, BVA, "BVA-03-08", "Preferred position length = 31 (max + 1)", "position=31 x 'b'",
                "HTTP 400 - VALIDATION_FAILED", update(null, null, repeat('b', 31)), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva09_newPassword7() {
        bb(FR, BVA, "BVA-03-09", "New password length = 7 (min - 1)", "new=Abcdef1",
                "HTTP 400 - VALIDATION_FAILED", changePassword(CUSTOMER_PW, "Abcdef1", "Abcdef1"), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva10_newPassword8() {
        bb(FR, BVA, "BVA-03-10", "New password length = 8 (min)", "new=Abcdef12",
                "HTTP 200 - password changed", changePassword(CUSTOMER_PW, "Abcdef12", "Abcdef12"), 200, null);
    }
}
