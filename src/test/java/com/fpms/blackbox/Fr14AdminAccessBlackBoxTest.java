package com.fpms.blackbox;

import com.fpms.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.fpms.support.Evidence.Kind.BVA;
import static com.fpms.support.Evidence.Kind.EP;
import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("FR-14 Admin login and role-based access control - black-box (EP & 2-BVA)")
class Fr14AdminAccessBlackBoxTest extends ApiTestSupport {

    private static final String FR = "FR-14";

    @Test
    void ep01_adminDashboard() {
        bb(FR, EP, "EP-14-01", "Valid class: administrator opens the dashboard", "GET /api/admin/dashboard as admin",
                "HTTP 200 - dashboard statistics", get("/api/admin/dashboard", admin()), 200, null);
    }

    @Test
    void ep02_customerDenied() {
        bb(FR, EP, "EP-14-02", "Invalid class: customer requests an admin endpoint", "GET /api/admin/dashboard as customer",
                "HTTP 403 - FORBIDDEN", get("/api/admin/dashboard", customer()), 403, "FORBIDDEN");
    }

    @Test
    void ep03_anonymousDenied() {
        bb(FR, EP, "EP-14-03", "Invalid class: no token", "GET /api/admin/dashboard without token",
                "HTTP 401 - UNAUTHORIZED", get("/api/admin/dashboard", null), 401, "UNAUTHORIZED");
    }

    @Test
    void ep04_employeeWithPermission() {
        bb(FR, EP, "EP-14-04", "Valid class: employee with VIEW_BOOKINGS", "GET /api/admin/dashboard as staff@fpms.local",
                "HTTP 200 - dashboard statistics", get("/api/admin/dashboard", login(STAFF, STAFF_PW)), 200, null);
    }

    @Test
    void ep05_employeeMissingPermission() {
        bb(FR, EP, "EP-14-05", "Invalid class: employee lacks VIEW_REPORTS", "GET /api/admin/reports as staff@fpms.local",
                "HTTP 403 - FORBIDDEN", get("/api/admin/reports?from=2026-11-01&to=2026-11-09", login(STAFF, STAFF_PW)), 403, "FORBIDDEN");
    }

    @Test
    void ep06_receptionCannotConfirm() {
        String ref = bookAsCustomer("Falcon Arena", "2026-11-12", "18:00", 60);
        bb(FR, EP, "EP-14-06", "Invalid class: employee lacks MANAGE_BOOKINGS", "reception@fpms.local confirms a booking",
                "HTTP 403 - FORBIDDEN", post("/api/admin/bookings/" + bookingId(ref) + "/confirm", login(RECEPTION, RECEPTION_PW), null),
                403, "FORBIDDEN");
    }

    @Test
    void ep07_adminOnlyEndpoint() {
        bb(FR, EP, "EP-14-07", "Invalid class: employee calls an admin-only endpoint", "POST /api/admin/pitches as staff",
                "HTTP 403 - FORBIDDEN", post("/api/admin/pitches", login(STAFF, STAFF_PW), Map.of("name", "X")), 403, "FORBIDDEN");
    }

    @Test
    void ep08_tamperedToken() {
        String token = admin();
        String tampered = token.substring(0, token.length() - 4) + (token.endsWith("AAAA") ? "BBBB" : "AAAA");
        bb(FR, EP, "EP-14-08", "Invalid class: token signature tampered", "admin token with modified signature",
                "HTTP 401 - UNAUTHORIZED", get("/api/admin/dashboard", tampered), 401, "UNAUTHORIZED");
    }

    @Test
    void ep09_deactivatedEmployee() {
        String token = login(STAFF, STAFF_PW);
        patch("/api/admin/employees/" + userId(STAFF) + "/status", admin(), Map.of("enabled", false));
        bb(FR, EP, "EP-14-09", "Invalid class: employee deactivated while holding a valid token",
                "staff token used after deactivation", "HTTP 401 - UNAUTHORIZED", get("/api/admin/dashboard", token), 401, "UNAUTHORIZED");
    }

    @Test
    void ep10_createEmployee() {
        Map<String, Object> req = new LinkedHashMap<>();
        req.put("fullName", "New Clerk");
        req.put("email", "clerk@fpms.local");
        req.put("phone", "0790001234");
        req.put("password", "Clerk1234");
        req.put("role", "EMPLOYEE");
        req.put("permissions", List.of("VIEW_BOOKINGS"));
        bb(FR, EP, "EP-14-10", "Valid class: admin creates an employee with permissions",
                "POST /api/admin/employees role=EMPLOYEE, permissions=[VIEW_BOOKINGS]", "HTTP 201 - employee created",
                post("/api/admin/employees", admin(), req), 201, null);
    }

    @Test
    void ep11_selfDeactivation() {
        bb(FR, EP, "EP-14-11", "Invalid class: admin deactivates own account", "PATCH /api/admin/employees/{own id}/status",
                "HTTP 422 - CANNOT_DEACTIVATE_SELF", patch("/api/admin/employees/" + userId(ADMIN) + "/status", admin(),
                        Map.of("enabled", false)), 422, "CANNOT_DEACTIVATE_SELF");
    }

    @Test
    void bva01_zeroPermissions() {
        String token = employeeWith("zero@fpms.local");
        bb(FR, BVA, "BVA-14-01", "Employee permissions = 0", "GET /api/admin/bookings",
                "HTTP 403 - FORBIDDEN", get("/api/admin/bookings", token), 403, "FORBIDDEN");
    }

    @Test
    void bva02_onePermission() {
        String token = employeeWith("one@fpms.local", "VIEW_BOOKINGS");
        bb(FR, BVA, "BVA-14-02", "Employee permissions = 1 (exactly the required one)", "GET /api/admin/bookings",
                "HTTP 200 - bookings page", get("/api/admin/bookings", token), 200, null);
    }

    @Test
    void bva03_allButReports() {
        String token = employeeWith("six@fpms.local", "VIEW_BOOKINGS", "MANAGE_BOOKINGS", "CONFIRM_PAYMENTS",
                "VIEW_SCHEDULE", "MANAGE_SCHEDULE", "VIEW_CUSTOMERS");
        bb(FR, BVA, "BVA-14-03", "Employee permissions = 6 of 7 (all except VIEW_REPORTS)", "GET /api/admin/reports",
                "HTTP 403 - FORBIDDEN", get("/api/admin/reports?from=2026-11-01&to=2026-11-09", token), 403, "FORBIDDEN");
    }

    @Test
    void bva04_allPermissions() {
        String token = employeeWith("seven@fpms.local", "VIEW_BOOKINGS", "MANAGE_BOOKINGS", "CONFIRM_PAYMENTS",
                "VIEW_SCHEDULE", "MANAGE_SCHEDULE", "VIEW_CUSTOMERS", "VIEW_REPORTS");
        bb(FR, BVA, "BVA-14-04", "Employee permissions = 7 of 7", "GET /api/admin/reports",
                "HTTP 200 - report", get("/api/admin/reports?from=2026-11-01&to=2026-11-09", token), 200, null);
    }

    @Test
    void bva05_adminLockout() {
        for (int i = 0; i < 5; i++) {
            post("/api/auth/login", null, Map.of("email", ADMIN, "password", "Wrong123"));
        }
        bb(FR, BVA, "BVA-14-05", "Admin failed logins = 5 (lock threshold)", "5 wrong passwords then Admin@123",
                "HTTP 423 - ACCOUNT_LOCKED", post("/api/auth/login", null, Map.of("email", ADMIN, "password", ADMIN_PW)),
                423, "ACCOUNT_LOCKED");
    }

    @Test
    void bva06_adminCanStillSignInAfterFourFailures() {
        for (int i = 0; i < 4; i++) {
            assertEquals(401,
                    post("/api/auth/login", null, Map.of("email", ADMIN, "password", "Wrong123")).status());
        }
        Res result = post("/api/auth/login", null, Map.of("email", ADMIN, "password", ADMIN_PW));
        bb(FR, BVA, "BVA-14-06", "Admin failed logins = 4 (one below lock threshold)",
                "Four wrong passwords, then the correct test password", "HTTP 200 - administrator token issued",
                result, 200, null, result.body() != null && result.body().hasNonNull("token")
                        && "ADMIN".equals(result.body().path("user").path("role").asText()));
    }
}
