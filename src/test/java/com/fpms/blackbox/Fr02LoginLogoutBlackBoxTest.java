package com.fpms.blackbox;

import com.fpms.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static com.fpms.support.Evidence.Kind.BVA;
import static com.fpms.support.Evidence.Kind.EP;

@DisplayName("FR-02 Login and logout - black-box (EP & 2-BVA)")
class Fr02LoginLogoutBlackBoxTest extends ApiTestSupport {

    private static final String FR = "FR-02";

    private Res attempt(String email, String password) {
        return post("/api/auth/login", null, Map.of("email", email, "password", password));
    }

    @Test
    void ep01_validCustomer() {
        bb(FR, EP, "EP-02-01", "Valid class: registered customer, correct password",
                "email=ahmad@example.com, password=Customer@123", "HTTP 200 - token issued, role CUSTOMER",
                attempt(CUSTOMER, CUSTOMER_PW), 200, null);
    }

    @Test
    void ep02_validAdmin() {
        Res r = attempt(ADMIN, ADMIN_PW);
        bb(FR, EP, "EP-02-02", "Valid class: administrator, correct password",
                "email=admin@fpms.local, password=Admin@123", "HTTP 200 - token issued, role ADMIN",
                r, 200, null, "ADMIN".equals(r.body().path("user").path("role").asText()));
    }

    @Test
    void ep03_wrongPassword() {
        bb(FR, EP, "EP-02-03", "Invalid class: correct email, wrong password",
                "email=ahmad@example.com, password=Wrong123", "HTTP 401 - UNAUTHORIZED (generic message)",
                attempt(CUSTOMER, "Wrong123"), 401, "UNAUTHORIZED");
    }

    @Test
    void ep04_unknownEmail() {
        bb(FR, EP, "EP-02-04", "Invalid class: email not registered",
                "email=nobody@example.com, password=Passw0rd", "HTTP 401 - UNAUTHORIZED (same generic message)",
                attempt("nobody@example.com", "Passw0rd"), 401, "UNAUTHORIZED");
    }

    @Test
    void ep05_blankCredentials() {
        bb(FR, EP, "EP-02-05", "Invalid class: blank email and password",
                "email='', password=''", "HTTP 400 - CREDENTIALS_REQUIRED",
                attempt("", ""), 400, "CREDENTIALS_REQUIRED");
    }

    @Test
    void ep06_deactivatedAccount() {
        patch("/api/admin/customers/" + userId(CUSTOMER2) + "/status", admin(), Map.of("enabled", false));
        bb(FR, EP, "EP-02-06", "Invalid class: account deactivated by admin",
                "email=lina@example.com (deactivated), password=Player@123", "HTTP 403 - FORBIDDEN (account deactivated)",
                attempt(CUSTOMER2, PLAYER_PW), 403, "FORBIDDEN");
    }

    @Test
    void ep07_logoutRevokesToken() {
        String token = customer();
        Res out = post("/api/auth/logout", token, null);
        Res after = get("/api/auth/me", token);
        bb(FR, EP, "EP-02-07", "Valid class: logout with a valid token, then reuse the token",
                "POST /api/auth/logout, then GET /api/auth/me with the same token",
                "HTTP 204 on logout; old token rejected with HTTP 401", after, 401, "UNAUTHORIZED", out.status() == 204);
    }

    @Test
    void ep08_emailCaseInsensitive() {
        bb(FR, EP, "EP-02-08", "Valid class: email typed in upper case",
                "email=AHMAD@EXAMPLE.COM, password=Customer@123", "HTTP 200 - token issued",
                attempt("AHMAD@EXAMPLE.COM", CUSTOMER_PW), 200, null);
    }

    @Test
    void bva01_fourFailuresThenSuccess() {
        for (int i = 0; i < 4; i++) {
            attempt(CUSTOMER, "Wrong123");
        }
        bb(FR, BVA, "BVA-02-01", "Failed attempts = 4 (lock threshold - 1)",
                "4 wrong passwords, then correct password", "HTTP 200 - login succeeds (not locked)",
                attempt(CUSTOMER, CUSTOMER_PW), 200, null);
    }

    @Test
    void bva02_fiveFailuresLocks() {
        for (int i = 0; i < 5; i++) {
            attempt(CUSTOMER, "Wrong123");
        }
        bb(FR, BVA, "BVA-02-02", "Failed attempts = 5 (lock threshold)",
                "5 wrong passwords, then correct password", "HTTP 423 - ACCOUNT_LOCKED for 15 minutes",
                attempt(CUSTOMER, CUSTOMER_PW), 423, "ACCOUNT_LOCKED");
    }

    @Test
    void bva03_passwordLength1() {
        bb(FR, BVA, "BVA-02-03", "Password length = 1 (shortest non-empty)",
                "email=ahmad@example.com, password=C", "HTTP 401 - UNAUTHORIZED",
                attempt(CUSTOMER, "C"), 401, "UNAUTHORIZED");
    }

    @Test
    void bva04_passwordLength0() {
        bb(FR, BVA, "BVA-02-04", "Password length = 0 (empty)",
                "email=ahmad@example.com, password=''", "HTTP 400 - CREDENTIALS_REQUIRED",
                attempt(CUSTOMER, ""), 400, "CREDENTIALS_REQUIRED");
    }
}
