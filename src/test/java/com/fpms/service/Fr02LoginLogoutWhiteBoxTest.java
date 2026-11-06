package com.fpms.service;

import com.fpms.config.AppProperties;
import com.fpms.domain.Role;
import com.fpms.domain.User;
import com.fpms.dto.AuthDtos.LoginRequest;
import com.fpms.repository.CustomerProfileRepository;
import com.fpms.repository.UserRepository;
import com.fpms.security.JwtAuthenticationFilter;
import com.fpms.security.JwtService;
import com.fpms.security.TokenRevocationService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static com.fpms.support.Evidence.Kind.BRANCH;
import static com.fpms.support.Evidence.Kind.STATEMENT;
import static com.fpms.support.WhiteBox.CLOCK;
import static com.fpms.support.WhiteBox.NOW;
import static com.fpms.support.WhiteBox.check;
import static com.fpms.support.WhiteBox.user;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** FR-02 Login / Logout - white-box tests of AuthService.login/logout, JwtService, token revocation and the JWT filter. */
class Fr02LoginLogoutWhiteBoxTest {

    private static final String FR = "FR-02";
    private static final PasswordEncoder ENCODER = new BCryptPasswordEncoder(4);
    private static final String HASH = ENCODER.encode("Secret123");

    private UserRepository users;
    private JwtService jwt;
    private TokenRevocationService revocation;
    private AuthService auth;
    private User account;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        jwt = new JwtService(Fr01RegistrationWhiteBoxTest.PROPS, CLOCK);
        revocation = new TokenRevocationService(CLOCK);
        auth = service(Fr01RegistrationWhiteBoxTest.PROPS);
        account = user(4, Role.CUSTOMER);
        account.setPasswordHash(HASH);
        when(users.findByEmailIgnoreCase("user4@example.com")).thenReturn(Optional.of(account));
        when(users.findById(4L)).thenReturn(Optional.of(account));
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private AuthService service(AppProperties props) {
        return new AuthService(users, mock(CustomerProfileRepository.class), ENCODER, jwt, revocation,
                mock(NotificationService.class), mock(AuditService.class), CLOCK, props);
    }

    private static LoginRequest login(String email, String password) {
        return new LoginRequest(email, password);
    }

    private String filter(String header) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (header != null) {
            request.addHeader("Authorization", header);
        }
        MockFilterChain chain = new MockFilterChain();
        new JwtAuthenticationFilter(jwt, revocation, users, CLOCK).doFilter(request, new MockHttpServletResponse(), chain);
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return (chain.getRequest() != null ? "chain continued, " : "chain stopped, ")
                + (a == null ? "anonymous" : "authenticated " + a.getAuthorities());
    }

    // ------------------------------------------------------------------ statement coverage

    @Test
    void sc01_missingCredentials() {
        check(FR, STATEMENT, "SC-02-01", "login: missing credentials statement", "req = null",
                "throws 400 CREDENTIALS_REQUIRED", () -> auth.login(null));
    }

    @Test
    void sc02_unknownEmail() {
        check(FR, STATEMENT, "SC-02-02", "login: unknown account statement", "nobody@example.com / Secret123",
                "throws 401 UNAUTHORIZED", () -> auth.login(login("nobody@example.com", "Secret123")));
    }

    @Test
    void sc03_lockedAccount() {
        account.setLockedUntil(NOW.plusMinutes(10));
        check(FR, STATEMENT, "SC-02-03", "login: locked account statement", "lockedUntil = now + 10 min",
                "throws 423 ACCOUNT_LOCKED", () -> auth.login(login("user4@example.com", "Secret123")));
    }

    @Test
    void sc04_wrongPasswordLocksAtLimit() {
        account.setFailedLoginAttempts(4);
        check(FR, STATEMENT, "SC-02-04", "login: wrong password statements incl. lockout block", "5th wrong password",
                "returns 401 UNAUTHORIZED, lockedUntil=2026-11-09T08:15, attempts=0", () -> {
                    String r = WhiteBoxOutcome.of(() -> auth.login(login("user4@example.com", "Wrong1234")));
                    return r + ", lockedUntil=" + account.getLockedUntil() + ", attempts=" + account.getFailedLoginAttempts();
                });
    }

    @Test
    void sc05_disabledAccount() {
        account.setEnabled(false);
        check(FR, STATEMENT, "SC-02-05", "login: deactivated account statement", "correct password, enabled = false",
                "throws 403 FORBIDDEN", () -> auth.login(login("user4@example.com", "Secret123")));
    }

    @Test
    void sc06_successfulLogin() {
        account.setFailedLoginAttempts(2);
        check(FR, STATEMENT, "SC-02-06", "login: success statements (reset counters, audit, issue token)",
                "user4@example.com / Secret123", "returns CUSTOMER attempts=0 token=true", () -> {
                    var r = auth.login(login(" user4@example.com ", "Secret123"));
                    return r.user().role() + " attempts=" + account.getFailedLoginAttempts() + " token=" + !r.token().isBlank();
                });
    }

    @Test
    void sc07_logoutRevokesToken() {
        check(FR, STATEMENT, "SC-02-07", "logout: revoke statement", "jti 'abc', expires in 1 h",
                "returns revoked=true", () -> {
                    auth.logout("abc", CLOCK.instant().plusSeconds(3600));
                    return "revoked=" + revocation.isRevoked("abc");
                });
    }

    @Test
    void sc08_filterAuthenticatesValidToken() throws Exception {
        String token = jwt.generate(account);
        check(FR, STATEMENT, "SC-02-08", "JwtAuthenticationFilter: authenticate() statements", "Bearer <valid token for user 4>",
                "returns chain continued, authenticated [ROLE_CUSTOMER]", () -> filter("Bearer " + token));
    }

    // ------------------------------------------------------------------ branch coverage

    @Test
    void bc01_emailNull() {
        check(FR, BRANCH, "BC-02-01", "login guard: email == null -> TRUE", "null / Secret123",
                "throws 400 CREDENTIALS_REQUIRED", () -> auth.login(login(null, "Secret123")));
    }

    @Test
    void bc02_emailBlank() {
        check(FR, BRANCH, "BC-02-02", "login guard: email.isBlank() -> TRUE", "'  ' / Secret123",
                "throws 400 CREDENTIALS_REQUIRED", () -> auth.login(login("  ", "Secret123")));
    }

    @Test
    void bc03_passwordNull() {
        check(FR, BRANCH, "BC-02-03", "login guard: password == null -> TRUE", "user4@example.com / null",
                "throws 400 CREDENTIALS_REQUIRED", () -> auth.login(login("user4@example.com", null)));
    }

    @Test
    void bc04_passwordEmpty() {
        check(FR, BRANCH, "BC-02-04", "login guard: password.isEmpty() -> TRUE", "user4@example.com / ''",
                "throws 400 CREDENTIALS_REQUIRED", () -> auth.login(login("user4@example.com", "")));
    }

    @Test
    void bc05_lockExpired() {
        account.setLockedUntil(NOW.minusMinutes(1));
        check(FR, BRANCH, "BC-02-05", "login: isLocked(now) -> FALSE (lock already expired)", "lockedUntil = now - 1 min",
                "returns lockedUntil=null", () -> {
                    auth.login(login("user4@example.com", "Secret123"));
                    return "lockedUntil=" + account.getLockedUntil();
                });
    }

    @Test
    void bc06_wrongPasswordBelowLimit() {
        account.setFailedLoginAttempts(3);
        check(FR, BRANCH, "BC-02-06", "login: attempts >= max -> FALSE (4th failure)", "4th wrong password",
                "returns 401 UNAUTHORIZED, lockedUntil=null, attempts=4", () -> {
                    String r = WhiteBoxOutcome.of(() -> auth.login(login("user4@example.com", "Wrong1234")));
                    return r + ", lockedUntil=" + account.getLockedUntil() + ", attempts=" + account.getFailedLoginAttempts();
                });
    }

    @Test
    void bc07_defaultSecurityProperties() {
        account.setFailedLoginAttempts(4);
        AuthService defaults = service(new AppProperties(null, null, null, null, null));
        check(FR, BRANCH, "BC-02-07", "constructor: props.security() == null -> defaults (5 attempts, 15 min)",
                "no security properties, 5th wrong password", "returns lockedUntil=2026-11-09T08:15", () -> {
                    WhiteBoxOutcome.of(() -> defaults.login(login("user4@example.com", "Wrong1234")));
                    return "lockedUntil=" + account.getLockedUntil();
                });
    }

    @Test
    void bc08_revokeNullIgnored() {
        check(FR, BRANCH, "BC-02-08", "TokenRevocationService: tokenId == null -> TRUE (ignored)", "revoke(null), isRevoked(null)",
                "returns false", () -> {
                    revocation.revoke(null, Instant.now(CLOCK).plusSeconds(60));
                    return revocation.isRevoked(null);
                });
    }

    @Test
    void bc09_expiredRevocationPurged() {
        check(FR, BRANCH, "BC-02-09", "TokenRevocationService: entry expiry before now -> removed", "jti 'old' expired 1 s ago",
                "returns false", () -> {
                    revocation.revoke("old", Instant.now(CLOCK).minusSeconds(1));
                    return revocation.isRevoked("old");
                });
    }

    @Test
    void bc10_jwtShortSecretAndDefaultExpiry() {
        check(FR, BRANCH, "BC-02-10", "JwtService: secret < 32 bytes -> ephemeral key; expirationMinutes <= 0 -> 480 min",
                "secret 'short', expiration 0", "returns 28800 s, token parses=true", () -> {
                    JwtService j = new JwtService(new AppProperties(new AppProperties.Jwt("short", 0), null, null, null, null), CLOCK);
                    return j.getExpirationSeconds() + " s, token parses=" + j.parse(j.generate(account)).isPresent();
                });
    }

    @Test
    void bc11_jwtNoConfig() {
        check(FR, BRANCH, "BC-02-11", "JwtService: props.jwt() == null -> ephemeral key and 480 min", "jwt properties absent",
                "returns 28800", () -> new JwtService(new AppProperties(null, null, null, null, null), CLOCK).getExpirationSeconds());
    }

    @Test
    void bc12_jwtParseInvalid() {
        check(FR, BRANCH, "BC-02-12", "JwtService.parse: JwtException caught -> empty", "'not-a-jwt'",
                "returns empty", () -> jwt.parse("not-a-jwt"));
    }

    @Test
    void bc13_jwtParseValid() {
        check(FR, BRANCH, "BC-02-13", "JwtService.parse: valid signature -> claims", "token for user 4",
                "returns 4 CUSTOMER", () -> {
                    Claims c = jwt.parse(jwt.generate(account)).orElseThrow();
                    return c.getSubject() + " " + c.get("role");
                });
    }

    @Test
    void bc14_filterNoHeader() throws Exception {
        check(FR, BRANCH, "BC-02-14", "filter: header == null -> TRUE", "no Authorization header",
                "returns chain continued, anonymous", () -> filter(null));
    }

    @Test
    void bc15_filterNotBearer() throws Exception {
        check(FR, BRANCH, "BC-02-15", "filter: startsWith('Bearer ') -> FALSE", "'Basic dXNlcjpwYXNz'",
                "returns chain continued, anonymous", () -> filter("Basic dXNlcjpwYXNz"));
    }

    @Test
    void bc16_filterRevokedToken() throws Exception {
        String token = jwt.generate(account);
        revocation.revoke(jwt.parse(token).orElseThrow().getId(), Instant.now(CLOCK).plusSeconds(3600));
        check(FR, BRANCH, "BC-02-16", "filter: isRevoked(jti) -> TRUE (logged-out token)", "Bearer <revoked token>",
                "returns chain continued, anonymous", () -> filter("Bearer " + token));
    }

    @Test
    void bc17_filterNonNumericSubject() throws Exception {
        User ghost = user(9, Role.CUSTOMER);
        ghost.setId(null);
        String token = jwt.generate(ghost);
        check(FR, BRANCH, "BC-02-17", "filter: subject not numeric -> NumberFormatException caught", "token with subject 'null'",
                "returns chain continued, anonymous", () -> filter("Bearer " + token));
    }

    @Test
    void bc18_filterDisabledUser() throws Exception {
        String token = jwt.generate(account);
        account.setEnabled(false);
        check(FR, BRANCH, "BC-02-18", "filter: user enabled -> FALSE", "valid token, account deactivated after login",
                "returns chain continued, anonymous", () -> filter("Bearer " + token));
    }

    @Test
    void bc19_filterLockedUser() throws Exception {
        String token = jwt.generate(account);
        account.setLockedUntil(NOW.plusMinutes(5));
        check(FR, BRANCH, "BC-02-19", "filter: user locked -> TRUE", "valid token, account locked",
                "returns chain continued, anonymous", () -> filter("Bearer " + token));
    }

    /** Converts an exception thrown by a nested call into the canonical outcome text (without the "throws" prefix). */
    private static final class WhiteBoxOutcome {
        static String of(com.fpms.support.WhiteBox.Action a) {
            return com.fpms.support.WhiteBox.outcome(a).replaceFirst("^throws ", "");
        }
    }
}
