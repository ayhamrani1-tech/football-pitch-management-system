# Football Pitch Management System Final Report

## Test Execution and Coverage Summary

| Field | Value |
|---|---|
| **Execution completed (UTC)** | 2026-12-26T17:20:32+00:00 |
| **Evidence source** | Fresh Maven runtime artifacts (target/) |
| **Runtime** | Eclipse Adoptium 21.0.12.1 · Windows 11 10.0 |
| **Database for integration and BDD tests** | H2 in-memory in PostgreSQL compatibility mode is the test-profile default; Surefire records no JVM datasource override |

PostgreSQL is the application's deployment database. H2 compatibility mode does not execute the PostgreSQL-specific exclusion migration and is not proof of that database rule.

Booking integrity (JUnit): simultaneous overlapping bookings — Pass; concurrent booking versus a facility-wide block — Pass; native PostgreSQL exclusion constraint (SQLSTATE 23P01) — Pass.

**Surefire execution counts**

| Engine / suite | Total | Pass | Fail | Of which errors | Skipped |
|---|---|---|---|---|---|
| JUnit Jupiter tests | 795 | 795 | 0 | 0 | 0 |
| Cucumber scenario/example executions | 119 | 119 | 0 | 0 | 0 |
| Surefire total (JUnit Platform) | 914 | 914 | 0 | 0 | 0 |

_Cucumber uses its own JUnit Platform engine. Each executed outline example counts separately; Cucumber is included only once in the Surefire total._

Documented case verdicts (Evidence JSONL reconciled with Surefire): 758 cases; 758 pass, 0 fail, 0 not run. These are case IDs, not additional Surefire tests.

**Actual JaCoCo coverage**

| Counter | Covered | Missed | Total | Coverage | Build minimum | Status |
|---|---|---|---|---|---|---|
| Line | 2,226 | 45 | 2,271 | 98.02% | 80.00% | Met |
| Branch | 1,143 | 85 | 1,228 | 93.08% | 75.00% | Met |

_JaCoCo aggregates the instrumented application code from the same run. The statement and branch tables identify tested paths; they do not imply full coverage._

Classes with the most missed lines: com.fpms.exception.GlobalExceptionHandler (14 missed); com.fpms.web.AdminController (12 missed); com.fpms.service.AuditService (4 missed); com.fpms.config.DemoDataSeeder (3 missed); com.fpms.service.ImageStorageService (3 missed).

Classes with the most missed branches: com.fpms.service.ImageStorageService (14 missed); com.fpms.service.PitchService (9 missed); com.fpms.service.UserAdminService (9 missed); com.fpms.web.AdminController (8 missed); com.fpms.config.DemoDataSeeder (7 missed).

## Requirement #1: Full Description in BDD Format

### FR-01: User Registration

| Field | Value |
|---|---|
| **Actor(s)** | Visitor |
| **Description** | A visitor creates a customer account by entering a full name, an email address, a phone number, a password and the password confirmation. The system validates every field, stores the password as a BCrypt hash, creates an empty customer profile, sends a welcome notification and signs the new customer in by returning a JWT access token. |
| **Preconditions** | • The visitor is not signed in.<br>• The email address is not registered to another account. |
| **Expected rules** | • Full name: 2-100 characters, starts with a letter; letters, spaces, apostrophes, dots and hyphens only.<br>• Email: valid format, at most 120 characters, unique (case-insensitive).<br>• Phone: 7-15 digits, optional leading +, spaces and dashes allowed.<br>• Password: 8-64 characters containing at least one letter and one digit; confirmation must match.<br>• New accounts always receive the CUSTOMER role. |
| **Implementation mapping** | AuthController.register; AuthService.register; ValidationRules.validateRegistration |
| **Automated test mapping** | CucumberSuite → FR-01-registration.feature; Fr01RegistrationBlackBoxTest; Fr01RegistrationWhiteBoxTest |

#### Gherkin — FR-01-registration.feature

```gherkin
@FR-01
Feature: FR-01 User registration
  As a visitor
  I want to create a customer account
  So that I can reserve football pitches online

  Background:
    Given the facility has been reset with its demo data
    And I am a guest visitor

  Scenario: Visitor registers with valid details
    When I register with the following details:
      | fullName | Sami Odeh        |
      | email    | sami@example.com |
      | phone    | 0791234567       |
      | password | Passw0rd         |
    Then the response status should be 201
    And the response field "user.role" should be "CUSTOMER"
    And the response field "user.email" should be "sami@example.com"
    And the response field "token" should not be empty

  Scenario: Registration is refused when the email is already registered
    When I register with the following details:
      | fullName | Ahmad Two         |
      | email    | ahmad@example.com |
      | phone    | 0791234567        |
      | password | Passw0rd          |
    Then the response status should be 409
    And the error code should be "EMAIL_IN_USE"

  Scenario: Registration is refused for a malformed email address
    When I register with the following details:
      | fullName | Sami Odeh        |
      | email    | sami.example.com |
      | phone    | 0791234567       |
      | password | Passw0rd         |
    Then the response status should be 400
    And the error code should be "VALIDATION_FAILED"
    And the field errors should include "email"

  Scenario: Registration is refused when the password has no digit
    When I register with the following details:
      | fullName | Sami Odeh        |
      | email    | sami@example.com |
      | phone    | 0791234567       |
      | password | Password         |
    Then the response status should be 400
    And the field errors should include "password"

  Scenario: Registration is refused when the confirmation does not match
    When I register with the following details:
      | fullName        | Sami Odeh        |
      | email           | sami@example.com |
      | phone           | 0791234567       |
      | password        | Passw0rd         |
      | confirmPassword | Passw0rd!        |
    Then the response status should be 400
    And the field errors should include "confirmPassword"

  Scenario: The new customer can log in immediately after registering
    When I register with the following details:
      | fullName | Sami Odeh        |
      | email    | sami@example.com |
      | phone    | 0791234567       |
      | password | Passw0rd         |
    And I log in with email "sami@example.com" and password "Passw0rd"
    Then the response status should be 200
    And the response field "user.fullName" should be "Sami Odeh"
```

| Field | Value |
|---|---|
| **Cucumber executions** | • Visitor registers with valid details: 1 pass, 0 fail, 0 skipped<br>• Registration is refused when the email is already registered: 1 pass, 0 fail, 0 skipped<br>• Registration is refused for a malformed email address: 1 pass, 0 fail, 0 skipped<br>• Registration is refused when the password has no digit: 1 pass, 0 fail, 0 skipped<br>• Registration is refused when the confirmation does not match: 1 pass, 0 fail, 0 skipped<br>• The new customer can log in immediately after registering: 1 pass, 0 fail, 0 skipped |

**Table 1-1: Equivalent Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| EP-01-01 | Valid class: every field valid, email not registered | name=Sami Odeh, email=sami@example.com, phone=0791234567, password=Passw0rd | Pass — HTTP 201 - token issued, role=CUSTOMER | HTTP 201 - account created, token issued, role CUSTOMER |
| EP-01-02 | Invalid class: email already registered | email=ahmad@example.com (existing account) | Pass — HTTP 409 - EMAIL_IN_USE: An account with this email already exists | HTTP 409 - EMAIL_IN_USE |
| EP-01-03 | Invalid class: malformed email address | email=sami.example.com | Pass — HTTP 400 - VALIDATION_FAILED: Email address format is invalid [fields: email] | HTTP 400 - VALIDATION_FAILED (email format) |
| EP-01-04 | Invalid class: password has no digit | password=Password | Pass — HTTP 400 - VALIDATION_FAILED: Password must contain at least one letter and one digit [fields: password] | HTTP 400 - VALIDATION_FAILED (letter and digit required) |
| EP-01-05 | Invalid class: confirmation differs from password | password=Passw0rd, confirmPassword=Passw0rd! | Pass — HTTP 400 - VALIDATION_FAILED: Password confirmation does not match [fields: confirmPassword] | HTTP 400 - VALIDATION_FAILED (confirmation) |
| EP-01-06 | Invalid class: name contains digits | name=Sami 99 | Pass — HTTP 400 - VALIDATION_FAILED: Full name may only contain letters, spaces, apostrophes, dots and hyphens [fields: fullName] | HTTP 400 - VALIDATION_FAILED (name characters) |
| EP-01-07 | Invalid class: phone contains letters | phone=07ABC12345 | Pass — HTTP 400 - VALIDATION_FAILED: Phone number may only contain digits and an optional leading + [fields: phone] | HTTP 400 - VALIDATION_FAILED (phone characters) |
| EP-01-08 | Invalid class: all required fields empty | name='', email='', phone='', password='' | Pass — HTTP 400 - VALIDATION_FAILED: Full name is required [fields: phone, email, password, fullName] | HTTP 400 - VALIDATION_FAILED (all fields) |

**Table 1-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| BVA-01-01 | Name length = 1 (min - 1) | name=S | Pass — HTTP 400 - VALIDATION_FAILED: Full name must be between 2 and 100 characters [fields: fullName] | HTTP 400 - VALIDATION_FAILED |
| BVA-01-02 | Name length = 2 (min) | name=Sa | Pass — HTTP 201 - token issued, role=CUSTOMER | HTTP 201 - account created |
| BVA-01-03 | Name length = 100 (max) | name='A'+99x'a' (100 chars) | Pass — HTTP 201 - token issued, role=CUSTOMER | HTTP 201 - account created |
| BVA-01-04 | Name length = 101 (max + 1) | name='A'+100x'a' (101 chars) | Pass — HTTP 400 - VALIDATION_FAILED: Full name must be between 2 and 100 characters [fields: fullName] | HTTP 400 - VALIDATION_FAILED |
| BVA-01-05 | Password length = 7 (min - 1) | password=Pass123 | Pass — HTTP 400 - VALIDATION_FAILED: Password must be between 8 and 64 characters [fields: password] | HTTP 400 - VALIDATION_FAILED |
| BVA-01-06 | Password length = 8 (min) | password=Pass1234 | Pass — HTTP 201 - token issued, role=CUSTOMER | HTTP 201 - account created |
| BVA-01-07 | Password length = 64 (max) | password='P1'+62x'a' (64 chars) | Pass — HTTP 201 - token issued, role=CUSTOMER | HTTP 201 - account created |
| BVA-01-08 | Password length = 65 (max + 1) | password='P1'+63x'a' (65 chars) | Pass — HTTP 400 - VALIDATION_FAILED: Password must be between 8 and 64 characters [fields: password] | HTTP 400 - VALIDATION_FAILED |
| BVA-01-09 | Phone digits = 6 (min - 1) | phone=123456 | Pass — HTTP 400 - VALIDATION_FAILED: Phone number must contain between 7 and 15 digits [fields: phone] | HTTP 400 - VALIDATION_FAILED |
| BVA-01-10 | Phone digits = 7 (min) | phone=1234567 | Pass — HTTP 201 - token issued, role=CUSTOMER | HTTP 201 - account created |
| BVA-01-11 | Phone digits = 15 (max) | phone=+962791234567890 | Pass — HTTP 201 - token issued, role=CUSTOMER | HTTP 201 - account created |
| BVA-01-12 | Phone digits = 16 (max + 1) | phone=+9627912345678901 | Pass — HTTP 400 - VALIDATION_FAILED: Phone number must contain between 7 and 15 digits [fields: phone] | HTTP 400 - VALIDATION_FAILED |

**Table 1-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-01-01 | validateRegistration: every validator reaches its final 'return null'<br>Method: ValidationRules.validateRegistration<br>Test: Fr01RegistrationWhiteBoxTest.sc01_allValidatorsHappyPath | Ahmad Nasser / new.player@example.com / +962 79-111-0009 / Secret123 x2 | returns no errors | returns no errors | Pass |
| SC-01-02 | validateRegistration: putIfError stores an error for every field and the confirmation check<br>Method: ValidationRules.validateRegistration<br>Test: Fr01RegistrationWhiteBoxTest.sc02_everyValidatorReportsError | name '', email 'x', phone 'abc', password 'short', confirm 'other' | returns errors [confirmPassword, email, fullName, password, phone] | returns errors [confirmPassword, email, fullName, password, phone] | Pass |
| SC-01-03 | register: null request statement throws MALFORMED_REQUEST<br>Method: AuthService.register<br>Test: Fr01RegistrationWhiteBoxTest.sc03_registerNullBody | req = null | throws 400 MALFORMED_REQUEST | throws 400 MALFORMED_REQUEST | Pass |
| SC-01-04 | register: field errors statement throws VALIDATION_FAILED<br>Method: AuthService.register<br>Test: Fr01RegistrationWhiteBoxTest.sc04_registerValidationFailure | fullName 'A', other fields valid | throws 400 VALIDATION_FAILED [fullName] | throws 400 VALIDATION_FAILED [fullName] | Pass |
| SC-01-05 | register: duplicate e-mail statement throws EMAIL_IN_USE<br>Method: AuthService.register<br>Test: Fr01RegistrationWhiteBoxTest.sc05_registerDuplicateEmail | valid form, e-mail already registered | throws 409 EMAIL_IN_USE | throws 409 EMAIL_IN_USE | Pass |
| SC-01-06 | register: all success statements (save user + profile, notify, audit, issue token)<br>Method: AuthService.register<br>Test: Fr01RegistrationWhiteBoxTest.sc06_registerSuccess | valid form, new e-mail | returns CUSTOMER +962791110009 token=true | returns CUSTOMER +962791110009 token=true | Pass |

**Table 1-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-01-01 | validateName: name == null -&gt; TRUE<br>Method: ValidationRules.validateName<br>Test: Fr01RegistrationWhiteBoxTest.bc01_nameNull | null | returns Full name is required | returns Full name is required | Pass |
| BC-01-02 | validateName: name.isBlank() -&gt; TRUE<br>Method: ValidationRules.validateName<br>Test: Fr01RegistrationWhiteBoxTest.bc02_nameBlank | '   ' | returns Full name is required | returns Full name is required | Pass |
| BC-01-03 | validateName: length &lt; 2 -&gt; TRUE<br>Method: ValidationRules.validateName<br>Test: Fr01RegistrationWhiteBoxTest.bc03_nameTooShort | 'A' | returns Full name must be between 2 and 100 characters | returns Full name must be between 2 and 100 characters | Pass |
| BC-01-04 | validateName: length &gt; 100 -&gt; TRUE<br>Method: ValidationRules.validateName<br>Test: Fr01RegistrationWhiteBoxTest.bc04_nameTooLong | 'a' x 101 | returns Full name must be between 2 and 100 characters | returns Full name must be between 2 and 100 characters | Pass |
| BC-01-05 | validateName: pattern match -&gt; FALSE<br>Method: ValidationRules.validateName<br>Test: Fr01RegistrationWhiteBoxTest.bc05_namePatternFalse | 'J0hn' | returns Full name may only contain letters, spaces, apostrophes, dots and hyphens | returns Full name may only contain letters, spaces, apostrophes, dots and hyphens | Pass |
| BC-01-06 | validateEmail: null/blank -&gt; TRUE<br>Method: ValidationRules.validateEmail<br>Test: Fr01RegistrationWhiteBoxTest.bc06_emailMissing | '' | returns Email is required | returns Email is required | Pass |
| BC-01-07 | validateEmail: length &gt; 120 -&gt; TRUE<br>Method: ValidationRules.validateEmail<br>Test: Fr01RegistrationWhiteBoxTest.bc07_emailTooLong | 111 x 'a' + '@example.com' (123 chars) | returns Email must not exceed 120 characters | returns Email must not exceed 120 characters | Pass |
| BC-01-08 | validateEmail: pattern match -&gt; FALSE<br>Method: ValidationRules.validateEmail<br>Test: Fr01RegistrationWhiteBoxTest.bc08_emailBadFormat | 'player@site' | returns Email address format is invalid | returns Email address format is invalid | Pass |
| BC-01-09 | validatePhone: null/blank -&gt; TRUE<br>Method: ValidationRules.validatePhone<br>Test: Fr01RegistrationWhiteBoxTest.bc09_phoneMissing | null | returns Phone number is required | returns Phone number is required | Pass |
| BC-01-10 | validatePhone: digits pattern -&gt; FALSE<br>Method: ValidationRules.validatePhone<br>Test: Fr01RegistrationWhiteBoxTest.bc10_phoneNotDigits | '07911A0009' | returns Phone number may only contain digits and an optional leading + | returns Phone number may only contain digits and an optional leading + | Pass |
| BC-01-11 | validatePhone: startsWith('+') -&gt; TRUE and digit count within range<br>Method: ValidationRules.validatePhone<br>Test: Fr01RegistrationWhiteBoxTest.bc11_phoneWithPlusSevenDigits | '+1234567' | returns null | returns null | Pass |
| BC-01-12 | validatePhone: startsWith('+') -&gt; FALSE, digits &lt; 7 -&gt; TRUE<br>Method: ValidationRules.validatePhone<br>Test: Fr01RegistrationWhiteBoxTest.bc12_phoneTooFewDigits | '123456' | returns Phone number must contain between 7 and 15 digits | returns Phone number must contain between 7 and 15 digits | Pass |
| BC-01-13 | validatePhone: digits &gt; 15 -&gt; TRUE<br>Method: ValidationRules.validatePhone<br>Test: Fr01RegistrationWhiteBoxTest.bc13_phoneTooManyDigits | '1234567890123456' | returns Phone number must contain between 7 and 15 digits | returns Phone number must contain between 7 and 15 digits | Pass |
| BC-01-14 | validatePassword: null/empty -&gt; TRUE<br>Method: ValidationRules.validatePassword<br>Test: Fr01RegistrationWhiteBoxTest.bc14_passwordEmpty | '' | returns Password is required | returns Password is required | Pass |
| BC-01-15 | validatePassword: length &gt; 64 -&gt; TRUE<br>Method: ValidationRules.validatePassword<br>Test: Fr01RegistrationWhiteBoxTest.bc15_passwordTooLong | 'a1' x 33 (66 chars) | returns Password must be between 8 and 64 characters | returns Password must be between 8 and 64 characters | Pass |
| BC-01-16 | validatePassword: hasDigit -&gt; FALSE<br>Method: ValidationRules.validatePassword<br>Test: Fr01RegistrationWhiteBoxTest.bc16_passwordNoDigit | 'Password' | returns Password must contain at least one letter and one digit | returns Password must contain at least one letter and one digit | Pass |
| BC-01-17 | validatePassword: hasLetter -&gt; FALSE<br>Method: ValidationRules.validatePassword<br>Test: Fr01RegistrationWhiteBoxTest.bc17_passwordNoLetter | '12345678' | returns Password must contain at least one letter and one digit | returns Password must contain at least one letter and one digit | Pass |
| BC-01-18 | validatePassword: character neither letter nor digit (both if-branches FALSE)<br>Method: ValidationRules.validatePassword<br>Test: Fr01RegistrationWhiteBoxTest.bc18_passwordSymbolCharacter | 'Abc-1234' | returns null | returns null | Pass |
| BC-01-19 | validateRegistration: password != null &amp;&amp; !equals(confirm) -&gt; TRUE<br>Method: ValidationRules.validateRegistration<br>Test: Fr01RegistrationWhiteBoxTest.bc19_confirmationMismatch | valid fields, confirm 'Secret124' | returns errors [confirmPassword] | returns errors [confirmPassword] | Pass |
| BC-01-20 | validateRegistration: password == null -&gt; confirmation check skipped<br>Method: ValidationRules.validateRegistration<br>Test: Fr01RegistrationWhiteBoxTest.bc20_passwordNullSkipsConfirmation | valid fields, password null, confirm null | returns errors [password] | returns errors [password] | Pass |
| BC-01-21 | normalizePhone / normalizeEmail: value == null -&gt; TRUE<br>Method: ValidationRules.normalizePhone / ValidationRules.normalizeEmail<br>Test: Fr01RegistrationWhiteBoxTest.bc21_normalizeNulls | null, null | returns null\|null | returns null\|null | Pass |
| BC-01-22 | normalizePhone / normalizeEmail: value == null -&gt; FALSE<br>Method: ValidationRules.normalizePhone / ValidationRules.normalizeEmail<br>Test: Fr01RegistrationWhiteBoxTest.bc22_normalizeValues | ' 079-111 0009 ', ' Player@Example.COM ' | returns 0791110009\|player@example.com | returns 0791110009\|player@example.com | Pass |
| BC-01-23 | register: errors.isEmpty() -&gt; TRUE and existsByEmail -&gt; FALSE<br>Method: AuthService.register<br>Test: Fr01RegistrationWhiteBoxTest.bc23_registerNewEmail | valid form, new e-mail | returns new.player@example.com | returns new.player@example.com | Pass |
| BC-01-24 | register: existsByEmail -&gt; TRUE (no user saved)<br>Method: AuthService.register<br>Test: Fr01RegistrationWhiteBoxTest.bc24_registerDuplicateDoesNotSave | valid form, existing e-mail | throws 409 EMAIL_IN_USE | throws 409 EMAIL_IN_USE | Pass |

## Requirement #2: Full Description in BDD Format

### FR-02: Login and Logout

| Field | Value |
|---|---|
| **Actor(s)** | Customer, Employee, Administrator |
| **Description** | A registered user signs in with email and password and receives a signed JWT (HMAC-SHA256, configurable lifetime of 480 minutes by default) containing the user id, role and a unique token id. Wrong credentials produce one generic message so that the existence of an account is not revealed. After five consecutive failures the account is locked for 15 minutes. Logging out revokes the token id so that the same token can no longer be used. |
| **Preconditions** | • The user account exists and is enabled (for successful login).<br>• For logout, the user holds a valid token. |
| **Expected rules** | • Email comparison is case-insensitive.<br>• Missing or blank email and missing or empty password are rejected with CREDENTIALS_REQUIRED.<br>• By default the fifth consecutive failure starts a 15-minute lock and still returns HTTP 401; subsequent login attempts during the lock return HTTP 423 ACCOUNT_LOCKED.<br>• Deactivated accounts cannot sign in (HTTP 403 for otherwise valid credentials).<br>• Revoked, expired, invalid or disabled-user tokens do not authenticate. |
| **Implementation mapping** | AuthController.login/logout/me; AuthService.login/logout; JwtService; JwtAuthenticationFilter; TokenRevocationService |
| **Automated test mapping** | CucumberSuite → FR-02-login-logout.feature; Fr02LoginLogoutBlackBoxTest; Fr02LoginLogoutWhiteBoxTest |

#### Gherkin — FR-02-login-logout.feature

```gherkin
@FR-02
Feature: FR-02 Login and logout
  As a registered user
  I want to sign in securely and sign out again
  So that only I can use my account

  Background:
    Given the facility has been reset with its demo data
    And I am a guest visitor

  Scenario: Customer logs in with correct credentials
    When I log in with email "ahmad@example.com" and password "Customer@123"
    Then the response status should be 200
    And the response field "user.role" should be "CUSTOMER"
    And the response field "token" should not be empty

  Scenario: Login with a wrong password is rejected with a generic message
    When I log in with email "ahmad@example.com" and password "Wrong123"
    Then the response status should be 401
    And the error code should be "UNAUTHORIZED"

  Scenario: Login with blank credentials is rejected
    When I log in with email "" and password ""
    Then the response status should be 400
    And the error code should be "CREDENTIALS_REQUIRED"

  Scenario: The account is locked after five failed attempts
    When I log in with email "ahmad@example.com" and a wrong password 5 times
    And I log in with email "ahmad@example.com" and password "Customer@123"
    Then the response status should be 423
    And the error code should be "ACCOUNT_LOCKED"

  Scenario: A token can no longer be used after logout
    Given I am logged in as "customer Ahmad"
    When I log out
    Then the response status should be 204
    When I send a GET request to "/api/auth/me"
    Then the response status should be 401
    And the error code should be "UNAUTHORIZED"
```

| Field | Value |
|---|---|
| **Cucumber executions** | • Customer logs in with correct credentials: 1 pass, 0 fail, 0 skipped<br>• Login with a wrong password is rejected with a generic message: 1 pass, 0 fail, 0 skipped<br>• Login with blank credentials is rejected: 1 pass, 0 fail, 0 skipped<br>• The account is locked after five failed attempts: 1 pass, 0 fail, 0 skipped<br>• A token can no longer be used after logout: 1 pass, 0 fail, 0 skipped |

**Table 2-1: Equivalent Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| EP-02-01 | Valid class: registered customer, correct password | email=ahmad@example.com, password=Customer@123 | Pass — HTTP 200 - token issued, role=CUSTOMER | HTTP 200 - token issued, role CUSTOMER |
| EP-02-02 | Valid class: administrator, correct password | email=admin@fpms.local, password=Admin@123 | Pass — HTTP 200 - token issued, role=ADMIN; response checks passed | HTTP 200 - token issued, role ADMIN |
| EP-02-03 | Invalid class: correct email, wrong password | email=ahmad@example.com, password=Wrong123 | Pass — HTTP 401 - UNAUTHORIZED: Invalid email or password | HTTP 401 - UNAUTHORIZED (generic message) |
| EP-02-04 | Invalid class: email not registered | email=nobody@example.com, password=Passw0rd | Pass — HTTP 401 - UNAUTHORIZED: Invalid email or password | HTTP 401 - UNAUTHORIZED (same generic message) |
| EP-02-05 | Invalid class: blank email and password | email='', password='' | Pass — HTTP 400 - CREDENTIALS_REQUIRED: Email and password are required | HTTP 400 - CREDENTIALS_REQUIRED |
| EP-02-06 | Invalid class: account deactivated by admin | email=lina@example.com (deactivated), password=Player@123 | Pass — HTTP 403 - FORBIDDEN: This account has been deactivated. Please contact the facility. | HTTP 403 - FORBIDDEN (account deactivated) |
| EP-02-07 | Valid class: logout with a valid token, then reuse the token | POST /api/auth/logout, then GET /api/auth/me with the same token | Pass — HTTP 401 - UNAUTHORIZED: Authentication is required. Please log in.; response checks passed | HTTP 204 on logout; old token rejected with HTTP 401 |
| EP-02-08 | Valid class: email typed in upper case | email=AHMAD@EXAMPLE.COM, password=Customer@123 | Pass — HTTP 200 - token issued, role=CUSTOMER | HTTP 200 - token issued |

**Table 2-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| BVA-02-01 | Failed attempts = 4 (lock threshold - 1) | 4 wrong passwords, then correct password | Pass — HTTP 200 - token issued, role=CUSTOMER | HTTP 200 - login succeeds (not locked) |
| BVA-02-02 | Failed attempts = 5 (lock threshold) | 5 wrong passwords, then correct password | Pass — HTTP 423 - ACCOUNT_LOCKED: Too many failed attempts. The account is locked until 08:15. | HTTP 423 - ACCOUNT_LOCKED for 15 minutes |
| BVA-02-03 | Password length = 1 (shortest non-empty) | email=ahmad@example.com, password=C | Pass — HTTP 401 - UNAUTHORIZED: Invalid email or password | HTTP 401 - UNAUTHORIZED |
| BVA-02-04 | Password length = 0 (empty) | email=ahmad@example.com, password='' | Pass — HTTP 400 - CREDENTIALS_REQUIRED: Email and password are required | HTTP 400 - CREDENTIALS_REQUIRED |

**Table 2-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-02-01 | login: missing credentials statement<br>Method: AuthService.login<br>Test: Fr02LoginLogoutWhiteBoxTest.sc01_missingCredentials | req = null | throws 400 CREDENTIALS_REQUIRED | throws 400 CREDENTIALS_REQUIRED | Pass |
| SC-02-02 | login: unknown account statement<br>Method: AuthService.login<br>Test: Fr02LoginLogoutWhiteBoxTest.sc02_unknownEmail | nobody@example.com / Secret123 | throws 401 UNAUTHORIZED | throws 401 UNAUTHORIZED | Pass |
| SC-02-03 | login: locked account statement<br>Method: AuthService.login<br>Test: Fr02LoginLogoutWhiteBoxTest.sc03_lockedAccount | lockedUntil = now + 10 min | throws 423 ACCOUNT_LOCKED | throws 423 ACCOUNT_LOCKED | Pass |
| SC-02-04 | login: wrong password statements incl. lockout block<br>Method: AuthService.login<br>Test: Fr02LoginLogoutWhiteBoxTest.sc04_wrongPasswordLocksAtLimit | 5th wrong password | returns 401 UNAUTHORIZED, lockedUntil=2026-11-09T08:15, attempts=0 | returns 401 UNAUTHORIZED, lockedUntil=2026-11-09T08:15, attempts=0 | Pass |
| SC-02-05 | login: deactivated account statement<br>Method: AuthService.login<br>Test: Fr02LoginLogoutWhiteBoxTest.sc05_disabledAccount | correct password, enabled = false | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |
| SC-02-06 | login: success statements (reset counters, audit, issue token)<br>Method: AuthService.login<br>Test: Fr02LoginLogoutWhiteBoxTest.sc06_successfulLogin | user4@example.com / Secret123 | returns CUSTOMER attempts=0 token=true | returns CUSTOMER attempts=0 token=true | Pass |
| SC-02-07 | logout: revoke statement<br>Method: AuthService.logout<br>Test: Fr02LoginLogoutWhiteBoxTest.sc07_logoutRevokesToken | jti 'abc', expires in 1 h | returns revoked=true | returns revoked=true | Pass |
| SC-02-08 | JwtAuthenticationFilter: authenticate() statements<br>Method: JwtAuthenticationFilter.doFilterInternal / JwtAuthenticationFilter.authenticate<br>Test: Fr02LoginLogoutWhiteBoxTest.sc08_filterAuthenticatesValidToken | Bearer &lt;valid token for user 4&gt; | returns chain continued, authenticated [ROLE_CUSTOMER] | returns chain continued, authenticated [ROLE_CUSTOMER] | Pass |

**Table 2-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-02-01 | login guard: email == null -&gt; TRUE<br>Method: AuthService.login<br>Test: Fr02LoginLogoutWhiteBoxTest.bc01_emailNull | null / Secret123 | throws 400 CREDENTIALS_REQUIRED | throws 400 CREDENTIALS_REQUIRED | Pass |
| BC-02-02 | login guard: email.isBlank() -&gt; TRUE<br>Method: AuthService.login<br>Test: Fr02LoginLogoutWhiteBoxTest.bc02_emailBlank | '  ' / Secret123 | throws 400 CREDENTIALS_REQUIRED | throws 400 CREDENTIALS_REQUIRED | Pass |
| BC-02-03 | login guard: password == null -&gt; TRUE<br>Method: AuthService.login<br>Test: Fr02LoginLogoutWhiteBoxTest.bc03_passwordNull | user4@example.com / null | throws 400 CREDENTIALS_REQUIRED | throws 400 CREDENTIALS_REQUIRED | Pass |
| BC-02-04 | login guard: password.isEmpty() -&gt; TRUE<br>Method: AuthService.login<br>Test: Fr02LoginLogoutWhiteBoxTest.bc04_passwordEmpty | user4@example.com / '' | throws 400 CREDENTIALS_REQUIRED | throws 400 CREDENTIALS_REQUIRED | Pass |
| BC-02-05 | login: isLocked(now) -&gt; FALSE (lock already expired)<br>Method: AuthService.login<br>Test: Fr02LoginLogoutWhiteBoxTest.bc05_lockExpired | lockedUntil = now - 1 min | returns lockedUntil=null | returns lockedUntil=null | Pass |
| BC-02-06 | login: attempts &gt;= max -&gt; FALSE (4th failure)<br>Method: AuthService.login<br>Test: Fr02LoginLogoutWhiteBoxTest.bc06_wrongPasswordBelowLimit | 4th wrong password | returns 401 UNAUTHORIZED, lockedUntil=null, attempts=4 | returns 401 UNAUTHORIZED, lockedUntil=null, attempts=4 | Pass |
| BC-02-07 | constructor: props.security() == null -&gt; defaults (5 attempts, 15 min)<br>Method: AuthService.AuthService<br>Test: Fr02LoginLogoutWhiteBoxTest.bc07_defaultSecurityProperties | no security properties, 5th wrong password | returns lockedUntil=2026-11-09T08:15 | returns lockedUntil=2026-11-09T08:15 | Pass |
| BC-02-08 | TokenRevocationService: tokenId == null -&gt; TRUE (ignored)<br>Method: TokenRevocationService.revoke / TokenRevocationService.isRevoked<br>Test: Fr02LoginLogoutWhiteBoxTest.bc08_revokeNullIgnored | revoke(null), isRevoked(null) | returns false | returns false | Pass |
| BC-02-09 | TokenRevocationService: entry expiry before now -&gt; removed<br>Method: TokenRevocationService.isRevoked<br>Test: Fr02LoginLogoutWhiteBoxTest.bc09_expiredRevocationPurged | jti 'old' expired 1 s ago | returns false | returns false | Pass |
| BC-02-10 | JwtService: secret &lt; 32 bytes -&gt; ephemeral key; expirationMinutes &lt;= 0 -&gt; 480 min<br>Method: JwtService.JwtService<br>Test: Fr02LoginLogoutWhiteBoxTest.bc10_jwtShortSecretAndDefaultExpiry | secret 'short', expiration 0 | returns 28800 s, token parses=true | returns 28800 s, token parses=true | Pass |
| BC-02-11 | JwtService: props.jwt() == null -&gt; ephemeral key and 480 min<br>Method: JwtService.JwtService<br>Test: Fr02LoginLogoutWhiteBoxTest.bc11_jwtNoConfig | jwt properties absent | returns 28800 | returns 28800 | Pass |
| BC-02-12 | JwtService.parse: JwtException caught -&gt; empty<br>Method: JwtService.parse<br>Test: Fr02LoginLogoutWhiteBoxTest.bc12_jwtParseInvalid | 'not-a-jwt' | returns empty | returns empty | Pass |
| BC-02-13 | JwtService.parse: valid signature -&gt; claims<br>Method: JwtService.parse<br>Test: Fr02LoginLogoutWhiteBoxTest.bc13_jwtParseValid | token for user 4 | returns 4 CUSTOMER | returns 4 CUSTOMER | Pass |
| BC-02-14 | filter: header == null -&gt; TRUE<br>Method: JwtAuthenticationFilter.doFilterInternal / JwtAuthenticationFilter.authenticate<br>Test: Fr02LoginLogoutWhiteBoxTest.bc14_filterNoHeader | no Authorization header | returns chain continued, anonymous | returns chain continued, anonymous | Pass |
| BC-02-15 | filter: startsWith('Bearer ') -&gt; FALSE<br>Method: JwtAuthenticationFilter.doFilterInternal / JwtAuthenticationFilter.authenticate<br>Test: Fr02LoginLogoutWhiteBoxTest.bc15_filterNotBearer | 'Basic dXNlcjpwYXNz' | returns chain continued, anonymous | returns chain continued, anonymous | Pass |
| BC-02-16 | filter: isRevoked(jti) -&gt; TRUE (logged-out token)<br>Method: JwtAuthenticationFilter.doFilterInternal / JwtAuthenticationFilter.authenticate<br>Test: Fr02LoginLogoutWhiteBoxTest.bc16_filterRevokedToken | Bearer &lt;revoked token&gt; | returns chain continued, anonymous | returns chain continued, anonymous | Pass |
| BC-02-17 | filter: subject not numeric -&gt; NumberFormatException caught<br>Method: JwtAuthenticationFilter.doFilterInternal / JwtAuthenticationFilter.authenticate<br>Test: Fr02LoginLogoutWhiteBoxTest.bc17_filterNonNumericSubject | token with subject 'null' | returns chain continued, anonymous | returns chain continued, anonymous | Pass |
| BC-02-18 | filter: user enabled -&gt; FALSE<br>Method: JwtAuthenticationFilter.doFilterInternal / JwtAuthenticationFilter.authenticate<br>Test: Fr02LoginLogoutWhiteBoxTest.bc18_filterDisabledUser | valid token, account deactivated after login | returns chain continued, anonymous | returns chain continued, anonymous | Pass |
| BC-02-19 | filter: user locked -&gt; TRUE<br>Method: JwtAuthenticationFilter.doFilterInternal / JwtAuthenticationFilter.authenticate<br>Test: Fr02LoginLogoutWhiteBoxTest.bc19_filterLockedUser | valid token, account locked | returns chain continued, anonymous | returns chain continued, anonymous | Pass |

## Requirement #3: Full Description in BDD Format

### FR-03: Manage Customer Profile

| Field | Value |
|---|---|
| **Actor(s)** | Customer |
| **Description** | A signed-in customer views the profile (account details plus total bookings, upcoming bookings and unread notifications), updates name, phone, city, date of birth and preferred position, and changes the password after confirming the current one. |
| **Preconditions** | • The customer is signed in with a valid token. |
| **Expected rules** | • The updated name and phone must pass registration field validation. Trimmed city and preferred position have maxima of 60 and 30 characters; blank optional text is stored as null.<br>• If supplied, date of birth must give an age between 10 and 100 years and cannot be in the future.<br>• Password change requires the correct current password; the new password follows the registration rules, must differ from the current one, and must match its confirmation. |
| **Implementation mapping** | CustomerController.profile/updateProfile/changePassword; ProfileService.get/update/validateProfile/changePassword; ValidationRules.validateName/validatePhone/validatePassword |
| **Automated test mapping** | CucumberSuite → FR-03-profile.feature; Fr03ProfileBlackBoxTest; Fr03ProfileWhiteBoxTest |

#### Gherkin — FR-03-profile.feature

```gherkin
@FR-03
Feature: FR-03 Manage customer profile
  As a customer
  I want to view and update my personal details and password
  So that the facility can contact me and my account stays secure

  Background:
    Given the facility has been reset with its demo data

  Scenario: Customer views the profile with booking statistics
    Given I am logged in as "customer Ahmad"
    When I send a GET request to "/api/profile"
    Then the response status should be 200
    And the response field "user.email" should be "ahmad@example.com"
    And the response field "totalBookings" should be "0"

  Scenario: Profile cannot be viewed without logging in
    Given I am a guest visitor
    When I send a GET request to "/api/profile"
    Then the response status should be 401
    And the error code should be "UNAUTHORIZED"

  Scenario: Customer updates the profile with valid details
    Given I am logged in as "customer Ahmad"
    When I send a PUT request to "/api/profile" with:
      """
      {"fullName": "Ahmad Nasser", "phone": "0791110001", "city": "Irbid",
       "dateOfBirth": "1995-05-10", "preferredPosition": "Goalkeeper"}
      """
    Then the response status should be 200
    And the response field "city" should be "Irbid"
    And the response field "preferredPosition" should be "Goalkeeper"

  Scenario: A date of birth in the future is rejected
    Given I am logged in as "customer Ahmad"
    When I send a PUT request to "/api/profile" with:
      """
      {"fullName": "Ahmad Nasser", "phone": "0791110001", "city": "Amman", "dateOfBirth": "2027-01-01"}
      """
    Then the response status should be 400
    And the field errors should include "dateOfBirth"

  Scenario: Customer changes the password and logs in with the new one
    Given I am logged in as "customer Ahmad"
    When I send a PUT request to "/api/profile/password" with:
      """
      {"currentPassword": "Customer@123", "newPassword": "NewPass123", "confirmPassword": "NewPass123"}
      """
    Then the response status should be 200
    When I log in with email "ahmad@example.com" and password "NewPass123"
    Then the response status should be 200

  Scenario: Password change is refused when the current password is wrong
    Given I am logged in as "customer Ahmad"
    When I send a PUT request to "/api/profile/password" with:
      """
      {"currentPassword": "Wrong123", "newPassword": "NewPass123", "confirmPassword": "NewPass123"}
      """
    Then the response status should be 400
    And the field errors should include "currentPassword"
```

| Field | Value |
|---|---|
| **Cucumber executions** | • Customer views the profile with booking statistics: 1 pass, 0 fail, 0 skipped<br>• Profile cannot be viewed without logging in: 1 pass, 0 fail, 0 skipped<br>• Customer updates the profile with valid details: 1 pass, 0 fail, 0 skipped<br>• A date of birth in the future is rejected: 1 pass, 0 fail, 0 skipped<br>• Customer changes the password and logs in with the new one: 1 pass, 0 fail, 0 skipped<br>• Password change is refused when the current password is wrong: 1 pass, 0 fail, 0 skipped |

**Table 3-1: Equivalent Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| EP-03-01 | Valid class: authenticated customer views profile | GET /api/profile with customer token | Pass — HTTP 200 | HTTP 200 - profile with account and statistics |
| EP-03-02 | Invalid class: no authentication token | GET /api/profile without token | Pass — HTTP 401 - UNAUTHORIZED: Authentication is required. Please log in. | HTTP 401 - UNAUTHORIZED |
| EP-03-03 | Valid class: all profile fields valid | phone=0791110001, city=Irbid, dateOfBirth=1995-05-10, position=Goalkeeper | Pass — HTTP 200 | HTTP 200 - profile updated |
| EP-03-04 | Invalid class: phone not numeric | phone=abc | Pass — HTTP 400 - VALIDATION_FAILED: Phone number may only contain digits and an optional leading + [fields: phone] | HTTP 400 - VALIDATION_FAILED (phone) |
| EP-03-05 | Valid class: correct current password, valid new password | current=Customer@123, new=NewPass123, confirm=NewPass123 | Pass — HTTP 200 - message=Password changed successfully; response checks passed | HTTP 200 - password changed; login with new password succeeds |
| EP-03-06 | Invalid class: current password incorrect | current=Wrong123, new=NewPass123 | Pass — HTTP 400 - VALIDATION_FAILED: Current password is incorrect [fields: currentPassword] | HTTP 400 - VALIDATION_FAILED (currentPassword) |
| EP-03-07 | Invalid class: new password equals current password | current=Customer@123, new=Customer@123 | Pass — HTTP 400 - VALIDATION_FAILED: New password must be different from the current password [fields: newPassword] | HTTP 400 - VALIDATION_FAILED (newPassword) |
| EP-03-08 | Invalid class: date of birth in the future | dateOfBirth=2027-01-01 | Pass — HTTP 400 - VALIDATION_FAILED: Age must be between 10 and 100 years [fields: dateOfBirth] | HTTP 400 - VALIDATION_FAILED (dateOfBirth) |

**Table 3-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| BVA-03-01 | Age = 9 years 364 days (min - 1 day), today 2026-11-09 | dateOfBirth=2016-11-10 | Pass — HTTP 400 - VALIDATION_FAILED: Age must be between 10 and 100 years [fields: dateOfBirth] | HTTP 400 - VALIDATION_FAILED |
| BVA-03-02 | Age = exactly 10 years (min) | dateOfBirth=2016-11-09 | Pass — HTTP 200 | HTTP 200 - profile updated |
| BVA-03-03 | Age = 100 years (max) | dateOfBirth=1926-11-08 | Pass — HTTP 200 | HTTP 200 - profile updated |
| BVA-03-04 | Age = 101 years (max + 1) | dateOfBirth=1925-11-09 | Pass — HTTP 400 - VALIDATION_FAILED: Age must be between 10 and 100 years [fields: dateOfBirth] | HTTP 400 - VALIDATION_FAILED |
| BVA-03-05 | City length = 60 (max) | city=60 x 'a' | Pass — HTTP 200 | HTTP 200 - profile updated |
| BVA-03-06 | City length = 61 (max + 1) | city=61 x 'a' | Pass — HTTP 400 - VALIDATION_FAILED: City must not exceed 60 characters [fields: city] | HTTP 400 - VALIDATION_FAILED |
| BVA-03-07 | Preferred position length = 30 (max) | position=30 x 'b' | Pass — HTTP 200 | HTTP 200 - profile updated |
| BVA-03-08 | Preferred position length = 31 (max + 1) | position=31 x 'b' | Pass — HTTP 400 - VALIDATION_FAILED: Preferred position must not exceed 30 characters [fields: preferredPosition] | HTTP 400 - VALIDATION_FAILED |
| BVA-03-09 | New password length = 7 (min - 1) | new=Abcdef1 | Pass — HTTP 400 - VALIDATION_FAILED: Password must be between 8 and 64 characters [fields: newPassword] | HTTP 400 - VALIDATION_FAILED |
| BVA-03-10 | New password length = 8 (min) | new=Abcdef12 | Pass — HTTP 200 - message=Password changed successfully | HTTP 200 - password changed |

**Table 3-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-03-01 | validateProfile: req == null statement<br>Method: ProfileService.validateProfile<br>Test: Fr03ProfileWhiteBoxTest.sc01_nullForm | req = null | returns errors [request] | returns errors [request] | Pass |
| SC-03-02 | validateProfile: every error statement executed<br>Method: ProfileService.validateProfile<br>Test: Fr03ProfileWhiteBoxTest.sc02_everyFieldInvalid | name '', phone 'x', city 61 chars, position 31 chars, dob tomorrow | returns errors [city, dateOfBirth, fullName, phone, preferredPosition] | returns errors [city, dateOfBirth, fullName, phone, preferredPosition] | Pass |
| SC-03-03 | update: success statements (user + profile saved, audit, reload)<br>Method: ProfileService.update<br>Test: Fr03ProfileWhiteBoxTest.sc03_updateSuccess | name 'Ahmad Nasser', phone '0791110001', city ' Amman ', dob 2000-01-01, position 'Midfielder' | returns Ahmad Nasser 0791110001 Amman 2000-01-01 Midfielder | returns Ahmad Nasser 0791110001 Amman 2000-01-01 Midfielder | Pass |
| SC-03-04 | update: validation-failure statement<br>Method: ProfileService.update<br>Test: Fr03ProfileWhiteBoxTest.sc04_updateRejected | fullName 'A' | throws 400 VALIDATION_FAILED [fullName] | throws 400 VALIDATION_FAILED [fullName] | Pass |
| SC-03-05 | get: statistics statements (total, upcoming, unread)<br>Method: ProfileService.get<br>Test: Fr03ProfileWhiteBoxTest.sc05_getProfileCounts | 3 bookings (1 upcoming confirmed), 2 unread | returns total=3 upcoming=1 unread=2 | returns total=3 upcoming=1 unread=2 | Pass |
| SC-03-06 | changePassword: success statements (new hash stored)<br>Method: ProfileService.changePassword<br>Test: Fr03ProfileWhiteBoxTest.sc06_changePasswordSuccess | Secret123 -&gt; NewSecret456 (confirmed) | returns new password active=true | returns new password active=true | Pass |

**Table 3-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-03-01 | validateProfile: city/position/dob == null -&gt; all optional checks skipped<br>Method: ProfileService.validateProfile<br>Test: Fr03ProfileWhiteBoxTest.bc01_optionalFieldsAbsent | city null, dob null, position null | returns no errors | returns no errors | Pass |
| BC-03-02 | validateProfile: city length &gt; 60 -&gt; FALSE<br>Method: ProfileService.validateProfile<br>Test: Fr03ProfileWhiteBoxTest.bc02_cityAtLimit | city 60 chars | returns no errors | returns no errors | Pass |
| BC-03-03 | validateProfile: city length &gt; 60 -&gt; TRUE<br>Method: ProfileService.validateProfile<br>Test: Fr03ProfileWhiteBoxTest.bc03_cityOverLimit | city 61 chars | returns errors [city] | returns errors [city] | Pass |
| BC-03-04 | validateProfile: position length &gt; 30 -&gt; TRUE<br>Method: ProfileService.validateProfile<br>Test: Fr03ProfileWhiteBoxTest.bc04_positionOverLimit | position 31 chars | returns errors [preferredPosition] | returns errors [preferredPosition] | Pass |
| BC-03-05 | validateProfile: dob.isAfter(today) -&gt; TRUE<br>Method: ProfileService.validateProfile<br>Test: Fr03ProfileWhiteBoxTest.bc05_dobFuture | dob 2026-11-10 | returns errors [dateOfBirth] | returns errors [dateOfBirth] | Pass |
| BC-03-06 | validateProfile: age &lt; 10 -&gt; TRUE<br>Method: ProfileService.validateProfile<br>Test: Fr03ProfileWhiteBoxTest.bc06_ageBelowMin | dob 2016-11-10 (age 9) | returns errors [dateOfBirth] | returns errors [dateOfBirth] | Pass |
| BC-03-07 | validateProfile: age &gt; 100 -&gt; TRUE<br>Method: ProfileService.validateProfile<br>Test: Fr03ProfileWhiteBoxTest.bc07_ageAboveMax | dob 1925-11-09 (age 101) | returns errors [dateOfBirth] | returns errors [dateOfBirth] | Pass |
| BC-03-08 | validateProfile: dob present and all age conditions FALSE<br>Method: ProfileService.validateProfile<br>Test: Fr03ProfileWhiteBoxTest.bc08_ageWithinRange | dob 2016-11-09 (age 10) | returns no errors | returns no errors | Pass |
| BC-03-09 | update: profile not found -&gt; orElseGet creates it; blank city -&gt; null<br>Method: ProfileService.update<br>Test: Fr03ProfileWhiteBoxTest.bc09_updateCreatesMissingProfile | no stored profile, city '  ' | returns profile saved city=null | returns profile saved city=null | Pass |
| BC-03-10 | changePassword: req == null -&gt; TRUE<br>Method: ProfileService.changePassword<br>Test: Fr03ProfileWhiteBoxTest.bc10_currentPasswordMissing | req = null | throws 400 VALIDATION_FAILED [currentPassword] | throws 400 VALIDATION_FAILED [currentPassword] | Pass |
| BC-03-11 | changePassword: currentPassword.isEmpty() -&gt; TRUE<br>Method: ProfileService.changePassword<br>Test: Fr03ProfileWhiteBoxTest.bc11_currentPasswordEmpty | current '' | throws 400 VALIDATION_FAILED [currentPassword] | throws 400 VALIDATION_FAILED [currentPassword] | Pass |
| BC-03-12 | changePassword: encoder.matches -&gt; FALSE<br>Method: ProfileService.changePassword<br>Test: Fr03ProfileWhiteBoxTest.bc12_currentPasswordWrong | current 'Wrong1234' | throws 400 VALIDATION_FAILED [currentPassword] | throws 400 VALIDATION_FAILED [currentPassword] | Pass |
| BC-03-13 | changePassword: validatePassword(new) != null -&gt; TRUE<br>Method: ProfileService.changePassword<br>Test: Fr03ProfileWhiteBoxTest.bc13_newPasswordWeak | new 'short1' | throws 400 VALIDATION_FAILED [newPassword] | throws 400 VALIDATION_FAILED [newPassword] | Pass |
| BC-03-14 | changePassword: new.equals(current) -&gt; TRUE<br>Method: ProfileService.changePassword<br>Test: Fr03ProfileWhiteBoxTest.bc14_newEqualsCurrent | new 'Secret123' | throws 400 VALIDATION_FAILED [newPassword] | throws 400 VALIDATION_FAILED [newPassword] | Pass |
| BC-03-15 | changePassword: new.equals(confirm) -&gt; FALSE<br>Method: ProfileService.changePassword<br>Test: Fr03ProfileWhiteBoxTest.bc15_confirmationMismatch | new 'NewSecret456', confirm 'NewSecret457' | throws 400 VALIDATION_FAILED [confirmPassword] | throws 400 VALIDATION_FAILED [confirmPassword] | Pass |
| BC-03-16 | get: profile == null -&gt; city/dob/position null<br>Method: ProfileService.get<br>Test: Fr03ProfileWhiteBoxTest.bc16_getWithoutProfile | user without profile row | returns city=null dob=null position=null | returns city=null dob=null position=null | Pass |
| BC-03-17 | findUser: user not found -&gt; NOT_FOUND<br>Method: ProfileService.findUser<br>Test: Fr03ProfileWhiteBoxTest.bc17_unknownUser | userId 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |

## Requirement #4: Full Description in BDD Format

### FR-04: Browse Available Pitches

| Field | Value |
|---|---|
| **Actor(s)** | Visitor, Customer |
| **Description** | Anyone can list the active pitches of the facility with name, size, surface, capacity, hourly price, opening hours, facilities, cover image and a short description. When a date is supplied the list shows how many free slots each pitch has that day and, optionally, only pitches that still have free slots. |
| **Preconditions** | • No sign-in is required; the active pitch list may be empty. |
| **Expected rules** | • Inactive pitches are never listed publicly.<br>• Dates before today or beyond the configured advance window (30 days by default) have no bookable slots.<br>• Pitches are sorted by name. |
| **Implementation mapping** | PublicController.browse; PitchService.browse; AvailabilityService.availability; DtoMapper.pitchSummary |
| **Automated test mapping** | CucumberSuite → FR-04-browse-pitches.feature; Fr04BrowsePitchesBlackBoxTest; Fr04BrowseWhiteBoxTest |

#### Gherkin — FR-04-browse-pitches.feature

```gherkin
@FR-04
Feature: FR-04 Browse available pitches
  As a visitor or customer
  I want to see the list of pitches offered by the facility
  So that I can choose where to play

  Background:
    Given the facility has been reset with its demo data
    And I am a guest visitor

  Scenario: Visitor sees every active pitch
    When I send a GET request to "/api/pitches"
    Then the response status should be 200
    And the response should contain 5 items
    And an item should have "name" equal to "Falcon Arena"
    And every item should have "active" equal to "true"

  Scenario: Inactive pitches are hidden from customers
    When I send a GET request to "/api/pitches"
    Then no item should have "name" equal to "Training Ground B"

  Scenario: A pitch deactivated by the administrator disappears from the list
    Given I am logged in as "the administrator"
    And I send a PATCH request to "/api/admin/pitches/{pitch:Olive Grove Pitch}/status" with:
      """
      {"enabled": false}
      """
    When I send a GET request to "/api/pitches"
    Then the response should contain 4 items
    And no item should have "name" equal to "Olive Grove Pitch"

  Scenario: Only pitches with free slots are listed for a chosen date
    When I send a GET request to "/api/pitches?date=2026-11-09&onlyAvailable=true"
    Then the response status should be 200
    And the response should contain 5 items

  Scenario: No pitch is offered for a date in the past
    When I send a GET request to "/api/pitches?date=2026-11-08&onlyAvailable=true"
    Then the response status should be 200
    And the response should contain 0 items
```

| Field | Value |
|---|---|
| **Cucumber executions** | • Visitor sees every active pitch: 1 pass, 0 fail, 0 skipped<br>• Inactive pitches are hidden from customers: 1 pass, 0 fail, 0 skipped<br>• A pitch deactivated by the administrator disappears from the list: 1 pass, 0 fail, 0 skipped<br>• Only pitches with free slots are listed for a chosen date: 1 pass, 0 fail, 0 skipped<br>• No pitch is offered for a date in the past: 1 pass, 0 fail, 0 skipped |

**Table 4-1: Equivalent Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| EP-04-01 | Valid class: anonymous visitor, no filters | GET /api/pitches | Pass — HTTP 200 - 5 item(s); response checks passed | HTTP 200 - 5 active pitches |
| EP-04-02 | Valid class: inactive pitch exists (Training Ground B) | GET /api/pitches | Pass — HTTP 200 - 5 item(s); response checks passed | HTTP 200 - Training Ground B not listed |
| EP-04-03 | Valid class: browse for a specific open date | date=2026-11-10 | Pass — HTTP 200 - 5 item(s); response checks passed | HTTP 200 - each pitch shows its number of free slots |
| EP-04-04 | Invalid class: malformed date | date=2026-13-01 | Pass — HTTP 400 - MALFORMED_REQUEST: The request is malformed or contains values in an invalid format | HTTP 400 - MALFORMED_REQUEST |
| EP-04-05 | Valid class: a pitch is deactivated by the admin | Deactivate Olive Grove Pitch, then GET /api/pitches | Pass — HTTP 200 - 4 item(s); response checks passed | HTTP 200 - 4 pitches |
| EP-04-06 | Valid class: facility closed on the chosen day, only available pitches requested | Tuesday closed; date=2026-11-10, onlyAvailable=true | Pass — HTTP 200 - 0 item(s); response checks passed | HTTP 200 - 0 pitches |

**Table 4-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| BVA-04-01 | Date = today (first bookable day) | date=2026-11-09, onlyAvailable=true | Pass — HTTP 200 - 5 item(s); response checks passed | HTTP 200 - 5 pitches with free slots |
| BVA-04-02 | Date = yesterday (today - 1) | date=2026-11-08, onlyAvailable=true | Pass — HTTP 200 - 0 item(s); response checks passed | HTTP 200 - 0 pitches (all slots in the past) |
| BVA-04-03 | Date = today + 30 days (max advance) | date=2026-12-09, onlyAvailable=true | Pass — HTTP 200 - 5 item(s); response checks passed | HTTP 200 - 5 pitches |
| BVA-04-04 | Date = today + 31 days (max advance + 1) | date=2026-12-10, onlyAvailable=true | Pass — HTTP 200 - 0 item(s); response checks passed | HTTP 200 - 0 pitches (beyond booking horizon) |

**Table 4-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-04-01 | browse: default filter statements, every active pitch summarised<br>Method: PitchService.browse<br>Test: Fr04BrowseWhiteBoxTest.sc01_browseWithoutFilter | filter = null | returns Falcon Arena(null), Royal Stadium(null) | returns Falcon Arena(null), Royal Stadium(null) | Pass |
| SC-04-02 | browse: date given -&gt; availability + slot count statements<br>Method: PitchService.browse<br>Test: Fr04BrowseWhiteBoxTest.sc02_browseWithDate | date = 2026-11-10 | returns Falcon Arena(30), Royal Stadium(30) | returns Falcon Arena(30), Royal Stadium(30) | Pass |
| SC-04-03 | browse: onlyAvailable &amp;&amp; !available -&gt; 'continue' statement<br>Method: PitchService.browse<br>Test: Fr04BrowseWhiteBoxTest.sc03_browseOnlyAvailableSkipsFullPitch | date = 2026-11-10 (facility closed), onlyAvailable = true | returns 0 item(s) | returns 0 item(s) | Pass |
| SC-04-04 | pitchSummary: cover image, truncated description and facilities statements<br>Method: DtoMapper.pitchSummary<br>Test: Fr04BrowseWhiteBoxTest.sc04_summaryWithImagesAndLongDescription | 1 image, description 150 chars, facilities {PARKING} | returns /images/a.svg 140 [PARKING] | returns /images/a.svg 140 [PARKING] | Pass |

**Table 4-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-04-01 | browse: filter == null -&gt; TRUE (default filter)<br>Method: PitchService.browse<br>Test: Fr04BrowseWhiteBoxTest.bc01_filterNull | filter = null | returns 2 item(s) | returns 2 item(s) | Pass |
| BC-04-02 | browse: matchesFilter -&gt; FALSE ('continue')<br>Method: PitchService.browse<br>Test: Fr04BrowseWhiteBoxTest.bc02_filterExcludesPitch | q = 'royal' | returns Royal Stadium(null) | returns Royal Stadium(null) | Pass |
| BC-04-03 | browse: date == null -&gt; slots null, available = TRUE<br>Method: PitchService.browse<br>Test: Fr04BrowseWhiteBoxTest.bc03_noDateNoSlotCount | date = null, onlyAvailable = true | returns 2 item(s) | returns 2 item(s) | Pass |
| BC-04-04 | browse: date set, startTime == null, slots &gt; 0 -&gt; available, onlyAvailable keeps pitch<br>Method: PitchService.browse<br>Test: Fr04BrowseWhiteBoxTest.bc04_dateWithFreeSlots | date = 2026-11-10, onlyAvailable = true | returns Falcon Arena(30), Royal Stadium(30) | returns Falcon Arena(30), Royal Stadium(30) | Pass |
| BC-04-05 | browse: available FALSE but onlyAvailable FALSE -&gt; pitch still listed<br>Method: PitchService.browse<br>Test: Fr04BrowseWhiteBoxTest.bc05_dateWithoutFreeSlotsKeptWhenNotFiltering | date = 2026-11-10 (closed), onlyAvailable = false | returns Falcon Arena(0), Royal Stadium(0) | returns Falcon Arena(0), Royal Stadium(0) | Pass |
| BC-04-06 | pitchSummary: images empty -&gt; placeholder; description &lt;= 140; facilities empty<br>Method: DtoMapper.pitchSummary<br>Test: Fr04BrowseWhiteBoxTest.bc06_summaryPlaceholderAndShortText | no images, short description, no facilities | returns /images/pitch-placeholder.svg\|Test pitch number 1 with floodlights\|[] | returns /images/pitch-placeholder.svg\|Test pitch number 1 with floodlights\|[] | Pass |
| BC-04-07 | pitchSummary: description length &gt; 140 -&gt; FALSE at the boundary<br>Method: DtoMapper.pitchSummary<br>Test: Fr04BrowseWhiteBoxTest.bc07_descriptionExactly140 | description 140 chars | returns 140 truncated=false | returns 140 truncated=false | Pass |

## Requirement #5: Full Description in BDD Format

### FR-05: Search and Filter Pitches

| Field | Value |
|---|---|
| **Actor(s)** | Visitor, Customer |
| **Description** | Filter active pitches by free text (name, location or description), pitch size, surface and hourly price. A selected date adds slot counts. A date and start time add requested-slot availability; enable onlyAvailable to exclude pitches that are not available. |
| **Preconditions** | • No sign-in is required. |
| **Expected rules** | • Prices must be non-negative; bounds are inclusive and minimum price cannot exceed maximum price.<br>• Start time requires a date; a supplied duration also requires a start time and must be 1-480 minutes at the filter-input level.<br>• Requested-slot availability additionally applies booking policy (including duration bounds and alignment). If duration is omitted, the requested slot uses the policy minimum.<br>• Unknown enumeration values (size, surface) are rejected with MALFORMED_REQUEST. Multiple supplied filters are combined with AND. |
| **Implementation mapping** | PublicController.browse; PitchService.browse/validateFilter/matchesFilter/isRequestedSlotFree; AvailabilityService.validateBooking |
| **Automated test mapping** | CucumberSuite → FR-05-search-filter.feature; Fr05SearchFilterBlackBoxTest; Fr05SearchFilterWhiteBoxTest |

#### Gherkin — FR-05-search-filter.feature

```gherkin
@FR-05
Feature: FR-05 Search and filter pitches
  As a customer
  I want to search pitches by name, size, surface, price and free time
  So that I quickly find a pitch that suits my game

  Background:
    Given the facility has been reset with its demo data
    And I am a guest visitor

  Scenario: Search by part of the pitch name
    When I send a GET request to "/api/pitches?q=falcon"
    Then the response status should be 200
    And the response should contain 1 item
    And the response field "0.name" should be "Falcon Arena"

  Scenario: Filter by pitch size
    When I send a GET request to "/api/pitches?size=FIVE_A_SIDE"
    Then the response should contain 2 items
    And every item should have "size" equal to "FIVE_A_SIDE"

  Scenario: Combine size, surface and maximum price filters
    When I send a GET request to "/api/pitches?size=SEVEN_A_SIDE&surface=ARTIFICIAL_TURF&maxPrice=40"
    Then the response should contain 1 item
    And the response field "0.name" should be "Olive Grove Pitch"

  Scenario: Only pitches free at the requested time are returned
    When I send a GET request to "/api/pitches?date=2026-11-12&startTime=10:00&duration=60&onlyAvailable=true"
    Then the response should contain 4 items
    And no item should have "name" equal to "Eagle Park"

  Scenario: A minimum price above the maximum price is rejected
    When I send a GET request to "/api/pitches?minPrice=50&maxPrice=20"
    Then the response status should be 400
    And the error code should be "VALIDATION_FAILED"
    And the field errors should include "minPrice"

  Scenario: An unknown size value is rejected
    When I send a GET request to "/api/pitches?size=HUGE"
    Then the response status should be 400
    And the error code should be "MALFORMED_REQUEST"

  Scenario: A duration cannot be used without a start time
    When I send a GET request to "/api/pitches?date=2026-11-10&duration=60"
    Then the response status should be 400
    And the field errors should include "startTime"
```

| Field | Value |
|---|---|
| **Cucumber executions** | • Search by part of the pitch name: 1 pass, 0 fail, 0 skipped<br>• Filter by pitch size: 1 pass, 0 fail, 0 skipped<br>• Combine size, surface and maximum price filters: 1 pass, 0 fail, 0 skipped<br>• Only pitches free at the requested time are returned: 1 pass, 0 fail, 0 skipped<br>• A minimum price above the maximum price is rejected: 1 pass, 0 fail, 0 skipped<br>• An unknown size value is rejected: 1 pass, 0 fail, 0 skipped<br>• A duration cannot be used without a start time: 1 pass, 0 fail, 0 skipped |

**Table 5-1: Equivalent Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| EP-05-01 | Valid class: text matches a pitch name | q=falcon | Pass — HTTP 200 - 1 item(s); response checks passed | HTTP 200 - 1 pitch(es) |
| EP-05-02 | Valid class: text matches nothing | q=zzz | Pass — HTTP 200 - 0 item(s); response checks passed | HTTP 200 - 0 pitch(es) |
| EP-05-03 | Valid class: filter by size 5-a-side | size=FIVE_A_SIDE | Pass — HTTP 200 - 2 item(s); response checks passed | HTTP 200 - 2 pitch(es) |
| EP-05-04 | Valid class: filter by surface natural grass | surface=NATURAL_GRASS | Pass — HTTP 200 - 1 item(s); response checks passed | HTTP 200 - 1 pitch(es) |
| EP-05-05 | Invalid class: minimum price greater than maximum price | minPrice=50&amp;maxPrice=20 | Pass — HTTP 400 - VALIDATION_FAILED: Minimum price cannot exceed maximum price [fields: minPrice] | HTTP 400 - VALIDATION_FAILED (minPrice) |
| EP-05-06 | Invalid class: negative minimum price | minPrice=-1 | Pass — HTTP 400 - VALIDATION_FAILED: Minimum price cannot be negative [fields: minPrice] | HTTP 400 - VALIDATION_FAILED (minPrice) |
| EP-05-07 | Invalid class: start time given without a date | startTime=18:00 | Pass — HTTP 400 - VALIDATION_FAILED: Choose a date when filtering by time [fields: date] | HTTP 400 - VALIDATION_FAILED (date) |
| EP-05-08 | Invalid class: unknown size value | size=HUGE | Pass — HTTP 400 - MALFORMED_REQUEST: The request is malformed or contains values in an invalid format | HTTP 400 - MALFORMED_REQUEST |
| EP-05-09 | Valid class: only pitches free at a date/time (Eagle Park under maintenance) | date=2026-11-12&amp;startTime=10:00&amp;duration=60&amp;onlyAvailable=true | Pass — HTTP 200 - 4 item(s); response checks passed | HTTP 200 - 4 pitch(es) |
| EP-05-10 | Valid class: combined size + surface + price filters | size=SEVEN_A_SIDE&amp;surface=ARTIFICIAL_TURF&amp;maxPrice=40 | Pass — HTTP 200 - 1 item(s); response checks passed | HTTP 200 - 1 pitch(es) |
| EP-05-11 | Invalid class: duration without a start time | date=2026-11-10&amp;duration=60 | Pass — HTTP 400 - VALIDATION_FAILED: Choose a start time when filtering by duration [fields: startTime]; response checks passed | HTTP 400 - VALIDATION_FAILED (startTime) |

**Table 5-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| BVA-05-01 | Max price = 24.99 (cheapest pitch price - 0.01) | maxPrice=24.99 | Pass — HTTP 200 - 0 item(s); response checks passed | HTTP 200 - 0 pitch(es) |
| BVA-05-02 | Max price = 25.00 (equal to cheapest pitch price) | maxPrice=25.00 | Pass — HTTP 200 - 1 item(s); response checks passed | HTTP 200 - 1 pitch(es) |
| BVA-05-03 | Min price = 120.00 (equal to most expensive pitch) | minPrice=120.00 | Pass — HTTP 200 - 1 item(s); response checks passed | HTTP 200 - 1 pitch(es) |
| BVA-05-04 | Min price = 120.01 (most expensive + 0.01) | minPrice=120.01 | Pass — HTTP 200 - 0 item(s); response checks passed | HTTP 200 - 0 pitch(es) |
| BVA-05-05 | Duration = 0 (min - 1) | date=2026-11-10&amp;startTime=10:00&amp;duration=0 | Pass — HTTP 400 - VALIDATION_FAILED: Duration must be between 1 and 480 minutes [fields: duration] | HTTP 400 - VALIDATION_FAILED (duration) |
| BVA-05-06 | Duration = 1 (min) | date=2026-11-10&amp;startTime=10:00&amp;duration=1 | Pass — HTTP 200 - 5 item(s) | HTTP 200 - list returned |
| BVA-05-07 | Duration = 480 (max) | date=2026-11-10&amp;startTime=10:00&amp;duration=480 | Pass — HTTP 200 - 5 item(s) | HTTP 200 - list returned |
| BVA-05-08 | Duration = 481 (max + 1) | date=2026-11-10&amp;startTime=10:00&amp;duration=481 | Pass — HTTP 400 - VALIDATION_FAILED: Duration must be between 1 and 480 minutes [fields: duration] | HTTP 400 - VALIDATION_FAILED (duration) |

**Table 5-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-05-01 | validateFilter: no throw statement reached (all checks pass)<br>Method: PitchService.validateFilter<br>Test: Fr05SearchFilterWhiteBoxTest.sc01_validFilter | min 20, max 50, date 2026-11-10 14:00, 60 min | returns valid | returns valid | Pass |
| SC-05-02 | validateFilter: negative minimum price statement<br>Method: PitchService.validateFilter<br>Test: Fr05SearchFilterWhiteBoxTest.sc02_negativeMinPrice | minPrice -1 | throws 400 VALIDATION_FAILED [minPrice] | throws 400 VALIDATION_FAILED [minPrice] | Pass |
| SC-05-03 | validateFilter: negative maximum price statement<br>Method: PitchService.validateFilter<br>Test: Fr05SearchFilterWhiteBoxTest.sc03_negativeMaxPrice | maxPrice -1 | throws 400 VALIDATION_FAILED [maxPrice] | throws 400 VALIDATION_FAILED [maxPrice] | Pass |
| SC-05-04 | validateFilter: min &gt; max statement<br>Method: PitchService.validateFilter<br>Test: Fr05SearchFilterWhiteBoxTest.sc04_minAboveMax | min 50, max 20 | throws 400 VALIDATION_FAILED [minPrice] | throws 400 VALIDATION_FAILED [minPrice] | Pass |
| SC-05-05 | validateFilter: start time without date statement<br>Method: PitchService.validateFilter<br>Test: Fr05SearchFilterWhiteBoxTest.sc05_timeWithoutDate | startTime 14:00, date null | throws 400 VALIDATION_FAILED [date] | throws 400 VALIDATION_FAILED [date] | Pass |
| SC-05-06 | validateFilter: invalid duration statement<br>Method: PitchService.validateFilter<br>Test: Fr05SearchFilterWhiteBoxTest.sc06_invalidDuration | duration 0 | throws 400 VALIDATION_FAILED [duration] | throws 400 VALIDATION_FAILED [duration] | Pass |
| SC-05-07 | matchesFilter: every criterion evaluated and satisfied<br>Method: PitchService.matchesFilter<br>Test: Fr05SearchFilterWhiteBoxTest.sc07_matchesAllCriteria | q 'falcon', 5-a-side, artificial turf, 20-30 | returns true | returns true | Pass |
| SC-05-08 | browse -&gt; isRequestedSlotFree: validateBooking succeeds, 'return true'<br>Method: PitchService.browse / PitchService.isRequestedSlotFree<br>Test: Fr05SearchFilterWhiteBoxTest.sc08_requestedSlotFree | 2026-11-10 14:00, 60 min, slot free | returns true | returns true | Pass |
| SC-05-09 | browse -&gt; isRequestedSlotFree: ApiException caught, 'return false'<br>Method: PitchService.browse / PitchService.isRequestedSlotFree<br>Test: Fr05SearchFilterWhiteBoxTest.sc09_requestedSlotTaken | 2026-11-10 14:00, 60 min, slot booked | returns false | returns false | Pass |

**Table 5-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-05-01 | matchesFilter: q blank -&gt; text check skipped<br>Method: PitchService.matchesFilter<br>Test: Fr05SearchFilterWhiteBoxTest.bc01_textBlankIgnored | q '  ' | returns true | returns true | Pass |
| BC-05-02 | matchesFilter: name FALSE, location TRUE<br>Method: PitchService.matchesFilter<br>Test: Fr05SearchFilterWhiteBoxTest.bc02_textMatchesLocation | q 'north' | returns true | returns true | Pass |
| BC-05-03 | matchesFilter: name FALSE, location FALSE, description TRUE<br>Method: PitchService.matchesFilter<br>Test: Fr05SearchFilterWhiteBoxTest.bc03_textMatchesDescription | q 'rebound' | returns true | returns true | Pass |
| BC-05-04 | matchesFilter: !text -&gt; TRUE (return false)<br>Method: PitchService.matchesFilter<br>Test: Fr05SearchFilterWhiteBoxTest.bc04_textNoMatch | q 'stadium' | returns false | returns false | Pass |
| BC-05-05 | matchesFilter: size != filter size -&gt; TRUE<br>Method: PitchService.matchesFilter<br>Test: Fr05SearchFilterWhiteBoxTest.bc05_sizeMismatch | size ELEVEN_A_SIDE | returns false | returns false | Pass |
| BC-05-06 | matchesFilter: surface != filter surface -&gt; TRUE<br>Method: PitchService.matchesFilter<br>Test: Fr05SearchFilterWhiteBoxTest.bc06_surfaceMismatch | surface NATURAL_GRASS | returns false | returns false | Pass |
| BC-05-07 | matchesFilter: price &lt; minPrice -&gt; TRUE<br>Method: PitchService.matchesFilter<br>Test: Fr05SearchFilterWhiteBoxTest.bc07_belowMinPrice | min 25.01 (price 25.00) | returns false | returns false | Pass |
| BC-05-08 | matchesFilter: price &lt;= maxPrice -&gt; FALSE<br>Method: PitchService.matchesFilter<br>Test: Fr05SearchFilterWhiteBoxTest.bc08_aboveMaxPrice | max 24.99 (price 25.00) | returns false | returns false | Pass |
| BC-05-09 | matchesFilter: price == min and price == max -&gt; both checks pass<br>Method: PitchService.matchesFilter<br>Test: Fr05SearchFilterWhiteBoxTest.bc09_priceEqualsBounds | min 25.00, max 25.00 | returns true | returns true | Pass |
| BC-05-10 | validateFilter: min &gt; max -&gt; FALSE when equal<br>Method: PitchService.validateFilter<br>Test: Fr05SearchFilterWhiteBoxTest.bc10_minEqualsMaxValid | min 25, max 25 | returns valid | returns valid | Pass |
| BC-05-11 | validateFilter: duration &gt; 480 -&gt; TRUE<br>Method: PitchService.validateFilter<br>Test: Fr05SearchFilterWhiteBoxTest.bc11_durationAboveMax | duration 481 | throws 400 VALIDATION_FAILED [duration] | throws 400 VALIDATION_FAILED [duration] | Pass |
| BC-05-12 | validateFilter: duration &lt;= 0 FALSE and &gt; 480 FALSE<br>Method: PitchService.validateFilter<br>Test: Fr05SearchFilterWhiteBoxTest.bc12_durationAtMax | duration 480 | returns valid | returns valid | Pass |
| BC-05-13 | browse: duration == null -&gt; policy minimum (60 min) used for the slot check<br>Method: PitchService.browse<br>Test: Fr05SearchFilterWhiteBoxTest.bc13_defaultDurationFromPolicy | 2026-11-10 14:30, no duration, booking at 15:00 | returns false | returns false | Pass |
| BC-05-14 | browse: requestAvailable != null -&gt; used instead of slot count (rule violation)<br>Method: PitchService.browse<br>Test: Fr05SearchFilterWhiteBoxTest.bc14_requestAvailabilityOverridesSlotCount | 2026-11-10 22:30, 60 min (past closing) | returns false | returns false | Pass |
| BC-05-15 | validateFilter: valid duration without startTime -&gt; error<br>Method: PitchService.validateFilter<br>Test: Fr05SearchFilterWhiteBoxTest.bc15_durationNeedsStartTime | date 2026-11-10, duration 60, no start time | throws 400 VALIDATION_FAILED [startTime] | throws 400 VALIDATION_FAILED [startTime] | Pass |

## Requirement #6: Full Description in BDD Format

### FR-06: View Pitch Details

| Field | Value |
|---|---|
| **Actor(s)** | Visitor, Customer, Administrator |
| **Description** | The pitch details page shows the full description, location, size, surface, capacity, hourly price, facilities, the image gallery, the weekly opening schedule (pitch hours intersected with facility working hours) and the pricing rules that can apply to the pitch. |
| **Preconditions** | • The pitch must exist for successful retrieval. Viewing an inactive pitch requires the ADMIN role. |
| **Expected rules** | • Unknown or inactive pitch IDs return HTTP 404 to the public; a non-numeric path ID is malformed.<br>• An administrator can open inactive pitches through the admin endpoint.<br>• Weekly opening times are the intersection of pitch and facility hours on open days. Windows that only touch have no overlap; details mark the day closed. |
| **Implementation mapping** | PublicController.details; AdminController.pitch; PitchService.details; PricingService.rulesForPitch |
| **Automated test mapping** | CucumberSuite → FR-06-pitch-details.feature; Fr06PitchDetailsBlackBoxTest; Fr06PitchDetailsWhiteBoxTest |

#### Gherkin — FR-06-pitch-details.feature

```gherkin
@FR-06
Feature: FR-06 View pitch details
  As a customer
  I want to see the full description, photos, facilities, price and opening hours of a pitch
  So that I know exactly what I am booking

  Background:
    Given the facility has been reset with its demo data
    And I am a guest visitor

  Scenario: Visitor opens the details of an active pitch
    When I send a GET request to "/api/pitches/{pitch:Falcon Arena}"
    Then the response status should be 200
    And the response field "name" should be "Falcon Arena"
    And the response field "hourlyPrice" should be "25.00"
    And the response field "location" should be "North Wing, Golden Goal Sports Park"
    And the response field "images" should contain 2 items
    And the response field "weeklySchedule" should contain 7 items

  Scenario: Requesting a pitch that does not exist
    When I send a GET request to "/api/pitches/999"
    Then the response status should be 404
    And the error code should be "NOT_FOUND"

  Scenario: An inactive pitch is not shown to the public
    When I send a GET request to "/api/pitches/{pitch:Training Ground B}"
    Then the response status should be 404
    And the error code should be "NOT_FOUND"

  Scenario: The administrator can still open an inactive pitch
    Given I am logged in as "the administrator"
    When I send a GET request to "/api/admin/pitches/{pitch:Training Ground B}"
    Then the response status should be 200
    And the response field "active" should be "false"
```

| Field | Value |
|---|---|
| **Cucumber executions** | • Visitor opens the details of an active pitch: 1 pass, 0 fail, 0 skipped<br>• Requesting a pitch that does not exist: 1 pass, 0 fail, 0 skipped<br>• An inactive pitch is not shown to the public: 1 pass, 0 fail, 0 skipped<br>• The administrator can still open an inactive pitch: 1 pass, 0 fail, 0 skipped |

**Table 6-1: Equivalent Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| EP-06-01 | Valid class: existing active pitch | GET /api/pitches/{Falcon Arena} | Pass — HTTP 200 - name=Falcon Arena, active=true, hourlyPrice=25.0; response checks passed | HTTP 200 - name, 2 images, 4 facilities, 7-day schedule, 3 pricing rules, 24h cancellation policy |
| EP-06-02 | Invalid class: pitch id does not exist | GET /api/pitches/999 | Pass — HTTP 404 - NOT_FOUND: Pitch not found | HTTP 404 - NOT_FOUND |
| EP-06-03 | Invalid class: inactive pitch requested publicly | GET /api/pitches/{Training Ground B} | Pass — HTTP 404 - NOT_FOUND: Pitch not found | HTTP 404 - NOT_FOUND |
| EP-06-04 | Valid class: inactive pitch requested by administrator | GET /api/admin/pitches/{Training Ground B} as admin | Pass — HTTP 200 - name=Training Ground B, active=false, hourlyPrice=35.0 | HTTP 200 - details with active=false |
| EP-06-05 | Invalid class: non-numeric id | GET /api/pitches/abc | Pass — HTTP 400 - MALFORMED_REQUEST: The request is malformed or contains values in an invalid format | HTTP 400 - MALFORMED_REQUEST |
| EP-06-06 | Valid class: weekly schedule combines pitch and facility hours | GET /api/pitches/{Eagle Park} (pitch 09-22, facility Friday 10-23) | Pass — HTTP 200 - name=Eagle Park, active=true, hourlyPrice=45.0; response checks passed | HTTP 200 - Friday shown as 10:00-22:00 |

**Table 6-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| BVA-06-01 | Facility closes exactly as pitch opens | Eagle Park 09:00-22:00; Monday facility 08:00-09:00 | Pass — HTTP 200 - name=Eagle Park, active=true, hourlyPrice=45.0; Monday open=false, opens=null, closes=null | HTTP 200 - Monday closed |
| BVA-06-02 | Facility closes one slot after pitch opens | Eagle Park 09:00-22:00; Monday facility 08:00-09:30 | Pass — HTTP 200 - name=Eagle Park, active=true, hourlyPrice=45.0; Monday open=true, opens=09:00:00, closes=09:30:00 | HTTP 200 - Monday 09:00-09:30 |
| BVA-06-03 | Facility opens exactly as pitch closes | Eagle Park 09:00-22:00; Monday facility 22:00-23:00 | Pass — HTTP 200 - name=Eagle Park, active=true, hourlyPrice=45.0; Monday open=false, opens=null, closes=null | HTTP 200 - Monday closed |
| BVA-06-04 | Facility opens one slot before pitch closes | Eagle Park 09:00-22:00; Monday facility 21:30-23:00 | Pass — HTTP 200 - name=Eagle Park, active=true, hourlyPrice=45.0; Monday open=true, opens=21:30:00, closes=22:00:00 | HTTP 200 - Monday 21:30-22:00 |

**Table 6-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-06-01 | details: all statements for an active pitch (schedule, rules, policy)<br>Method: PitchService.details<br>Test: Fr06PitchDetailsWhiteBoxTest.sc01_activePitchDetails | pitch id 3 | returns Eagle Park 45.00 days=4 rules=1 cancelHours=24 | returns Eagle Park 45.00 days=4 rules=1 cancelHours=24 | Pass |
| SC-06-02 | details: orElseThrow NOT_FOUND statement<br>Method: PitchService.details<br>Test: Fr06PitchDetailsWhiteBoxTest.sc02_unknownPitch | pitch id 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| SC-06-03 | details: inactive pitch statement throws NOT_FOUND<br>Method: PitchService.details<br>Test: Fr06PitchDetailsWhiteBoxTest.sc03_inactiveHiddenFromPublic | inactive pitch, includeInactive false | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| SC-06-04 | details: schedule mapping statements, sorted Monday first<br>Method: PitchService.details<br>Test: Fr06PitchDetailsWhiteBoxTest.sc04_weeklyScheduleSorted | 4 working-hours rows | returns MON 10:00-21:00, TUE 09:00-22:00, WED closed, THU closed | returns MON 10:00-21:00, TUE 09:00-22:00, WED closed, THU closed | Pass |

**Table 6-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-06-01 | details: !active &amp;&amp; !includeInactive -&gt; FALSE (admin view)<br>Method: PitchService.details<br>Test: Fr06PitchDetailsWhiteBoxTest.bc01_inactiveVisibleToAdmin | inactive pitch, includeInactive true | returns active=false | returns active=false | Pass |
| BC-06-02 | schedule: pitch open after facility open -&gt; pitch time; pitch close before facility close -&gt; pitch time<br>Method: PitchService.details<br>Test: Fr06PitchDetailsWhiteBoxTest.bc02_pitchOpensLaterClosesEarlier | Tuesday facility 08:00-23:00, pitch 09:00-22:00 | returns TUE 09:00-22:00 | returns TUE 09:00-22:00 | Pass |
| BC-06-03 | schedule: facility open later / closes earlier -&gt; facility times<br>Method: PitchService.details<br>Test: Fr06PitchDetailsWhiteBoxTest.bc03_facilityNarrowerThanPitch | Monday facility 10:00-21:00, pitch 09:00-22:00 | returns MON 10:00-21:00 | returns MON 10:00-21:00 | Pass |
| BC-06-04 | schedule: w.isOpen() -&gt; FALSE<br>Method: PitchService.details<br>Test: Fr06PitchDetailsWhiteBoxTest.bc04_facilityClosedDay | Wednesday closed | returns WED closed | returns WED closed | Pass |
| BC-06-05 | schedule: close.isAfter(open) -&gt; FALSE (windows do not overlap)<br>Method: PitchService.details<br>Test: Fr06PitchDetailsWhiteBoxTest.bc05_noOverlapBetweenWindows | Thursday facility 22:00-23:30, pitch closes 22:00 | returns THU closed | returns THU closed | Pass |
| BC-06-06 | rulesForPitch: pitch null TRUE / same pitch TRUE / other pitch FALSE; validTo null / today kept, yesterday dropped<br>Method: PricingService.rulesForPitch<br>Test: Fr06PitchDetailsWhiteBoxTest.bc06_rulesFilteredForPitch | 5 active rules | returns Weekend (All pitches), Eagle promo (Eagle Park), Last day (All pitches) | returns Weekend (All pitches), Eagle promo (Eagle Park), Last day (All pitches) | Pass |

## Requirement #7: Full Description in BDD Format

### FR-07: View Available Time Slots

| Field | Value |
|---|---|
| **Actor(s)** | Visitor, Customer |
| **Description** | For a chosen pitch and date the system returns every 30-minute slot between the effective opening and closing time with its status (AVAILABLE, BOOKED, BLOCKED or PAST), the hourly rate of the slot after pricing rules and, for blocked slots, the reason. |
| **Preconditions** | • The pitch exists and is active. |
| **Expected rules** | • Effective hours = pitch hours intersected with the facility working hours of that weekday.<br>• Slots starting before the configured lead time (default 30 minutes) or beyond the advance window (default 30 days) are PAST.<br>• For the remaining slots, an occupying PENDING, CONFIRMED or COMPLETED booking takes precedence as BOOKED, followed by an overlapping block as BLOCKED; otherwise the slot is AVAILABLE.<br>• On a closed day open=false and no slots are returned. |
| **Implementation mapping** | PublicController.availability; PitchService.availability; AvailabilityService.availability/operatingWindow; PricingService.hourlyRateAt |
| **Automated test mapping** | CucumberSuite → FR-07-view-slots.feature; Fr07ViewSlotsBlackBoxTest; Fr07ViewSlotsWhiteBoxTest |

#### Gherkin — FR-07-view-slots.feature

```gherkin
@FR-07
Feature: FR-07 View available time slots
  As a customer
  I want to see which 30-minute slots of a pitch are free, booked, blocked or past on a given day
  So that I can pick a time that is actually available

  Background:
    Given the facility has been reset with its demo data
    And I am a guest visitor

  Scenario: Every slot of an empty day is available
    When I send a GET request to "/api/pitches/{pitch:Falcon Arena}/availability?date=2026-11-10"
    Then the response status should be 200
    And the response field "open" should be "true"
    And the response field "slots" should contain 30 items
    And 30 slots should have status "AVAILABLE"

  Scenario: Slots covered by an existing booking are shown as booked
    Given "customer Lina" has booked "Falcon Arena" on "2026-11-10" at "18:00" for 90 minutes
    When I send a GET request to "/api/pitches/{pitch:Falcon Arena}/availability?date=2026-11-10"
    Then 3 slots should have status "BOOKED"
    And 27 slots should have status "AVAILABLE"

  Scenario: Slots during maintenance are shown as blocked
    When I send a GET request to "/api/pitches/{pitch:Eagle Park}/availability?date=2026-11-12"
    Then the response status should be 200
    And 8 slots should have status "BLOCKED"

  Scenario: Slots that already started today are shown as past
    When I send a GET request to "/api/pitches/{pitch:Falcon Arena}/availability?date=2026-11-09"
    Then the response field "slots.0.status" should be "PAST"
    And the response field "slots.1.status" should be "AVAILABLE"

  Scenario: A day on which the facility is closed has no slots
    Given I am logged in as "the administrator"
    And I send a PUT request to "/api/admin/working-hours" with:
      """
      [{"day": "SUNDAY", "open": false, "openTime": "08:00", "closeTime": "23:00"}]
      """
    When I send a GET request to "/api/pitches/{pitch:Falcon Arena}/availability?date=2026-11-15"
    Then the response status should be 200
    And the response field "open" should be "false"
    And the response field "slots" should contain 0 items
```

| Field | Value |
|---|---|
| **Cucumber executions** | • Every slot of an empty day is available: 1 pass, 0 fail, 0 skipped<br>• Slots covered by an existing booking are shown as booked: 1 pass, 0 fail, 0 skipped<br>• Slots during maintenance are shown as blocked: 1 pass, 0 fail, 0 skipped<br>• Slots that already started today are shown as past: 1 pass, 0 fail, 0 skipped<br>• A day on which the facility is closed has no slots: 1 pass, 0 fail, 0 skipped |

**Table 7-1: Equivalent Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| EP-07-01 | Valid class: open future day without bookings | Falcon Arena, date=2026-11-10 | Pass — HTTP 200; response checks passed | HTTP 200 - 30 slots (08:00-23:00), all AVAILABLE |
| EP-07-02 | Valid class: day with an existing 90-minute booking | Booking 18:00-19:30 exists; Falcon Arena, date=2026-11-10 | Pass — HTTP 200; response checks passed | HTTP 200 - 3 slots BOOKED, 27 AVAILABLE |
| EP-07-03 | Valid class: day with a maintenance period | Eagle Park, date=2026-11-12 (maintenance 09:00-13:00) | Pass — HTTP 200; response checks passed | HTTP 200 - 8 slots BLOCKED |
| EP-07-04 | Valid class: facility closed that weekday | Sunday closed; Falcon Arena, date=2026-11-15 | Pass — HTTP 200 - message=The facility is closed on this day; response checks passed | HTTP 200 - open=false, no slots |
| EP-07-05 | Invalid class: date parameter missing | GET /api/pitches/{id}/availability | Pass — HTTP 400 - MALFORMED_REQUEST: The request is malformed or contains values in an invalid format | HTTP 400 - MALFORMED_REQUEST |
| EP-07-06 | Invalid class: inactive pitch | Training Ground B, date=2026-11-10 | Pass — HTTP 404 - NOT_FOUND: Pitch not found | HTTP 404 - NOT_FOUND |

**Table 7-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| BVA-07-01 | Slot start = now (08:00) vs now + 30 min lead time (08:30) | Falcon Arena, date=2026-11-09, now=08:00 | Pass — HTTP 200; response checks passed | HTTP 200 - 08:00 PAST, 08:30 AVAILABLE |
| BVA-07-02 | Date = yesterday (today - 1) | Falcon Arena, date=2026-11-08 | Pass — HTTP 200 - message=No available slots on this day; response checks passed | HTTP 200 - every slot PAST |
| BVA-07-03 | Date = today + 30 days (max advance) | Falcon Arena, date=2026-12-09 | Pass — HTTP 200; response checks passed | HTTP 200 - slots AVAILABLE |
| BVA-07-04 | Date = today + 31 days (max advance + 1) | Falcon Arena, date=2026-12-10 | Pass — HTTP 200 - message=No available slots on this day; response checks passed | HTTP 200 - every slot PAST (beyond the booking horizon) |
| BVA-07-05 | First slot = opening time, last slot ends at closing time | Falcon Arena (08:00-23:00), date=2026-11-10 | Pass — HTTP 200; response checks passed | HTTP 200 - first slot 08:00, last slot 22:30-23:00 |
| BVA-07-06 | Last slot before peak and first slot at peak start | Falcon Arena on Tuesday; peak begins at 18:00 | Pass — HTTP 200; 17:30 rate 25.0; 18:00 rate 28.75 | HTTP 200 - 17:30 rate 25.00; 18:00 rate 28.75 |

**Table 7-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-07-01 | availability: closed-day statements (open=false, message)<br>Method: AvailabilityService.availability<br>Test: Fr07ViewSlotsWhiteBoxTest.sc01_closedDay | Monday 2026-11-09, facility closed | returns open=false slots=0 The facility is closed on this day | returns open=false slots=0 The facility is closed on this day | Pass |
| SC-07-02 | availability: slot loop statements for every status<br>Method: AvailabilityService.availability<br>Test: Fr07ViewSlotsWhiteBoxTest.sc02_slotStatusesForTheDay | today 08:00-11:00, now 08:00, booking 09:00-10:00, maintenance 10:00-10:30 | returns PAST,AVAILABLE,BOOKED,BOOKED,BLOCKED,AVAILABLE | returns PAST,AVAILABLE,BOOKED,BOOKED,BLOCKED,AVAILABLE | Pass |
| SC-07-03 | PitchService.availability: date == null statement<br>Method: PitchService.availability<br>Test: Fr07ViewSlotsWhiteBoxTest.sc03_publicAvailabilityDateRequired | pitch 1, date null | throws 400 VALIDATION_FAILED [date] | throws 400 VALIDATION_FAILED [date] | Pass |
| SC-07-04 | PitchService.availability: inactive pitch filtered -&gt; NOT_FOUND<br>Method: PitchService.availability<br>Test: Fr07ViewSlotsWhiteBoxTest.sc04_publicAvailabilityInactivePitch | inactive pitch 1 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| SC-07-05 | PitchService.availability: delegates to AvailabilityService<br>Method: PitchService.availability<br>Test: Fr07ViewSlotsWhiteBoxTest.sc05_publicAvailabilitySuccess | pitch 1, 2026-11-10 | returns 6 item(s) | returns 6 item(s) | Pass |

**Table 7-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-07-01 | operatingWindow: working-hours row missing -&gt; empty<br>Method: AvailabilityService.operatingWindow<br>Test: Fr07ViewSlotsWhiteBoxTest.bc01_noWorkingHoursRow | no row for Monday | returns no window | returns no window | Pass |
| BC-07-02 | operatingWindow: close.isAfter(open) -&gt; FALSE<br>Method: AvailabilityService.operatingWindow<br>Test: Fr07ViewSlotsWhiteBoxTest.bc02_windowsDoNotOverlap | facility 12:00-20:00, pitch 08:00-11:00 | returns no window | returns no window | Pass |
| BC-07-03 | operatingWindow: max/min choose facility times<br>Method: AvailabilityService.operatingWindow<br>Test: Fr07ViewSlotsWhiteBoxTest.bc03_facilityNarrower | facility 09:00-10:00, pitch 08:00-11:00 | returns 09:00-10:00 | returns 09:00-10:00 | Pass |
| BC-07-04 | operatingWindow: max/min choose pitch times<br>Method: AvailabilityService.operatingWindow<br>Test: Fr07ViewSlotsWhiteBoxTest.bc04_pitchNarrower | facility 08:00-23:00, pitch 08:00-11:00 | returns 08:00-11:00 | returns 08:00-11:00 | Pass |
| BC-07-05 | availability: beyondHorizon -&gt; TRUE (all slots PAST with horizon reason)<br>Method: AvailabilityService.availability<br>Test: Fr07ViewSlotsWhiteBoxTest.bc05_beyondHorizon | date today + 31 days | returns 6 x PAST: Beyond the booking horizon | returns 6 x PAST: Beyond the booking horizon | Pass |
| BC-07-06 | availability: s.isBefore(earliest) -&gt; TRUE, beyondHorizon FALSE<br>Method: AvailabilityService.availability<br>Test: Fr07ViewSlotsWhiteBoxTest.bc06_pastSlotReason | today 08:00 slot (lead 30 min) | returns PAST No longer bookable | returns PAST No longer bookable | Pass |
| BC-07-07 | availability: block != null -&gt; BLOCKED with type and reason<br>Method: AvailabilityService.availability<br>Test: Fr07ViewSlotsWhiteBoxTest.bc07_blockedSlotReason | maintenance 10:00-11:00 | returns BLOCKED MAINTENANCE: Turf repair | returns BLOCKED MAINTENANCE: Turf repair | Pass |
| BC-07-08 | availability: anyMatch(AVAILABLE) -&gt; FALSE (fully booked message)<br>Method: AvailabilityService.availability<br>Test: Fr07ViewSlotsWhiteBoxTest.bc08_noAvailableSlotsMessage | 2026-11-10 fully booked 08:00-11:00 | returns No available slots on this day | returns No available slots on this day | Pass |
| BC-07-09 | availability: anyMatch(AVAILABLE) -&gt; TRUE (message null), slot rate from pricing<br>Method: AvailabilityService.availability<br>Test: Fr07ViewSlotsWhiteBoxTest.bc09_availableSlotsNoMessage | 2026-11-10 free day | returns message=null rate=25.00 | returns message=null rate=25.00 | Pass |
| BC-07-10 | overlaps: touching intervals -&gt; FALSE, intersecting -&gt; TRUE<br>Method: AvailabilityService.overlaps<br>Test: Fr07ViewSlotsWhiteBoxTest.bc10_overlapHelper | [09:00,10:00) vs [10:00,11:00) and [09:30,10:30) | returns false\|true | returns false\|true | Pass |

## Requirement #8: Full Description in BDD Format

### FR-08: Create a Reservation

| Field | Value |
|---|---|
| **Actor(s)** | Customer |
| **Description** | A signed-in customer reserves a pitch by choosing date, start time and duration (and optional notes). The system validates the request against the booking policy, locks the pitch row, re-checks availability, calculates the price, stores the booking with a unique reference (FP-yyMMdd-XXXXX) and an UNPAID cash payment record, and notifies the customer. The booking is PENDING until staff confirm it, or CONFIRMED immediately when auto-confirm is enabled. |
| **Preconditions** | • The customer is signed in with the CUSTOMER role.<br>• The pitch exists and is active. |
| **Expected rules** | • Start time on a 30-minute boundary; duration in 30-minute steps between the policy minimum and maximum (60-180 minutes by default).<br>• The policy controls lead time and the date horizon (default: at least 30 minutes from now and up to 30 days ahead).<br>• The booking must lie within the effective opening hours on the same day.<br>• Trimmed notes may have at most 500 characters.<br>• Staff accounts cannot create customer bookings (HTTP 403). |
| **Implementation mapping** | CustomerController.createBooking; BookingService.create/requireBookingInputs/generateReference; AvailabilityService.validateBooking/validateRules/checkConflicts |
| **Automated test mapping** | CucumberSuite → FR-08-create-reservation.feature; Fr08CreateReservationBlackBoxTest; Fr08CreateReservationWhiteBoxTest |

#### Gherkin — FR-08-create-reservation.feature

```gherkin
@FR-08
Feature: FR-08 Create a reservation
  As a customer
  I want to reserve a pitch for a date, start time and duration
  So that the pitch is held for my game

  Background:
    Given the facility has been reset with its demo data

  Scenario: Customer reserves a free slot
    Given I am logged in as "customer Ahmad"
    When I book "Falcon Arena" on "2026-11-10" at "18:00" for 60 minutes
    Then the response status should be 201
    And the response field "status" should be "PENDING"
    And the response field "reference" should start with "FP-261110-"
    And the response field "payment.status" should be "UNPAID"
    And the response field "payment.method" should be "CASH_AT_FACILITY"

  Scenario: Booking is confirmed immediately when auto-confirm is enabled
    Given I am logged in as "the administrator"
    And I send a PUT request to "/api/admin/settings" with:
      """
      {"values": {"booking.auto-confirm": "true"}}
      """
    And I am logged in as "customer Ahmad"
    When I book "Falcon Arena" on "2026-11-10" at "18:00" for 60 minutes
    Then the response status should be 201
    And the response field "status" should be "CONFIRMED"

  Scenario: A visitor who is not logged in cannot reserve
    Given I am a guest visitor
    When I book "Falcon Arena" on "2026-11-10" at "18:00" for 60 minutes
    Then the response status should be 401
    And the error code should be "UNAUTHORIZED"

  Scenario: Staff accounts cannot create customer reservations
    Given I am logged in as "the administrator"
    When I book "Falcon Arena" on "2026-11-10" at "18:00" for 60 minutes
    Then the response status should be 403
    And the error code should be "FORBIDDEN"

  Scenario: An inactive pitch cannot be reserved
    Given I am logged in as "customer Ahmad"
    When I book "Training Ground B" on "2026-11-10" at "10:00" for 60 minutes
    Then the response status should be 422
    And the error code should be "PITCH_INACTIVE"

  Scenario: A duration that is not a multiple of 30 minutes is rejected
    Given I am logged in as "customer Ahmad"
    When I book "Falcon Arena" on "2026-11-10" at "10:00" for 75 minutes
    Then the response status should be 400
    And the error code should be "INVALID_DURATION"

  Scenario: A reservation outside the pitch opening hours is rejected
    Given I am logged in as "customer Ahmad"
    When I book "Eagle Park" on "2026-11-10" at "08:00" for 60 minutes
    Then the response status should be 422
    And the error code should be "OUTSIDE_OPERATING_HOURS"

  Scenario: A reservation beyond the 30-day booking horizon is rejected
    Given I am logged in as "customer Ahmad"
    When I book "Falcon Arena" on "2026-12-10" at "10:00" for 60 minutes
    Then the response status should be 422
    And the error code should be "BEYOND_HORIZON"
```

| Field | Value |
|---|---|
| **Cucumber executions** | • Customer reserves a free slot: 1 pass, 0 fail, 0 skipped<br>• Booking is confirmed immediately when auto-confirm is enabled: 1 pass, 0 fail, 0 skipped<br>• A visitor who is not logged in cannot reserve: 1 pass, 0 fail, 0 skipped<br>• Staff accounts cannot create customer reservations: 1 pass, 0 fail, 0 skipped<br>• An inactive pitch cannot be reserved: 1 pass, 0 fail, 0 skipped<br>• A duration that is not a multiple of 30 minutes is rejected: 1 pass, 0 fail, 0 skipped<br>• A reservation outside the pitch opening hours is rejected: 1 pass, 0 fail, 0 skipped<br>• A reservation beyond the 30-day booking horizon is rejected: 1 pass, 0 fail, 0 skipped |

**Table 8-1: Equivalent Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| EP-08-01 | Valid class: customer books a free slot | Falcon Arena, 2026-11-10 18:00, 60 min | Pass — HTTP 201 - reference=FP-261110-PYM63, status=PENDING, totalPrice=28.75; response checks passed | HTTP 201 - status PENDING, reference FP-261110-XXXXX |
| EP-08-02 | Invalid class: not logged in | No token; Falcon Arena, 2026-11-10 18:00, 60 min | Pass — HTTP 401 - UNAUTHORIZED: Authentication is required. Please log in. | HTTP 401 - UNAUTHORIZED |
| EP-08-03 | Invalid class: staff (non-customer) account | Admin token; Falcon Arena, 2026-11-10 18:00 | Pass — HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN |
| EP-08-04 | Invalid class: required field missing | startTime omitted | Pass — HTTP 400 - VALIDATION_FAILED: Start time is required [fields: startTime] | HTTP 400 - VALIDATION_FAILED (startTime) |
| EP-08-05 | Invalid class: pitch is inactive | Training Ground B, 2026-11-10 10:00, 60 min | Pass — HTTP 422 - PITCH_INACTIVE: This pitch is currently not accepting bookings | HTTP 422 - PITCH_INACTIVE |
| EP-08-06 | Invalid class: pitch does not exist | pitchId=999 | Pass — HTTP 404 - NOT_FOUND: Pitch not found | HTTP 404 - NOT_FOUND |
| EP-08-07 | Invalid class: start time not on a 30-minute boundary | startTime=10:15 | Pass — HTTP 400 - INVALID_START_TIME: Start time must align to 30-minute slots | HTTP 400 - INVALID_START_TIME |
| EP-08-08 | Invalid class: before the pitch opens | Eagle Park (opens 09:00), startTime=08:00 | Pass — HTTP 422 - OUTSIDE_OPERATING_HOURS: The booking must be within operating hours (09:00 - 22:00) | HTTP 422 - OUTSIDE_OPERATING_HOURS |
| EP-08-09 | Valid class: auto-confirm policy enabled | booking.auto-confirm=true; valid request | Pass — HTTP 201 - reference=FP-261110-QXCNH, status=CONFIRMED, totalPrice=28.75; response checks passed | HTTP 201 - status CONFIRMED |
| EP-08-10 | Invalid class: notes longer than 500 characters | notes=501 chars | Pass — HTTP 400 - VALIDATION_FAILED: Notes must not exceed 500 characters [fields: notes] | HTTP 400 - VALIDATION_FAILED (notes) |
| EP-08-11 | Invalid class: duration not a multiple of 30 | duration=75 | Pass — HTTP 400 - INVALID_DURATION: Duration must be in steps of 30 minutes | HTTP 400 - INVALID_DURATION |

**Table 8-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| BVA-08-01 | Duration = 30 (min 60 - one step) | duration=30 | Pass — HTTP 400 - INVALID_DURATION: Duration must be between 60 and 180 minutes | HTTP 400 - INVALID_DURATION |
| BVA-08-02 | Duration = 60 (min) | duration=60 | Pass — HTTP 201 - reference=FP-261110-4ZC8E, status=PENDING, totalPrice=20.0 | HTTP 201 - booking created |
| BVA-08-03 | Duration = 180 (max) | duration=180 | Pass — HTTP 201 - reference=FP-261110-ZA4VR, status=PENDING, totalPrice=65.0 | HTTP 201 - booking created |
| BVA-08-04 | Duration = 210 (max + one step) | duration=210 | Pass — HTTP 400 - INVALID_DURATION: Duration must be between 60 and 180 minutes | HTTP 400 - INVALID_DURATION |
| BVA-08-05 | Start = now (lead time 0 &lt; 30 min) | date=2026-11-09, startTime=08:00 (now 08:00) | Pass — HTTP 422 - BOOKING_IN_PAST: Bookings must start at least 30 minutes from now | HTTP 422 - BOOKING_IN_PAST |
| BVA-08-06 | Start = now + 30 min (minimum lead time) | date=2026-11-09, startTime=08:30 | Pass — HTTP 201 - reference=FP-261109-MF2J8, status=PENDING, totalPrice=20.0 | HTTP 201 - booking created |
| BVA-08-07 | Date = today + 30 days (max advance) | date=2026-12-09 | Pass — HTTP 201 - reference=FP-261209-BMHUQ, status=PENDING, totalPrice=20.0 | HTTP 201 - booking created |
| BVA-08-08 | Date = today + 31 days (max advance + 1) | date=2026-12-10 | Pass — HTTP 422 - BEYOND_HORIZON: Bookings can be made at most 30 days in advance | HTTP 422 - BEYOND_HORIZON |
| BVA-08-09 | End time = closing time 23:00 | startTime=22:00, duration=60 | Pass — HTTP 201 - reference=FP-261110-NHCFA, status=PENDING, totalPrice=25.0 | HTTP 201 - booking created |
| BVA-08-10 | End time = closing time + 30 min | startTime=22:30, duration=60 | Pass — HTTP 422 - OUTSIDE_OPERATING_HOURS: The booking must be within operating hours (08:00 - 23:00) | HTTP 422 - OUTSIDE_OPERATING_HOURS |

**Table 8-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-08-01 | create: every success statement (booking, payment, notification, audit)<br>Method: BookingService.create<br>Test: Fr08CreateReservationWhiteBoxTest.sc01_createSuccess | Falcon 2026-11-10 14:00, 60 min, notes 'Bring bibs' | returns PENDING 25.00 UNPAID CASH_AT_FACILITY ref=true notes=Bring bibs notified=BOOKING_CREATED | returns PENDING 25.00 UNPAID CASH_AT_FACILITY ref=true notes=Bring bibs notified=BOOKING_CREATED | Pass |
| SC-08-02 | requireBookingInputs: every 'errors.put' statement<br>Method: BookingService.requireBookingInputs<br>Test: Fr08CreateReservationWhiteBoxTest.sc02_missingInputs | pitchId/date/startTime/duration all null | throws 400 VALIDATION_FAILED [date, durationMinutes, pitchId, startTime] | throws 400 VALIDATION_FAILED [date, durationMinutes, pitchId, startTime] | Pass |
| SC-08-03 | create: notes &gt; 500 statement<br>Method: BookingService.create<br>Test: Fr08CreateReservationWhiteBoxTest.sc03_notesTooLong | notes 501 chars | throws 400 VALIDATION_FAILED [notes] | throws 400 VALIDATION_FAILED [notes] | Pass |
| SC-08-04 | create: customer not found statement<br>Method: BookingService.create<br>Test: Fr08CreateReservationWhiteBoxTest.sc04_unknownCustomer | customerId 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| SC-08-05 | create: pitch not found statement<br>Method: BookingService.create<br>Test: Fr08CreateReservationWhiteBoxTest.sc05_unknownPitch | pitchId 42 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| SC-08-06 | create: validateBooking throws before any save<br>Method: BookingService.create<br>Test: Fr08CreateReservationWhiteBoxTest.sc06_ruleViolationStopsCreation | duration 30 (&lt; 60) | throws 400 INVALID_DURATION | throws 400 INVALID_DURATION | Pass |

**Table 8-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-08-01 | create: req == null -&gt; TRUE for every input<br>Method: BookingService.create<br>Test: Fr08CreateReservationWhiteBoxTest.bc01_nullRequest | req = null | throws 400 VALIDATION_FAILED [date, durationMinutes, pitchId, startTime] | throws 400 VALIDATION_FAILED [date, durationMinutes, pitchId, startTime] | Pass |
| BC-08-02 | create: notes non-null but empty after trim -&gt; stored as null<br>Method: BookingService.create<br>Test: Fr08CreateReservationWhiteBoxTest.bc02_blankNotesStoredAsNull | notes '   ' | returns notes=null | returns notes=null | Pass |
| BC-08-03 | create: customer.isEnabled() -&gt; FALSE<br>Method: BookingService.create<br>Test: Fr08CreateReservationWhiteBoxTest.bc03_disabledCustomer | deactivated customer | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |
| BC-08-04 | create: role != CUSTOMER -&gt; TRUE<br>Method: BookingService.create<br>Test: Fr08CreateReservationWhiteBoxTest.bc04_nonCustomerRole | employee account | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |
| BC-08-05 | create: policy.autoConfirm() -&gt; TRUE (CONFIRMED + confirmation notice)<br>Method: BookingService.create<br>Test: Fr08CreateReservationWhiteBoxTest.bc05_autoConfirm | auto-confirm enabled | returns CONFIRMED BOOKING_CONFIRMED | returns CONFIRMED BOOKING_CONFIRMED | Pass |
| BC-08-06 | validateRules: !pitch.isActive() -&gt; TRUE<br>Method: AvailabilityService.validateRules<br>Test: Fr08CreateReservationWhiteBoxTest.bc06_inactivePitch | inactive pitch | throws 422 PITCH_INACTIVE | throws 422 PITCH_INACTIVE | Pass |
| BC-08-07 | validateRules: duration &gt; max (180) -&gt; TRUE<br>Method: AvailabilityService.validateRules<br>Test: Fr08CreateReservationWhiteBoxTest.bc07_durationAboveMax | 210 min | throws 400 INVALID_DURATION | throws 400 INVALID_DURATION | Pass |
| BC-08-08 | validateRules: duration % 30 != 0 -&gt; TRUE<br>Method: AvailabilityService.validateRules<br>Test: Fr08CreateReservationWhiteBoxTest.bc08_durationNotMultipleOfStep | 75 min | throws 400 INVALID_DURATION | throws 400 INVALID_DURATION | Pass |
| BC-08-09 | validateRules: start minute % 30 != 0 -&gt; TRUE<br>Method: AvailabilityService.validateRules<br>Test: Fr08CreateReservationWhiteBoxTest.bc09_startMinuteNotAligned | 14:15 | throws 400 INVALID_START_TIME | throws 400 INVALID_START_TIME | Pass |
| BC-08-10 | validateRules: start second != 0 -&gt; TRUE<br>Method: AvailabilityService.validateRules<br>Test: Fr08CreateReservationWhiteBoxTest.bc10_startHasSeconds | 14:00:30 | throws 400 INVALID_START_TIME | throws 400 INVALID_START_TIME | Pass |
| BC-08-11 | validateRules: start nano != 0 -&gt; TRUE<br>Method: AvailabilityService.validateRules<br>Test: Fr08CreateReservationWhiteBoxTest.bc11_startHasNanos | 14:00:00.000000001 | throws 400 INVALID_START_TIME | throws 400 INVALID_START_TIME | Pass |
| BC-08-12 | validateRules: start before now + 30 min -&gt; TRUE<br>Method: AvailabilityService.validateRules<br>Test: Fr08CreateReservationWhiteBoxTest.bc12_insideLeadTime | today 08:00 (now 08:00) | throws 422 BOOKING_IN_PAST | throws 422 BOOKING_IN_PAST | Pass |
| BC-08-13 | validateRules: start == now + 30 min -&gt; FALSE (allowed)<br>Method: AvailabilityService.validateRules<br>Test: Fr08CreateReservationWhiteBoxTest.bc13_exactlyAtLeadTime | today 08:30 | returns valid | returns valid | Pass |
| BC-08-14 | validateRules: date after today + 30 days -&gt; TRUE<br>Method: AvailabilityService.validateRules<br>Test: Fr08CreateReservationWhiteBoxTest.bc14_beyondHorizon | 2026-12-10 | throws 422 BEYOND_HORIZON | throws 422 BEYOND_HORIZON | Pass |
| BC-08-15 | validateRules: operatingWindow empty -&gt; FACILITY_CLOSED<br>Method: AvailabilityService.validateRules<br>Test: Fr08CreateReservationWhiteBoxTest.bc15_facilityClosed | Tuesday closed | throws 422 FACILITY_CLOSED | throws 422 FACILITY_CLOSED | Pass |
| BC-08-16 | validateRules: start before window open -&gt; TRUE<br>Method: AvailabilityService.validateRules<br>Test: Fr08CreateReservationWhiteBoxTest.bc16_startBeforeOpening | pitch opens 10:00, start 09:30 | throws 422 OUTSIDE_OPERATING_HOURS | throws 422 OUTSIDE_OPERATING_HOURS | Pass |
| BC-08-17 | validateRules: end after window close -&gt; TRUE<br>Method: AvailabilityService.validateRules<br>Test: Fr08CreateReservationWhiteBoxTest.bc17_endAfterClosing | 22:30 + 60 min (close 23:00) | throws 422 OUTSIDE_OPERATING_HOURS | throws 422 OUTSIDE_OPERATING_HOURS | Pass |
| BC-08-18 | validateRules: end date != start date -&gt; TRUE<br>Method: AvailabilityService.validateRules<br>Test: Fr08CreateReservationWhiteBoxTest.bc18_endOnNextDay | 22:30 + 120 min (ends 00:30) | throws 422 OUTSIDE_OPERATING_HOURS | throws 422 OUTSIDE_OPERATING_HOURS | Pass |
| BC-08-19 | validateRules: end == close -&gt; all window conditions FALSE<br>Method: AvailabilityService.validateRules<br>Test: Fr08CreateReservationWhiteBoxTest.bc19_endsExactlyAtClosing | 22:00 + 60 min | returns valid | returns valid | Pass |
| BC-08-20 | generateReference: existsByReference TRUE then FALSE -&gt; second candidate returned<br>Method: BookingService.generateReference<br>Test: Fr08CreateReservationWhiteBoxTest.bc20_referenceRetry | first candidate already used | returns true | returns true | Pass |
| BC-08-21 | generateReference: 10 collisions -&gt; loop exits and throws<br>Method: BookingService.generateReference<br>Test: Fr08CreateReservationWhiteBoxTest.bc21_referenceExhausted | every candidate used | throws IllegalStateException | throws IllegalStateException | Pass |
| BC-08-22 | create: booking entity end time and duration derived from request<br>Method: BookingService.create<br>Test: Fr08CreateReservationWhiteBoxTest.bc22_savedBookingFields | 14:00, 90 min | returns 2026-11-10T15:30 90 | returns 2026-11-10T15:30 90 | Pass |

## Requirement #9: Full Description in BDD Format

### FR-09: Calculate Booking Price

| Field | Value |
|---|---|
| **Actor(s)** | Visitor, Customer, Administrator |
| **Description** | The price of a reservation is calculated per 30-minute segment from the pitch hourly rate. For every segment the percentages of all applicable active pricing rules (weekend, peak hour, promotion; global or pitch-specific, optionally limited by days, time window and validity dates) are added and applied. The total is never negative and is rounded half-up to two decimals. Customers can request a quote before booking; administrators manage the pricing rules. |
| **Preconditions** | • The pitch exists. Pricing rules are optional. |
| **Expected rules** | • Segment price = hourly rate / 2 x (1 + sum of rule percentages / 100), minimum 0.<br>• Rule percentage must be between -90 and +200; if supplied, both window times must align and be ordered; validity dates may not be reversed.<br>• The quote and stored booking use the same pricing logic; the amount can change if the price or applicable rules change before booking. |
| **Implementation mapping** | PublicController.quote; BookingService.quote; PricingService.calculate/ruleApplies/validateRule/createRule/updateRule/deleteRule |
| **Automated test mapping** | CucumberSuite → FR-09-calculate-price.feature; Fr09CalculatePriceBlackBoxTest; Fr09CalculatePriceWhiteBoxTest |

#### Gherkin — FR-09-calculate-price.feature

```gherkin
@FR-09
Feature: FR-09 Calculate booking price
  As a customer
  I want the system to calculate the price of a reservation from the pitch rate and pricing rules
  So that I know the exact amount before I book

  Background:
    Given the facility has been reset with its demo data
    And I am a guest visitor

  Scenario Outline: Price quote applies the pitch rate and the matching pricing rules
    When I send a GET request to "/api/pitches/{pitch:<pitch>}/quote?date=<date>&startTime=<time>&duration=<minutes>"
    Then the response status should be 200
    And the response field "totalPrice" should be "<price>"
    And the response field "currency" should be "JOD"

    Examples:
      | pitch         | date       | time  | minutes | price  | rule applied                 |
      | Falcon Arena  | 2026-11-10 | 14:00 | 60      | 25.00  | standard rate                |
      | Falcon Arena  | 2026-11-14 | 14:00 | 60      | 30.00  | weekend +20%                 |
      | Falcon Arena  | 2026-11-10 | 19:00 | 60      | 28.75  | peak hours +15%              |
      | Falcon Arena  | 2026-11-13 | 19:00 | 60      | 33.75  | weekend and peak +35%        |
      | Falcon Arena  | 2026-11-10 | 09:00 | 60      | 20.00  | morning saver promotion -20% |
      | Royal Stadium | 2026-11-10 | 14:00 | 120     | 240.00 | two hours at 120.00/h        |

  Scenario: The created booking stores the same price as the quote
    Given I am logged in as "customer Ahmad"
    When I book "Falcon Arena" on "2026-11-13" at "19:00" for 60 minutes
    Then the response status should be 201
    And the response field "totalPrice" should be "33.75"

  Scenario: A quote for a duration that is not allowed is rejected
    When I send a GET request to "/api/pitches/{pitch:Falcon Arena}/quote?date=2026-11-10&startTime=14:00&duration=45"
    Then the response status should be 400
    And the error code should be "INVALID_DURATION"

  Scenario: A pricing rule added by the administrator changes the quote
    Given I am logged in as "the administrator"
    And I send a POST request to "/api/admin/pricing-rules" with:
      """
      {"name": "Falcon special", "type": "PROMOTION", "pitchId": {pitch:Falcon Arena}, "percentChange": 10}
      """
    And the response status should be 201
    When I send a GET request to "/api/pitches/{pitch:Falcon Arena}/quote?date=2026-11-10&startTime=14:00&duration=60"
    Then the response field "totalPrice" should be "27.50"
```

| Field | Value |
|---|---|
| **Cucumber executions** | • Price quote applies the pitch rate and the matching pricing rules: 6 pass, 0 fail, 0 skipped<br>• The created booking stores the same price as the quote: 1 pass, 0 fail, 0 skipped<br>• A quote for a duration that is not allowed is rejected: 1 pass, 0 fail, 0 skipped<br>• A pricing rule added by the administrator changes the quote: 1 pass, 0 fail, 0 skipped |

**Table 9-1: Equivalent Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| EP-09-01 | Valid class: weekday afternoon, no rule applies (standard rate 25.00/h) | Falcon Arena, 2026-11-10 14:00, 60 min | Pass — HTTP 200 - totalPrice=25.0, available=true, message=This slot is available; response checks passed | HTTP 200 - totalPrice=25.00 |
| EP-09-02 | Valid class: weekend rate (+20%) | Falcon Arena, 2026-11-14 14:00, 60 min | Pass — HTTP 200 - totalPrice=30.0, available=true, message=This slot is available; response checks passed | HTTP 200 - totalPrice=30.00 |
| EP-09-03 | Valid class: peak hours (+15%) | Falcon Arena, 2026-11-10 19:00, 60 min | Pass — HTTP 200 - totalPrice=28.75, available=true, message=This slot is available; response checks passed | HTTP 200 - totalPrice=28.75 |
| EP-09-04 | Valid class: weekend and peak combined (+35%) | Falcon Arena, 2026-11-13 19:00, 60 min | Pass — HTTP 200 - totalPrice=33.75, available=true, message=This slot is available; response checks passed | HTTP 200 - totalPrice=33.75 |
| EP-09-05 | Valid class: promotional discount (-20%) | Falcon Arena, 2026-11-10 09:00, 60 min | Pass — HTTP 200 - totalPrice=20.0, available=true, message=This slot is available; response checks passed | HTTP 200 - totalPrice=20.00 |
| EP-09-06 | Valid class: different pitch price (Royal Stadium 120.00/h), 2 hours | Royal Stadium, 2026-11-10 14:00, 120 min | Pass — HTTP 200 - totalPrice=240.0, available=true, message=This slot is available; response checks passed | HTTP 200 - totalPrice=240.00 |
| EP-09-07 | Invalid class: duration not allowed | Falcon Arena, 2026-11-10 14:00, 45 min | Pass — HTTP 400 - INVALID_DURATION: Duration must be between 60 and 180 minutes | HTTP 400 - INVALID_DURATION |
| EP-09-08 | Valid class: created booking stores the calculated price | Book Falcon Arena, 2026-11-13 19:00, 60 min | Pass — HTTP 201 - reference=FP-261113-NFTHD, status=PENDING, totalPrice=33.75; response checks passed | HTTP 201 - totalPrice=33.75 (same as quote) |
| EP-09-09 | Valid class: pitch-specific rule added by admin (+10%) | Falcon Arena, 2026-11-10 14:00, 60 min | Pass — HTTP 200 - totalPrice=27.5, available=true, message=This slot is available; response checks passed | HTTP 200 - totalPrice=27.50 |

**Table 9-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| BVA-09-01 | Ends exactly when peak starts (17:00-18:00) | Falcon Arena, 2026-11-10 17:00, 60 min | Pass — HTTP 200 - totalPrice=25.0, available=true, message=This slot is available; response checks passed | HTTP 200 - totalPrice=25.00 |
| BVA-09-02 | Last 30 min inside peak (17:30-18:30) | Falcon Arena, 2026-11-10 17:30, 60 min | Pass — HTTP 200 - totalPrice=26.88, available=true, message=This slot is available; response checks passed | HTTP 200 - totalPrice=26.88 |
| BVA-09-03 | First 30 min inside peak (21:30-22:30) | Falcon Arena, 2026-11-10 21:30, 60 min | Pass — HTTP 200 - totalPrice=26.88, available=true, message=This slot is available; response checks passed | HTTP 200 - totalPrice=26.88 |
| BVA-09-04 | Starts exactly when peak ends (22:00-23:00) | Falcon Arena, 2026-11-10 22:00, 60 min | Pass — HTTP 200 - totalPrice=25.0, available=true, message=This slot is available; response checks passed | HTTP 200 - totalPrice=25.00 |
| BVA-09-05 | Promotion covers first 30 min only (11:30-12:30) | Falcon Arena, 2026-11-10 11:30, 60 min | Pass — HTTP 200 - totalPrice=22.5, available=true, message=This slot is available; response checks passed | HTTP 200 - totalPrice=22.50 |
| BVA-09-06 | Starts exactly when promotion ends (12:00-13:00) | Falcon Arena, 2026-11-10 12:00, 60 min | Pass — HTTP 200 - totalPrice=25.0, available=true, message=This slot is available; response checks passed | HTTP 200 - totalPrice=25.00 |
| BVA-09-07 | Thursday = last promotion weekday | Falcon Arena, 2026-11-12 10:00, 60 min | Pass — HTTP 200 - totalPrice=20.0, available=true, message=This slot is available; response checks passed | HTTP 200 - totalPrice=20.00 |
| BVA-09-08 | Friday = first weekend day (weekend rate, no promotion) | Falcon Arena, 2026-11-13 10:00, 60 min | Pass — HTTP 200 - totalPrice=30.0, available=true, message=This slot is available; response checks passed | HTTP 200 - totalPrice=30.00 |
| BVA-09-09 | Duration = 180 (max), no rules | Falcon Arena, 2026-11-10 13:00, 180 min | Pass — HTTP 200 - totalPrice=75.0, available=true, message=This slot is available; response checks passed | HTTP 200 - totalPrice=75.00 |
| BVA-09-10 | Duration = 60 (min), no rules | Falcon Arena, 2026-11-10 13:00, 60 min | Pass — HTTP 200 - totalPrice=25.0, available=true, message=This slot is available; response checks passed | HTTP 200 - totalPrice=25.00 |

**Table 9-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-09-01 | calculate: segment loop without applicable rules<br>Method: PricingService.calculate<br>Test: Fr09CalculatePriceWhiteBoxTest.sc01_baseRate | Tuesday 14:00, 60 min, rules: weekend, peak | returns 25.00 [] | returns 25.00 [] | Pass |
| SC-09-02 | calculate: rule percentages summed and rule names collected<br>Method: PricingService.calculate<br>Test: Fr09CalculatePriceWhiteBoxTest.sc02_combinedRules | Saturday 19:00, 60 min (weekend +20%, peak +15%) | returns 33.75 [Weekend, Peak] | returns 33.75 [Weekend, Peak] | Pass |
| SC-09-03 | calculate: duration &lt;= 0 statement<br>Method: PricingService.calculate<br>Test: Fr09CalculatePriceWhiteBoxTest.sc03_invalidDuration | 0 min | throws 400 INVALID_DURATION | throws 400 INVALID_DURATION | Pass |
| SC-09-04 | BookingService.quote: all statements, slot free<br>Method: BookingService.quote<br>Test: Fr09CalculatePriceWhiteBoxTest.sc04_quoteAvailable | pitch 1, Tuesday 21:30, 60 min | returns 26.88 base=25.00 adj=1.88 available=true JOD | returns 26.88 base=25.00 adj=1.88 available=true JOD | Pass |
| SC-09-05 | BookingService.quote: conflict caught, available=false with message<br>Method: BookingService.quote<br>Test: Fr09CalculatePriceWhiteBoxTest.sc05_quoteUnavailable | Tuesday 14:00, 60 min, slot booked | returns available=false 25.00 | returns available=false 25.00 | Pass |
| SC-09-06 | createRule/apply: rule saved with normalised values<br>Method: PricingService.createRule / PricingService.apply<br>Test: Fr09CalculatePriceWhiteBoxTest.sc06_createRule | ' Promo ', PROMOTION, -10.005 % | returns Promo -10.01 active=true All pitches | returns Promo -10.01 active=true All pitches | Pass |
| SC-09-07 | updateRule + deleteRule statements<br>Method: PricingService.updateRule / PricingService.deleteRule<br>Test: Fr09CalculatePriceWhiteBoxTest.sc07_updateAndDeleteRule | rule 7 -&gt; 'Promo' -10 %, inactive; then delete | returns Promo active=false deleted | returns Promo active=false deleted | Pass |
| SC-09-08 | listRules: mapping statement<br>Method: PricingService.listRules<br>Test: Fr09CalculatePriceWhiteBoxTest.sc08_listRules | 2 stored rules | returns 2 item(s) | returns 2 item(s) | Pass |
| SC-09-09 | hourlyRateAt: apply only the rules at the slot start<br>Method: PricingService.hourlyRateAt<br>Test: Fr09CalculatePriceWhiteBoxTest.sc09_slotRateChangesExactlyAtPeakStart | Tuesday 17:30 and 18:00 with peak starting at 18:00 | returns 25.00 then 28.75 | returns 25.00 then 28.75 | Pass |

**Table 9-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-09-01 | ruleApplies: !active -&gt; TRUE<br>Method: PricingService.ruleApplies<br>Test: Fr09CalculatePriceWhiteBoxTest.bc01_inactiveRule | inactive weekend rule, Saturday | returns false | returns false | Pass |
| BC-09-02 | ruleApplies: rule pitch != booking pitch -&gt; TRUE<br>Method: PricingService.ruleApplies<br>Test: Fr09CalculatePriceWhiteBoxTest.bc02_otherPitchRule | rule for pitch 2, booking pitch 1 | returns false | returns false | Pass |
| BC-09-03 | ruleApplies: rule pitch == booking pitch -&gt; FALSE (continue)<br>Method: PricingService.ruleApplies<br>Test: Fr09CalculatePriceWhiteBoxTest.bc03_samePitchRule | rule for pitch 1, Saturday | returns true | returns true | Pass |
| BC-09-04 | ruleApplies: days non-empty and day not contained -&gt; TRUE<br>Method: PricingService.ruleApplies<br>Test: Fr09CalculatePriceWhiteBoxTest.bc04_dayNotInRule | weekend rule, Tuesday | returns false | returns false | Pass |
| BC-09-05 | ruleApplies: date before validFrom -&gt; TRUE<br>Method: PricingService.ruleApplies<br>Test: Fr09CalculatePriceWhiteBoxTest.bc05_beforeValidFrom | validFrom 2026-11-15, Saturday 11-14 | returns false | returns false | Pass |
| BC-09-06 | ruleApplies: date after validTo -&gt; TRUE<br>Method: PricingService.ruleApplies<br>Test: Fr09CalculatePriceWhiteBoxTest.bc06_afterValidTo | validTo 2026-11-13, Saturday 11-14 | returns false | returns false | Pass |
| BC-09-07 | ruleApplies: validFrom/validTo set and date inside (both FALSE)<br>Method: PricingService.ruleApplies<br>Test: Fr09CalculatePriceWhiteBoxTest.bc07_withinValidity | validity 11-14..11-14 | returns true | returns true | Pass |
| BC-09-08 | ruleApplies: time before window start<br>Method: PricingService.ruleApplies<br>Test: Fr09CalculatePriceWhiteBoxTest.bc08_beforeWindowStart | peak 18-22, 17:30 | returns false | returns false | Pass |
| BC-09-09 | ruleApplies: time == window end (exclusive)<br>Method: PricingService.ruleApplies<br>Test: Fr09CalculatePriceWhiteBoxTest.bc09_atWindowEnd | peak 18-22, 22:00 | returns false | returns false | Pass |
| BC-09-10 | ruleApplies: time == window start (inclusive)<br>Method: PricingService.ruleApplies<br>Test: Fr09CalculatePriceWhiteBoxTest.bc10_atWindowStart | peak 18-22, 18:00 | returns true | returns true | Pass |
| BC-09-11 | ruleApplies: start set but end null -&gt; window ignored<br>Method: PricingService.ruleApplies<br>Test: Fr09CalculatePriceWhiteBoxTest.bc11_halfWindowIgnored | start 18:00, end null, 09:00 | returns true | returns true | Pass |
| BC-09-12 | calculate: factor &lt; 0 -&gt; clamped to 0<br>Method: PricingService.calculate<br>Test: Fr09CalculatePriceWhiteBoxTest.bc12_negativeFactorClamped | rule -150 % | returns 0.00 [Free] | returns 0.00 [Free] | Pass |
| BC-09-13 | calculate: last segment shorter than 30 min (min(30, remaining))<br>Method: PricingService.calculate<br>Test: Fr09CalculatePriceWhiteBoxTest.bc13_partialSegment | 45 min at 25.00/h | returns 18.75 [] | returns 18.75 [] | Pass |
| BC-09-14 | calculate: rule applies to some segments only<br>Method: PricingService.calculate<br>Test: Fr09CalculatePriceWhiteBoxTest.bc14_ruleStartsMidBooking | Tuesday 17:30, 60 min, peak from 18:00 | returns 26.88 [Peak] | returns 26.88 [Peak] | Pass |
| BC-09-15 | validateRule: req == null -&gt; TRUE<br>Method: PricingService.validateRule<br>Test: Fr09CalculatePriceWhiteBoxTest.bc15_validateNullRule | null | returns errors [request] | returns errors [request] | Pass |
| BC-09-16 | validateRule: name too short, type null, percent null<br>Method: PricingService.validateRule<br>Test: Fr09CalculatePriceWhiteBoxTest.bc16_validateMissingFields | name 'ab', type null, percent null | returns errors [name, percentChange, type] | returns errors [name, percentChange, type] | Pass |
| BC-09-17 | validateRule: percent &lt; -90 -&gt; TRUE<br>Method: PricingService.validateRule<br>Test: Fr09CalculatePriceWhiteBoxTest.bc17_percentBelowMin | -91 | returns errors [percentChange] | returns errors [percentChange] | Pass |
| BC-09-18 | validateRule: percent &gt; 200 -&gt; TRUE<br>Method: PricingService.validateRule<br>Test: Fr09CalculatePriceWhiteBoxTest.bc18_percentAboveMax | 201 | returns errors [percentChange] | returns errors [percentChange] | Pass |
| BC-09-19 | validateRule: percent == -90 / 200 -&gt; both range checks FALSE<br>Method: PricingService.validateRule<br>Test: Fr09CalculatePriceWhiteBoxTest.bc19_percentBounds | -90 and 200 | returns no errors\|no errors | returns no errors\|no errors | Pass |
| BC-09-20 | validateRule: (start == null) != (end == null) -&gt; TRUE<br>Method: PricingService.validateRule<br>Test: Fr09CalculatePriceWhiteBoxTest.bc20_onlyStartTime | start 18:00, end null | returns errors [startTime] | returns errors [startTime] | Pass |
| BC-09-21 | validateRule: end not after start -&gt; TRUE<br>Method: PricingService.validateRule<br>Test: Fr09CalculatePriceWhiteBoxTest.bc21_endNotAfterStart | 18:00-18:00 | returns errors [endTime] | returns errors [endTime] | Pass |
| BC-09-22 | validateRule: validTo before validFrom -&gt; TRUE<br>Method: PricingService.validateRule<br>Test: Fr09CalculatePriceWhiteBoxTest.bc22_validToBeforeValidFrom | from 2026-12-01 to 2026-11-30 | returns errors [validTo] | returns errors [validTo] | Pass |
| BC-09-23 | validateRule: PEAK_HOUR &amp;&amp; start == null -&gt; TRUE<br>Method: PricingService.validateRule<br>Test: Fr09CalculatePriceWhiteBoxTest.bc23_peakWithoutWindow | PEAK_HOUR, no times | returns errors [startTime] | returns errors [startTime] | Pass |
| BC-09-24 | validateRule: WEEKEND &amp;&amp; days empty -&gt; TRUE<br>Method: PricingService.validateRule<br>Test: Fr09CalculatePriceWhiteBoxTest.bc24_weekendWithoutDays | WEEKEND, days {} | returns errors [days] | returns errors [days] | Pass |
| BC-09-25 | validateRule: every optional field valid (all decisions FALSE)<br>Method: PricingService.validateRule<br>Test: Fr09CalculatePriceWhiteBoxTest.bc25_completeValidRule | PEAK_HOUR 18-22, Fri+Sat, 2026-11-01..2026-12-31, +15 % | returns no errors | returns no errors | Pass |
| BC-09-26 | apply: pitchId != null and pitch missing -&gt; NOT_FOUND<br>Method: PricingService.apply<br>Test: Fr09CalculatePriceWhiteBoxTest.bc26_ruleForUnknownPitch | pitchId 42 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-09-27 | apply: errors not empty -&gt; VALIDATION_FAILED<br>Method: PricingService.apply<br>Test: Fr09CalculatePriceWhiteBoxTest.bc27_invalidRuleRejected | percent 500 | throws 400 VALIDATION_FAILED [percentChange] | throws 400 VALIDATION_FAILED [percentChange] | Pass |
| BC-09-28 | updateRule / deleteRule: rule not found<br>Method: PricingService.updateRule<br>Test: Fr09CalculatePriceWhiteBoxTest.bc28_updateUnknownRule | rule 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-09-29 | hourlyRateAt: weekend and peak rates both apply<br>Method: PricingService.hourlyRateAt<br>Test: Fr09CalculatePriceWhiteBoxTest.bc29_hourlyRateAt | Friday 19:00 | returns 33.75 | returns 33.75 | Pass |

## Requirement #10: Full Description in BDD Format

### FR-10: Prevent Overlapping Reservations

| Field | Value |
|---|---|
| **Actor(s)** | System |
| **Description** | The system guarantees that a pitch is never reserved twice for overlapping time. Booking creation and rescheduling take a pessimistic write lock on the pitch row, then search for overlapping active bookings and blocked periods inside the same transaction. On PostgreSQL an exclusion constraint (btree_gist, tsrange [start, end)) rejects any overlapping active booking even if the application check were bypassed. |
| **Preconditions** | • A booking or blocked period may already exist for the pitch. |
| **Expected rules** | • Two intervals overlap when newStart &lt; existingEnd and existingStart &lt; newEnd (touching intervals do not overlap).<br>• Only PENDING, CONFIRMED and COMPLETED bookings occupy a slot; cancelled and rejected bookings free it.<br>• Overlap with a booking returns HTTP 409 SLOT_UNAVAILABLE; overlap with a block returns HTTP 409 SLOT_BLOCKED.<br>• A database constraint violation is reported as HTTP 409 DATA_CONFLICT. |
| **Implementation mapping** | BookingService.create/reschedule; AvailabilityService.validateBooking/checkConflicts/overlaps; PitchRepository.findByIdForUpdate; BookingRepository.findOverlapping; BlockedTimeRepository.findOverlapping; V3__booking_overlap_exclusion.sql (PostgreSQL) |
| **Automated test mapping** | CucumberSuite → FR-10-prevent-overlap.feature; Fr10PreventOverlapBlackBoxTest; Fr10PreventOverlapWhiteBoxTest |

#### Gherkin — FR-10-prevent-overlap.feature

```gherkin
@FR-10
Feature: FR-10 Prevent overlapping reservations
  As the facility
  I want the system to guarantee that a pitch can never be reserved twice for the same time
  So that customers are never double-booked

  Background:
    Given the facility has been reset with its demo data
    And "customer Ahmad" has booked "Falcon Arena" on "2026-11-10" at "18:00" for 60 minutes
    And the administrator has confirmed that booking

  Scenario: The identical slot cannot be booked again
    Given I am logged in as "customer Lina"
    When I book "Falcon Arena" on "2026-11-10" at "18:00" for 60 minutes
    Then the response status should be 409
    And the error code should be "SLOT_UNAVAILABLE"

  Scenario: A booking that partially overlaps is rejected
    Given I am logged in as "customer Lina"
    When I book "Falcon Arena" on "2026-11-10" at "18:30" for 90 minutes
    Then the response status should be 409
    And the error code should be "SLOT_UNAVAILABLE"

  Scenario: A booking that starts exactly when the other ends is accepted
    Given I am logged in as "customer Lina"
    When I book "Falcon Arena" on "2026-11-10" at "19:00" for 60 minutes
    Then the response status should be 201

  Scenario: The same time on a different pitch is accepted
    Given I am logged in as "customer Lina"
    When I book "Night Owl Dome" on "2026-11-10" at "18:00" for 60 minutes
    Then the response status should be 201

  Scenario: A slot during maintenance cannot be booked
    Given I am logged in as "customer Lina"
    When I book "Eagle Park" on "2026-11-12" at "10:00" for 60 minutes
    Then the response status should be 409
    And the error code should be "SLOT_BLOCKED"

  Scenario: Simultaneous requests for the same slot produce exactly one reservation
    When 8 different customers try to book "Royal Stadium" on "2026-11-10" at "20:00" for 60 minutes at the same time
    Then exactly 1 request should succeed and 7 should be rejected with status 409
    And there should be exactly 1 active booking at "Royal Stadium" on "2026-11-10"
```

| Field | Value |
|---|---|
| **Cucumber executions** | • The identical slot cannot be booked again: 1 pass, 0 fail, 0 skipped<br>• A booking that partially overlaps is rejected: 1 pass, 0 fail, 0 skipped<br>• A booking that starts exactly when the other ends is accepted: 1 pass, 0 fail, 0 skipped<br>• The same time on a different pitch is accepted: 1 pass, 0 fail, 0 skipped<br>• A slot during maintenance cannot be booked: 1 pass, 0 fail, 0 skipped<br>• Simultaneous requests for the same slot produce exactly one reservation: 1 pass, 0 fail, 0 skipped |

**Table 10-1: Equivalent Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| EP-10-01 | Invalid class: identical slot already booked | Existing 18:00-19:00; new Falcon Arena 18:00, 60 min | Pass — HTTP 409 - SLOT_UNAVAILABLE: The selected time overlaps an existing reservation. Please choose another slot. | HTTP 409 - SLOT_UNAVAILABLE |
| EP-10-02 | Invalid class: new booking starts inside an existing one | Existing 18:00-19:00; new 18:30, 90 min | Pass — HTTP 409 - SLOT_UNAVAILABLE: The selected time overlaps an existing reservation. Please choose another slot. | HTTP 409 - SLOT_UNAVAILABLE |
| EP-10-03 | Invalid class: new booking fully encloses an existing one | Existing 18:00-19:00; new 17:30, 120 min | Pass — HTTP 409 - SLOT_UNAVAILABLE: The selected time overlaps an existing reservation. Please choose another slot. | HTTP 409 - SLOT_UNAVAILABLE |
| EP-10-04 | Valid class: same time on a different pitch | Existing Falcon 18:00-19:00; new Night Owl Dome 18:00, 60 min | Pass — HTTP 201 - reference=FP-261110-USZ3W, status=PENDING, totalPrice=34.5 | HTTP 201 - booking created |
| EP-10-05 | Valid class: overlapping booking was cancelled | Cancelled booking 18:00-19:00; new 18:00, 60 min | Pass — HTTP 201 - reference=FP-261110-P8JUN, status=PENDING, totalPrice=28.75 | HTTP 201 - booking created |
| EP-10-06 | Invalid class: overlaps a maintenance period | Eagle Park maintenance 2026-11-12 09:00-13:00; new 10:00, 60 min | Pass — HTTP 409 - SLOT_BLOCKED: The pitch is unavailable during the selected time (maintenance: Turf grooming and line re-marking) | HTTP 409 - SLOT_BLOCKED |
| EP-10-07 | Valid class: overlapping booking was rejected | Rejected booking 18:00-19:00; new 18:00, 60 min | Pass — HTTP 201 - reference=FP-261110-M6875, status=PENDING, totalPrice=28.75 | HTTP 201 - booking created |
| EP-10-08 | Invalid class: 8 customers request the same slot simultaneously | 8 parallel POST /api/bookings, Royal Stadium 2026-11-10 20:00, 60 min | Pass — HTTP 201 - 1 created, 7 conflicts; response checks passed | Exactly 1 booking created (HTTP 201), 7 rejected (HTTP 409); 1 row stored |
| EP-10-09 | Invalid class: price quote requested for an occupied slot | GET quote Falcon Arena 2026-11-10 18:00, 60 min (taken) | Pass — HTTP 200 - totalPrice=28.75, available=false, message=The selected time overlaps an existing reservation. Please choose another slot.; response checks passed | HTTP 200 - available=false with conflict message |

**Table 10-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| BVA-10-01 | New end = existing start (touching, no overlap) | Existing 18:00-19:00; new 17:00-18:00 | Pass — HTTP 201 - reference=FP-261110-2DTSP, status=PENDING, totalPrice=25.0 | HTTP 201 - booking created |
| BVA-10-02 | New end = existing start + 30 min (overlap 30 min) | Existing 18:00-19:00; new 17:30-18:30 | Pass — HTTP 409 - SLOT_UNAVAILABLE: The selected time overlaps an existing reservation. Please choose another slot. | HTTP 409 - SLOT_UNAVAILABLE |
| BVA-10-03 | New start = existing end (touching, no overlap) | Existing 18:00-19:00; new 19:00-20:00 | Pass — HTTP 201 - reference=FP-261110-8LTAV, status=PENDING, totalPrice=28.75 | HTTP 201 - booking created |
| BVA-10-04 | New start = existing end - 30 min (overlap 30 min) | Existing 18:00-19:00; new 18:30-19:30 | Pass — HTTP 409 - SLOT_UNAVAILABLE: The selected time overlaps an existing reservation. Please choose another slot. | HTTP 409 - SLOT_UNAVAILABLE |
| BVA-10-05 | New start = maintenance end (13:00) | Eagle Park maintenance 09:00-13:00; new 13:00-14:00 | Pass — HTTP 201 - reference=FP-261112-D6CX5, status=PENDING, totalPrice=45.0 | HTTP 201 - booking created |
| BVA-10-06 | New start = maintenance end - 30 min | Eagle Park maintenance 09:00-13:00; new 12:30-13:30 | Pass — HTTP 409 - SLOT_BLOCKED: The pitch is unavailable during the selected time (maintenance: Turf grooming and line re-marking) | HTTP 409 - SLOT_BLOCKED |

**Table 10-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-10-01 | checkConflicts: both queries empty, method completes<br>Method: AvailabilityService.checkConflicts<br>Test: Fr10PreventOverlapWhiteBoxTest.sc01_freeSlot | 18:00-19:00, nothing stored | returns no conflict | returns no conflict | Pass |
| SC-10-02 | checkConflicts: clash statement throws SLOT_UNAVAILABLE<br>Method: AvailabilityService.checkConflicts<br>Test: Fr10PreventOverlapWhiteBoxTest.sc02_bookingClash | 18:00-19:00 vs confirmed 18:00-19:00 | throws 409 SLOT_UNAVAILABLE | throws 409 SLOT_UNAVAILABLE | Pass |
| SC-10-03 | checkConflicts: block statement throws SLOT_BLOCKED<br>Method: AvailabilityService.checkConflicts<br>Test: Fr10PreventOverlapWhiteBoxTest.sc03_blockedPeriod | 18:00-19:00 inside maintenance 17:00-19:00 | throws 409 SLOT_BLOCKED | throws 409 SLOT_BLOCKED | Pass |
| SC-10-04 | create: pitch row locked, overlap detected, nothing saved<br>Method: BookingService.create<br>Test: Fr10PreventOverlapWhiteBoxTest.sc04_createRejectsOverlap | customer 4 books 18:30-19:30 over 18:00-19:00 | throws 409 SLOT_UNAVAILABLE | throws 409 SLOT_UNAVAILABLE | Pass |

**Table 10-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-10-01 | checkConflicts: excludeBookingId equals overlapping id -&gt; no clash (reschedule in place)<br>Method: AvailabilityService.checkConflicts<br>Test: Fr10PreventOverlapWhiteBoxTest.bc01_excludeSelf | exclude 11, overlapping booking 11 | returns no conflict | returns no conflict | Pass |
| BC-10-02 | checkConflicts: excludeBookingId differs -&gt; clash<br>Method: AvailabilityService.checkConflicts<br>Test: Fr10PreventOverlapWhiteBoxTest.bc02_excludeOther | exclude 12, overlapping booking 11 | throws 409 SLOT_UNAVAILABLE | throws 409 SLOT_UNAVAILABLE | Pass |
| BC-10-03 | overlaps: aEnd.isAfter(bStart) -&gt; FALSE (back-to-back)<br>Method: AvailabilityService.overlaps<br>Test: Fr10PreventOverlapWhiteBoxTest.bc03_endsWhenOtherStarts | [17:00,18:00) vs [18:00,19:00) | returns false | returns false | Pass |
| BC-10-04 | overlaps: aStart.isBefore(bEnd) -&gt; FALSE<br>Method: AvailabilityService.overlaps<br>Test: Fr10PreventOverlapWhiteBoxTest.bc04_startsWhenOtherEnds | [19:00,20:00) vs [18:00,19:00) | returns false | returns false | Pass |
| BC-10-05 | overlaps: both conditions TRUE (partial overlap)<br>Method: AvailabilityService.overlaps<br>Test: Fr10PreventOverlapWhiteBoxTest.bc05_partialOverlap | [18:30,19:30) vs [18:00,19:00) | returns true | returns true | Pass |
| BC-10-06 | overlaps: interval inside another<br>Method: AvailabilityService.overlaps<br>Test: Fr10PreventOverlapWhiteBoxTest.bc06_containedInterval | [18:00,18:30) vs [17:00,20:00) | returns true | returns true | Pass |
| BC-10-07 | checkConflicts: query restricted to PENDING/CONFIRMED/COMPLETED<br>Method: AvailabilityService.checkConflicts<br>Test: Fr10PreventOverlapWhiteBoxTest.bc07_onlyOccupyingStatusesQueried | 18:00-19:00 | returns [PENDING, CONFIRMED, COMPLETED] | returns [PENDING, CONFIRMED, COMPLETED] | Pass |
| BC-10-08 | validateBooking: rules pass and no conflicts -&gt; completes<br>Method: AvailabilityService.validateBooking<br>Test: Fr10PreventOverlapWhiteBoxTest.bc08_validateBookingFullPath | Falcon 18:00, 60 min | returns valid | returns valid | Pass |

## Requirement #11: Full Description in BDD Format

### FR-11: View Booking History

| Field | Value |
|---|---|
| **Actor(s)** | Customer |
| **Description** | A signed-in customer lists the own reservations filtered by scope (ALL, UPCOMING, PAST, CANCELLED) and opens a single booking by reference with its payment information. Bookings of other customers are never revealed. |
| **Preconditions** | • The customer is signed in. |
| **Expected rules** | • CANCELLED and REJECTED are assigned to CANCELLED first; otherwise COMPLETED or ended (end at or before now) are PAST, and the rest are UPCOMING. ALL does not filter these categories.<br>• Upcoming bookings are sorted by start time ascending; the other scopes use repository order (start descending).<br>• Reference input is trimmed and normalised to uppercase; another customer's reference returns HTTP 404. |
| **Implementation mapping** | CustomerController.myBookings/myBooking; BookingService.myBookings/myBooking/classify/findOwned; BookingRepository.findByCustomerId |
| **Automated test mapping** | CucumberSuite → FR-11-booking-history.feature; Fr11BookingHistoryBlackBoxTest; Fr11BookingHistoryWhiteBoxTest |

#### Gherkin — FR-11-booking-history.feature

```gherkin
@FR-11
Feature: FR-11 View booking history
  As a customer
  I want to see my upcoming, past and cancelled reservations
  So that I can keep track of my games and payments

  Background:
    Given the facility has been reset with its demo data
    And "customer Ahmad" has booked "Falcon Arena" on "2026-11-11" at "18:00" for 60 minutes
    And "customer Ahmad" has a COMPLETED booking at "Royal Stadium" starting "2026-11-02T18:00" for 90 minutes with payment PAID
    And "customer Ahmad" has a CANCELLED booking at "Eagle Park" starting "2026-11-20T10:00" for 60 minutes with payment UNPAID
    And I am logged in as "customer Ahmad"

  Scenario: Customer sees all bookings
    When I send a GET request to "/api/bookings/my?scope=ALL"
    Then the response status should be 200
    And the response should contain 3 items

  Scenario Outline: Customer filters the history
    When I send a GET request to "/api/bookings/my?scope=<scope>"
    Then the response status should be 200
    And the response should contain 1 item
    And the response field "0.status" should be "<status>"

    Examples:
      | scope     | status    |
      | UPCOMING  | PENDING   |
      | PAST      | COMPLETED |
      | CANCELLED | CANCELLED |

  Scenario: Another customer's booking is not revealed
    Given "customer Ahmad" has booked "Night Owl Dome" on "2026-11-11" at "18:00" for 60 minutes
    And I am logged in as "customer Lina"
    When I send a GET request to "/api/bookings/{booking}"
    Then the response status should be 404
    And the error code should be "NOT_FOUND"

  Scenario: An unknown history filter is rejected
    When I send a GET request to "/api/bookings/my?scope=FUTURE"
    Then the response status should be 400
    And the error code should be "MALFORMED_REQUEST"
```

| Field | Value |
|---|---|
| **Cucumber executions** | • Customer sees all bookings: 1 pass, 0 fail, 0 skipped<br>• Customer filters the history: 3 pass, 0 fail, 0 skipped<br>• Another customer's booking is not revealed: 1 pass, 0 fail, 0 skipped<br>• An unknown history filter is rejected: 1 pass, 0 fail, 0 skipped |

**Table 11-1: Equivalent Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| EP-11-01 | Valid class: all bookings | scope=ALL (3 bookings exist) | Pass — HTTP 200 - 3 item(s); response checks passed | HTTP 200 - 3 booking(s) |
| EP-11-02 | Valid class: upcoming bookings | scope=UPCOMING | Pass — HTTP 200 - 1 item(s); response checks passed | HTTP 200 - 1 booking(s) |
| EP-11-03 | Valid class: previous bookings | scope=PAST | Pass — HTTP 200 - 1 item(s); response checks passed | HTTP 200 - 1 booking(s) |
| EP-11-04 | Valid class: cancelled bookings | scope=CANCELLED | Pass — HTTP 200 - 1 item(s); response checks passed | HTTP 200 - 1 booking(s) |
| EP-11-05 | Invalid class: another customer's booking reference | Lina requests Ahmad's reference | Pass — HTTP 404 - NOT_FOUND: Booking not found | HTTP 404 - NOT_FOUND (existence not revealed) |
| EP-11-06 | Invalid class: unknown scope value | scope=FUTURE | Pass — HTTP 400 - MALFORMED_REQUEST: The request is malformed or contains values in an invalid format | HTTP 400 - MALFORMED_REQUEST |
| EP-11-07 | Invalid class: not logged in | GET /api/bookings/my without token | Pass — HTTP 401 - UNAUTHORIZED: Authentication is required. Please log in. | HTTP 401 - UNAUTHORIZED |
| EP-11-08 | Valid class: own booking by reference (lower case) | GET /api/bookings/fp-261111-3dkjc | Pass — HTTP 200 - reference=FP-261111-3DKJC, status=PENDING, totalPrice=28.75 | HTTP 200 - booking details with payment |

**Table 11-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| BVA-11-01 | Confirmed booking ends exactly now (07:00-08:00, now 08:00) | scope=PAST | Pass — HTTP 200 - 1 item(s); response checks passed | HTTP 200 - 1 booking(s) |
| BVA-11-02 | Confirmed booking ends 30 min after now (07:30-08:30) | scope=UPCOMING | Pass — HTTP 200 - 1 item(s); response checks passed | HTTP 200 - 1 booking(s) |
| BVA-11-03 | Customer with zero bookings (minimum) | Lina, scope=ALL | Pass — HTTP 200 - 0 item(s); response checks passed | HTTP 200 - 0 booking(s) |
| BVA-11-04 | Customer with exactly one booking (minimum + 1) | Ahmad, scope=ALL | Pass — HTTP 200 - 1 item(s); response checks passed | HTTP 200 - 1 booking(s) |

**Table 11-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-11-01 | myBookings: loop adds every booking for scope ALL<br>Method: BookingService.myBookings<br>Test: Fr11BookingHistoryWhiteBoxTest.sc01_allBookings | scope ALL, 5 bookings | returns 1,2,3,4,5 | returns 1,2,3,4,5 | Pass |
| SC-11-02 | myBookings: UPCOMING filter and sort statements<br>Method: BookingService.myBookings<br>Test: Fr11BookingHistoryWhiteBoxTest.sc02_upcomingSorted | scope UPCOMING | returns 2,1 | returns 2,1 | Pass |
| SC-11-03 | myBooking: findOwned + mapping statements<br>Method: BookingService.myBooking<br>Test: Fr11BookingHistoryWhiteBoxTest.sc03_ownBookingByReference | ' fp-261110-t0001 ' (own booking) | returns FP-261110-T0001 CONFIRMED cancellable=true | returns FP-261110-T0001 CONFIRMED cancellable=true | Pass |

**Table 11-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-11-01 | myBookings: scope == null -&gt; ALL<br>Method: BookingService.myBookings<br>Test: Fr11BookingHistoryWhiteBoxTest.bc01_scopeNull | scope null | returns 5 item(s) | returns 5 item(s) | Pass |
| BC-11-02 | myBookings: classify == PAST filter, no sorting<br>Method: BookingService.myBookings<br>Test: Fr11BookingHistoryWhiteBoxTest.bc02_pastScope | scope PAST | returns 3 | returns 3 | Pass |
| BC-11-03 | myBookings: classify == CANCELLED filter<br>Method: BookingService.myBookings<br>Test: Fr11BookingHistoryWhiteBoxTest.bc03_cancelledScope | scope CANCELLED | returns 4,5 | returns 4,5 | Pass |
| BC-11-04 | classify: status == CANCELLED -&gt; TRUE<br>Method: BookingService.classify<br>Test: Fr11BookingHistoryWhiteBoxTest.bc04_cancelledStatus | CANCELLED, future | returns CANCELLED | returns CANCELLED | Pass |
| BC-11-05 | classify: status == REJECTED -&gt; TRUE<br>Method: BookingService.classify<br>Test: Fr11BookingHistoryWhiteBoxTest.bc05_rejectedStatus | REJECTED, future | returns CANCELLED | returns CANCELLED | Pass |
| BC-11-06 | classify: status == COMPLETED -&gt; TRUE<br>Method: BookingService.classify<br>Test: Fr11BookingHistoryWhiteBoxTest.bc06_completedStatus | COMPLETED, future end | returns PAST | returns PAST | Pass |
| BC-11-07 | classify: end.isAfter(now) -&gt; FALSE (end == now)<br>Method: BookingService.classify<br>Test: Fr11BookingHistoryWhiteBoxTest.bc07_endedAtNow | CONFIRMED ending exactly now | returns PAST | returns PAST | Pass |
| BC-11-08 | classify: end.isAfter(now) -&gt; TRUE<br>Method: BookingService.classify<br>Test: Fr11BookingHistoryWhiteBoxTest.bc08_endsOneMinuteLater | PENDING ending now + 1 min | returns UPCOMING | returns UPCOMING | Pass |
| BC-11-09 | findOwned: owner != customer -&gt; NOT_FOUND (existence not revealed)<br>Method: BookingService.findOwned<br>Test: Fr11BookingHistoryWhiteBoxTest.bc09_otherCustomersBooking | reference owned by customer 5 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-11-10 | findOwned: reference == null -&gt; searched as '' -&gt; NOT_FOUND<br>Method: BookingService.findOwned<br>Test: Fr11BookingHistoryWhiteBoxTest.bc10_nullReference | reference null | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |

## Requirement #12: Full Description in BDD Format

### FR-12: Cancel a Booking

| Field | Value |
|---|---|
| **Actor(s)** | Customer |
| **Description** | A customer cancels an own PENDING or CONFIRMED booking up to the configured cancellation deadline (24 hours before the start by default) with an optional reason. The slot is released and a cancellation notification is created. |
| **Preconditions** | • The customer is signed in and owns the booking.<br>• The booking is PENDING or CONFIRMED. |
| **Expected rules** | • Cancellation is allowed at or before the deadline (HTTP 422 CANCELLATION_DEADLINE_PASSED when too late).<br>• Completed, rejected or already cancelled bookings cannot be cancelled (HTTP 409 INVALID_STATUS_TRANSITION).<br>• An optional trimmed reason may have at most 500 characters. |
| **Implementation mapping** | CustomerController.cancel; BookingService.cancelByCustomer/findOwned/validateReason/isWithinCancellationWindow |
| **Automated test mapping** | CucumberSuite → FR-12-cancel-booking.feature; Fr12CancelBookingBlackBoxTest; Fr12CancelBookingWhiteBoxTest |

#### Gherkin — FR-12-cancel-booking.feature

```gherkin
@FR-12
Feature: FR-12 Cancel a booking
  As a customer
  I want to cancel my reservation up to 24 hours before it starts
  So that the slot is released for other players

  Background:
    Given the facility has been reset with its demo data

  Scenario: Customer cancels a pending booking before the deadline
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And I am logged in as "customer Ahmad"
    When I cancel that booking
    Then the response status should be 200
    And the response field "status" should be "CANCELLED"

  Scenario: Customer cancels a confirmed booking before the deadline
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And the administrator has confirmed that booking
    And I am logged in as "customer Ahmad"
    When I cancel that booking
    Then the response status should be 200
    And the response field "status" should be "CANCELLED"

  Scenario: Cancellation is refused less than 24 hours before the start
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-09" at "18:00" for 60 minutes
    And I am logged in as "customer Ahmad"
    When I cancel that booking
    Then the response status should be 422
    And the error code should be "CANCELLATION_DEADLINE_PASSED"

  Scenario: A booking cannot be cancelled twice
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And I am logged in as "customer Ahmad"
    And I cancel that booking
    When I cancel that booking
    Then the response status should be 409
    And the error code should be "INVALID_STATUS_TRANSITION"

  Scenario: A customer cannot cancel someone else's booking
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And I am logged in as "customer Lina"
    When I cancel that booking
    Then the response status should be 404
    And the error code should be "NOT_FOUND"

  Scenario: The cancelled slot becomes available again
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And I am logged in as "customer Ahmad"
    And I cancel that booking
    And I am logged in as "customer Lina"
    When I book "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    Then the response status should be 201
```

| Field | Value |
|---|---|
| **Cucumber executions** | • Customer cancels a pending booking before the deadline: 1 pass, 0 fail, 0 skipped<br>• Customer cancels a confirmed booking before the deadline: 1 pass, 0 fail, 0 skipped<br>• Cancellation is refused less than 24 hours before the start: 1 pass, 0 fail, 0 skipped<br>• A booking cannot be cancelled twice: 1 pass, 0 fail, 0 skipped<br>• A customer cannot cancel someone else's booking: 1 pass, 0 fail, 0 skipped<br>• The cancelled slot becomes available again: 1 pass, 0 fail, 0 skipped |

**Table 12-1: Equivalent Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| EP-12-01 | Valid class: own pending booking, before the deadline | Booking 2026-11-12 18:00 (PENDING) | Pass — HTTP 200 - reference=FP-261112-U996T, status=CANCELLED, totalPrice=28.75; response checks passed | HTTP 200 - status CANCELLED |
| EP-12-02 | Valid class: own confirmed booking, before the deadline, no reason | Booking 2026-11-12 18:00 (CONFIRMED) | Pass — HTTP 200 - reference=FP-261112-MUP44, status=CANCELLED, totalPrice=28.75; response checks passed | HTTP 200 - status CANCELLED |
| EP-12-03 | Invalid class: booking already cancelled | Cancel the same booking twice | Pass — HTTP 409 - INVALID_STATUS_TRANSITION: Only pending or confirmed bookings can be cancelled (current status: CANCELLED) | HTTP 409 - INVALID_STATUS_TRANSITION |
| EP-12-04 | Invalid class: booking belongs to another customer | Lina cancels Ahmad's booking | Pass — HTTP 404 - NOT_FOUND: Booking not found | HTTP 404 - NOT_FOUND |
| EP-12-05 | Invalid class: less than 24 hours before start | Booking today 18:00 (10 h ahead) | Pass — HTTP 422 - CANCELLATION_DEADLINE_PASSED: Bookings can only be cancelled at least 24 hours before the start time. Please contact the facility. | HTTP 422 - CANCELLATION_DEADLINE_PASSED |
| EP-12-06 | Invalid class: booking already completed | Completed booking from 2026-11-02 | Pass — HTTP 409 - INVALID_STATUS_TRANSITION: Only pending or confirmed bookings can be cancelled (current status: COMPLETED) | HTTP 409 - INVALID_STATUS_TRANSITION |
| EP-12-07 | Valid class: cancelled slot can be booked again | Lina books 2026-11-12 18:00 after cancellation | Pass — HTTP 201 - reference=FP-261112-Z24AU, status=PENDING, totalPrice=28.75 | HTTP 201 - booking created |
| EP-12-08 | Invalid class: unknown booking reference | reference=FP-000000-XXXXX | Pass — HTTP 404 - NOT_FOUND: Booking not found | HTTP 404 - NOT_FOUND |

**Table 12-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| BVA-12-01 | Time before start = 24 h (exactly the deadline) | Booking 2026-11-10 08:00 | Pass — HTTP 200 - reference=FP-261110-QVCZ3, status=CANCELLED, totalPrice=20.0 | HTTP 200 - cancelled |
| BVA-12-02 | Time before start = 23 h 30 min (deadline - 30 min) | Booking 2026-11-10 07:30 | Pass — HTTP 422 - CANCELLATION_DEADLINE_PASSED: Bookings can only be cancelled at least 24 hours before the start time. Please contact the facility. | HTTP 422 - CANCELLATION_DEADLINE_PASSED |
| BVA-12-03 | Time before start = 24 h 30 min (deadline + 30 min) | Booking 2026-11-10 08:30 | Pass — HTTP 200 - reference=FP-261110-4ZZUQ, status=CANCELLED, totalPrice=20.0 | HTTP 200 - cancelled |
| BVA-12-04 | Reason length = 500 (max) | reason=500 chars | Pass — HTTP 200 - reference=FP-261112-KD7P3, status=CANCELLED, totalPrice=28.75 | HTTP 200 - cancelled |
| BVA-12-05 | Reason length = 501 (max + 1) | reason=501 chars | Pass — HTTP 400 - VALIDATION_FAILED: Reason must not exceed 500 characters [fields: reason] | HTTP 400 - VALIDATION_FAILED (reason) |

**Table 12-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-12-01 | cancelByCustomer: success statements (status, reason, notification, audit)<br>Method: BookingService.cancelByCustomer<br>Test: Fr12CancelBookingWhiteBoxTest.sc01_cancelSuccess | confirmed booking in 48 h, reason null | returns CANCELLED Cancelled by customer notified=true | returns CANCELLED Cancelled by customer notified=true | Pass |
| SC-12-02 | cancelByCustomer: status not open statement<br>Method: BookingService.cancelByCustomer<br>Test: Fr12CancelBookingWhiteBoxTest.sc02_notOpen | COMPLETED booking | throws 409 INVALID_STATUS_TRANSITION | throws 409 INVALID_STATUS_TRANSITION | Pass |
| SC-12-03 | cancelByCustomer: deadline statement<br>Method: BookingService.cancelByCustomer<br>Test: Fr12CancelBookingWhiteBoxTest.sc03_deadlinePassed | start in 23 h (deadline 24 h) | throws 422 CANCELLATION_DEADLINE_PASSED | throws 422 CANCELLATION_DEADLINE_PASSED | Pass |
| SC-12-04 | validateReason: reason &gt; 500 statement<br>Method: BookingService.validateReason<br>Test: Fr12CancelBookingWhiteBoxTest.sc04_reasonTooLong | reason 501 chars | throws 400 VALIDATION_FAILED [reason] | throws 400 VALIDATION_FAILED [reason] | Pass |

**Table 12-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-12-01 | isWithinCancellationWindow: now == start - 24 h -&gt; TRUE<br>Method: BookingService.isWithinCancellationWindow<br>Test: Fr12CancelBookingWhiteBoxTest.bc01_windowExactDeadline | start now + 24 h | returns true | returns true | Pass |
| BC-12-02 | isWithinCancellationWindow: now after deadline -&gt; FALSE<br>Method: BookingService.isWithinCancellationWindow<br>Test: Fr12CancelBookingWhiteBoxTest.bc02_windowOneMinuteLate | start now + 23 h 59 min | returns false | returns false | Pass |
| BC-12-03 | cancelByCustomer: OPEN.contains(PENDING) -&gt; TRUE<br>Method: BookingService.cancelByCustomer<br>Test: Fr12CancelBookingWhiteBoxTest.bc03_pendingCancellable | PENDING booking | returns CANCELLED | returns CANCELLED | Pass |
| BC-12-04 | blankToNull: reason not blank -&gt; trimmed reason stored<br>Method: BookingService.blankToNull<br>Test: Fr12CancelBookingWhiteBoxTest.bc04_reasonStoredTrimmed | reason '  Team cancelled  ' | returns Team cancelled | returns Team cancelled | Pass |
| BC-12-05 | blankToNull: reason blank -&gt; default text<br>Method: BookingService.blankToNull<br>Test: Fr12CancelBookingWhiteBoxTest.bc05_blankReasonDefault | reason '   ' | returns Cancelled by customer | returns Cancelled by customer | Pass |
| BC-12-06 | paidNote: payment PAID -&gt; refund sentence appended<br>Method: BookingService.paidNote<br>Test: Fr12CancelBookingWhiteBoxTest.bc06_paidBookingRefundNote | booking paid 50.00 | returns true | returns true | Pass |
| BC-12-07 | paidNote: payment UNPAID -&gt; no refund sentence<br>Method: BookingService.paidNote<br>Test: Fr12CancelBookingWhiteBoxTest.bc07_unpaidBookingNoNote | booking unpaid | returns false | returns false | Pass |
| BC-12-08 | cancelByCustomer: OPEN.contains(REJECTED) -&gt; FALSE<br>Method: BookingService.cancelByCustomer<br>Test: Fr12CancelBookingWhiteBoxTest.bc08_rejectedNotCancellable | REJECTED booking | throws 409 INVALID_STATUS_TRANSITION | throws 409 INVALID_STATUS_TRANSITION | Pass |
| BC-12-09 | DtoMapper.booking: open status but now after deadline -&gt; cancellable=false<br>Method: DtoMapper.booking<br>Test: Fr12CancelBookingWhiteBoxTest.bc09_cancellableFlagAfterDeadline | CONFIRMED booking in 10 h | returns cancellable=false deadline=2026-11-08T18:00 | returns cancellable=false deadline=2026-11-08T18:00 | Pass |
| BC-12-10 | validateReason: reason length == 500 -&gt; allowed<br>Method: BookingService.validateReason<br>Test: Fr12CancelBookingWhiteBoxTest.bc10_reasonAtLimit | reason 500 chars | returns CANCELLED | returns CANCELLED | Pass |

## Requirement #13: Full Description in BDD Format

### FR-13: Notifications

| Field | Value |
|---|---|
| **Actor(s)** | Customer, Administrator |
| **Description** | Customers receive in-app notifications when they register and when a booking is created, confirmed, rejected, cancelled, rescheduled or completed, and when a payment is confirmed or refunded. Customers list notifications, see the unread count and mark one or all as read. Administrators broadcast announcements to all active customers. |
| **Preconditions** | • The customer is signed in; announcements require the ADMIN role. |
| **Expected rules** | • A customer can only read and update own notifications (HTTP 404 otherwise).<br>• Announcement title 3-150 characters and message 5-1000 characters. |
| **Implementation mapping** | CustomerController.notifications/unread/markRead/markAllRead; AdminController.announce; NotificationService |
| **Automated test mapping** | CucumberSuite → FR-13-notifications.feature; Fr13NotificationsBlackBoxTest; Fr13NotificationsWhiteBoxTest |

#### Gherkin — FR-13-notifications.feature

```gherkin
@FR-13
Feature: FR-13 Notifications
  As a customer
  I want to receive in-app notifications about my reservations and facility announcements
  So that I always know the status of my games

  Background:
    Given the facility has been reset with its demo data

  Scenario: Customer sees the welcome and announcement notifications
    Given I am logged in as "customer Ahmad"
    When I send a GET request to "/api/notifications"
    Then the response status should be 200
    And the response should contain 2 items
    And an item should have "type" equal to "WELCOME"

  Scenario: Creating a booking notifies the customer
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    Then "customer Ahmad" should have a notification of type "BOOKING_CREATED"

  Scenario: Confirming a booking notifies the customer
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And the administrator has confirmed that booking
    Then "customer Ahmad" should have a notification of type "BOOKING_CONFIRMED"

  Scenario: Customer marks every notification as read
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And I am logged in as "customer Ahmad"
    When I send a GET request to "/api/notifications/unread-count"
    Then the response field "count" should be "2"
    When I send a POST request to "/api/notifications/read-all"
    Then the response status should be 200
    And the response field "updated" should be "2"
    When I send a GET request to "/api/notifications/unread-count"
    Then the response field "count" should be "0"

  Scenario: The administrator sends an announcement to all customers
    Given I am logged in as "the administrator"
    When I send a POST request to "/api/admin/announcements" with:
      """
      {"title": "Floodlights upgraded", "message": "All outdoor pitches now have new LED floodlights."}
      """
    Then the response status should be 200
    And the response field "recipients" should be "8"
    And "customer Lina" should have a notification of type "ANNOUNCEMENT"
```

| Field | Value |
|---|---|
| **Cucumber executions** | • Customer sees the welcome and announcement notifications: 1 pass, 0 fail, 0 skipped<br>• Creating a booking notifies the customer: 1 pass, 0 fail, 0 skipped<br>• Confirming a booking notifies the customer: 1 pass, 0 fail, 0 skipped<br>• Customer marks every notification as read: 1 pass, 0 fail, 0 skipped<br>• The administrator sends an announcement to all customers: 1 pass, 0 fail, 0 skipped |

**Table 13-1: Equivalent Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| EP-13-01 | Valid class: customer lists notifications | GET /api/notifications (2 seeded: welcome + announcement) | Pass — HTTP 200 - 2 item(s); response checks passed | HTTP 200 - 2 notifications |
| EP-13-02 | Valid class: booking created | Create booking, then list notifications | Pass — HTTP 200 - 3 item(s); response checks passed | HTTP 200 - list contains BOOKING_CREATED |
| EP-13-03 | Valid class: booking confirmed by staff | Admin confirms booking, customer lists notifications | Pass — HTTP 200 - 4 item(s); response checks passed | HTTP 200 - list contains BOOKING_CONFIRMED |
| EP-13-04 | Valid class: mark own notification as read | POST /api/notifications/{own id}/read | Pass — HTTP 200 - message=Enjoy 20% off all bookings from 08:00 to 12:00, Sunday to Thursday.; response checks passed | HTTP 200 - read=true |
| EP-13-05 | Invalid class: notification belongs to another user | Lina marks Ahmad's notification | Pass — HTTP 404 - NOT_FOUND: Notification not found | HTTP 404 - NOT_FOUND |
| EP-13-06 | Valid class: mark all as read | 2 unread (announcement + booking), POST read-all | Pass — HTTP 200 - updated=2; response checks passed | HTTP 200 - updated=2, unread count becomes 0 |
| EP-13-07 | Valid class: admin sends an announcement | title=Pitch upgrade, message=37 chars | Pass — HTTP 200 - recipients=8; response checks passed | HTTP 200 - recipients=8 (all active customers) |
| EP-13-08 | Invalid class: employee without admin role | staff@fpms.local sends announcement | Pass — HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN |
| EP-13-09 | Invalid class: not logged in | GET /api/notifications without token | Pass — HTTP 401 - UNAUTHORIZED: Authentication is required. Please log in. | HTTP 401 - UNAUTHORIZED |

**Table 13-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| BVA-13-01 | Announcement title length = 2 (min - 1) | title=Hi | Pass — HTTP 400 - VALIDATION_FAILED: Title must be between 3 and 150 characters [fields: title] | HTTP 400 - VALIDATION_FAILED (title) |
| BVA-13-02 | Announcement title length = 3 (min) | title=Hey | Pass — HTTP 200 - recipients=8 | HTTP 200 - sent |
| BVA-13-03 | Announcement title length = 150 (max) | title=150 chars | Pass — HTTP 200 - recipients=8 | HTTP 200 - sent |
| BVA-13-04 | Announcement title length = 151 (max + 1) | title=151 chars | Pass — HTTP 400 - VALIDATION_FAILED: Title must be between 3 and 150 characters [fields: title] | HTTP 400 - VALIDATION_FAILED (title) |
| BVA-13-05 | Announcement message length = 4 (min - 1) | message=abcd | Pass — HTTP 400 - VALIDATION_FAILED: Message must be between 5 and 1000 characters [fields: message] | HTTP 400 - VALIDATION_FAILED (message) |
| BVA-13-06 | Announcement message length = 5 (min) | message=abcde | Pass — HTTP 200 - recipients=8 | HTTP 200 - sent |
| BVA-13-07 | Announcement message length = 1000 (max) | message=1000 chars | Pass — HTTP 200 - recipients=8 | HTTP 200 - sent |
| BVA-13-08 | Announcement message length = 1001 (max + 1) | message=1001 chars | Pass — HTTP 400 - VALIDATION_FAILED: Message must be between 5 and 1000 characters [fields: message] | HTTP 400 - VALIDATION_FAILED (message) |

**Table 13-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-13-01 | notify: every field set and saved<br>Method: NotificationService.notify<br>Test: Fr13NotificationsWhiteBoxTest.sc01_notifyCreatesUnread | user 4, BOOKING_CREATED, ref FP-261110-T0001 | returns user=4 BOOKING_CREATED read=false ref=FP-261110-T0001 at=2026-11-09T08:00 | returns user=4 BOOKING_CREATED read=false ref=FP-261110-T0001 at=2026-11-09T08:00 | Pass |
| SC-13-02 | list + unreadCount statements<br>Method: NotificationService.list / NotificationService.unreadCount<br>Test: Fr13NotificationsWhiteBoxTest.sc02_listAndCount | user 4 with 2 notifications (1 unread) | returns list=2 unread=1 first=Booking request received | returns list=2 unread=1 first=Booking request received | Pass |
| SC-13-03 | markRead: found -&gt; read flag set<br>Method: NotificationService.markRead<br>Test: Fr13NotificationsWhiteBoxTest.sc03_markRead | notification 1 of user 4 | returns read=true | returns read=true | Pass |
| SC-13-04 | markRead: orElseThrow NOT_FOUND statement<br>Method: NotificationService.markRead<br>Test: Fr13NotificationsWhiteBoxTest.sc04_markReadNotFound | notification 9 of another user | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| SC-13-05 | markAllRead: loop sets read on each unread notification<br>Method: NotificationService.markAllRead<br>Test: Fr13NotificationsWhiteBoxTest.sc05_markAllRead | 2 unread | returns 2 both=true | returns 2 both=true | Pass |
| SC-13-06 | announce: validation passes, one notification per active customer, audit<br>Method: NotificationService.announce<br>Test: Fr13NotificationsWhiteBoxTest.sc06_announce | title 'Pitch closed', message 'Closed on Friday' | returns 2 saved=2 | returns 2 saved=2 | Pass |

**Table 13-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-13-01 | announce: title == null -&gt; '' -&gt; length &lt; 3<br>Method: NotificationService.announce<br>Test: Fr13NotificationsWhiteBoxTest.bc01_titleNull | title null, valid message | throws 400 VALIDATION_FAILED [title] | throws 400 VALIDATION_FAILED [title] | Pass |
| BC-13-02 | announce: title length &lt; 3 -&gt; TRUE<br>Method: NotificationService.announce<br>Test: Fr13NotificationsWhiteBoxTest.bc02_titleTooShort | title 'ab' | throws 400 VALIDATION_FAILED [title] | throws 400 VALIDATION_FAILED [title] | Pass |
| BC-13-03 | announce: title length &gt; 150 -&gt; TRUE<br>Method: NotificationService.announce<br>Test: Fr13NotificationsWhiteBoxTest.bc03_titleTooLong | title 151 chars | throws 400 VALIDATION_FAILED [title] | throws 400 VALIDATION_FAILED [title] | Pass |
| BC-13-04 | announce: message == null -&gt; '' -&gt; length &lt; 5<br>Method: NotificationService.announce<br>Test: Fr13NotificationsWhiteBoxTest.bc04_messageNull | message null | throws 400 VALIDATION_FAILED [message] | throws 400 VALIDATION_FAILED [message] | Pass |
| BC-13-05 | announce: message length &gt; 1000 -&gt; TRUE<br>Method: NotificationService.announce<br>Test: Fr13NotificationsWhiteBoxTest.bc05_messageTooLong | message 1001 chars | throws 400 VALIDATION_FAILED [message] | throws 400 VALIDATION_FAILED [message] | Pass |
| BC-13-06 | announce: both checks TRUE, errors non-empty -&gt; nothing sent<br>Method: NotificationService.announce<br>Test: Fr13NotificationsWhiteBoxTest.bc06_bothInvalidNothingSent | title 'ab', message 'abcd' | throws 400 VALIDATION_FAILED [message, title] | throws 400 VALIDATION_FAILED [message, title] | Pass |
| BC-13-07 | announce: title 3 and message 5 -&gt; both checks FALSE<br>Method: NotificationService.announce<br>Test: Fr13NotificationsWhiteBoxTest.bc07_minimumLengthsAccepted | title 'abc', message 'abcde' | returns 2 | returns 2 | Pass |
| BC-13-08 | announce: title 150 and message 1000 -&gt; both checks FALSE<br>Method: NotificationService.announce<br>Test: Fr13NotificationsWhiteBoxTest.bc08_maximumLengthsAccepted | title 150, message 1000 chars | returns 2 | returns 2 | Pass |
| BC-13-09 | announce: zero recipients -&gt; loop body not executed<br>Method: NotificationService.announce<br>Test: Fr13NotificationsWhiteBoxTest.bc09_noActiveCustomers | no active customers | returns 0 | returns 0 | Pass |
| BC-13-10 | markAllRead: empty unread list<br>Method: NotificationService.markAllRead<br>Test: Fr13NotificationsWhiteBoxTest.bc10_markAllReadNothingUnread | no unread notifications | returns 0 | returns 0 | Pass |

## Requirement #14: Full Description in BDD Format

### FR-14: Administrator Login and Role-Based Access Control

| Field | Value |
|---|---|
| **Actor(s)** | Administrator, Employee |
| **Description** | Staff sign in through the same secure login. Every administration endpoint is protected by role and permission checks: ADMIN has every permission; EMPLOYEE accounts hold an explicit subset of VIEW_BOOKINGS, MANAGE_BOOKINGS, CONFIRM_PAYMENTS, VIEW_SCHEDULE, MANAGE_SCHEDULE, VIEW_CUSTOMERS and VIEW_REPORTS; CUSTOMER accounts cannot use administration functions. Administrators create, update, enable and disable employee accounts. |
| **Preconditions** | • The staff account exists and is enabled. |
| **Expected rules** | • No or invalid token: HTTP 401; valid token without the required role or permission: HTTP 403.<br>• Pitch, pricing, employee, settings and announcement management is ADMIN-only.<br>• An administrator cannot deactivate or demote the own account. |
| **Implementation mapping** | SecurityConfig; PermissionService; AppUserPrincipal; UserAdminService |
| **Automated test mapping** | CucumberSuite → FR-14-admin-access.feature; Fr14AdminAccessBlackBoxTest; Fr14AdminAccessWhiteBoxTest |

#### Gherkin — FR-14-admin-access.feature

```gherkin
@FR-14
Feature: FR-14 Administrator login and role-based access control
  As the facility manager
  I want staff to access only the administration functions their role and permissions allow
  So that customer data and bookings are protected

  Background:
    Given the facility has been reset with its demo data

  Scenario: The administrator opens the dashboard
    Given I am logged in as "the administrator"
    When I send a GET request to "/api/admin/dashboard"
    Then the response status should be 200
    And the response field "activePitches" should be "5"

  Scenario: A customer cannot open the administration portal
    Given I am logged in as "customer Ahmad"
    When I send a GET request to "/api/admin/dashboard"
    Then the response status should be 403
    And the error code should be "FORBIDDEN"

  Scenario: A visitor without a token is asked to authenticate
    Given I am a guest visitor
    When I send a GET request to "/api/admin/dashboard"
    Then the response status should be 401
    And the error code should be "UNAUTHORIZED"

  Scenario: An employee without the manage-bookings permission cannot confirm a booking
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And I am logged in as "receptionist Dana"
    When I send a POST request to "/api/admin/bookings/{bookingId}/confirm"
    Then the response status should be 403
    And the error code should be "FORBIDDEN"

  Scenario: An employee cannot use administrator-only functions
    Given I am logged in as "employee Rami"
    When I send a GET request to "/api/admin/employees"
    Then the response status should be 403

  Scenario: A new employee gets exactly the permissions granted by the administrator
    Given the administrator has created the employee "analyst@fpms.local" with permissions "VIEW_REPORTS"
    And I am logged in with email "analyst@fpms.local" and password "Employee1"
    When I send a GET request to "/api/admin/reports?from=2026-11-01&to=2026-11-09"
    Then the response status should be 200
    When I send a GET request to "/api/admin/bookings"
    Then the response status should be 403
```

| Field | Value |
|---|---|
| **Cucumber executions** | • The administrator opens the dashboard: 1 pass, 0 fail, 0 skipped<br>• A customer cannot open the administration portal: 1 pass, 0 fail, 0 skipped<br>• A visitor without a token is asked to authenticate: 1 pass, 0 fail, 0 skipped<br>• An employee without the manage-bookings permission cannot confirm a booking: 1 pass, 0 fail, 0 skipped<br>• An employee cannot use administrator-only functions: 1 pass, 0 fail, 0 skipped<br>• A new employee gets exactly the permissions granted by the administrator: 1 pass, 0 fail, 0 skipped |

**Table 14-1: Equivalent Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| EP-14-01 | Valid class: administrator opens the dashboard | GET /api/admin/dashboard as admin | Pass — HTTP 200 | HTTP 200 - dashboard statistics |
| EP-14-02 | Invalid class: customer requests an admin endpoint | GET /api/admin/dashboard as customer | Pass — HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN |
| EP-14-03 | Invalid class: no token | GET /api/admin/dashboard without token | Pass — HTTP 401 - UNAUTHORIZED: Authentication is required. Please log in. | HTTP 401 - UNAUTHORIZED |
| EP-14-04 | Valid class: employee with VIEW_BOOKINGS | GET /api/admin/dashboard as staff@fpms.local | Pass — HTTP 200 | HTTP 200 - dashboard statistics |
| EP-14-05 | Invalid class: employee lacks VIEW_REPORTS | GET /api/admin/reports as staff@fpms.local | Pass — HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN |
| EP-14-06 | Invalid class: employee lacks MANAGE_BOOKINGS | reception@fpms.local confirms a booking | Pass — HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN |
| EP-14-07 | Invalid class: employee calls an admin-only endpoint | POST /api/admin/pitches as staff | Pass — HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN |
| EP-14-08 | Invalid class: token signature tampered | admin token with modified signature | Pass — HTTP 401 - UNAUTHORIZED: Authentication is required. Please log in. | HTTP 401 - UNAUTHORIZED |
| EP-14-09 | Invalid class: employee deactivated while holding a valid token | staff token used after deactivation | Pass — HTTP 401 - UNAUTHORIZED: Authentication is required. Please log in. | HTTP 401 - UNAUTHORIZED |
| EP-14-10 | Valid class: admin creates an employee with permissions | POST /api/admin/employees role=EMPLOYEE, permissions=[VIEW_BOOKINGS] | Pass — HTTP 201 - email=clerk@fpms.local, role=EMPLOYEE | HTTP 201 - employee created |
| EP-14-11 | Invalid class: admin deactivates own account | PATCH /api/admin/employees/{own id}/status | Pass — HTTP 422 - CANNOT_DEACTIVATE_SELF: You cannot deactivate your own account | HTTP 422 - CANNOT_DEACTIVATE_SELF |

**Table 14-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| BVA-14-01 | Employee permissions = 0 | GET /api/admin/bookings | Pass — HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN |
| BVA-14-02 | Employee permissions = 1 (exactly the required one) | GET /api/admin/bookings | Pass — HTTP 200 - totalItems=0 | HTTP 200 - bookings page |
| BVA-14-03 | Employee permissions = 6 of 7 (all except VIEW_REPORTS) | GET /api/admin/reports | Pass — HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN |
| BVA-14-04 | Employee permissions = 7 of 7 | GET /api/admin/reports | Pass — HTTP 200 | HTTP 200 - report |
| BVA-14-05 | Admin failed logins = 5 (lock threshold) | 5 wrong passwords then Admin@123 | Pass — HTTP 423 - ACCOUNT_LOCKED: Too many failed attempts. The account is locked until 08:15. | HTTP 423 - ACCOUNT_LOCKED |
| BVA-14-06 | Admin failed logins = 4 (one below lock threshold) | Four wrong passwords, then the correct test password | Pass — HTTP 200 - token issued, role=ADMIN; response checks passed | HTTP 200 - administrator token issued |

**Table 14-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-14-01 | hasPermission: ADMIN statement returns true<br>Method: PermissionService.hasPermission<br>Test: Fr14AdminAccessWhiteBoxTest.sc01_adminHasEveryPermission | ADMIN, VIEW_REPORTS | returns true | returns true | Pass |
| SC-14-02 | hasPermission: EMPLOYEE statement checks the permission set<br>Method: PermissionService.hasPermission<br>Test: Fr14AdminAccessWhiteBoxTest.sc02_employeeWithPermission | EMPLOYEE {VIEW_BOOKINGS}, VIEW_BOOKINGS | returns true | returns true | Pass |
| SC-14-03 | require: denied statement throws FORBIDDEN<br>Method: PermissionService.require<br>Test: Fr14AdminAccessWhiteBoxTest.sc03_requireDenied | CUSTOMER, MANAGE_BOOKINGS | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |
| SC-14-04 | check: principal extracted, name parsed, permission evaluated<br>Method: PermissionService.check<br>Test: Fr14AdminAccessWhiteBoxTest.sc04_checkFromAuthentication | Authentication(EMPLOYEE {VIEW_BOOKINGS}), 'VIEW_BOOKINGS' | returns true | returns true | Pass |
| SC-14-05 | isAdmin: every condition evaluated TRUE<br>Method: PermissionService.isAdmin<br>Test: Fr14AdminAccessWhiteBoxTest.sc05_isAdmin | Authentication(ADMIN) | returns true | returns true | Pass |
| SC-14-06 | createEmployee: success statements (user saved with role and permissions)<br>Method: UserAdminService.createEmployee<br>Test: Fr14AdminAccessWhiteBoxTest.sc06_createEmployee | EMPLOYEE 'Receptionist', {VIEW_BOOKINGS, VIEW_SCHEDULE} | returns dana@fpms.local EMPLOYEE Receptionist [VIEW_BOOKINGS, VIEW_SCHEDULE] | returns dana@fpms.local EMPLOYEE Receptionist [VIEW_BOOKINGS, VIEW_SCHEDULE] | Pass |
| SC-14-07 | updateEmployee: success statements (fields and permissions replaced)<br>Method: UserAdminService.updateEmployee<br>Test: Fr14AdminAccessWhiteBoxTest.sc07_updateEmployee | employee 2 -&gt; {MANAGE_BOOKINGS} | returns Rami Khalil EMPLOYEE [MANAGE_BOOKINGS] | returns Rami Khalil EMPLOYEE [MANAGE_BOOKINGS] | Pass |
| SC-14-08 | setStaffEnabled: statements for deactivation by another admin<br>Method: UserAdminService.setStaffEnabled<br>Test: Fr14AdminAccessWhiteBoxTest.sc08_setStaffEnabled | employee 2, enabled=false | returns enabled=false | returns enabled=false | Pass |

**Table 14-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-14-01 | hasPermission: user == null / permission == null -&gt; TRUE<br>Method: PermissionService.hasPermission<br>Test: Fr14AdminAccessWhiteBoxTest.bc01_nullUserOrPermission | (null, VIEW_BOOKINGS), (ADMIN, null) | returns false\|false | returns false\|false | Pass |
| BC-14-02 | hasPermission: !enabled -&gt; TRUE<br>Method: PermissionService.hasPermission<br>Test: Fr14AdminAccessWhiteBoxTest.bc02_disabledAdmin | disabled ADMIN | returns false | returns false | Pass |
| BC-14-03 | hasPermission: EMPLOYEE with permissions == null<br>Method: PermissionService.hasPermission<br>Test: Fr14AdminAccessWhiteBoxTest.bc03_employeeNullPermissions | EMPLOYEE, permissions null | returns false | returns false | Pass |
| BC-14-04 | hasPermission: EMPLOYEE without the permission<br>Method: PermissionService.hasPermission<br>Test: Fr14AdminAccessWhiteBoxTest.bc04_employeeMissingPermission | EMPLOYEE {VIEW_BOOKINGS}, VIEW_REPORTS | returns false | returns false | Pass |
| BC-14-05 | hasPermission: role neither ADMIN nor EMPLOYEE -&gt; final return false<br>Method: PermissionService.hasPermission<br>Test: Fr14AdminAccessWhiteBoxTest.bc05_customerRole | CUSTOMER | returns false | returns false | Pass |
| BC-14-06 | check: authentication null / principal not AppUserPrincipal<br>Method: PermissionService.check<br>Test: Fr14AdminAccessWhiteBoxTest.bc06_checkWithoutPrincipal | null, 'anonymousUser' | returns false\|false | returns false\|false | Pass |
| BC-14-07 | check: Permission.valueOf throws -&gt; false<br>Method: PermissionService.check<br>Test: Fr14AdminAccessWhiteBoxTest.bc07_checkUnknownPermission | ADMIN, 'DELETE_EVERYTHING' | returns false | returns false | Pass |
| BC-14-08 | isAdmin: null auth / disabled admin / employee<br>Method: PermissionService.isAdmin<br>Test: Fr14AdminAccessWhiteBoxTest.bc08_isAdminNegative | null, disabled ADMIN, EMPLOYEE | returns false\|false\|false | returns false\|false\|false | Pass |
| BC-14-09 | User.effectivePermissions: ADMIN all / EMPLOYEE empty / CUSTOMER none<br>Method: User.effectivePermissions<br>Test: Fr14AdminAccessWhiteBoxTest.bc09_effectivePermissions | ADMIN, EMPLOYEE {}, CUSTOMER | returns 7\|0\|0 | returns 7\|0\|0 | Pass |
| BC-14-10 | AppUserPrincipal: authorities include PERM_*, isStaff per role<br>Method: AppUserPrincipal.authorities / AppUserPrincipal.isStaff<br>Test: Fr14AdminAccessWhiteBoxTest.bc10_authoritiesAndStaffFlag | EMPLOYEE {VIEW_BOOKINGS}, CUSTOMER | returns [ROLE_EMPLOYEE, PERM_VIEW_BOOKINGS] staff=true\|false | returns [ROLE_EMPLOYEE, PERM_VIEW_BOOKINGS] staff=true\|false | Pass |
| BC-14-11 | createEmployee: req == null -&gt; TRUE<br>Method: UserAdminService.createEmployee<br>Test: Fr14AdminAccessWhiteBoxTest.bc11_createEmployeeNullBody | null | throws 400 MALFORMED_REQUEST | throws 400 MALFORMED_REQUEST | Pass |
| BC-14-12 | createEmployee: role CUSTOMER and job title &gt; 80 -&gt; errors<br>Method: UserAdminService.createEmployee<br>Test: Fr14AdminAccessWhiteBoxTest.bc12_createEmployeeInvalidRoleAndTitle | role CUSTOMER, title 81 chars | throws 400 VALIDATION_FAILED [jobTitle, role] | throws 400 VALIDATION_FAILED [jobTitle, role] | Pass |
| BC-14-13 | createEmployee: existsByEmail -&gt; TRUE<br>Method: UserAdminService.createEmployee<br>Test: Fr14AdminAccessWhiteBoxTest.bc13_createEmployeeDuplicateEmail | existing e-mail | throws 409 EMAIL_IN_USE | throws 409 EMAIL_IN_USE | Pass |
| BC-14-14 | permissionsFor: ADMIN -&gt; empty set; null requested -&gt; empty set<br>Method: UserAdminService.permissionsFor<br>Test: Fr14AdminAccessWhiteBoxTest.bc14_adminGetsNoExplicitPermissions | (ADMIN, {VIEW_REPORTS}), (EMPLOYEE, null) | returns []\|[] | returns []\|[] | Pass |
| BC-14-15 | updateEmployee: own account and role != ADMIN -&gt; error<br>Method: UserAdminService.updateEmployee<br>Test: Fr14AdminAccessWhiteBoxTest.bc15_cannotDemoteSelf | admin 1 changes own role to EMPLOYEE | throws 400 VALIDATION_FAILED [role] | throws 400 VALIDATION_FAILED [role] | Pass |
| BC-14-16 | updateEmployee: req == null -&gt; TRUE<br>Method: UserAdminService.updateEmployee<br>Test: Fr14AdminAccessWhiteBoxTest.bc16_updateNullBody | employee 2, null body | throws 400 MALFORMED_REQUEST | throws 400 MALFORMED_REQUEST | Pass |
| BC-14-17 | findStaff: role == CUSTOMER filtered -&gt; NOT_FOUND<br>Method: UserAdminService.findStaff<br>Test: Fr14AdminAccessWhiteBoxTest.bc17_customerIsNotStaff | id 4 (customer) | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-14-18 | setStaffEnabled: own account &amp;&amp; !enabled -&gt; TRUE<br>Method: UserAdminService.setStaffEnabled<br>Test: Fr14AdminAccessWhiteBoxTest.bc18_cannotDeactivateSelf | admin 1 deactivates self | throws 422 CANNOT_DEACTIVATE_SELF | throws 422 CANNOT_DEACTIVATE_SELF | Pass |
| BC-14-19 | setStaffEnabled: own account but enabled=true -&gt; allowed<br>Method: UserAdminService.setStaffEnabled<br>Test: Fr14AdminAccessWhiteBoxTest.bc19_reactivateSelfAllowed | admin 1 enabled=true | returns enabled=true | returns enabled=true | Pass |
| BC-14-20 | customers: require(VIEW_CUSTOMERS) fails for employee without it<br>Method: UserAdminService.customers<br>Test: Fr14AdminAccessWhiteBoxTest.bc20_customerListNeedsPermission | EMPLOYEE {VIEW_BOOKINGS} | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |

## Requirement #15: Full Description in BDD Format

### FR-15: Manage Pitches

| Field | Value |
|---|---|
| **Actor(s)** | Administrator |
| **Description** | The administrator creates, edits, activates, deactivates and deletes pitches and manages their images (PNG, JPEG or WebP up to 5 MiB, verified by file signature). |
| **Preconditions** | • The administrator is signed in. |
| **Expected rules** | • Name 3-100 characters and unique (case-insensitive); description 10-2000; location 3-200.<br>• Hourly price 10.00-1000.00, at most two decimal places; capacity at least the minimum players of the size and at most 30.<br>• Opening times aligned to 30 minutes, closing after opening, open period at least 60 minutes.<br>• A pitch with upcoming bookings or booking history cannot be deleted; it can be deactivated instead.<br>• At most eight images per pitch; optional image captions may have up to 150 characters. |
| **Implementation mapping** | AdminController.createPitch/updatePitch/setPitchStatus/deletePitch/uploadImage/deleteImage; PitchService.create/update/setActive/delete/validate/addImage/deleteImage; ImageStorageService.store/deleteIfLocal |
| **Automated test mapping** | CucumberSuite → FR-15-manage-pitches.feature; Fr15ManagePitchesBlackBoxTest; Fr15ManagePitchesWhiteBoxTest |

#### Gherkin — FR-15-manage-pitches.feature

```gherkin
@FR-15
Feature: FR-15 Manage pitches
  As the administrator
  I want to add, edit, deactivate and delete pitches
  So that the catalogue always reflects the real facility

  Background:
    Given the facility has been reset with its demo data
    And I am logged in as "the administrator"

  Scenario: The administrator adds a new pitch
    When I send a POST request to "/api/admin/pitches" with:
      """
      {"name": "Practice Cage", "description": "A brand new practice pitch for testing.", "location": "Test Wing",
       "size": "FIVE_A_SIDE", "surface": "ARTIFICIAL_TURF", "capacity": 12, "hourlyPrice": 30.00,
       "openTime": "09:00", "closeTime": "21:00", "facilities": ["PARKING", "FLOODLIGHTS"], "active": true}
      """
    Then the response status should be 201
    And the response field "name" should be "Practice Cage"
    And the response field "hourlyPrice" should be "30.00"

  Scenario: A pitch name must be unique
    When I send a POST request to "/api/admin/pitches" with:
      """
      {"name": "falcon arena", "description": "A brand new practice pitch for testing.", "location": "Test Wing",
       "size": "FIVE_A_SIDE", "surface": "ARTIFICIAL_TURF", "capacity": 12, "hourlyPrice": 30.00,
       "openTime": "09:00", "closeTime": "21:00", "facilities": ["PARKING"], "active": true}
      """
    Then the response status should be 400
    And the error code should be "VALIDATION_FAILED"
    And the field errors should include "name"

  Scenario: The administrator changes the hourly price
    When I send a PUT request to "/api/admin/pitches/{pitch:Falcon Arena}" with:
      """
      {"name": "Falcon Arena", "description": "A brand new practice pitch for testing.", "location": "Test Wing",
       "size": "FIVE_A_SIDE", "surface": "ARTIFICIAL_TURF", "capacity": 12, "hourlyPrice": 27.50,
       "openTime": "08:00", "closeTime": "23:00", "facilities": ["PARKING", "FLOODLIGHTS"], "active": true}
      """
    Then the response status should be 200
    And the response field "hourlyPrice" should be "27.50"

  Scenario: A deactivated pitch can no longer be booked
    When I send a PATCH request to "/api/admin/pitches/{pitch:Royal Stadium}/status" with:
      """
      {"enabled": false}
      """
    Then the response status should be 200
    And the response field "active" should be "false"
    Given I am logged in as "customer Ahmad"
    When I book "Royal Stadium" on "2026-11-12" at "10:00" for 60 minutes
    Then the response status should be 422
    And the error code should be "PITCH_INACTIVE"

  Scenario: A pitch with upcoming bookings cannot be deleted
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    When I send a DELETE request to "/api/admin/pitches/{pitch:Falcon Arena}"
    Then the response status should be 409
    And the error code should be "PITCH_HAS_UPCOMING_BOOKINGS"

  Scenario: A new pitch without bookings can be deleted
    Given I send a POST request to "/api/admin/pitches" with:
      """
      {"name": "Temporary Pitch", "description": "A brand new practice pitch for testing.", "location": "Test Wing",
       "size": "FIVE_A_SIDE", "surface": "ARTIFICIAL_TURF", "capacity": 12, "hourlyPrice": 30.00,
       "openTime": "09:00", "closeTime": "21:00", "facilities": ["PARKING"], "active": true}
      """
    And I remember the response field "id" as "newPitch"
    When I send a DELETE request to "/api/admin/pitches/{saved:newPitch}"
    Then the response status should be 204
```

| Field | Value |
|---|---|
| **Cucumber executions** | • The administrator adds a new pitch: 1 pass, 0 fail, 0 skipped<br>• A pitch name must be unique: 1 pass, 0 fail, 0 skipped<br>• The administrator changes the hourly price: 1 pass, 0 fail, 0 skipped<br>• A deactivated pitch can no longer be booked: 1 pass, 0 fail, 0 skipped<br>• A pitch with upcoming bookings cannot be deleted: 1 pass, 0 fail, 0 skipped<br>• A new pitch without bookings can be deleted: 1 pass, 0 fail, 0 skipped |

**Table 15-1: Equivalent Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| EP-15-01 | Valid class: all pitch fields valid | name=Practice Cage, 5-a-side, capacity 12, 30.00/h, 09:00-21:00 | Pass — HTTP 201 - name=Practice Cage, active=true, hourlyPrice=30.0 | HTTP 201 - pitch created |
| EP-15-02 | Invalid class: name already used | name=falcon arena (case-insensitive duplicate) | Pass — HTTP 400 - VALIDATION_FAILED: A pitch with this name already exists [fields: name] | HTTP 400 - VALIDATION_FAILED (name) |
| EP-15-03 | Invalid class: size missing | size=null | Pass — HTTP 400 - VALIDATION_FAILED: Pitch size is required [fields: size] | HTTP 400 - VALIDATION_FAILED (size) |
| EP-15-04 | Valid class: update hourly price | Falcon Arena hourlyPrice 25.00 -&gt; 27.50 | Pass — HTTP 200 - name=Falcon Arena, active=true, hourlyPrice=27.5; response checks passed | HTTP 200 - hourlyPrice=27.50 |
| EP-15-05 | Valid class: deactivate a pitch | PATCH status enabled=false (Royal Stadium) | Pass — HTTP 200 - name=Royal Stadium, active=false, hourlyPrice=120.0; response checks passed | HTTP 200 - active=false; booking it is refused |
| EP-15-06 | Valid class: delete a pitch without bookings | DELETE new pitch | Pass — HTTP 204 | HTTP 204 - deleted |
| EP-15-07 | Invalid class: pitch has upcoming bookings | DELETE Falcon Arena (booking 2026-11-12) | Pass — HTTP 409 - PITCH_HAS_UPCOMING_BOOKINGS: This pitch has upcoming reservations. Cancel or complete them before deleting. | HTTP 409 - PITCH_HAS_UPCOMING_BOOKINGS |
| EP-15-08 | Invalid class: pitch has booking history only | DELETE Olive Grove Pitch (completed booking) | Pass — HTTP 409 - PITCH_HAS_HISTORY: This pitch has booking history that must be kept for reports. Deactivate it instead. | HTTP 409 - PITCH_HAS_HISTORY |
| EP-15-09 | Valid class: upload PNG image | file=pitch.png (PNG signature) | Pass — HTTP 201 | HTTP 201 - image stored under /uploads/ |
| EP-15-10 | Invalid class: upload a non-image file | file=notes.txt (text/plain) | Pass — HTTP 400 - UNSUPPORTED_FILE_TYPE: Only JPEG, PNG and WEBP images are allowed | HTTP 400 - UNSUPPORTED_FILE_TYPE |
| EP-15-11 | Invalid class: text content declared as image/png | file=fake.png with text bytes | Pass — HTTP 400 - UNSUPPORTED_FILE_TYPE: The file content is not a valid image | HTTP 400 - UNSUPPORTED_FILE_TYPE |
| EP-15-12 | Invalid class: closing time before opening time | open=20:00, close=09:00 | Pass — HTTP 400 - VALIDATION_FAILED: Closing time must be after opening time [fields: closeTime] | HTTP 400 - VALIDATION_FAILED (closeTime) |

**Table 15-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| BVA-15-01 | Hourly price = 9.99 (min - 0.01) | hourlyPrice=9.99 | Pass — HTTP 400 - VALIDATION_FAILED: Hourly price must be between 10.00 and 1000.00 [fields: hourlyPrice] | HTTP 400 - VALIDATION_FAILED |
| BVA-15-02 | Hourly price = 10.00 (min) | hourlyPrice=10.00 | Pass — HTTP 201 - name=Price Min, active=true, hourlyPrice=10.0 | HTTP 201 - created |
| BVA-15-03 | Hourly price = 1000.00 (max) | hourlyPrice=1000.00 | Pass — HTTP 201 - name=Price Max, active=true, hourlyPrice=1000.0 | HTTP 201 - created |
| BVA-15-04 | Hourly price = 1000.01 (max + 0.01) | hourlyPrice=1000.01 | Pass — HTTP 400 - VALIDATION_FAILED: Hourly price must be between 10.00 and 1000.00 [fields: hourlyPrice] | HTTP 400 - VALIDATION_FAILED |
| BVA-15-05 | Capacity = 9 for 5-a-side (min 10 - 1) | capacity=9 | Pass — HTTP 400 - VALIDATION_FAILED: Capacity for a 5-a-side pitch must be between 10 and 30 players [fields: capacity] | HTTP 400 - VALIDATION_FAILED |
| BVA-15-06 | Capacity = 10 for 5-a-side (min) | capacity=10 | Pass — HTTP 201 - name=Cap Min, active=true, hourlyPrice=30.0 | HTTP 201 - created |
| BVA-15-07 | Capacity = 30 (max) | capacity=30 | Pass — HTTP 201 - name=Cap Max, active=true, hourlyPrice=30.0 | HTTP 201 - created |
| BVA-15-08 | Capacity = 31 (max + 1) | capacity=31 | Pass — HTTP 400 - VALIDATION_FAILED: Capacity for a 5-a-side pitch must be between 10 and 30 players [fields: capacity] | HTTP 400 - VALIDATION_FAILED |
| BVA-15-09 | Name length = 2 (min - 1) | name=AB | Pass — HTTP 400 - VALIDATION_FAILED: Name must be between 3 and 100 characters [fields: name] | HTTP 400 - VALIDATION_FAILED |
| BVA-15-10 | Name length = 3 (min) | name=ABC | Pass — HTTP 201 - name=ABC, active=true, hourlyPrice=30.0 | HTTP 201 - created |
| BVA-15-11 | Opening period = 30 min (min 60 - 30) | open=09:00, close=09:30 | Pass — HTTP 400 - VALIDATION_FAILED: The pitch must be open for at least 60 minutes [fields: closeTime] | HTTP 400 - VALIDATION_FAILED |
| BVA-15-12 | Opening period = 60 min (min) | open=09:00, close=10:00 | Pass — HTTP 201 - name=One Hour, active=true, hourlyPrice=30.0 | HTTP 201 - created |

**Table 15-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-15-01 | validate: all checks pass, empty error map<br>Method: PitchService.validate<br>Test: Fr15ManagePitchesWhiteBoxTest.sc01_validForm | Cedar Court, 5-a-side, 12, 35.00, 08:00-22:00 | returns no errors | returns no errors | Pass |
| SC-15-02 | validate: req == null statement<br>Method: PitchService.validate<br>Test: Fr15ManagePitchesWhiteBoxTest.sc02_nullForm | null | returns errors [request] | returns errors [request] | Pass |
| SC-15-03 | create: success statements (apply, save, audit, details)<br>Method: PitchService.create<br>Test: Fr15ManagePitchesWhiteBoxTest.sc03_createPitch | valid form | returns 10 Cedar Court 35.00 active=true [PARKING] | returns 10 Cedar Court 35.00 active=true [PARKING] | Pass |
| SC-15-04 | update: success statements<br>Method: PitchService.update<br>Test: Fr15ManagePitchesWhiteBoxTest.sc04_updatePitch | pitch 1 -&gt; 'Falcon Arena II', 30.00 | returns Falcon Arena II 30.00 | returns Falcon Arena II 30.00 | Pass |
| SC-15-05 | setActive: deactivate statements<br>Method: PitchService.setActive<br>Test: Fr15ManagePitchesWhiteBoxTest.sc05_setActive | pitch 1, active=false | returns active=false | returns active=false | Pass |
| SC-15-06 | delete: no bookings -&gt; local images removed and pitch deleted<br>Method: PitchService.delete<br>Test: Fr15ManagePitchesWhiteBoxTest.sc06_deletePitch | pitch 1 with 1 uploaded image | returns deleted | returns deleted | Pass |
| SC-15-07 | addImage: stored, appended, saved<br>Method: PitchService.addImage<br>Test: Fr15ManagePitchesWhiteBoxTest.sc07_addImage | PNG upload, caption ' Goal end ' | returns /uploads/pitch-new.png Goal end | returns /uploads/pitch-new.png Goal end | Pass |
| SC-15-08 | deleteImage: removed from pitch and storage<br>Method: PitchService.deleteImage<br>Test: Fr15ManagePitchesWhiteBoxTest.sc08_deleteImage | pitch 1, image 5 | returns images=0 | returns images=0 | Pass |
| SC-15-09 | ImageStorageService.store: all statements for a valid PNG<br>Method: ImageStorageService.store<br>Test: Fr15ManagePitchesWhiteBoxTest.sc09_storePng | image/png, PNG signature | returns /uploads/pitch-&lt;uuid&gt;.png exists=true | returns /uploads/pitch-&lt;uuid&gt;.png exists=true | Pass |

**Table 15-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-15-01 | checkLength: value null / too short / too long<br>Method: PitchService.checkLength<br>Test: Fr15ManagePitchesWhiteBoxTest.bc01_textLengths | name null, description 'short', location 201 chars | returns errors [description, location, name] | returns errors [description, location, name] | Pass |
| BC-15-02 | validate: size null, surface null, capacity null<br>Method: PitchService.validate<br>Test: Fr15ManagePitchesWhiteBoxTest.bc02_sizeSurfaceCapacityNull | size/surface/capacity null | returns errors [capacity, size, surface] | returns errors [capacity, size, surface] | Pass |
| BC-15-03 | validate: capacity &lt; size minimum -&gt; TRUE<br>Method: PitchService.validate<br>Test: Fr15ManagePitchesWhiteBoxTest.bc03_capacityBelowSizeMinimum | 7-a-side, capacity 13 (min 14) | returns errors [capacity] | returns errors [capacity] | Pass |
| BC-15-04 | validate: capacity &gt; 30 -&gt; TRUE<br>Method: PitchService.validate<br>Test: Fr15ManagePitchesWhiteBoxTest.bc04_capacityAboveMaximum | capacity 31 | returns errors [capacity] | returns errors [capacity] | Pass |
| BC-15-05 | validate: capacity set but size null -&gt; range check skipped<br>Method: PitchService.validate<br>Test: Fr15ManagePitchesWhiteBoxTest.bc05_capacityWithoutSize | size null, capacity 99 | returns errors [size] | returns errors [size] | Pass |
| BC-15-06 | validate: hourlyPrice == null -&gt; TRUE<br>Method: PitchService.validate<br>Test: Fr15ManagePitchesWhiteBoxTest.bc06_priceMissing | price null | returns errors [hourlyPrice] | returns errors [hourlyPrice] | Pass |
| BC-15-07 | validate: price &lt; 10.00 -&gt; TRUE<br>Method: PitchService.validate<br>Test: Fr15ManagePitchesWhiteBoxTest.bc07_priceBelowMin | 9.99 | returns errors [hourlyPrice] | returns errors [hourlyPrice] | Pass |
| BC-15-08 | validate: price &gt; 1000.00 -&gt; TRUE<br>Method: PitchService.validate<br>Test: Fr15ManagePitchesWhiteBoxTest.bc08_priceAboveMax | 1000.01 | returns errors [hourlyPrice] | returns errors [hourlyPrice] | Pass |
| BC-15-09 | validate: more than 2 decimals -&gt; TRUE<br>Method: PitchService.validate<br>Test: Fr15ManagePitchesWhiteBoxTest.bc09_priceTooPrecise | 35.125 | returns errors [hourlyPrice] | returns errors [hourlyPrice] | Pass |
| BC-15-10 | validate: openTime/closeTime null -&gt; TRUE<br>Method: PitchService.validate<br>Test: Fr15ManagePitchesWhiteBoxTest.bc10_timesMissing | open null | returns errors [openTime] | returns errors [openTime] | Pass |
| BC-15-11 | validate: time not on the hour/half hour -&gt; TRUE<br>Method: PitchService.validate<br>Test: Fr15ManagePitchesWhiteBoxTest.bc11_timesNotAligned | open 08:15 | returns errors [openTime] | returns errors [openTime] | Pass |
| BC-15-12 | validate: close not after open -&gt; TRUE<br>Method: PitchService.validate<br>Test: Fr15ManagePitchesWhiteBoxTest.bc12_closeBeforeOpen | 22:00-08:00 | returns errors [closeTime] | returns errors [closeTime] | Pass |
| BC-15-13 | validate: open &lt; 60 minutes -&gt; TRUE<br>Method: PitchService.validate<br>Test: Fr15ManagePitchesWhiteBoxTest.bc13_openLessThanHour | 08:00-08:30 | returns errors [closeTime] | returns errors [closeTime] | Pass |
| BC-15-14 | create: existsByNameIgnoreCase -&gt; TRUE<br>Method: PitchService.create<br>Test: Fr15ManagePitchesWhiteBoxTest.bc14_duplicateNameOnCreate | name of an existing pitch | throws 400 VALIDATION_FAILED [name] | throws 400 VALIDATION_FAILED [name] | Pass |
| BC-15-15 | update: existsByNameIgnoreCaseAndIdNot -&gt; TRUE<br>Method: PitchService.update<br>Test: Fr15ManagePitchesWhiteBoxTest.bc15_duplicateNameOnUpdate | pitch 1 renamed to another pitch's name | throws 400 VALIDATION_FAILED [name] | throws 400 VALIDATION_FAILED [name] | Pass |
| BC-15-16 | update: pitch not found<br>Method: PitchService.update<br>Test: Fr15ManagePitchesWhiteBoxTest.bc16_updateUnknownPitch | pitch 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-15-17 | apply: facilities == null -&gt; empty; active != null -&gt; applied<br>Method: PitchService.apply<br>Test: Fr15ManagePitchesWhiteBoxTest.bc17_explicitActiveAndNoFacilities | facilities null, active false | returns active=false facilities=[] | returns active=false facilities=[] | Pass |
| BC-15-18 | delete: upcoming bookings exist -&gt; TRUE<br>Method: PitchService.delete<br>Test: Fr15ManagePitchesWhiteBoxTest.bc18_deleteWithUpcomingBookings | pitch 1 with an upcoming booking | throws 409 PITCH_HAS_UPCOMING_BOOKINGS | throws 409 PITCH_HAS_UPCOMING_BOOKINGS | Pass |
| BC-15-19 | delete: booking history exists -&gt; TRUE<br>Method: PitchService.delete<br>Test: Fr15ManagePitchesWhiteBoxTest.bc19_deleteWithHistory | pitch 1 with past bookings only | throws 409 PITCH_HAS_HISTORY | throws 409 PITCH_HAS_HISTORY | Pass |
| BC-15-20 | addImage: images &gt;= 8 -&gt; TRUE<br>Method: PitchService.addImage<br>Test: Fr15ManagePitchesWhiteBoxTest.bc20_tooManyImages | pitch with 8 images | throws 422 TOO_MANY_IMAGES | throws 422 TOO_MANY_IMAGES | Pass |
| BC-15-21 | addImage: caption &gt; 150 -&gt; TRUE<br>Method: PitchService.addImage<br>Test: Fr15ManagePitchesWhiteBoxTest.bc21_captionTooLong | caption 151 chars | throws 400 VALIDATION_FAILED [caption] | throws 400 VALIDATION_FAILED [caption] | Pass |
| BC-15-22 | addImage: caption blank -&gt; null<br>Method: PitchService.addImage<br>Test: Fr15ManagePitchesWhiteBoxTest.bc22_blankCaptionStoredAsNull | caption '  ' | returns caption=null | returns caption=null | Pass |
| BC-15-23 | deleteImage: image id not on pitch -&gt; NOT_FOUND<br>Method: PitchService.deleteImage<br>Test: Fr15ManagePitchesWhiteBoxTest.bc23_deleteUnknownImage | pitch 1, image 77 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-15-24 | store: file null / empty -&gt; FILE_REQUIRED<br>Method: ImageStorageService.store<br>Test: Fr15ManagePitchesWhiteBoxTest.bc24_storeMissingFile | null and 0-byte file | returns FILE_REQUIRED\|FILE_REQUIRED | returns FILE_REQUIRED\|FILE_REQUIRED | Pass |
| BC-15-25 | store: size &gt; 5 MB -&gt; FILE_TOO_LARGE<br>Method: ImageStorageService.store<br>Test: Fr15ManagePitchesWhiteBoxTest.bc25_storeTooLarge | 5 MB + 1 byte | throws 400 FILE_TOO_LARGE | throws 400 FILE_TOO_LARGE | Pass |
| BC-15-26 | store: content type not allowed / null -&gt; UNSUPPORTED_FILE_TYPE<br>Method: ImageStorageService.store<br>Test: Fr15ManagePitchesWhiteBoxTest.bc26_storeUnsupportedType | image/gif and null type | returns UNSUPPORTED_FILE_TYPE\|UNSUPPORTED_FILE_TYPE | returns UNSUPPORTED_FILE_TYPE\|UNSUPPORTED_FILE_TYPE | Pass |
| BC-15-27 | store: signature does not match declared type<br>Method: ImageStorageService.store<br>Test: Fr15ManagePitchesWhiteBoxTest.bc27_storeSignatureMismatch | image/png with JPEG bytes | throws 400 UNSUPPORTED_FILE_TYPE | throws 400 UNSUPPORTED_FILE_TYPE | Pass |
| BC-15-28 | store / matchesSignature: .jpg and .webp branches TRUE<br>Method: ImageStorageService.store / ImageStorageService.matchesSignature<br>Test: Fr15ManagePitchesWhiteBoxTest.bc28_storeJpegAndWebp | image/jpeg JPEG bytes, image/webp RIFF/WEBP | returns .jpg\|.webp | returns .jpg\|.webp | Pass |
| BC-15-29 | matchesSignature: header &lt; 4 bytes / short webp / unknown extension -&gt; false<br>Method: ImageStorageService.matchesSignature<br>Test: Fr15ManagePitchesWhiteBoxTest.bc29_signatureEdgeCases | 2-byte header, 8-byte RIFF, '.gif' | returns false\|false\|false | returns false\|false\|false | Pass |
| BC-15-30 | deleteIfLocal: null / external URL / path traversal ignored; local file deleted<br>Method: ImageStorageService.deleteIfLocal<br>Test: Fr15ManagePitchesWhiteBoxTest.bc30_deleteIfLocal | null, '/images/a.svg', '/uploads/../secret.txt', '/uploads/pitch-old.png' | returns exists=false | returns exists=false | Pass |
| BC-15-31 | ImageStorageService constructor: uploads config absent -&gt; ./data/uploads<br>Method: ImageStorageService.ImageStorageService<br>Test: Fr15ManagePitchesWhiteBoxTest.bc31_defaultUploadDirectory | uploads = null | returns true | returns true | Pass |

## Requirement #16: Full Description in BDD Format

### FR-16: Manage Booking Requests

| Field | Value |
|---|---|
| **Actor(s)** | Administrator, Employee (MANAGE_BOOKINGS / VIEW_BOOKINGS) |
| **Description** | Staff search and filter reservations, confirm or reject pending requests, cancel bookings, mark started bookings as completed, or move an open booking to a free slot on the same pitch with automatic re-pricing. Customers are notified of status changes and rescheduling. |
| **Preconditions** | • The staff member is signed in with VIEW_BOOKINGS (search) or MANAGE_BOOKINGS (changes). |
| **Expected rules** | • Search uses a trimmed, lowercased SQL LIKE pattern (%term%) across booking reference and customer name, email or phone; it does not search the pitch name. Pitch ID, status and start-date filters combine with AND; both date bounds are inclusive.<br>• Results are sorted by start descending; page index is clamped to at least 0 and page size to 1-100.<br>• Allowed transitions: PENDING to CONFIRMED, REJECTED or CANCELLED; CONFIRMED to COMPLETED or CANCELLED. Completion is allowed at or after the scheduled start.<br>• Rejection and staff cancellation require a non-blank trimmed reason of at most 500 characters.<br>• Only open bookings can be rescheduled; availability excludes the booking being moved. Payment amount is updated unless the payment is PAID or REFUNDED. |
| **Implementation mapping** | AdminController.bookings/booking/confirm/reject/cancel/complete/reschedule; BookingService.search/buildSpec/get/confirm/reject/cancelByStaff/complete/reschedule; BookingStatus.canTransitionTo |
| **Automated test mapping** | CucumberSuite → FR-16-manage-booking-requests.feature; Fr16ManageBookingRequestsBlackBoxTest; Fr16ManageBookingsWhiteBoxTest |

#### Gherkin — FR-16-manage-booking-requests.feature

```gherkin
@FR-16
Feature: FR-16 Manage booking requests
  As a staff member with booking permissions
  I want to confirm, reject, cancel, complete, reschedule and search reservations
  So that every booking request is handled correctly

  Background:
    Given the facility has been reset with its demo data
    And "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And I am logged in as "the administrator"

  Scenario: Staff confirm a pending booking and the customer is informed
    When I send a POST request to "/api/admin/bookings/{bookingId}/confirm"
    Then the response status should be 200
    And the response field "status" should be "CONFIRMED"
    And "customer Ahmad" should have a notification of type "BOOKING_CONFIRMED"

  Scenario: Staff reject a pending booking with a reason
    When I send a POST request to "/api/admin/bookings/{bookingId}/reject" with:
      """
      {"reason": "Pitch reserved for a tournament"}
      """
    Then the response status should be 200
    And the response field "status" should be "REJECTED"
    And the response field "statusReason" should be "Pitch reserved for a tournament"

  Scenario: A rejection without a reason is refused
    When I send a POST request to "/api/admin/bookings/{bookingId}/reject"
    Then the response status should be 400
    And the error code should be "VALIDATION_FAILED"
    And the field errors should include "reason"

  Scenario: A booking that has not started cannot be completed
    Given the administrator has confirmed that booking
    When I send a POST request to "/api/admin/bookings/{bookingId}/complete"
    Then the response status should be 422
    And the error code should be "BOOKING_NOT_STARTED"

  Scenario: Staff reschedule a booking to a free slot and the price is recalculated
    When I send a POST request to "/api/admin/bookings/{bookingId}/reschedule" with:
      """
      {"date": "2026-11-12", "startTime": "14:00", "durationMinutes": 90}
      """
    Then the response status should be 200
    And the response field "startTime" should start with "2026-11-12T14:00"
    And the response field "totalPrice" should be "37.50"

  Scenario: Staff search bookings by reference
    When I send a GET request to "/api/admin/bookings?q={booking}"
    Then the response status should be 200
    And the response field "totalItems" should be "1"
    And the response field "items.0.reference" should be "{booking}"
```

| Field | Value |
|---|---|
| **Cucumber executions** | • Staff confirm a pending booking and the customer is informed: 1 pass, 0 fail, 0 skipped<br>• Staff reject a pending booking with a reason: 1 pass, 0 fail, 0 skipped<br>• A rejection without a reason is refused: 1 pass, 0 fail, 0 skipped<br>• A booking that has not started cannot be completed: 1 pass, 0 fail, 0 skipped<br>• Staff reschedule a booking to a free slot and the price is recalculated: 1 pass, 0 fail, 0 skipped<br>• Staff search bookings by reference: 1 pass, 0 fail, 0 skipped |

**Table 16-1: Equivalent Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| EP-16-01 | Valid class: confirm a pending booking | POST confirm (PENDING) | Pass — HTTP 200 - reference=FP-261112-8J73N, status=CONFIRMED, totalPrice=28.75; response checks passed | HTTP 200 - status CONFIRMED |
| EP-16-02 | Valid class: reject a pending booking with a reason | POST reject reason=Pitch reserved... | Pass — HTTP 200 - reference=FP-261112-LWKFG, status=REJECTED, totalPrice=28.75; response checks passed | HTTP 200 - status REJECTED |
| EP-16-03 | Invalid class: reject without a reason | POST reject (no body) | Pass — HTTP 400 - VALIDATION_FAILED: A reason is required [fields: reason] | HTTP 400 - VALIDATION_FAILED (reason) |
| EP-16-04 | Invalid class: confirm a cancelled booking | POST confirm (CANCELLED) | Pass — HTTP 409 - INVALID_STATUS_TRANSITION: Cannot change booking status from CANCELLED to CONFIRMED | HTTP 409 - INVALID_STATUS_TRANSITION |
| EP-16-05 | Valid class: staff cancels a confirmed booking with a reason | POST cancel reason=Floodlight failure | Pass — HTTP 200 - reference=FP-261112-4S9CC, status=CANCELLED, totalPrice=28.75; response checks passed | HTTP 200 - status CANCELLED |
| EP-16-06 | Invalid class: complete a booking that has not started | POST complete (starts 2026-11-12) | Pass — HTTP 422 - BOOKING_NOT_STARTED: A booking can only be completed after its start time | HTTP 422 - BOOKING_NOT_STARTED |
| EP-16-07 | Valid class: complete a confirmed booking that took place | POST complete (2026-11-08 18:00) | Pass — HTTP 200 - reference=FP-T00016, status=COMPLETED, totalPrice=50.0; response checks passed | HTTP 200 - status COMPLETED |
| EP-16-08 | Valid class: search by booking reference | q=FP-261112-TBZSP | Pass — HTTP 200 - totalItems=1; response checks passed | HTTP 200 - totalItems=1 |
| EP-16-09 | Valid class: filter by status | status=PENDING (2 pending bookings) | Pass — HTTP 200 - totalItems=2; response checks passed | HTTP 200 - totalItems=2 |
| EP-16-10 | Valid class: reschedule to a free slot | new time 2026-11-12 14:00, 90 min | Pass — HTTP 200 - reference=FP-261112-KEUJ9, status=PENDING, totalPrice=37.5; response checks passed | HTTP 200 - new time, totalPrice=37.50 |
| EP-16-11 | Invalid class: reschedule into an occupied slot | move to 2026-11-12 20:00 (taken) | Pass — HTTP 409 - SLOT_UNAVAILABLE: The selected time overlaps an existing reservation. Please choose another slot. | HTTP 409 - SLOT_UNAVAILABLE |
| EP-16-12 | Invalid class: booking id does not exist | POST /api/admin/bookings/9999/confirm | Pass — HTTP 404 - NOT_FOUND: Booking not found | HTTP 404 - NOT_FOUND |

**Table 16-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| BVA-16-01 | Page size = 0 (min 1 - 1) | size=0 | Pass — HTTP 200 - totalItems=0; response checks passed | HTTP 200 - size clamped to 1 |
| BVA-16-02 | Page size = 100 (max) | size=100 | Pass — HTTP 200 - totalItems=0; response checks passed | HTTP 200 - size 100 |
| BVA-16-03 | Page size = 101 (max + 1) | size=101 | Pass — HTTP 200 - totalItems=0; response checks passed | HTTP 200 - size clamped to 100 |
| BVA-16-04 | Complete when start time = now (08:00) | booking 2026-11-09 08:00 | Pass — HTTP 200 - reference=FP-T00014, status=COMPLETED, totalPrice=50.0 | HTTP 200 - COMPLETED |
| BVA-16-05 | Complete when start time = now + 30 min | booking 2026-11-09 08:30 | Pass — HTTP 422 - BOOKING_NOT_STARTED: A booking can only be completed after its start time | HTTP 422 - BOOKING_NOT_STARTED |
| BVA-16-06 | Reject reason length = 500 (max) | reason=500 chars | Pass — HTTP 200 - reference=FP-261112-X8KEA, status=REJECTED, totalPrice=28.75 | HTTP 200 - REJECTED |
| BVA-16-07 | Reject reason length = 501 (max + 1) | reason=501 chars | Pass — HTTP 400 - VALIDATION_FAILED: Reason must not exceed 500 characters [fields: reason] | HTTP 400 - VALIDATION_FAILED |

**Table 16-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-16-01 | confirm: permission, transition, notification, audit<br>Method: BookingService.confirm<br>Test: Fr16ManageBookingsWhiteBoxTest.sc01_confirm | PENDING booking 1 | returns CONFIRMED BOOKING_CONFIRMED | returns CONFIRMED BOOKING_CONFIRMED | Pass |
| SC-16-02 | reject: reason validated and stored, customer notified<br>Method: BookingService.reject<br>Test: Fr16ManageBookingsWhiteBoxTest.sc02_reject | reason ' League fixture ' | returns REJECTED League fixture BOOKING_REJECTED | returns REJECTED League fixture BOOKING_REJECTED | Pass |
| SC-16-03 | cancelByStaff: transition and notification statements<br>Method: BookingService.cancelByStaff<br>Test: Fr16ManageBookingsWhiteBoxTest.sc03_cancelByStaff | CONFIRMED booking, reason 'Storm' | returns CANCELLED Storm BOOKING_CANCELLED | returns CANCELLED Storm BOOKING_CANCELLED | Pass |
| SC-16-04 | complete: started confirmed booking completed and customer thanked<br>Method: BookingService.complete<br>Test: Fr16ManageBookingsWhiteBoxTest.sc04_complete | CONFIRMED booking that started 1 h ago | returns COMPLETED BOOKING_COMPLETED | returns COMPLETED BOOKING_COMPLETED | Pass |
| SC-16-05 | reschedule: validation, re-pricing and notification statements<br>Method: BookingService.reschedule<br>Test: Fr16ManageBookingsWhiteBoxTest.sc05_reschedule | move to 19:00 for 90 min | returns 2026-11-10T19:00 90 43.13 BOOKING_CHANGED | returns 2026-11-10T19:00 90 43.13 BOOKING_CHANGED | Pass |
| SC-16-06 | permissionService.require statement rejects staff without MANAGE_BOOKINGS<br>Method: BookingService.confirm / PermissionService.require<br>Test: Fr16ManageBookingsWhiteBoxTest.sc06_permissionDenied | EMPLOYEE {VIEW_BOOKINGS} confirms | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |
| SC-16-07 | search + get statements<br>Method: BookingService.search / BookingService.get<br>Test: Fr16ManageBookingsWhiteBoxTest.sc07_searchAndGet | page 0 size 20, then get booking 1 | returns items=1 page=0 size=20 total=1 get=FP-261110-T0001 | returns items=1 page=0 size=20 total=1 get=FP-261110-T0001 | Pass |

**Table 16-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-16-01 | canTransitionTo from PENDING: CONFIRMED/REJECTED/CANCELLED true, COMPLETED false<br>Method: BookingStatus.canTransitionTo<br>Test: Fr16ManageBookingsWhiteBoxTest.bc01_pendingTransitions | PENDING -&gt; CONFIRMED, REJECTED, CANCELLED, COMPLETED | returns true,true,true,false | returns true,true,true,false | Pass |
| BC-16-02 | canTransitionTo from CONFIRMED: CANCELLED/COMPLETED true, REJECTED false<br>Method: BookingStatus.canTransitionTo<br>Test: Fr16ManageBookingsWhiteBoxTest.bc02_confirmedTransitions | CONFIRMED -&gt; CANCELLED, COMPLETED, REJECTED | returns true,true,false | returns true,true,false | Pass |
| BC-16-03 | canTransitionTo default branch: CANCELLED/COMPLETED/REJECTED are final<br>Method: BookingStatus.canTransitionTo<br>Test: Fr16ManageBookingsWhiteBoxTest.bc03_finalStates | CANCELLED -&gt; CONFIRMED, COMPLETED -&gt; CANCELLED, REJECTED -&gt; CONFIRMED | returns false,false,false | returns false,false,false | Pass |
| BC-16-04 | transition: !canTransitionTo -&gt; INVALID_STATUS_TRANSITION<br>Method: BookingService.transition<br>Test: Fr16ManageBookingsWhiteBoxTest.bc04_invalidTransition | confirm a CANCELLED booking | throws 409 INVALID_STATUS_TRANSITION | throws 409 INVALID_STATUS_TRANSITION | Pass |
| BC-16-05 | validateReason(required): blank -&gt; TRUE<br>Method: BookingService.validateReason<br>Test: Fr16ManageBookingsWhiteBoxTest.bc05_rejectWithoutReason | reason '  ' | throws 400 VALIDATION_FAILED [reason] | throws 400 VALIDATION_FAILED [reason] | Pass |
| BC-16-06 | validateReason: length &gt; 500 -&gt; TRUE<br>Method: BookingService.validateReason<br>Test: Fr16ManageBookingsWhiteBoxTest.bc06_cancelReasonTooLong | reason 501 chars | throws 400 VALIDATION_FAILED [reason] | throws 400 VALIDATION_FAILED [reason] | Pass |
| BC-16-07 | complete: CONFIRMED &amp;&amp; start after now -&gt; TRUE<br>Method: BookingService.complete<br>Test: Fr16ManageBookingsWhiteBoxTest.bc07_completeBeforeStart | CONFIRMED booking tomorrow | throws 422 BOOKING_NOT_STARTED | throws 422 BOOKING_NOT_STARTED | Pass |
| BC-16-08 | complete: status != CONFIRMED -&gt; guard FALSE, transition rejects PENDING<br>Method: BookingService.complete<br>Test: Fr16ManageBookingsWhiteBoxTest.bc08_completePending | PENDING booking | throws 409 INVALID_STATUS_TRANSITION | throws 409 INVALID_STATUS_TRANSITION | Pass |
| BC-16-09 | complete: start.isAfter(now) -&gt; FALSE when start == now<br>Method: BookingService.complete<br>Test: Fr16ManageBookingsWhiteBoxTest.bc09_completeAtStartTime | CONFIRMED booking starting now | returns COMPLETED | returns COMPLETED | Pass |
| BC-16-10 | reschedule: status not open -&gt; INVALID_STATUS_TRANSITION<br>Method: BookingService.reschedule<br>Test: Fr16ManageBookingsWhiteBoxTest.bc10_rescheduleClosedBooking | COMPLETED booking | throws 409 INVALID_STATUS_TRANSITION | throws 409 INVALID_STATUS_TRANSITION | Pass |
| BC-16-11 | reschedule: req == null -&gt; every input missing except pitch<br>Method: BookingService.reschedule<br>Test: Fr16ManageBookingsWhiteBoxTest.bc11_rescheduleMissingInputs | req = null | throws 400 VALIDATION_FAILED [date, durationMinutes, startTime] | throws 400 VALIDATION_FAILED [date, durationMinutes, startTime] | Pass |
| BC-16-12 | reschedule: payment not PAID/REFUNDED -&gt; amount re-priced<br>Method: BookingService.reschedule<br>Test: Fr16ManageBookingsWhiteBoxTest.bc12_rescheduleUnpaidAmountUpdated | UNPAID 50.00, new duration 90 min | returns payment=37.50 | returns payment=37.50 | Pass |
| BC-16-13 | reschedule: payment PAID -&gt; amount unchanged<br>Method: BookingService.reschedule<br>Test: Fr16ManageBookingsWhiteBoxTest.bc13_reschedulePaidAmountKept | PAID 25.00, new duration 120 min | returns payment=25.00 total=50.00 | returns payment=25.00 total=50.00 | Pass |
| BC-16-14 | reschedule: payment REFUNDED -&gt; amount unchanged<br>Method: BookingService.reschedule<br>Test: Fr16ManageBookingsWhiteBoxTest.bc14_rescheduleRefundedAmountKept | REFUNDED 25.00 | returns payment=25.00 | returns payment=25.00 | Pass |
| BC-16-15 | reschedule: overlap only with itself is excluded<br>Method: BookingService.reschedule<br>Test: Fr16ManageBookingsWhiteBoxTest.bc15_rescheduleOntoItself | move 14:00 -&gt; 14:30 (overlaps own slot) | returns 2026-11-10T14:30 | returns 2026-11-10T14:30 | Pass |
| BC-16-16 | search: size &lt; 1 -&gt; 1, size &gt; 100 -&gt; 100, page &lt; 0 -&gt; 0<br>Method: BookingService.search<br>Test: Fr16ManageBookingsWhiteBoxTest.bc16_pageClamping | (page -1, size 0), (page 2, size 500) | returns 0/1\|2/100 | returns 0/1\|2/100 | Pass |
| BC-16-17 | find: booking id not found<br>Method: BookingService.find<br>Test: Fr16ManageBookingsWhiteBoxTest.bc17_unknownBooking | booking 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-16-18 | cancelByStaff: paidNote for PAID booking<br>Method: BookingService.cancelByStaff<br>Test: Fr16ManageBookingsWhiteBoxTest.bc18_staffCancelPaidRefundNote | CONFIRMED + PAID, reason 'Storm' | returns true | returns true | Pass |

## Requirement #17: Full Description in BDD Format

### FR-17: Working Hours and Schedules

| Field | Value |
|---|---|
| **Actor(s)** | Administrator, Employee (MANAGE_SCHEDULE / VIEW_SCHEDULE) |
| **Description** | Staff maintain the facility working hours for each weekday (open or closed, opening and closing time) and view a day, week or month calendar of bookings and blocked periods, optionally filtered by pitch. |
| **Preconditions** | • The staff member is signed in with VIEW_SCHEDULE to read hours or the calendar, or MANAGE_SCHEDULE to update hours. |
| **Expected rules** | • An update contains at least one weekday; each supplied day has opening and closing times aligned to 30 minutes, in order, at least 60 minutes apart. A weekday may appear only once.<br>• Calendar range: both dates required, the end may be at most 62 days after the start, and both calendar dates are included.<br>• Calendar bookings are included by start date; intersecting blocks are included, including facility-wide blocks when a pitch is selected.<br>• New hours apply to new bookings and slot availability. |
| **Implementation mapping** | AdminController.workingHours/updateWorkingHours/schedule; ScheduleService.workingHours/updateWorkingHours/validateWorkingHours/isAligned/events |
| **Automated test mapping** | CucumberSuite → FR-17-working-hours.feature; Fr17WorkingHoursBlackBoxTest; Fr17WorkingHoursWhiteBoxTest |

#### Gherkin — FR-17-working-hours.feature

```gherkin
@FR-17
Feature: FR-17 Working hours and schedules
  As a staff member with schedule permissions
  I want to manage the facility opening hours and see the booking calendar
  So that customers can only book while the facility is open

  Background:
    Given the facility has been reset with its demo data
    And I am logged in as "the administrator"

  Scenario: The administrator views the weekly working hours
    When I send a GET request to "/api/admin/working-hours"
    Then the response status should be 200
    And the response should contain 7 items

  Scenario: New opening hours apply to new bookings
    Given I send a PUT request to "/api/admin/working-hours" with:
      """
      [{"day": "TUESDAY", "open": true, "openTime": "12:00", "closeTime": "20:00"}]
      """
    And the response status should be 200
    And I am logged in as "customer Ahmad"
    When I book "Falcon Arena" on "2026-11-10" at "10:00" for 60 minutes
    Then the response status should be 422
    And the error code should be "OUTSIDE_OPERATING_HOURS"

  Scenario: Closing time before opening time is rejected
    When I send a PUT request to "/api/admin/working-hours" with:
      """
      [{"day": "MONDAY", "open": true, "openTime": "20:00", "closeTime": "08:00"}]
      """
    Then the response status should be 400
    And the error code should be "VALIDATION_FAILED"

  Scenario: The weekly calendar shows bookings and maintenance periods
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    When I send a GET request to "/api/admin/schedule?from=2026-11-09&to=2026-11-15"
    Then the response status should be 200
    And the response should contain 2 items
    And an item should have "kind" equal to "BOOKING"
    And an item should have "kind" equal to "BLOCK"

  Scenario: A calendar range longer than 62 days is rejected
    When I send a GET request to "/api/admin/schedule?from=2026-11-01&to=2027-01-03"
    Then the response status should be 400
    And the field errors should include "to"

  Scenario: An employee without the manage-schedule permission cannot change the hours
    Given I am logged in as "receptionist Dana"
    When I send a PUT request to "/api/admin/working-hours" with:
      """
      [{"day": "MONDAY", "open": true, "openTime": "08:00", "closeTime": "22:00"}]
      """
    Then the response status should be 403
    And the error code should be "FORBIDDEN"
```

| Field | Value |
|---|---|
| **Cucumber executions** | • The administrator views the weekly working hours: 1 pass, 0 fail, 0 skipped<br>• New opening hours apply to new bookings: 1 pass, 0 fail, 0 skipped<br>• Closing time before opening time is rejected: 1 pass, 0 fail, 0 skipped<br>• The weekly calendar shows bookings and maintenance periods: 1 pass, 0 fail, 0 skipped<br>• A calendar range longer than 62 days is rejected: 1 pass, 0 fail, 0 skipped<br>• An employee without the manage-schedule permission cannot change the hours: 1 pass, 0 fail, 0 skipped |

**Table 17-1: Equivalent Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| EP-17-01 | Valid class: view working hours | GET /api/admin/working-hours | Pass — HTTP 200 - 7 item(s); response checks passed | HTTP 200 - 7 days |
| EP-17-02 | Valid class: close the facility on Sundays | SUNDAY open=false | Pass — HTTP 200 - 7 item(s); response checks passed | HTTP 200 - Sunday closed; availability for 2026-11-15 shows open=false |
| EP-17-03 | Invalid class: closing time before opening time | MONDAY 20:00-08:00 | Pass — HTTP 400 - VALIDATION_FAILED: Closing time must be after opening time [fields: MONDAY] | HTTP 400 - VALIDATION_FAILED (MONDAY) |
| EP-17-04 | Invalid class: time not on the hour or half hour | MONDAY 08:15-22:00 | Pass — HTTP 400 - VALIDATION_FAILED: Times must be on the hour or half hour [fields: MONDAY] | HTTP 400 - VALIDATION_FAILED (MONDAY) |
| EP-17-05 | Invalid class: same day listed twice | MONDAY twice | Pass — HTTP 400 - VALIDATION_FAILED: Day listed more than once [fields: MONDAY] | HTTP 400 - VALIDATION_FAILED (MONDAY) |
| EP-17-06 | Valid class: weekly calendar | from=2026-11-09, to=2026-11-15 | Pass — HTTP 200 - 2 item(s); response checks passed | HTTP 200 - 1 booking event and 1 maintenance event |
| EP-17-07 | Invalid class: end date before start date | from=2026-11-15, to=2026-11-09 | Pass — HTTP 400 - VALIDATION_FAILED: The end date must not be before the start date [fields: to] | HTTP 400 - VALIDATION_FAILED (to) |
| EP-17-08 | Invalid class: employee without MANAGE_SCHEDULE | reception@fpms.local updates hours | Pass — HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN |
| EP-17-09 | Valid class: bookings follow the updated hours | TUESDAY 12:00-20:00; book 2026-11-10 10:00 | Pass — HTTP 422 - OUTSIDE_OPERATING_HOURS: The booking must be within operating hours (12:00 - 20:00) | HTTP 422 - OUTSIDE_OPERATING_HOURS |
| EP-17-10 | Valid class: monthly calendar filtered by pitch | from=2026-11-01, to=2026-11-30, pitch=Eagle Park | Pass — HTTP 200 - 1 item(s); response checks passed | HTTP 200 - 1 event (maintenance) |
| EP-17-11 | Invalid class: weekday entry is null | [null] | Pass — HTTP 400 - VALIDATION_FAILED: Day of week is required [fields: day]; response checks passed | HTTP 400 - VALIDATION_FAILED (day) |

**Table 17-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| BVA-17-01 | Open period = 30 min (min 60 - 30) | MONDAY 08:00-08:30 | Pass — HTTP 400 - VALIDATION_FAILED: Open days must be open for at least 60 minutes [fields: MONDAY] | HTTP 400 - VALIDATION_FAILED |
| BVA-17-02 | Open period = 60 min (min) | MONDAY 08:00-09:00 | Pass — HTTP 200 - 7 item(s) | HTTP 200 - saved |
| BVA-17-03 | Schedule range = 62 days (max) | from=2026-11-01, to=2027-01-02 | Pass — HTTP 200 - 1 item(s) | HTTP 200 - events |
| BVA-17-04 | Schedule range = 63 days (max + 1) | from=2026-11-01, to=2027-01-03 | Pass — HTTP 400 - VALIDATION_FAILED: The range cannot exceed 62 days [fields: to] | HTTP 400 - VALIDATION_FAILED (to) |
| BVA-17-05 | Widest day 00:00-23:30 (max aligned closing time) | MONDAY 00:00-23:30 | Pass — HTTP 200 - 7 item(s) | HTTP 200 - saved |
| BVA-17-06 | Schedule range = 0 days (from = to, daily view) | from=2026-11-12, to=2026-11-12 | Pass — HTTP 200 - 1 item(s) | HTTP 200 - events |

**Table 17-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-17-01 | validateWorkingHours: loop completes without errors<br>Method: ScheduleService.validateWorkingHours<br>Test: Fr17WorkingHoursWhiteBoxTest.sc01_validWeek | Mon 08:00-23:00, Fri closed (08:00-23:00) | returns no errors | returns no errors | Pass |
| SC-17-02 | updateWorkingHours: existing row updated and saved, list returned<br>Method: ScheduleService.updateWorkingHours<br>Test: Fr17WorkingHoursWhiteBoxTest.sc02_updateWorkingHours | Monday -&gt; 09:00-21:00 | returns MONDAY 09:00-21:00 open=true | returns MONDAY 09:00-21:00 open=true | Pass |
| SC-17-03 | updateWorkingHours: validation error statement<br>Method: ScheduleService.updateWorkingHours<br>Test: Fr17WorkingHoursWhiteBoxTest.sc03_updateRejected | Monday 22:00-08:00 | throws 400 VALIDATION_FAILED [MONDAY] | throws 400 VALIDATION_FAILED [MONDAY] | Pass |
| SC-17-04 | events: bookings and blocks collected, sorted by start<br>Method: ScheduleService.events<br>Test: Fr17WorkingHoursWhiteBoxTest.sc04_calendarEvents | Monday, all pitches | returns BLOCK:All pitches, BOOKING:Falcon Arena, BLOCK:Royal Stadium, BOOKING:Royal Stadium | returns BLOCK:All pitches, BOOKING:Falcon Arena, BLOCK:Royal Stadium, BOOKING:Royal Stadium | Pass |
| SC-17-05 | events: from/to null statement<br>Method: ScheduleService.events<br>Test: Fr17WorkingHoursWhiteBoxTest.sc05_calendarMissingDates | from null | throws 400 VALIDATION_FAILED [from] | throws 400 VALIDATION_FAILED [from] | Pass |
| SC-17-06 | workingHours: mapping and sorting statements<br>Method: ScheduleService.workingHours<br>Test: Fr17WorkingHoursWhiteBoxTest.sc06_listWorkingHoursSorted | rows Sunday, Monday | returns MONDAY,SUNDAY | returns MONDAY,SUNDAY | Pass |

**Table 17-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-17-01 | validateWorkingHours: request null / empty -&gt; TRUE<br>Method: ScheduleService.validateWorkingHours<br>Test: Fr17WorkingHoursWhiteBoxTest.bc01_nullOrEmptyRequest | null and [] | returns errors [days]\|errors [days] | returns errors [days]\|errors [days] | Pass |
| BC-17-02 | validateWorkingHours: day == null -&gt; TRUE ('continue')<br>Method: ScheduleService.validateWorkingHours<br>Test: Fr17WorkingHoursWhiteBoxTest.bc02_dayMissing | day null | returns errors [day] | returns errors [day] | Pass |
| BC-17-03 | validateWorkingHours: seen.add(day) -&gt; FALSE<br>Method: ScheduleService.validateWorkingHours<br>Test: Fr17WorkingHoursWhiteBoxTest.bc03_duplicateDay | Monday twice | returns errors [MONDAY] | returns errors [MONDAY] | Pass |
| BC-17-04 | validateWorkingHours: open/close null -&gt; TRUE<br>Method: ScheduleService.validateWorkingHours<br>Test: Fr17WorkingHoursWhiteBoxTest.bc04_timesMissing | Tuesday close null | returns errors [TUESDAY] | returns errors [TUESDAY] | Pass |
| BC-17-05 | validateWorkingHours: !isAligned -&gt; TRUE<br>Method: ScheduleService.validateWorkingHours<br>Test: Fr17WorkingHoursWhiteBoxTest.bc05_notAligned | Wednesday 08:10-23:00 | returns errors [WEDNESDAY] | returns errors [WEDNESDAY] | Pass |
| BC-17-06 | validateWorkingHours: close.isAfter(open) -&gt; FALSE<br>Method: ScheduleService.validateWorkingHours<br>Test: Fr17WorkingHoursWhiteBoxTest.bc06_closeEqualsOpen | Thursday 10:00-10:00 | returns errors [THURSDAY] | returns errors [THURSDAY] | Pass |
| BC-17-07 | validateWorkingHours: open &lt; 60 min -&gt; TRUE<br>Method: ScheduleService.validateWorkingHours<br>Test: Fr17WorkingHoursWhiteBoxTest.bc07_shorterThanHour | Friday 10:00-10:30 | returns errors [FRIDAY] | returns errors [FRIDAY] | Pass |
| BC-17-08 | validateWorkingHours: open == 60 min -&gt; FALSE<br>Method: ScheduleService.validateWorkingHours<br>Test: Fr17WorkingHoursWhiteBoxTest.bc08_exactlyOneHour | Saturday 10:00-11:00 | returns no errors | returns no errors | Pass |
| BC-17-09 | isAligned: seconds != 0 / nanos != 0 / minute 30 / minute 15<br>Method: ScheduleService.isAligned<br>Test: Fr17WorkingHoursWhiteBoxTest.bc09_isAligned | 10:00:30, 10:00:00.5, 10:30, 10:15 | returns false,false,true,false | returns false,false,true,false | Pass |
| BC-17-10 | updateWorkingHours: row missing -&gt; orElseGet creates a new WorkingHours<br>Method: ScheduleService.updateWorkingHours<br>Test: Fr17WorkingHoursWhiteBoxTest.bc10_newRowCreated | Sunday closed 10:00-20:00 | returns SUNDAY open=false | returns SUNDAY open=false | Pass |
| BC-17-11 | updateWorkingHours: employee lacking MANAGE_SCHEDULE<br>Method: ScheduleService.updateWorkingHours<br>Test: Fr17WorkingHoursWhiteBoxTest.bc11_updateNeedsPermission | EMPLOYEE {VIEW_SCHEDULE} | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |
| BC-17-12 | events: to before from -&gt; TRUE<br>Method: ScheduleService.events<br>Test: Fr17WorkingHoursWhiteBoxTest.bc12_rangeReversed | from 11-09, to 11-08 | throws 400 VALIDATION_FAILED [to] | throws 400 VALIDATION_FAILED [to] | Pass |
| BC-17-13 | events: range &gt; 62 days -&gt; TRUE<br>Method: ScheduleService.events<br>Test: Fr17WorkingHoursWhiteBoxTest.bc13_rangeTooLong | from 11-09, to + 63 days | throws 400 VALIDATION_FAILED [to] | throws 400 VALIDATION_FAILED [to] | Pass |
| BC-17-14 | events: range == 62 days -&gt; FALSE<br>Method: ScheduleService.events<br>Test: Fr17WorkingHoursWhiteBoxTest.bc14_rangeAtLimit | from 11-09, to + 62 days | returns 0 item(s) | returns 0 item(s) | Pass |
| BC-17-15 | events: pitchId filter keeps matching bookings/blocks and facility-wide blocks<br>Method: ScheduleService.events<br>Test: Fr17WorkingHoursWhiteBoxTest.bc15_pitchFilter | pitchId 1 (Falcon) | returns BLOCK:All pitches, BOOKING:Falcon Arena | returns BLOCK:All pitches, BOOKING:Falcon Arena | Pass |
| BC-17-16 | events: block with pitch null -&gt; pitchId null, title = reason, status = type<br>Method: ScheduleService.events<br>Test: Fr17WorkingHoursWhiteBoxTest.bc16_eventFields | facility-wide block | returns null Turf repair MAINTENANCE | returns null Turf repair MAINTENANCE | Pass |

## Requirement #18: Full Description in BDD Format

### FR-18: Maintenance and Blocked Time

| Field | Value |
|---|---|
| **Actor(s)** | Administrator, Employee (MANAGE_SCHEDULE / VIEW_SCHEDULE) |
| **Description** | Staff block one pitch or the whole facility for MAINTENANCE or BLOCKED time; HOLIDAY always applies to the whole facility. If the period overlaps open bookings, the request is refused unless staff opt to cancel them, in which case the bookings are cancelled and customers are notified. Blocks can be listed and removed. |
| **Preconditions** | • The staff member is signed in with MANAGE_SCHEDULE to create or remove blocks, or VIEW_SCHEDULE to list them. |
| **Expected rules** | • Start and end are required. The end must be strictly after the start and now; the exact duration cannot exceed 31 days. Block times do not have to align to half-hour slots.<br>• MAINTENANCE and BLOCKED may supply an existing pitch ID or omit it for the whole facility; HOLIDAY cannot supply a pitch ID.<br>• A trimmed reason must have 3-300 characters.<br>• Conflict cancellation applies to open (PENDING and CONFIRMED) bookings. Creation locks the affected pitch rows before checking conflicts, acquiring facility-wide locks in pitch ID order. |
| **Implementation mapping** | AdminController.blocks/createBlock/deleteBlock; ScheduleService.createBlock/deleteBlock/blocks/validateBlock; PitchRepository.findByIdForUpdate/lockAllInIdOrder |
| **Automated test mapping** | CucumberSuite → FR-18-blocked-time.feature; Fr18BlockedTimeBlackBoxTest; Fr18BlockedTimeWhiteBoxTest |

#### Gherkin — FR-18-blocked-time.feature

```gherkin
@FR-18
Feature: FR-18 Maintenance and blocked time
  As a staff member with schedule permissions
  I want to block a pitch or the whole facility for maintenance, events or holidays
  So that no reservations are accepted while a pitch cannot be used

  Background:
    Given the facility has been reset with its demo data
    And I am logged in as "the administrator"

  Scenario: Staff block a free period for maintenance
    When I send a POST request to "/api/admin/blocked-times" with:
      """
      {"pitchId": {pitch:Falcon Arena}, "type": "MAINTENANCE", "start": "2026-11-11T09:00", "end": "2026-11-11T12:00",
       "reason": "Goal net repair", "cancelConflicting": false}
      """
    Then the response status should be 201
    And the response field "cancelledBookings" should contain 0 items
    Given I am logged in as "customer Ahmad"
    When I book "Falcon Arena" on "2026-11-11" at "10:00" for 60 minutes
    Then the response status should be 409
    And the error code should be "SLOT_BLOCKED"

  Scenario: A block that overlaps an active booking is refused by default
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-11" at "10:00" for 60 minutes
    When I send a POST request to "/api/admin/blocked-times" with:
      """
      {"pitchId": {pitch:Falcon Arena}, "type": "MAINTENANCE", "start": "2026-11-11T09:00", "end": "2026-11-11T12:00",
       "reason": "Goal net repair", "cancelConflicting": false}
      """
    Then the response status should be 409
    And the error code should be "BLOCK_CONFLICTS_WITH_BOOKINGS"

  Scenario: Overlapping bookings are cancelled and the customer is notified on request
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-11" at "10:00" for 60 minutes
    When I send a POST request to "/api/admin/blocked-times" with:
      """
      {"pitchId": {pitch:Falcon Arena}, "type": "MAINTENANCE", "start": "2026-11-11T09:00", "end": "2026-11-11T12:00",
       "reason": "Goal net repair", "cancelConflicting": true}
      """
    Then the response status should be 201
    And the response field "cancelledBookings.0" should be "{booking}"
    And "customer Ahmad" should have a notification of type "BOOKING_CANCELLED"

  Scenario: A facility-wide holiday blocks every pitch
    When I send a POST request to "/api/admin/blocked-times" with:
      """
      {"type": "HOLIDAY", "start": "2026-11-18T00:00", "end": "2026-11-19T00:00", "reason": "National holiday"}
      """
    Then the response status should be 201
    Given I am logged in as "customer Ahmad"
    When I book "Royal Stadium" on "2026-11-18" at "10:00" for 60 minutes
    Then the response status should be 409
    And the error code should be "SLOT_BLOCKED"

  Scenario: A block that ends before it starts is rejected
    When I send a POST request to "/api/admin/blocked-times" with:
      """
      {"pitchId": {pitch:Falcon Arena}, "type": "BLOCKED", "start": "2026-11-11T12:00", "end": "2026-11-11T09:00",
       "reason": "Private event"}
      """
    Then the response status should be 400
    And the field errors should include "end"

  Scenario: Removing a maintenance period makes the slots bookable again
    Given I send a GET request to "/api/admin/blocked-times"
    And I remember the response field "0.id" as "maintenance"
    When I send a DELETE request to "/api/admin/blocked-times/{saved:maintenance}"
    Then the response status should be 204
    Given I am logged in as "customer Ahmad"
    When I book "Eagle Park" on "2026-11-12" at "10:00" for 60 minutes
    Then the response status should be 201
```

| Field | Value |
|---|---|
| **Cucumber executions** | • Staff block a free period for maintenance: 1 pass, 0 fail, 0 skipped<br>• A block that overlaps an active booking is refused by default: 1 pass, 0 fail, 0 skipped<br>• Overlapping bookings are cancelled and the customer is notified on request: 1 pass, 0 fail, 0 skipped<br>• A facility-wide holiday blocks every pitch: 1 pass, 0 fail, 0 skipped<br>• A block that ends before it starts is rejected: 1 pass, 0 fail, 0 skipped<br>• Removing a maintenance period makes the slots bookable again: 1 pass, 0 fail, 0 skipped |

**Table 18-1: Equivalent Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| EP-18-01 | Valid class: maintenance on a free period | Falcon Arena 2026-11-11 09:00-12:00 | Pass — HTTP 201 | HTTP 201 - block created, no bookings cancelled |
| EP-18-02 | Invalid class: period overlaps an active booking (no cancel flag) | Falcon 2026-11-11 09:00-12:00, booking 10:00-11:00 | Pass — HTTP 409 - BLOCK_CONFLICTS_WITH_BOOKINGS: 1 active booking(s) overlap this period: FP-261111-UJ29A. Choose another period or confirm cancelling them. | HTTP 409 - BLOCK_CONFLICTS_WITH_BOOKINGS |
| EP-18-03 | Valid class: overlapping booking cancelled on request | same period with cancelConflicting=true | Pass — HTTP 201; response checks passed | HTTP 201 - booking cancelled and customer notified |
| EP-18-04 | Valid class: facility-wide holiday | HOLIDAY 2026-11-18 (all pitches) | Pass — HTTP 201; response checks passed | HTTP 201 - holiday created; booking any pitch that day returns HTTP 409 SLOT_BLOCKED |
| EP-18-05 | Invalid class: holiday restricted to one pitch | HOLIDAY with pitchId | Pass — HTTP 400 - VALIDATION_FAILED: Holidays apply to the whole facility; leave the pitch empty [fields: pitchId] | HTTP 400 - VALIDATION_FAILED (pitchId) |
| EP-18-06 | Invalid class: end before start | start 2026-11-11 12:00, end 09:00 | Pass — HTTP 400 - VALIDATION_FAILED: End must be after start [fields: end] | HTTP 400 - VALIDATION_FAILED (end) |
| EP-18-07 | Valid class: remove a maintenance period | DELETE seeded Eagle Park maintenance (pitch 3) | Pass — HTTP 204; response checks passed | HTTP 204 - removed; the slot can be booked (HTTP 201) |
| EP-18-08 | Invalid class: period entirely in the past | 2026-11-01 09:00-12:00 | Pass — HTTP 400 - VALIDATION_FAILED: The blocked period must end in the future [fields: end] | HTTP 400 - VALIDATION_FAILED (end) |
| EP-18-09 | Invalid class: reason missing | reason=null | Pass — HTTP 400 - VALIDATION_FAILED: Reason must be between 3 and 300 characters [fields: reason] | HTTP 400 - VALIDATION_FAILED (reason) |
| EP-18-10 | Invalid class: employee without MANAGE_SCHEDULE | reception@fpms.local creates a block | Pass — HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN |

**Table 18-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| BVA-18-01 | Block length = 31 days (max) | 2026-11-20 00:00 to 2026-12-21 00:00 | Pass — HTTP 201 | HTTP 201 - created |
| BVA-18-02 | Block length = 31 days + 1 second | 2026-11-20 00:00 to 2026-12-21 00:00:01 | Pass — HTTP 400 - VALIDATION_FAILED: A single block cannot exceed 31 days [fields: end] | HTTP 400 - VALIDATION_FAILED (end) |
| BVA-18-03 | Reason length = 2 (min - 1) | reason=ab | Pass — HTTP 400 - VALIDATION_FAILED: Reason must be between 3 and 300 characters [fields: reason] | HTTP 400 - VALIDATION_FAILED (reason) |
| BVA-18-04 | Reason length = 3 (min) | reason=abc | Pass — HTTP 201 | HTTP 201 - created |
| BVA-18-05 | Reason length = 300 (max) | reason=300 chars | Pass — HTTP 201 | HTTP 201 - created |
| BVA-18-06 | Reason length = 301 (max + 1) | reason=301 chars | Pass — HTTP 400 - VALIDATION_FAILED: Reason must be between 3 and 300 characters [fields: reason] | HTTP 400 - VALIDATION_FAILED (reason) |
| BVA-18-07 | Block end = now (2026-11-09 08:00) | 2026-11-09 07:00-08:00 | Pass — HTTP 400 - VALIDATION_FAILED: The blocked period must end in the future [fields: end] | HTTP 400 - VALIDATION_FAILED (end) |
| BVA-18-08 | Block end = now + 1 second | 2026-11-09 07:00-08:00:01 | Pass — HTTP 201 | HTTP 201 - created |

**Table 18-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-18-01 | createBlock: block saved, audit written, no cancellations<br>Method: ScheduleService.createBlock<br>Test: Fr18BlockedTimeWhiteBoxTest.sc01_createWithoutConflicts | Eagle Park maintenance 09:00-13:00, 'Turf grooming' | returns Eagle Park MAINTENANCE Turf grooming cancelled=0 | returns Eagle Park MAINTENANCE Turf grooming cancelled=0 | Pass |
| SC-18-02 | createBlock: conflicts &amp;&amp; !cancelConflicting statement<br>Method: ScheduleService.createBlock<br>Test: Fr18BlockedTimeWhiteBoxTest.sc02_conflictsRejected | booking 10:00-11:00 inside block | throws 409 BLOCK_CONFLICTS_WITH_BOOKINGS | throws 409 BLOCK_CONFLICTS_WITH_BOOKINGS | Pass |
| SC-18-03 | createBlock: cancellation loop statements (status, reason, notification)<br>Method: ScheduleService.createBlock<br>Test: Fr18BlockedTimeWhiteBoxTest.sc03_conflictsCancelled | same clash, cancelConflicting = true | returns [FP-261110-T0021] CANCELLED Cancelled due to maintenance: Turf grooming notified=true | returns [FP-261110-T0021] CANCELLED Cancelled due to maintenance: Turf grooming notified=true | Pass |
| SC-18-04 | createBlock: validation error statement<br>Method: ScheduleService.createBlock<br>Test: Fr18BlockedTimeWhiteBoxTest.sc04_invalidRequest | reason 'ab' | throws 400 VALIDATION_FAILED [reason] | throws 400 VALIDATION_FAILED [reason] | Pass |
| SC-18-05 | deleteBlock: found, deleted and audited<br>Method: ScheduleService.deleteBlock<br>Test: Fr18BlockedTimeWhiteBoxTest.sc05_deleteBlock | block 5 | returns deleted | returns deleted | Pass |
| SC-18-06 | blocks: mapping statements incl. facility-wide name<br>Method: ScheduleService.blocks<br>Test: Fr18BlockedTimeWhiteBoxTest.sc06_listBlocks | 2 blocks (Eagle Park, facility-wide) | returns Eagle Park\|All pitches | returns Eagle Park\|All pitches | Pass |

**Table 18-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-18-01 | validateBlock: req == null -&gt; TRUE<br>Method: ScheduleService.validateBlock<br>Test: Fr18BlockedTimeWhiteBoxTest.bc01_nullRequest | null | returns errors [request] | returns errors [request] | Pass |
| BC-18-02 | validateBlock: type null; reason null -&gt; '' (length 0)<br>Method: ScheduleService.validateBlock<br>Test: Fr18BlockedTimeWhiteBoxTest.bc02_typeAndReasonMissing | type null, reason null | returns errors [reason, type] | returns errors [reason, type] | Pass |
| BC-18-03 | validateBlock: reason &gt; 300 -&gt; TRUE<br>Method: ScheduleService.validateBlock<br>Test: Fr18BlockedTimeWhiteBoxTest.bc03_reasonTooLong | reason 301 chars | returns errors [reason] | returns errors [reason] | Pass |
| BC-18-04 | validateBlock: reason 3 and 300 chars -&gt; FALSE<br>Method: ScheduleService.validateBlock<br>Test: Fr18BlockedTimeWhiteBoxTest.bc04_reasonBounds | 'abc' and 300 chars | returns no errors\|no errors | returns no errors\|no errors | Pass |
| BC-18-05 | validateBlock: start or end null -&gt; TRUE (early return)<br>Method: ScheduleService.validateBlock<br>Test: Fr18BlockedTimeWhiteBoxTest.bc05_datesMissing | end null | returns errors [start] | returns errors [start] | Pass |
| BC-18-06 | validateBlock: end not after start -&gt; TRUE<br>Method: ScheduleService.validateBlock<br>Test: Fr18BlockedTimeWhiteBoxTest.bc06_endNotAfterStart | 13:00-09:00 | returns errors [end] | returns errors [end] | Pass |
| BC-18-07 | validateBlock: end not after now -&gt; TRUE<br>Method: ScheduleService.validateBlock<br>Test: Fr18BlockedTimeWhiteBoxTest.bc07_endsInPast | yesterday 09:00 - today 08:00 (now) | returns errors [end] | returns errors [end] | Pass |
| BC-18-08 | validateBlock: duration &gt; 31 days -&gt; TRUE<br>Method: ScheduleService.validateBlock<br>Test: Fr18BlockedTimeWhiteBoxTest.bc08_longerThan31Days | 31 days + 30 min | returns errors [end] | returns errors [end] | Pass |
| BC-18-09 | validateBlock: duration == 31 days -&gt; FALSE<br>Method: ScheduleService.validateBlock<br>Test: Fr18BlockedTimeWhiteBoxTest.bc09_exactly31Days | 31 days | returns no errors | returns no errors | Pass |
| BC-18-10 | validateBlock: HOLIDAY &amp;&amp; pitchId != null -&gt; TRUE<br>Method: ScheduleService.validateBlock<br>Test: Fr18BlockedTimeWhiteBoxTest.bc10_holidayWithPitch | HOLIDAY for pitch 3 | returns errors [pitchId] | returns errors [pitchId] | Pass |
| BC-18-11 | createBlock: pitchId == null -&gt; every pitch locked and checked<br>Method: ScheduleService.createBlock<br>Test: Fr18BlockedTimeWhiteBoxTest.bc11_facilityWideHoliday | HOLIDAY whole facility | returns All pitches HOLIDAY checked=2 | returns All pitches HOLIDAY checked=2 | Pass |
| BC-18-12 | createBlock: pitch not found -&gt; NOT_FOUND<br>Method: ScheduleService.createBlock<br>Test: Fr18BlockedTimeWhiteBoxTest.bc12_unknownPitch | pitch 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-18-13 | createBlock: employee without MANAGE_SCHEDULE<br>Method: ScheduleService.createBlock<br>Test: Fr18BlockedTimeWhiteBoxTest.bc13_needsPermission | EMPLOYEE {VIEW_SCHEDULE} | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |
| BC-18-14 | deleteBlock: block not found<br>Method: ScheduleService.deleteBlock<br>Test: Fr18BlockedTimeWhiteBoxTest.bc14_deleteUnknown | block 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-18-15 | blocks: from/to null -&gt; today-7 .. from+60<br>Method: ScheduleService.blocks<br>Test: Fr18BlockedTimeWhiteBoxTest.bc15_defaultListRange | from null, to null | returns 2026-11-02T00:00 2027-01-02T00:00 | returns 2026-11-02T00:00 2027-01-02T00:00 | Pass |

## Requirement #19: Full Description in BDD Format

### FR-19: Payments

| Field | Value |
|---|---|
| **Actor(s)** | Customer, Administrator, Employee (CONFIRM_PAYMENTS) |
| **Description** | No online payment is used. Every booking starts with an UNPAID payment for cash at the facility. A customer may report a manual bank transfer (status PENDING_VERIFICATION). Only staff can confirm a payment as PAID (cash or verified transfer) and record a refund for a paid booking that was cancelled or rejected. |
| **Preconditions** | • A booking with its payment record exists. |
| **Expected rules** | • The owning customer can report only an UNPAID payment on a PENDING or CONFIRMED booking; trimmed transfer note is 4-300 characters.<br>• Confirmation only for PENDING, CONFIRMED or COMPLETED bookings; already PAID or REFUNDED payments cannot be confirmed.<br>• Refund only for PAID payments of CANCELLED or REJECTED bookings; optional staff confirmation/refund notes have a trimmed limit of 300 characters.<br>• Customers cannot confirm a payment as PAID (HTTP 403). |
| **Implementation mapping** | CustomerController.reportPayment; AdminController.payments/confirmPayment/refund; PaymentService.list/submitManualPayment/confirm/refund/validateNote |
| **Automated test mapping** | CucumberSuite → FR-19-payments.feature; Fr19PaymentsBlackBoxTest; Fr19PaymentsWhiteBoxTest |

#### Gherkin — FR-19-payments.feature

```gherkin
@FR-19
Feature: FR-19 Payments (cash at the facility or manual confirmation)
  As the facility
  I want payments to be settled in cash at the desk or by a transfer that staff verify manually
  So that no online payment is needed and every payment is confirmed by a person

  Background:
    Given the facility has been reset with its demo data
    And "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes

  Scenario: A staff member records a cash payment
    Given I am logged in as "employee Rami"
    When I send a POST request to "/api/admin/payments/{paymentId}/confirm" with:
      """
      {"method": "CASH_AT_FACILITY", "note": "Paid at desk"}
      """
    Then the response status should be 200
    And the response field "status" should be "PAID"
    And the response field "confirmedBy" should be "Rami Khalil"

  Scenario: A payment cannot be confirmed twice
    Given the administrator has recorded a cash payment for that booking
    And I am logged in as "the administrator"
    When I send a POST request to "/api/admin/payments/{paymentId}/confirm" with:
      """
      {"method": "CASH_AT_FACILITY", "note": "Paid at desk"}
      """
    Then the response status should be 409
    And the error code should be "ALREADY_PAID"

  Scenario: The customer reports a bank transfer for verification
    Given I am logged in as "customer Ahmad"
    When I send a POST request to "/api/bookings/{booking}/payment" with:
      """
      {"note": "TRX-778812"}
      """
    Then the response status should be 200
    And the response field "status" should be "PENDING_VERIFICATION"
    And the response field "method" should be "MANUAL_TRANSFER"

  Scenario: A customer cannot mark a payment as paid
    Given I am logged in as "customer Ahmad"
    When I send a POST request to "/api/admin/payments/{paymentId}/confirm" with:
      """
      {"method": "CASH_AT_FACILITY", "note": "I paid"}
      """
    Then the response status should be 403
    And the error code should be "FORBIDDEN"

  Scenario: A paid booking that staff cancel can be refunded
    Given the administrator has recorded a cash payment for that booking
    And I am logged in as "the administrator"
    And I send a POST request to "/api/admin/bookings/{bookingId}/cancel" with:
      """
      {"reason": "Pitch flooded"}
      """
    When I send a POST request to "/api/admin/payments/{paymentId}/refund" with:
      """
      {"reason": "Cash returned"}
      """
    Then the response status should be 200
    And the response field "status" should be "REFUNDED"

  Scenario: A payment of an active booking cannot be refunded
    Given the administrator has recorded a cash payment for that booking
    And I am logged in as "the administrator"
    When I send a POST request to "/api/admin/payments/{paymentId}/refund"
    Then the response status should be 422
    And the error code should be "BOOKING_STILL_ACTIVE"
```

| Field | Value |
|---|---|
| **Cucumber executions** | • A staff member records a cash payment: 1 pass, 0 fail, 0 skipped<br>• A payment cannot be confirmed twice: 1 pass, 0 fail, 0 skipped<br>• The customer reports a bank transfer for verification: 1 pass, 0 fail, 0 skipped<br>• A customer cannot mark a payment as paid: 1 pass, 0 fail, 0 skipped<br>• A paid booking that staff cancel can be refunded: 1 pass, 0 fail, 0 skipped<br>• A payment of an active booking cannot be refunded: 1 pass, 0 fail, 0 skipped |

**Table 19-1: Equivalent Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| EP-19-01 | Valid class: new booking | Create booking | Pass — HTTP 201 - reference=FP-261112-JTSPH, status=PENDING, totalPrice=28.75; response checks passed | HTTP 201 - payment UNPAID, method CASH_AT_FACILITY |
| EP-19-02 | Valid class: staff with CONFIRM_PAYMENTS confirms cash | staff@fpms.local confirms | Pass — HTTP 200 - status=PAID; response checks passed | HTTP 200 - status PAID, confirmedBy Rami Khalil |
| EP-19-03 | Invalid class: payment already confirmed | confirm the same payment twice | Pass — HTTP 409 - ALREADY_PAID: This payment has already been confirmed | HTTP 409 - ALREADY_PAID |
| EP-19-04 | Valid class: customer reports a bank transfer | note=TRX-778812 | Pass — HTTP 200 - status=PENDING_VERIFICATION; response checks passed | HTTP 200 - status PENDING_VERIFICATION, method MANUAL_TRANSFER |
| EP-19-05 | Invalid class: customer tries to mark a payment as paid | customer calls admin confirm | Pass — HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN |
| EP-19-06 | Invalid class: booking cancelled | confirm payment of a cancelled booking | Pass — HTTP 422 - BOOKING_NOT_PAYABLE: Payments cannot be confirmed for cancelled or rejected bookings | HTTP 422 - BOOKING_NOT_PAYABLE |
| EP-19-07 | Valid class: refund a paid payment of a cancelled booking | paid, then cancelled by staff, refund | Pass — HTTP 200 - status=REFUNDED; response checks passed | HTTP 200 - status REFUNDED |
| EP-19-08 | Invalid class: refund while booking still active | paid, booking PENDING | Pass — HTTP 422 - BOOKING_STILL_ACTIVE: Refunds are only recorded for cancelled or rejected bookings | HTTP 422 - BOOKING_STILL_ACTIVE |
| EP-19-09 | Invalid class: refund an unpaid payment | UNPAID payment | Pass — HTTP 409 - PAYMENT_NOT_PAID: Only paid payments can be refunded | HTTP 409 - PAYMENT_NOT_PAID |
| EP-19-10 | Valid class: list payments awaiting verification | status=PENDING_VERIFICATION | Pass — HTTP 200 - 1 item(s); response checks passed | HTTP 200 - 1 payment |
| EP-19-11 | Invalid class: transfer already reported | report the same booking twice | Pass — HTTP 409 - PAYMENT_NOT_UNPAID: Only unpaid bookings can be reported as paid | HTTP 409 - PAYMENT_NOT_UNPAID |

**Table 19-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| BVA-19-01 | Transfer note length = 3 (min 4 - 1) | note=TRX | Pass — HTTP 400 - VALIDATION_FAILED: Please provide the transfer reference (at least 4 characters) [fields: note] | HTTP 400 - VALIDATION_FAILED (note) |
| BVA-19-02 | Transfer note length = 4 (min) | note=TRX1 | Pass — HTTP 200 - status=PENDING_VERIFICATION | HTTP 200 - PENDING_VERIFICATION |
| BVA-19-03 | Transfer note length = 300 (max) | note=300 chars | Pass — HTTP 200 - status=PENDING_VERIFICATION | HTTP 200 - PENDING_VERIFICATION |
| BVA-19-04 | Transfer note length = 301 (max + 1) | note=301 chars | Pass — HTTP 400 - VALIDATION_FAILED: Note must not exceed 300 characters [fields: note] | HTTP 400 - VALIDATION_FAILED (note) |

**Table 19-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-19-01 | confirm: PAID, method, paidAt, confirmedBy, note, notification, audit<br>Method: PaymentService.confirm<br>Test: Fr19PaymentsWhiteBoxTest.sc01_confirmCash | UNPAID cash payment, method CASH_AT_FACILITY, note ' Paid at desk ' | returns PAID CASH_AT_FACILITY 2026-11-09T08:00 User 1 Paid at desk | returns PAID CASH_AT_FACILITY 2026-11-09T08:00 User 1 Paid at desk | Pass |
| SC-19-02 | submitManualPayment: PENDING_VERIFICATION + MANUAL_TRANSFER + note<br>Method: PaymentService.submitManualPayment<br>Test: Fr19PaymentsWhiteBoxTest.sc02_submitTransfer | own booking, note ' TRX-12345 ' | returns PENDING_VERIFICATION MANUAL_TRANSFER TRX-12345 | returns PENDING_VERIFICATION MANUAL_TRANSFER TRX-12345 | Pass |
| SC-19-03 | refund: REFUNDED status, note and notification<br>Method: PaymentService.refund<br>Test: Fr19PaymentsWhiteBoxTest.sc03_refund | PAID payment of a cancelled booking | returns REFUNDED Weather refund | returns REFUNDED Weather refund | Pass |
| SC-19-04 | list: repository query mapped to DTOs<br>Method: PaymentService.list<br>Test: Fr19PaymentsWhiteBoxTest.sc04_listPayments | status UNPAID | returns 1 item(s) | returns 1 item(s) | Pass |

**Table 19-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-19-01 | confirm: status == PAID -&gt; TRUE<br>Method: PaymentService.confirm<br>Test: Fr19PaymentsWhiteBoxTest.bc01_alreadyPaid | PAID payment | throws 409 ALREADY_PAID | throws 409 ALREADY_PAID | Pass |
| BC-19-02 | confirm: status == REFUNDED -&gt; TRUE<br>Method: PaymentService.confirm<br>Test: Fr19PaymentsWhiteBoxTest.bc02_refundedCannotBeConfirmed | REFUNDED payment | throws 409 PAYMENT_REFUNDED | throws 409 PAYMENT_REFUNDED | Pass |
| BC-19-03 | confirm: booking CANCELLED -&gt; TRUE<br>Method: PaymentService.confirm<br>Test: Fr19PaymentsWhiteBoxTest.bc03_cancelledBookingNotPayable | cancelled booking | throws 422 BOOKING_NOT_PAYABLE | throws 422 BOOKING_NOT_PAYABLE | Pass |
| BC-19-04 | confirm: booking REJECTED -&gt; TRUE<br>Method: PaymentService.confirm<br>Test: Fr19PaymentsWhiteBoxTest.bc04_rejectedBookingNotPayable | rejected booking | throws 422 BOOKING_NOT_PAYABLE | throws 422 BOOKING_NOT_PAYABLE | Pass |
| BC-19-05 | confirm: method == null keeps method; note blank keeps note<br>Method: PaymentService.confirm<br>Test: Fr19PaymentsWhiteBoxTest.bc05_methodNullNoteBlank | PENDING_VERIFICATION transfer, method null, note '  ' | returns PAID MANUAL_TRANSFER TRX-555 | returns PAID MANUAL_TRANSFER TRX-555 | Pass |
| BC-19-06 | validateNote: note &gt; 300 -&gt; TRUE<br>Method: PaymentService.validateNote<br>Test: Fr19PaymentsWhiteBoxTest.bc06_noteTooLong | note 301 chars | throws 400 VALIDATION_FAILED [note] | throws 400 VALIDATION_FAILED [note] | Pass |
| BC-19-07 | find: payment not found<br>Method: PaymentService.find<br>Test: Fr19PaymentsWhiteBoxTest.bc07_paymentNotFound | payment 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-19-08 | confirm: staff user not found<br>Method: PaymentService.confirm<br>Test: Fr19PaymentsWhiteBoxTest.bc08_staffAccountMissing | actor id 2 not in repository | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-19-09 | confirm: require(CONFIRM_PAYMENTS) fails for a customer<br>Method: PaymentService.confirm<br>Test: Fr19PaymentsWhiteBoxTest.bc09_customerCannotConfirm | CUSTOMER principal | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |
| BC-19-10 | submitManualPayment: note == null -&gt; TRUE<br>Method: PaymentService.submitManualPayment<br>Test: Fr19PaymentsWhiteBoxTest.bc10_submitNoteMissing | note null | throws 400 VALIDATION_FAILED [note] | throws 400 VALIDATION_FAILED [note] | Pass |
| BC-19-11 | submitManualPayment: trimmed note &lt; 4 -&gt; TRUE<br>Method: PaymentService.submitManualPayment<br>Test: Fr19PaymentsWhiteBoxTest.bc11_submitNoteTooShort | note ' abc ' | throws 400 VALIDATION_FAILED [note] | throws 400 VALIDATION_FAILED [note] | Pass |
| BC-19-12 | submitManualPayment: owner filter -&gt; empty -&gt; NOT_FOUND<br>Method: PaymentService.submitManualPayment<br>Test: Fr19PaymentsWhiteBoxTest.bc12_submitOtherCustomersBooking | booking of customer 5 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-19-13 | submitManualPayment: reference == null -&gt; '' -&gt; NOT_FOUND<br>Method: PaymentService.submitManualPayment<br>Test: Fr19PaymentsWhiteBoxTest.bc13_submitNullReference | reference null | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-19-14 | submitManualPayment: payment == null -&gt; TRUE<br>Method: PaymentService.submitManualPayment<br>Test: Fr19PaymentsWhiteBoxTest.bc14_submitWithoutPayment | booking without payment record | throws 409 PAYMENT_NOT_UNPAID | throws 409 PAYMENT_NOT_UNPAID | Pass |
| BC-19-15 | submitManualPayment: status != UNPAID -&gt; TRUE<br>Method: PaymentService.submitManualPayment<br>Test: Fr19PaymentsWhiteBoxTest.bc15_submitAlreadyPending | PENDING_VERIFICATION payment | throws 409 PAYMENT_NOT_UNPAID | throws 409 PAYMENT_NOT_UNPAID | Pass |
| BC-19-16 | submitManualPayment: booking not open -&gt; TRUE<br>Method: PaymentService.submitManualPayment<br>Test: Fr19PaymentsWhiteBoxTest.bc16_submitClosedBooking | COMPLETED booking | throws 422 BOOKING_NOT_PAYABLE | throws 422 BOOKING_NOT_PAYABLE | Pass |
| BC-19-17 | submitManualPayment: reference trimmed and upper-cased<br>Method: PaymentService.submitManualPayment<br>Test: Fr19PaymentsWhiteBoxTest.bc17_submitLowercaseReference | ' fp-261110-t0001 ' | returns PENDING_VERIFICATION | returns PENDING_VERIFICATION | Pass |
| BC-19-18 | refund: status != PAID -&gt; TRUE<br>Method: PaymentService.refund<br>Test: Fr19PaymentsWhiteBoxTest.bc18_refundUnpaid | UNPAID payment | throws 409 PAYMENT_NOT_PAID | throws 409 PAYMENT_NOT_PAID | Pass |
| BC-19-19 | refund: booking neither CANCELLED nor REJECTED -&gt; TRUE<br>Method: PaymentService.refund<br>Test: Fr19PaymentsWhiteBoxTest.bc19_refundActiveBooking | PAID, booking CONFIRMED | throws 422 BOOKING_STILL_ACTIVE | throws 422 BOOKING_STILL_ACTIVE | Pass |
| BC-19-20 | refund: REJECTED booking allowed; note blank -&gt; default text<br>Method: PaymentService.refund<br>Test: Fr19PaymentsWhiteBoxTest.bc20_refundRejectedDefaultNote | PAID, booking REJECTED, note null | returns REFUNDED Refunded at facility | returns REFUNDED Refunded at facility | Pass |

## Requirement #20: Full Description in BDD Format

### FR-20: Reports

| Field | Value |
|---|---|
| **Actor(s)** | Administrator, Employee (VIEW_REPORTS) |
| **Description** | Management reports for a chosen period: totals (bookings, effective bookings, completed, cancelled, rejected, cancellation rate, revenue from paid payments, booked hours, new and active customers), a daily, weekly or monthly trend, top pitches, utilisation per pitch (booked hours versus available hours) and customer activity, plus a CSV export of the bookings. |
| **Preconditions** | • The staff member is signed in with VIEW_REPORTS. |
| **Expected rules** | • Both dates required; the end cannot precede the start; the period may contain at most 366 calendar days inclusive. It filters on booking start date.<br>• Revenue counts only PAID payments; refunded payments count as 0.<br>• CSV values are escaped and protected against spreadsheet formula injection. |
| **Implementation mapping** | AdminController.report/exportCsv; ReportService.generate/build/validateRange/exportCsv |
| **Automated test mapping** | CucumberSuite → FR-20-reports.feature; Fr20ReportsBlackBoxTest; Fr20ReportsWhiteBoxTest |

#### Gherkin — FR-20-reports.feature

```gherkin
@FR-20
Feature: FR-20 Reports
  As the facility manager
  I want booking, revenue, utilisation and customer activity reports for a chosen period
  So that I can measure how the facility performs

  Background:
    Given the facility has been reset with its demo data
    And "customer Ahmad" has a COMPLETED booking at "Falcon Arena" starting "2026-11-02T18:00" for 60 minutes with payment PAID
    And "customer Lina" has a COMPLETED booking at "Royal Stadium" starting "2026-11-03T18:00" for 120 minutes with payment PAID
    And "customer Ahmad" has a CANCELLED booking at "Falcon Arena" starting "2026-11-04T18:00" for 60 minutes with payment UNPAID
    And "customer Lina" has a CONFIRMED booking at "Eagle Park" starting "2026-11-05T18:00" for 60 minutes with payment UNPAID

  Scenario: The manager views a daily report for one week
    Given I am logged in as "the administrator"
    When I send a GET request to "/api/admin/reports?from=2026-11-01&to=2026-11-07&granularity=DAILY"
    Then the response status should be 200
    And the response field "totals.totalBookings" should be "4"
    And the response field "totals.cancelled" should be "1"
    And the response field "totals.revenue" should be "100.00"
    And the response field "trend" should contain 7 items
    And the response field "utilization" should contain 6 items

  Scenario: The report can be grouped by month
    Given I am logged in as "the administrator"
    When I send a GET request to "/api/admin/reports?from=2026-10-01&to=2026-11-30&granularity=MONTHLY"
    Then the response status should be 200
    And the response field "trend" should contain 2 items
    And the response field "trend.1.period" should be "2026-11"

  Scenario: A period whose end is before its start is rejected
    Given I am logged in as "the administrator"
    When I send a GET request to "/api/admin/reports?from=2026-11-07&to=2026-11-01"
    Then the response status should be 400
    And the field errors should include "to"

  Scenario: A period longer than 366 days is rejected
    Given I am logged in as "the administrator"
    When I send a GET request to "/api/admin/reports?from=2026-01-01&to=2027-01-02&granularity=MONTHLY"
    Then the response status should be 400
    And the error code should be "VALIDATION_FAILED"

  Scenario: An employee without the view-reports permission cannot see reports
    Given I am logged in as "employee Rami"
    When I send a GET request to "/api/admin/reports?from=2026-11-01&to=2026-11-07"
    Then the response status should be 403
    And the error code should be "FORBIDDEN"
```

| Field | Value |
|---|---|
| **Cucumber executions** | • The manager views a daily report for one week: 1 pass, 0 fail, 0 skipped<br>• The report can be grouped by month: 1 pass, 0 fail, 0 skipped<br>• A period whose end is before its start is rejected: 1 pass, 0 fail, 0 skipped<br>• A period longer than 366 days is rejected: 1 pass, 0 fail, 0 skipped<br>• An employee without the view-reports permission cannot see reports: 1 pass, 0 fail, 0 skipped |

**Table 20-1: Equivalent Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| EP-20-01 | Valid class: daily report for a week with data | from=2026-11-01, to=2026-11-07, DAILY | Pass — HTTP 200; response checks passed | HTTP 200 - 4 bookings, 1 cancelled, revenue 100.00, 7 daily rows |
| EP-20-02 | Valid class: weekly grouping | from=2026-11-01, to=2026-11-14, WEEKLY | Pass — HTTP 200; response checks passed | HTTP 200 - 3 weekly rows starting 'Week of' |
| EP-20-03 | Valid class: monthly grouping | from=2026-10-01, to=2026-11-30, MONTHLY | Pass — HTTP 200; response checks passed | HTTP 200 - 2 rows (2026-10, 2026-11) |
| EP-20-04 | Invalid class: end date before start date | from=2026-11-07, to=2026-11-01 | Pass — HTTP 400 - VALIDATION_FAILED: The end date must not be before the start date [fields: to] | HTTP 400 - VALIDATION_FAILED (to) |
| EP-20-05 | Invalid class: required dates missing | no from/to | Pass — HTTP 400 - MALFORMED_REQUEST: The request is malformed or contains values in an invalid format | HTTP 400 - MALFORMED_REQUEST |
| EP-20-06 | Invalid class: employee without VIEW_REPORTS | staff@fpms.local | Pass — HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN |
| EP-20-07 | Valid class: CSV export | GET /api/admin/reports/export.csv for 2026-11-01..07 | Pass — HTTP 200 - text/csv;charset=UTF-8, 5 lines (header + 4 bookings); response checks passed | HTTP 200 - text/csv with header + 4 rows |
| EP-20-08 | Valid class: most booked pitch and utilisation | from=2026-11-01, to=2026-11-07 | Pass — HTTP 200; response checks passed | HTTP 200 - utilisation for 6 pitches; top pitch has the most occupying bookings |

**Table 20-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output |
|---|---|---|---|---|
| BVA-20-01 | Range = 366 days (max) | from=2026-01-01, to=2027-01-01 | Pass — HTTP 200 | HTTP 200 - report |
| BVA-20-02 | Range = 367 days (max + 1) | from=2026-01-01, to=2027-01-02 | Pass — HTTP 400 - VALIDATION_FAILED: The report range cannot exceed 366 days [fields: to] | HTTP 400 - VALIDATION_FAILED (to) |
| BVA-20-03 | Range = 1 day (min, from = to) | from=2026-11-02, to=2026-11-02 | Pass — HTTP 200; response checks passed | HTTP 200 - 1 booking, 1 daily row |
| BVA-20-04 | Range with 0 bookings (minimum data) | from=2026-10-01, to=2026-10-01 | Pass — HTTP 200; response checks passed | HTTP 200 - totals 0, cancellation rate 0.0 |

**Table 20-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-20-01 | build: every aggregation statement (totals, revenue, hours, customers)<br>Method: ReportService.build<br>Test: Fr20ReportsWhiteBoxTest.sc01_buildTotals | 4 bookings: completed+paid, cancelled, rejected, confirmed+unpaid | returns total=4 effective=2 completed=1 cancelled=1 rejected=1 rate=25.0 revenue=50.00 hours=2.0 new=3 active=2 | returns total=4 effective=2 completed=1 cancelled=1 rejected=1 rate=25.0 revenue=50.00 hours=2.0 new=3 active=2 | Pass |
| SC-20-02 | build: trend, top pitches, utilisation and customer tables<br>Method: ReportService.build<br>Test: Fr20ReportsWhiteBoxTest.sc02_buildTables | same 4 bookings, 105 h available per pitch | returns trend=7 top=Falcon Arena(2) util=Falcon Arena 1.9% customers=Ahmad Nasser,Lina Mansour | returns trend=7 top=Falcon Arena(2) util=Falcon Arena 1.9% customers=Ahmad Nasser,Lina Mansour | Pass |
| SC-20-03 | generate: data loaded, available hours from operating windows, build called<br>Method: ReportService.generate<br>Test: Fr20ReportsWhiteBoxTest.sc03_generate | 2026-11-02..2026-11-08, granularity null | returns DAILY JOD available=105.0 new=1 | returns DAILY JOD available=105.0 new=1 | Pass |
| SC-20-04 | exportCsv: header and one row per booking<br>Method: ReportService.exportCsv<br>Test: Fr20ReportsWhiteBoxTest.sc04_exportCsv | 2 bookings (one with payment, one without) | returns lines=3 row1=FP-261110-T0001,Falcon Arena,Ahmad Nasser,user4@example.com,2026-11-02T18:00,2026-11-02T19:00,60,COMPLETED,50.00,PAID | returns lines=3 row1=FP-261110-T0001,Falcon Arena,Ahmad Nasser,user4@example.com,2026-11-02T18:00,2026-11-02T19:00,60,COMPLETED,50.00,PAID | Pass |
| SC-20-05 | validateRange: missing date statement<br>Method: ReportService.validateRange<br>Test: Fr20ReportsWhiteBoxTest.sc05_invalidRange | from null | throws 400 VALIDATION_FAILED [from] | throws 400 VALIDATION_FAILED [from] | Pass |

**Table 20-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-20-01 | validateRange: to before from -&gt; TRUE<br>Method: ReportService.validateRange<br>Test: Fr20ReportsWhiteBoxTest.bc01_toBeforeFrom | 11-08..11-02 | throws 400 VALIDATION_FAILED [to] | throws 400 VALIDATION_FAILED [to] | Pass |
| BC-20-02 | validateRange: 366 days -&gt; FALSE, 367 days -&gt; TRUE<br>Method: ReportService.validateRange<br>Test: Fr20ReportsWhiteBoxTest.bc02_rangeLimits | 2026-01-01..2027-01-01 / ..2027-01-02 | returns valid\|throws 400 VALIDATION_FAILED [to] | returns valid\|throws 400 VALIDATION_FAILED [to] | Pass |
| BC-20-03 | periodKey: DAILY / WEEKLY / MONTHLY switch branches<br>Method: ReportService.periodKey<br>Test: Fr20ReportsWhiteBoxTest.bc03_periodKeys | Thursday 2026-11-05 | returns 2026-11-05\|Week of 2026-11-02\|2026-11 | returns 2026-11-05\|Week of 2026-11-02\|2026-11 | Pass |
| BC-20-04 | paidAmount: payment null / not PAID / PAID<br>Method: ReportService.paidAmount<br>Test: Fr20ReportsWhiteBoxTest.bc04_paidAmount | no payment, UNPAID, PAID 50.00 | returns 0\|0\|50.00 | returns 0\|0\|50.00 | Pass |
| BC-20-05 | utilizationPercent: available &lt;= 0 -&gt; 0; booked &gt; available -&gt; capped 100<br>Method: ReportService.utilizationPercent<br>Test: Fr20ReportsWhiteBoxTest.bc05_utilization | (5, 0), (12, 10), (3, 12) | returns 0.0\|100.0\|25.0 | returns 0.0\|100.0\|25.0 | Pass |
| BC-20-06 | percent: total == 0 -&gt; 0.0; otherwise rounded to 1 dp<br>Method: ReportService.percent<br>Test: Fr20ReportsWhiteBoxTest.bc06_percent | (0, 0), (1, 3) | returns 0.0\|33.3 | returns 0.0\|33.3 | Pass |
| BC-20-07 | csv: null / formula prefix / comma / quote / newline / plain<br>Method: ReportService.csv<br>Test: Fr20ReportsWhiteBoxTest.bc07_csvEscaping | null, '=SUM(A1)', 'Smith, J', 'say "hi"', 'a\\nb', 'Plain' | returns \|'=SUM(A1)\|"Smith, J"\|"say ""hi"""\|"a<br>b"\|Plain | returns \|'=SUM(A1)\|"Smith, J"\|"say ""hi"""\|"a<br>b"\|Plain | Pass |
| BC-20-08 | build: no bookings -&gt; zero totals, rate 0.0, utilisation 0.0<br>Method: ReportService.build<br>Test: Fr20ReportsWhiteBoxTest.bc08_emptyRange | no bookings | returns total=0 rate=0.0 util=0.0 customers=0 | returns total=0 rate=0.0 util=0.0 customers=0 | Pass |
| BC-20-09 | build: period key not pre-filled and pitch not in list -&gt; computeIfAbsent creates them<br>Method: ReportService.build<br>Test: Fr20ReportsWhiteBoxTest.bc09_bookingOutsideRangeAndUnknownPitch | PENDING booking on 2026-10-30 at a pitch missing from the list | returns trend=8 pitches=3 first=2026-10-30 | returns trend=8 pitches=3 first=2026-10-30 | Pass |
| BC-20-10 | build: last booking updated only when a later start is seen<br>Method: ReportService.build<br>Test: Fr20ReportsWhiteBoxTest.bc10_customerLastBooking | bookings 11-07 then 11-05 | returns 2026-11-07T09:00 | returns 2026-11-07T09:00 | Pass |
| BC-20-11 | build: more than 10 customers -&gt; list trimmed to 10<br>Method: ReportService.build<br>Test: Fr20ReportsWhiteBoxTest.bc11_customerListTrimmed | 11 customers, one booking each | returns 10 item(s) | returns 10 item(s) | Pass |
| BC-20-12 | build: MONTHLY granularity groups the week into one period<br>Method: ReportService.build<br>Test: Fr20ReportsWhiteBoxTest.bc12_monthlyTrend | 4 bookings, MONTHLY | returns 2026-11 total=4 confirmed=1 completed=1 cancelled=1 rejected=1 revenue=50.00 | returns 2026-11 total=4 confirmed=1 completed=1 cancelled=1 rejected=1 revenue=50.00 | Pass |
