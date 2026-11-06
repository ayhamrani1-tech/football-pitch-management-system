package com.fpms.service;

import com.fpms.config.AppProperties;
import com.fpms.domain.User;
import com.fpms.dto.AuthDtos.AuthResponse;
import com.fpms.dto.AuthDtos.RegisterRequest;
import com.fpms.repository.CustomerProfileRepository;
import com.fpms.repository.UserRepository;
import com.fpms.security.JwtService;
import com.fpms.security.TokenRevocationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static com.fpms.support.Evidence.Kind.BRANCH;
import static com.fpms.support.Evidence.Kind.STATEMENT;
import static com.fpms.support.WhiteBox.CLOCK;
import static com.fpms.support.WhiteBox.check;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** FR-01 Registration - white-box tests of ValidationRules and AuthService.register. */
class Fr01RegistrationWhiteBoxTest {

    private static final String FR = "FR-01";
    static final AppProperties PROPS = new AppProperties(
            new AppProperties.Jwt("unit-test-secret-value-that-is-long-enough-0123456789", 60),
            new AppProperties.Security(4, 5, 15), null, null, null);

    private UserRepository users;
    private CustomerProfileRepository profiles;
    private AuthService auth;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        profiles = mock(CustomerProfileRepository.class);
        auth = new AuthService(users, profiles, new BCryptPasswordEncoder(4), new JwtService(PROPS, CLOCK),
                new TokenRevocationService(CLOCK), mock(NotificationService.class), mock(AuditService.class), CLOCK, PROPS);
    }

    private static RegisterRequest valid() {
        return new RegisterRequest("Ahmad Nasser", "new.player@example.com", "+962 79-111-0009", "Secret123", "Secret123");
    }

    // ------------------------------------------------------------------ statement coverage

    @Test
    void sc01_allValidatorsHappyPath() {
        check(FR, STATEMENT, "SC-01-01", "validateRegistration: every validator reaches its final 'return null'",
                "Ahmad Nasser / new.player@example.com / +962 79-111-0009 / Secret123 x2", "returns no errors",
                () -> ValidationRules.validateRegistration("Ahmad Nasser", "new.player@example.com", "+962 79-111-0009",
                        "Secret123", "Secret123"));
    }

    @Test
    void sc02_everyValidatorReportsError() {
        check(FR, STATEMENT, "SC-01-02", "validateRegistration: putIfError stores an error for every field and the confirmation check",
                "name '', email 'x', phone 'abc', password 'short', confirm 'other'",
                "returns errors [confirmPassword, email, fullName, password, phone]",
                () -> ValidationRules.validateRegistration("", "x", "abc", "short", "other"));
    }

    @Test
    void sc03_registerNullBody() {
        check(FR, STATEMENT, "SC-01-03", "register: null request statement throws MALFORMED_REQUEST",
                "req = null", "throws 400 MALFORMED_REQUEST", () -> auth.register(null));
    }

    @Test
    void sc04_registerValidationFailure() {
        check(FR, STATEMENT, "SC-01-04", "register: field errors statement throws VALIDATION_FAILED",
                "fullName 'A', other fields valid", "throws 400 VALIDATION_FAILED [fullName]",
                () -> auth.register(new RegisterRequest("A", "new.player@example.com", "0791110009", "Secret123", "Secret123")));
    }

    @Test
    void sc05_registerDuplicateEmail() {
        when(users.existsByEmailIgnoreCase("new.player@example.com")).thenReturn(true);
        check(FR, STATEMENT, "SC-01-05", "register: duplicate e-mail statement throws EMAIL_IN_USE",
                "valid form, e-mail already registered", "throws 409 EMAIL_IN_USE", () -> auth.register(valid()));
    }

    @Test
    void sc06_registerSuccess() {
        check(FR, STATEMENT, "SC-01-06", "register: all success statements (save user + profile, notify, audit, issue token)",
                "valid form, new e-mail", "returns CUSTOMER +962791110009 token=true", () -> {
                    AuthResponse r = auth.register(valid());
                    verify(users).save(any(User.class));
                    verify(profiles).save(any());
                    return r.user().role() + " " + r.user().phone() + " token=" + (r.token() != null && !r.token().isBlank());
                });
    }

    // ------------------------------------------------------------------ branch coverage

    @Test
    void bc01_nameNull() {
        check(FR, BRANCH, "BC-01-01", "validateName: name == null -> TRUE", "null", "returns Full name is required",
                () -> ValidationRules.validateName(null));
    }

    @Test
    void bc02_nameBlank() {
        check(FR, BRANCH, "BC-01-02", "validateName: name.isBlank() -> TRUE", "'   '", "returns Full name is required",
                () -> ValidationRules.validateName("   "));
    }

    @Test
    void bc03_nameTooShort() {
        check(FR, BRANCH, "BC-01-03", "validateName: length < 2 -> TRUE", "'A'",
                "returns Full name must be between 2 and 100 characters", () -> ValidationRules.validateName("A"));
    }

    @Test
    void bc04_nameTooLong() {
        check(FR, BRANCH, "BC-01-04", "validateName: length > 100 -> TRUE", "'a' x 101",
                "returns Full name must be between 2 and 100 characters", () -> ValidationRules.validateName("a".repeat(101)));
    }

    @Test
    void bc05_namePatternFalse() {
        check(FR, BRANCH, "BC-01-05", "validateName: pattern match -> FALSE", "'J0hn'",
                "returns Full name may only contain letters, spaces, apostrophes, dots and hyphens",
                () -> ValidationRules.validateName("J0hn"));
    }

    @Test
    void bc06_emailMissing() {
        check(FR, BRANCH, "BC-01-06", "validateEmail: null/blank -> TRUE", "''", "returns Email is required",
                () -> ValidationRules.validateEmail(""));
    }

    @Test
    void bc07_emailTooLong() {
        check(FR, BRANCH, "BC-01-07", "validateEmail: length > 120 -> TRUE", "111 x 'a' + '@example.com' (123 chars)",
                "returns Email must not exceed 120 characters",
                () -> ValidationRules.validateEmail("a".repeat(111) + "@example.com"));
    }

    @Test
    void bc08_emailBadFormat() {
        check(FR, BRANCH, "BC-01-08", "validateEmail: pattern match -> FALSE", "'player@site'",
                "returns Email address format is invalid", () -> ValidationRules.validateEmail("player@site"));
    }

    @Test
    void bc09_phoneMissing() {
        check(FR, BRANCH, "BC-01-09", "validatePhone: null/blank -> TRUE", "null", "returns Phone number is required",
                () -> ValidationRules.validatePhone(null));
    }

    @Test
    void bc10_phoneNotDigits() {
        check(FR, BRANCH, "BC-01-10", "validatePhone: digits pattern -> FALSE", "'07911A0009'",
                "returns Phone number may only contain digits and an optional leading +",
                () -> ValidationRules.validatePhone("07911A0009"));
    }

    @Test
    void bc11_phoneWithPlusSevenDigits() {
        check(FR, BRANCH, "BC-01-11", "validatePhone: startsWith('+') -> TRUE and digit count within range", "'+1234567'",
                "returns null", () -> ValidationRules.validatePhone("+1234567"));
    }

    @Test
    void bc12_phoneTooFewDigits() {
        check(FR, BRANCH, "BC-01-12", "validatePhone: startsWith('+') -> FALSE, digits < 7 -> TRUE", "'123456'",
                "returns Phone number must contain between 7 and 15 digits", () -> ValidationRules.validatePhone("123456"));
    }

    @Test
    void bc13_phoneTooManyDigits() {
        check(FR, BRANCH, "BC-01-13", "validatePhone: digits > 15 -> TRUE", "'1234567890123456'",
                "returns Phone number must contain between 7 and 15 digits",
                () -> ValidationRules.validatePhone("1234567890123456"));
    }

    @Test
    void bc14_passwordEmpty() {
        check(FR, BRANCH, "BC-01-14", "validatePassword: null/empty -> TRUE", "''", "returns Password is required",
                () -> ValidationRules.validatePassword(""));
    }

    @Test
    void bc15_passwordTooLong() {
        check(FR, BRANCH, "BC-01-15", "validatePassword: length > 64 -> TRUE", "'a1' x 33 (66 chars)",
                "returns Password must be between 8 and 64 characters",
                () -> ValidationRules.validatePassword("a1".repeat(33)));
    }

    @Test
    void bc16_passwordNoDigit() {
        check(FR, BRANCH, "BC-01-16", "validatePassword: hasDigit -> FALSE", "'Password'",
                "returns Password must contain at least one letter and one digit",
                () -> ValidationRules.validatePassword("Password"));
    }

    @Test
    void bc17_passwordNoLetter() {
        check(FR, BRANCH, "BC-01-17", "validatePassword: hasLetter -> FALSE", "'12345678'",
                "returns Password must contain at least one letter and one digit",
                () -> ValidationRules.validatePassword("12345678"));
    }

    @Test
    void bc18_passwordSymbolCharacter() {
        check(FR, BRANCH, "BC-01-18", "validatePassword: character neither letter nor digit (both if-branches FALSE)",
                "'Abc-1234'", "returns null", () -> ValidationRules.validatePassword("Abc-1234"));
    }

    @Test
    void bc19_confirmationMismatch() {
        check(FR, BRANCH, "BC-01-19", "validateRegistration: password != null && !equals(confirm) -> TRUE",
                "valid fields, confirm 'Secret124'", "returns errors [confirmPassword]",
                () -> ValidationRules.validateRegistration("Ahmad Nasser", "a@example.com", "0791110009", "Secret123", "Secret124"));
    }

    @Test
    void bc20_passwordNullSkipsConfirmation() {
        check(FR, BRANCH, "BC-01-20", "validateRegistration: password == null -> confirmation check skipped",
                "valid fields, password null, confirm null", "returns errors [password]",
                () -> ValidationRules.validateRegistration("Ahmad Nasser", "a@example.com", "0791110009", null, null));
    }

    @Test
    void bc21_normalizeNulls() {
        check(FR, BRANCH, "BC-01-21", "normalizePhone / normalizeEmail: value == null -> TRUE", "null, null",
                "returns null|null",
                () -> ValidationRules.normalizePhone(null) + "|" + ValidationRules.normalizeEmail(null));
    }

    @Test
    void bc22_normalizeValues() {
        check(FR, BRANCH, "BC-01-22", "normalizePhone / normalizeEmail: value == null -> FALSE",
                "' 079-111 0009 ', ' Player@Example.COM '", "returns 0791110009|player@example.com",
                () -> ValidationRules.normalizePhone(" 079-111 0009 ") + "|" + ValidationRules.normalizeEmail(" Player@Example.COM "));
    }

    @Test
    void bc23_registerNewEmail() {
        check(FR, BRANCH, "BC-01-23", "register: errors.isEmpty() -> TRUE and existsByEmail -> FALSE",
                "valid form, new e-mail", "returns new.player@example.com", () -> {
                    String email = auth.register(valid()).user().email();
                    verify(users).existsByEmailIgnoreCase("new.player@example.com");
                    return email;
                });
    }

    @Test
    void bc24_registerDuplicateDoesNotSave() {
        when(users.existsByEmailIgnoreCase(any())).thenReturn(true);
        check(FR, BRANCH, "BC-01-24", "register: existsByEmail -> TRUE (no user saved)",
                "valid form, existing e-mail", "throws 409 EMAIL_IN_USE", () -> {
                    try {
                        return auth.register(valid());
                    } finally {
                        verify(users, never()).save(any());
                    }
                });
    }
}
