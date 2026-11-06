# White-Box Test Cases (Statement and Branch Coverage)

_Generated from target/test-evidence/evidence.jsonl of the last run (2026-11-06 18:57). Do not edit by hand._

## FR-01 User Registration

**Table 1-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-01-01 | validateRegistration: every validator reaches its final 'return null' | Ahmad Nasser / new.player@example.com / +962 79-111-0009 / Secret123 x2 | returns no errors | returns no errors | Pass |
| SC-01-02 | validateRegistration: putIfError stores an error for every field and the confirmation check | name '', email 'x', phone 'abc', password 'short', confirm 'other' | returns errors [confirmPassword, email, fullName, password, phone] | returns errors [confirmPassword, email, fullName, password, phone] | Pass |
| SC-01-03 | register: null request statement throws MALFORMED_REQUEST | req = null | throws 400 MALFORMED_REQUEST | throws 400 MALFORMED_REQUEST | Pass |
| SC-01-04 | register: field errors statement throws VALIDATION_FAILED | fullName 'A', other fields valid | throws 400 VALIDATION_FAILED [fullName] | throws 400 VALIDATION_FAILED [fullName] | Pass |
| SC-01-05 | register: duplicate e-mail statement throws EMAIL_IN_USE | valid form, e-mail already registered | throws 409 EMAIL_IN_USE | throws 409 EMAIL_IN_USE | Pass |
| SC-01-06 | register: all success statements (save user + profile, notify, audit, issue token) | valid form, new e-mail | returns CUSTOMER +962791110009 token=true | returns CUSTOMER +962791110009 token=true | Pass |

_Result: 6 of 6 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr01RegistrationWhiteBoxTest._

**Table 1-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-01-01 | validateName: name == null -> TRUE | null | returns Full name is required | returns Full name is required | Pass |
| BC-01-02 | validateName: name.isBlank() -> TRUE | '   ' | returns Full name is required | returns Full name is required | Pass |
| BC-01-03 | validateName: length < 2 -> TRUE | 'A' | returns Full name must be between 2 and 100 characters | returns Full name must be between 2 and 100 characters | Pass |
| BC-01-04 | validateName: length > 100 -> TRUE | 'a' x 101 | returns Full name must be between 2 and 100 characters | returns Full name must be between 2 and 100 characters | Pass |
| BC-01-05 | validateName: pattern match -> FALSE | 'J0hn' | returns Full name may only contain letters, spaces, apostrophes, dots and hyphens | returns Full name may only contain letters, spaces, apostrophes, dots and hyphens | Pass |
| BC-01-06 | validateEmail: null/blank -> TRUE | '' | returns Email is required | returns Email is required | Pass |
| BC-01-07 | validateEmail: length > 120 -> TRUE | 111 x 'a' + '@example.com' (123 chars) | returns Email must not exceed 120 characters | returns Email must not exceed 120 characters | Pass |
| BC-01-08 | validateEmail: pattern match -> FALSE | 'player@site' | returns Email address format is invalid | returns Email address format is invalid | Pass |
| BC-01-09 | validatePhone: null/blank -> TRUE | null | returns Phone number is required | returns Phone number is required | Pass |
| BC-01-10 | validatePhone: digits pattern -> FALSE | '07911A0009' | returns Phone number may only contain digits and an optional leading + | returns Phone number may only contain digits and an optional leading + | Pass |
| BC-01-11 | validatePhone: startsWith('+') -> TRUE and digit count within range | '+1234567' | returns null | returns null | Pass |
| BC-01-12 | validatePhone: startsWith('+') -> FALSE, digits < 7 -> TRUE | '123456' | returns Phone number must contain between 7 and 15 digits | returns Phone number must contain between 7 and 15 digits | Pass |
| BC-01-13 | validatePhone: digits > 15 -> TRUE | '1234567890123456' | returns Phone number must contain between 7 and 15 digits | returns Phone number must contain between 7 and 15 digits | Pass |
| BC-01-14 | validatePassword: null/empty -> TRUE | '' | returns Password is required | returns Password is required | Pass |
| BC-01-15 | validatePassword: length > 64 -> TRUE | 'a1' x 33 (66 chars) | returns Password must be between 8 and 64 characters | returns Password must be between 8 and 64 characters | Pass |
| BC-01-16 | validatePassword: hasDigit -> FALSE | 'Password' | returns Password must contain at least one letter and one digit | returns Password must contain at least one letter and one digit | Pass |
| BC-01-17 | validatePassword: hasLetter -> FALSE | '12345678' | returns Password must contain at least one letter and one digit | returns Password must contain at least one letter and one digit | Pass |
| BC-01-18 | validatePassword: character neither letter nor digit (both if-branches FALSE) | 'Abc-1234' | returns null | returns null | Pass |
| BC-01-19 | validateRegistration: password != null && !equals(confirm) -> TRUE | valid fields, confirm 'Secret124' | returns errors [confirmPassword] | returns errors [confirmPassword] | Pass |
| BC-01-20 | validateRegistration: password == null -> confirmation check skipped | valid fields, password null, confirm null | returns errors [password] | returns errors [password] | Pass |
| BC-01-21 | normalizePhone / normalizeEmail: value == null -> TRUE | null, null | returns null\|null | returns null\|null | Pass |
| BC-01-22 | normalizePhone / normalizeEmail: value == null -> FALSE | ' 079-111 0009 ', ' Player@Example.COM ' | returns 0791110009\|player@example.com | returns 0791110009\|player@example.com | Pass |
| BC-01-23 | register: errors.isEmpty() -> TRUE and existsByEmail -> FALSE | valid form, new e-mail | returns new.player@example.com | returns new.player@example.com | Pass |
| BC-01-24 | register: existsByEmail -> TRUE (no user saved) | valid form, existing e-mail | throws 409 EMAIL_IN_USE | throws 409 EMAIL_IN_USE | Pass |

_Result: 24 of 24 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr01RegistrationWhiteBoxTest._

## FR-02 Login and Logout

**Table 2-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-02-01 | login: missing credentials statement | req = null | throws 400 CREDENTIALS_REQUIRED | throws 400 CREDENTIALS_REQUIRED | Pass |
| SC-02-02 | login: unknown account statement | nobody@example.com / Secret123 | throws 401 UNAUTHORIZED | throws 401 UNAUTHORIZED | Pass |
| SC-02-03 | login: locked account statement | lockedUntil = now + 10 min | throws 423 ACCOUNT_LOCKED | throws 423 ACCOUNT_LOCKED | Pass |
| SC-02-04 | login: wrong password statements incl. lockout block | 5th wrong password | returns 401 UNAUTHORIZED, lockedUntil=2026-11-09T08:15, attempts=0 | returns 401 UNAUTHORIZED, lockedUntil=2026-11-09T08:15, attempts=0 | Pass |
| SC-02-05 | login: deactivated account statement | correct password, enabled = false | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |
| SC-02-06 | login: success statements (reset counters, audit, issue token) | user4@example.com / Secret123 | returns CUSTOMER attempts=0 token=true | returns CUSTOMER attempts=0 token=true | Pass |
| SC-02-07 | logout: revoke statement | jti 'abc', expires in 1 h | returns revoked=true | returns revoked=true | Pass |
| SC-02-08 | JwtAuthenticationFilter: authenticate() statements | Bearer <valid token for user 4> | returns chain continued, authenticated [ROLE_CUSTOMER] | returns chain continued, authenticated [ROLE_CUSTOMER] | Pass |

_Result: 8 of 8 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr02LoginLogoutWhiteBoxTest._

**Table 2-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-02-01 | login guard: email == null -> TRUE | null / Secret123 | throws 400 CREDENTIALS_REQUIRED | throws 400 CREDENTIALS_REQUIRED | Pass |
| BC-02-02 | login guard: email.isBlank() -> TRUE | '  ' / Secret123 | throws 400 CREDENTIALS_REQUIRED | throws 400 CREDENTIALS_REQUIRED | Pass |
| BC-02-03 | login guard: password == null -> TRUE | user4@example.com / null | throws 400 CREDENTIALS_REQUIRED | throws 400 CREDENTIALS_REQUIRED | Pass |
| BC-02-04 | login guard: password.isEmpty() -> TRUE | user4@example.com / '' | throws 400 CREDENTIALS_REQUIRED | throws 400 CREDENTIALS_REQUIRED | Pass |
| BC-02-05 | login: isLocked(now) -> FALSE (lock already expired) | lockedUntil = now - 1 min | returns lockedUntil=null | returns lockedUntil=null | Pass |
| BC-02-06 | login: attempts >= max -> FALSE (4th failure) | 4th wrong password | returns 401 UNAUTHORIZED, lockedUntil=null, attempts=4 | returns 401 UNAUTHORIZED, lockedUntil=null, attempts=4 | Pass |
| BC-02-07 | constructor: props.security() == null -> defaults (5 attempts, 15 min) | no security properties, 5th wrong password | returns lockedUntil=2026-11-09T08:15 | returns lockedUntil=2026-11-09T08:15 | Pass |
| BC-02-08 | TokenRevocationService: tokenId == null -> TRUE (ignored) | revoke(null), isRevoked(null) | returns false | returns false | Pass |
| BC-02-09 | TokenRevocationService: entry expiry before now -> removed | jti 'old' expired 1 s ago | returns false | returns false | Pass |
| BC-02-10 | JwtService: secret < 32 bytes -> ephemeral key; expirationMinutes <= 0 -> 480 min | secret 'short', expiration 0 | returns 28800 s, token parses=true | returns 28800 s, token parses=true | Pass |
| BC-02-11 | JwtService: props.jwt() == null -> ephemeral key and 480 min | jwt properties absent | returns 28800 | returns 28800 | Pass |
| BC-02-12 | JwtService.parse: JwtException caught -> empty | 'not-a-jwt' | returns empty | returns empty | Pass |
| BC-02-13 | JwtService.parse: valid signature -> claims | token for user 4 | returns 4 CUSTOMER | returns 4 CUSTOMER | Pass |
| BC-02-14 | filter: header == null -> TRUE | no Authorization header | returns chain continued, anonymous | returns chain continued, anonymous | Pass |
| BC-02-15 | filter: startsWith('Bearer ') -> FALSE | 'Basic dXNlcjpwYXNz' | returns chain continued, anonymous | returns chain continued, anonymous | Pass |
| BC-02-16 | filter: isRevoked(jti) -> TRUE (logged-out token) | Bearer <revoked token> | returns chain continued, anonymous | returns chain continued, anonymous | Pass |
| BC-02-17 | filter: subject not numeric -> NumberFormatException caught | token with subject 'null' | returns chain continued, anonymous | returns chain continued, anonymous | Pass |
| BC-02-18 | filter: user enabled -> FALSE | valid token, account deactivated after login | returns chain continued, anonymous | returns chain continued, anonymous | Pass |
| BC-02-19 | filter: user locked -> TRUE | valid token, account locked | returns chain continued, anonymous | returns chain continued, anonymous | Pass |

_Result: 19 of 19 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr02LoginLogoutWhiteBoxTest._

## FR-03 Manage Customer Profile

**Table 3-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-03-01 | validateProfile: req == null statement | req = null | returns errors [request] | returns errors [request] | Pass |
| SC-03-02 | validateProfile: every error statement executed | name '', phone 'x', city 61 chars, position 31 chars, dob tomorrow | returns errors [city, dateOfBirth, fullName, phone, preferredPosition] | returns errors [city, dateOfBirth, fullName, phone, preferredPosition] | Pass |
| SC-03-03 | update: success statements (user + profile saved, audit, reload) | name 'Ahmad Nasser', phone '0791110001', city ' Amman ', dob 2000-01-01, position 'Midfielder' | returns Ahmad Nasser 0791110001 Amman 2000-01-01 Midfielder | returns Ahmad Nasser 0791110001 Amman 2000-01-01 Midfielder | Pass |
| SC-03-04 | update: validation-failure statement | fullName 'A' | throws 400 VALIDATION_FAILED [fullName] | throws 400 VALIDATION_FAILED [fullName] | Pass |
| SC-03-05 | get: statistics statements (total, upcoming, unread) | 3 bookings (1 upcoming confirmed), 2 unread | returns total=3 upcoming=1 unread=2 | returns total=3 upcoming=1 unread=2 | Pass |
| SC-03-06 | changePassword: success statements (new hash stored) | Secret123 -> NewSecret456 (confirmed) | returns new password active=true | returns new password active=true | Pass |

_Result: 6 of 6 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr03ProfileWhiteBoxTest._

**Table 3-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-03-01 | validateProfile: city/position/dob == null -> all optional checks skipped | city null, dob null, position null | returns no errors | returns no errors | Pass |
| BC-03-02 | validateProfile: city length > 60 -> FALSE | city 60 chars | returns no errors | returns no errors | Pass |
| BC-03-03 | validateProfile: city length > 60 -> TRUE | city 61 chars | returns errors [city] | returns errors [city] | Pass |
| BC-03-04 | validateProfile: position length > 30 -> TRUE | position 31 chars | returns errors [preferredPosition] | returns errors [preferredPosition] | Pass |
| BC-03-05 | validateProfile: dob.isAfter(today) -> TRUE | dob 2026-11-10 | returns errors [dateOfBirth] | returns errors [dateOfBirth] | Pass |
| BC-03-06 | validateProfile: age < 10 -> TRUE | dob 2016-11-10 (age 9) | returns errors [dateOfBirth] | returns errors [dateOfBirth] | Pass |
| BC-03-07 | validateProfile: age > 100 -> TRUE | dob 1925-11-09 (age 101) | returns errors [dateOfBirth] | returns errors [dateOfBirth] | Pass |
| BC-03-08 | validateProfile: dob present and all age conditions FALSE | dob 2016-11-09 (age 10) | returns no errors | returns no errors | Pass |
| BC-03-09 | update: profile not found -> orElseGet creates it; blank city -> null | no stored profile, city '  ' | returns profile saved city=null | returns profile saved city=null | Pass |
| BC-03-10 | changePassword: req == null -> TRUE | req = null | throws 400 VALIDATION_FAILED [currentPassword] | throws 400 VALIDATION_FAILED [currentPassword] | Pass |
| BC-03-11 | changePassword: currentPassword.isEmpty() -> TRUE | current '' | throws 400 VALIDATION_FAILED [currentPassword] | throws 400 VALIDATION_FAILED [currentPassword] | Pass |
| BC-03-12 | changePassword: encoder.matches -> FALSE | current 'Wrong1234' | throws 400 VALIDATION_FAILED [currentPassword] | throws 400 VALIDATION_FAILED [currentPassword] | Pass |
| BC-03-13 | changePassword: validatePassword(new) != null -> TRUE | new 'short1' | throws 400 VALIDATION_FAILED [newPassword] | throws 400 VALIDATION_FAILED [newPassword] | Pass |
| BC-03-14 | changePassword: new.equals(current) -> TRUE | new 'Secret123' | throws 400 VALIDATION_FAILED [newPassword] | throws 400 VALIDATION_FAILED [newPassword] | Pass |
| BC-03-15 | changePassword: new.equals(confirm) -> FALSE | new 'NewSecret456', confirm 'NewSecret457' | throws 400 VALIDATION_FAILED [confirmPassword] | throws 400 VALIDATION_FAILED [confirmPassword] | Pass |
| BC-03-16 | get: profile == null -> city/dob/position null | user without profile row | returns city=null dob=null position=null | returns city=null dob=null position=null | Pass |
| BC-03-17 | findUser: user not found -> NOT_FOUND | userId 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |

_Result: 17 of 17 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr03ProfileWhiteBoxTest._

## FR-04 Browse Available Pitches

**Table 4-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-04-01 | browse: default filter statements, every active pitch summarised | filter = null | returns Falcon Arena(null), Royal Stadium(null) | returns Falcon Arena(null), Royal Stadium(null) | Pass |
| SC-04-02 | browse: date given -> availability + slot count statements | date = 2026-11-10 | returns Falcon Arena(30), Royal Stadium(30) | returns Falcon Arena(30), Royal Stadium(30) | Pass |
| SC-04-03 | browse: onlyAvailable && !available -> 'continue' statement | date = 2026-11-10 (facility closed), onlyAvailable = true | returns 0 item(s) | returns 0 item(s) | Pass |
| SC-04-04 | pitchSummary: cover image, truncated description and facilities statements | 1 image, description 150 chars, facilities {PARKING} | returns /images/a.svg 140 [PARKING] | returns /images/a.svg 140 [PARKING] | Pass |

_Result: 4 of 4 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr04BrowseWhiteBoxTest._

**Table 4-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-04-01 | browse: filter == null -> TRUE (default filter) | filter = null | returns 2 item(s) | returns 2 item(s) | Pass |
| BC-04-02 | browse: matchesFilter -> FALSE ('continue') | q = 'royal' | returns Royal Stadium(null) | returns Royal Stadium(null) | Pass |
| BC-04-03 | browse: date == null -> slots null, available = TRUE | date = null, onlyAvailable = true | returns 2 item(s) | returns 2 item(s) | Pass |
| BC-04-04 | browse: date set, startTime == null, slots > 0 -> available, onlyAvailable keeps pitch | date = 2026-11-10, onlyAvailable = true | returns Falcon Arena(30), Royal Stadium(30) | returns Falcon Arena(30), Royal Stadium(30) | Pass |
| BC-04-05 | browse: available FALSE but onlyAvailable FALSE -> pitch still listed | date = 2026-11-10 (closed), onlyAvailable = false | returns Falcon Arena(0), Royal Stadium(0) | returns Falcon Arena(0), Royal Stadium(0) | Pass |
| BC-04-06 | pitchSummary: images empty -> placeholder; description <= 140; facilities empty | no images, short description, no facilities | returns /images/pitch-placeholder.svg\|Test pitch number 1 with floodlights\|[] | returns /images/pitch-placeholder.svg\|Test pitch number 1 with floodlights\|[] | Pass |
| BC-04-07 | pitchSummary: description length > 140 -> FALSE at the boundary | description 140 chars | returns 140 truncated=false | returns 140 truncated=false | Pass |

_Result: 7 of 7 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr04BrowseWhiteBoxTest._

## FR-05 Search and Filter Pitches

**Table 5-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-05-01 | validateFilter: no throw statement reached (all checks pass) | min 20, max 50, date 2026-11-10 14:00, 60 min | returns valid | returns valid | Pass |
| SC-05-02 | validateFilter: negative minimum price statement | minPrice -1 | throws 400 VALIDATION_FAILED [minPrice] | throws 400 VALIDATION_FAILED [minPrice] | Pass |
| SC-05-03 | validateFilter: negative maximum price statement | maxPrice -1 | throws 400 VALIDATION_FAILED [maxPrice] | throws 400 VALIDATION_FAILED [maxPrice] | Pass |
| SC-05-04 | validateFilter: min > max statement | min 50, max 20 | throws 400 VALIDATION_FAILED [minPrice] | throws 400 VALIDATION_FAILED [minPrice] | Pass |
| SC-05-05 | validateFilter: start time without date statement | startTime 14:00, date null | throws 400 VALIDATION_FAILED [date] | throws 400 VALIDATION_FAILED [date] | Pass |
| SC-05-06 | validateFilter: invalid duration statement | duration 0 | throws 400 VALIDATION_FAILED [duration] | throws 400 VALIDATION_FAILED [duration] | Pass |
| SC-05-07 | matchesFilter: every criterion evaluated and satisfied | q 'falcon', 5-a-side, artificial turf, 20-30 | returns true | returns true | Pass |
| SC-05-08 | browse -> isRequestedSlotFree: validateBooking succeeds, 'return true' | 2026-11-10 14:00, 60 min, slot free | returns true | returns true | Pass |
| SC-05-09 | browse -> isRequestedSlotFree: ApiException caught, 'return false' | 2026-11-10 14:00, 60 min, slot booked | returns false | returns false | Pass |

_Result: 9 of 9 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr05SearchFilterWhiteBoxTest._

**Table 5-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-05-01 | matchesFilter: q blank -> text check skipped | q '  ' | returns true | returns true | Pass |
| BC-05-02 | matchesFilter: name FALSE, location TRUE | q 'north' | returns true | returns true | Pass |
| BC-05-03 | matchesFilter: name FALSE, location FALSE, description TRUE | q 'rebound' | returns true | returns true | Pass |
| BC-05-04 | matchesFilter: !text -> TRUE (return false) | q 'stadium' | returns false | returns false | Pass |
| BC-05-05 | matchesFilter: size != filter size -> TRUE | size ELEVEN_A_SIDE | returns false | returns false | Pass |
| BC-05-06 | matchesFilter: surface != filter surface -> TRUE | surface NATURAL_GRASS | returns false | returns false | Pass |
| BC-05-07 | matchesFilter: price < minPrice -> TRUE | min 25.01 (price 25.00) | returns false | returns false | Pass |
| BC-05-08 | matchesFilter: price <= maxPrice -> FALSE | max 24.99 (price 25.00) | returns false | returns false | Pass |
| BC-05-09 | matchesFilter: price == min and price == max -> both checks pass | min 25.00, max 25.00 | returns true | returns true | Pass |
| BC-05-10 | validateFilter: min > max -> FALSE when equal | min 25, max 25 | returns valid | returns valid | Pass |
| BC-05-11 | validateFilter: duration > 480 -> TRUE | duration 481 | throws 400 VALIDATION_FAILED [duration] | throws 400 VALIDATION_FAILED [duration] | Pass |
| BC-05-12 | validateFilter: duration <= 0 FALSE and > 480 FALSE | duration 480 | returns valid | returns valid | Pass |
| BC-05-13 | browse: duration == null -> policy minimum (60 min) used for the slot check | 2026-11-10 14:30, no duration, booking at 15:00 | returns false | returns false | Pass |
| BC-05-14 | browse: requestAvailable != null -> used instead of slot count (rule violation) | 2026-11-10 22:30, 60 min (past closing) | returns false | returns false | Pass |

_Result: 14 of 14 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr05SearchFilterWhiteBoxTest._

## FR-06 View Pitch Details

**Table 6-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-06-01 | details: all statements for an active pitch (schedule, rules, policy) | pitch id 3 | returns Eagle Park 45.00 days=4 rules=1 cancelHours=24 | returns Eagle Park 45.00 days=4 rules=1 cancelHours=24 | Pass |
| SC-06-02 | details: orElseThrow NOT_FOUND statement | pitch id 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| SC-06-03 | details: inactive pitch statement throws NOT_FOUND | inactive pitch, includeInactive false | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| SC-06-04 | details: schedule mapping statements, sorted Monday first | 4 working-hours rows | returns MON 10:00-21:00, TUE 09:00-22:00, WED closed, THU closed | returns MON 10:00-21:00, TUE 09:00-22:00, WED closed, THU closed | Pass |

_Result: 4 of 4 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr06PitchDetailsWhiteBoxTest._

**Table 6-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-06-01 | details: !active && !includeInactive -> FALSE (admin view) | inactive pitch, includeInactive true | returns active=false | returns active=false | Pass |
| BC-06-02 | schedule: pitch open after facility open -> pitch time; pitch close before facility close -> pitch time | Tuesday facility 08:00-23:00, pitch 09:00-22:00 | returns TUE 09:00-22:00 | returns TUE 09:00-22:00 | Pass |
| BC-06-03 | schedule: facility open later / closes earlier -> facility times | Monday facility 10:00-21:00, pitch 09:00-22:00 | returns MON 10:00-21:00 | returns MON 10:00-21:00 | Pass |
| BC-06-04 | schedule: w.isOpen() -> FALSE | Wednesday closed | returns WED closed | returns WED closed | Pass |
| BC-06-05 | schedule: close.isAfter(open) -> FALSE (windows do not overlap) | Thursday facility 22:00-23:30, pitch closes 22:00 | returns THU closed | returns THU closed | Pass |
| BC-06-06 | rulesForPitch: pitch null TRUE / same pitch TRUE / other pitch FALSE; validTo null / today kept, yesterday dropped | 5 active rules | returns Weekend (All pitches), Eagle promo (Eagle Park), Last day (All pitches) | returns Weekend (All pitches), Eagle promo (Eagle Park), Last day (All pitches) | Pass |

_Result: 6 of 6 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr06PitchDetailsWhiteBoxTest._

## FR-07 View Available Time Slots

**Table 7-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-07-01 | availability: closed-day statements (open=false, message) | Monday 2026-11-09, facility closed | returns open=false slots=0 The facility is closed on this day | returns open=false slots=0 The facility is closed on this day | Pass |
| SC-07-02 | availability: slot loop statements for every status | today 08:00-11:00, now 08:00, booking 09:00-10:00, maintenance 10:00-10:30 | returns PAST,AVAILABLE,BOOKED,BOOKED,BLOCKED,AVAILABLE | returns PAST,AVAILABLE,BOOKED,BOOKED,BLOCKED,AVAILABLE | Pass |
| SC-07-03 | PitchService.availability: date == null statement | pitch 1, date null | throws 400 VALIDATION_FAILED [date] | throws 400 VALIDATION_FAILED [date] | Pass |
| SC-07-04 | PitchService.availability: inactive pitch filtered -> NOT_FOUND | inactive pitch 1 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| SC-07-05 | PitchService.availability: delegates to AvailabilityService | pitch 1, 2026-11-10 | returns 6 item(s) | returns 6 item(s) | Pass |

_Result: 5 of 5 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr07ViewSlotsWhiteBoxTest._

**Table 7-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-07-01 | operatingWindow: working-hours row missing -> empty | no row for Monday | returns no window | returns no window | Pass |
| BC-07-02 | operatingWindow: close.isAfter(open) -> FALSE | facility 12:00-20:00, pitch 08:00-11:00 | returns no window | returns no window | Pass |
| BC-07-03 | operatingWindow: max/min choose facility times | facility 09:00-10:00, pitch 08:00-11:00 | returns 09:00-10:00 | returns 09:00-10:00 | Pass |
| BC-07-04 | operatingWindow: max/min choose pitch times | facility 08:00-23:00, pitch 08:00-11:00 | returns 08:00-11:00 | returns 08:00-11:00 | Pass |
| BC-07-05 | availability: beyondHorizon -> TRUE (all slots PAST with horizon reason) | date today + 31 days | returns 6 x PAST: Beyond the booking horizon | returns 6 x PAST: Beyond the booking horizon | Pass |
| BC-07-06 | availability: s.isBefore(earliest) -> TRUE, beyondHorizon FALSE | today 08:00 slot (lead 30 min) | returns PAST No longer bookable | returns PAST No longer bookable | Pass |
| BC-07-07 | availability: block != null -> BLOCKED with type and reason | maintenance 10:00-11:00 | returns BLOCKED MAINTENANCE: Turf repair | returns BLOCKED MAINTENANCE: Turf repair | Pass |
| BC-07-08 | availability: anyMatch(AVAILABLE) -> FALSE (fully booked message) | 2026-11-10 fully booked 08:00-11:00 | returns No available slots on this day | returns No available slots on this day | Pass |
| BC-07-09 | availability: anyMatch(AVAILABLE) -> TRUE (message null), slot rate from pricing | 2026-11-10 free day | returns message=null rate=25.00 | returns message=null rate=25.00 | Pass |
| BC-07-10 | overlaps: touching intervals -> FALSE, intersecting -> TRUE | [09:00,10:00) vs [10:00,11:00) and [09:30,10:30) | returns false\|true | returns false\|true | Pass |

_Result: 10 of 10 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr07ViewSlotsWhiteBoxTest._

## FR-08 Create a Reservation

**Table 8-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-08-01 | create: every success statement (booking, payment, notification, audit) | Falcon 2026-11-10 14:00, 60 min, notes 'Bring bibs' | returns PENDING 25.00 UNPAID CASH_AT_FACILITY ref=true notes=Bring bibs notified=BOOKING_CREATED | returns PENDING 25.00 UNPAID CASH_AT_FACILITY ref=true notes=Bring bibs notified=BOOKING_CREATED | Pass |
| SC-08-02 | requireBookingInputs: every 'errors.put' statement | pitchId/date/startTime/duration all null | throws 400 VALIDATION_FAILED [date, durationMinutes, pitchId, startTime] | throws 400 VALIDATION_FAILED [date, durationMinutes, pitchId, startTime] | Pass |
| SC-08-03 | create: notes > 500 statement | notes 501 chars | throws 400 VALIDATION_FAILED [notes] | throws 400 VALIDATION_FAILED [notes] | Pass |
| SC-08-04 | create: customer not found statement | customerId 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| SC-08-05 | create: pitch not found statement | pitchId 42 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| SC-08-06 | create: validateBooking throws before any save | duration 30 (< 60) | throws 400 INVALID_DURATION | throws 400 INVALID_DURATION | Pass |

_Result: 6 of 6 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr08CreateReservationWhiteBoxTest._

**Table 8-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-08-01 | create: req == null -> TRUE for every input | req = null | throws 400 VALIDATION_FAILED [date, durationMinutes, pitchId, startTime] | throws 400 VALIDATION_FAILED [date, durationMinutes, pitchId, startTime] | Pass |
| BC-08-02 | create: notes non-null but empty after trim -> stored as null | notes '   ' | returns notes=null | returns notes=null | Pass |
| BC-08-03 | create: customer.isEnabled() -> FALSE | deactivated customer | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |
| BC-08-04 | create: role != CUSTOMER -> TRUE | employee account | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |
| BC-08-05 | create: policy.autoConfirm() -> TRUE (CONFIRMED + confirmation notice) | auto-confirm enabled | returns CONFIRMED BOOKING_CONFIRMED | returns CONFIRMED BOOKING_CONFIRMED | Pass |
| BC-08-06 | validateRules: !pitch.isActive() -> TRUE | inactive pitch | throws 422 PITCH_INACTIVE | throws 422 PITCH_INACTIVE | Pass |
| BC-08-07 | validateRules: duration > max (180) -> TRUE | 210 min | throws 400 INVALID_DURATION | throws 400 INVALID_DURATION | Pass |
| BC-08-08 | validateRules: duration % 30 != 0 -> TRUE | 75 min | throws 400 INVALID_DURATION | throws 400 INVALID_DURATION | Pass |
| BC-08-09 | validateRules: start minute % 30 != 0 -> TRUE | 14:15 | throws 400 INVALID_START_TIME | throws 400 INVALID_START_TIME | Pass |
| BC-08-10 | validateRules: start second != 0 -> TRUE | 14:00:30 | throws 400 INVALID_START_TIME | throws 400 INVALID_START_TIME | Pass |
| BC-08-11 | validateRules: start nano != 0 -> TRUE | 14:00:00.000000001 | throws 400 INVALID_START_TIME | throws 400 INVALID_START_TIME | Pass |
| BC-08-12 | validateRules: start before now + 30 min -> TRUE | today 08:00 (now 08:00) | throws 422 BOOKING_IN_PAST | throws 422 BOOKING_IN_PAST | Pass |
| BC-08-13 | validateRules: start == now + 30 min -> FALSE (allowed) | today 08:30 | returns valid | returns valid | Pass |
| BC-08-14 | validateRules: date after today + 30 days -> TRUE | 2026-12-10 | throws 422 BEYOND_HORIZON | throws 422 BEYOND_HORIZON | Pass |
| BC-08-15 | validateRules: operatingWindow empty -> FACILITY_CLOSED | Tuesday closed | throws 422 FACILITY_CLOSED | throws 422 FACILITY_CLOSED | Pass |
| BC-08-16 | validateRules: start before window open -> TRUE | pitch opens 10:00, start 09:30 | throws 422 OUTSIDE_OPERATING_HOURS | throws 422 OUTSIDE_OPERATING_HOURS | Pass |
| BC-08-17 | validateRules: end after window close -> TRUE | 22:30 + 60 min (close 23:00) | throws 422 OUTSIDE_OPERATING_HOURS | throws 422 OUTSIDE_OPERATING_HOURS | Pass |
| BC-08-18 | validateRules: end date != start date -> TRUE | 22:30 + 120 min (ends 00:30) | throws 422 OUTSIDE_OPERATING_HOURS | throws 422 OUTSIDE_OPERATING_HOURS | Pass |
| BC-08-19 | validateRules: end == close -> all window conditions FALSE | 22:00 + 60 min | returns valid | returns valid | Pass |
| BC-08-20 | generateReference: existsByReference TRUE then FALSE -> second candidate returned | first candidate already used | returns true | returns true | Pass |
| BC-08-21 | generateReference: 10 collisions -> loop exits and throws | every candidate used | throws IllegalStateException | throws IllegalStateException | Pass |
| BC-08-22 | create: booking entity end time and duration derived from request | 14:00, 90 min | returns 2026-11-10T15:30 90 | returns 2026-11-10T15:30 90 | Pass |

_Result: 22 of 22 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr08CreateReservationWhiteBoxTest._

## FR-09 Calculate Booking Price

**Table 9-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-09-01 | calculate: segment loop without applicable rules | Tuesday 14:00, 60 min, rules: weekend, peak | returns 25.00 [] | returns 25.00 [] | Pass |
| SC-09-02 | calculate: rule percentages summed and rule names collected | Saturday 19:00, 60 min (weekend +20%, peak +15%) | returns 33.75 [Weekend, Peak] | returns 33.75 [Weekend, Peak] | Pass |
| SC-09-03 | calculate: duration <= 0 statement | 0 min | throws 400 INVALID_DURATION | throws 400 INVALID_DURATION | Pass |
| SC-09-04 | BookingService.quote: all statements, slot free | pitch 1, Tuesday 21:30, 60 min | returns 26.88 base=25.00 adj=1.88 available=true JOD | returns 26.88 base=25.00 adj=1.88 available=true JOD | Pass |
| SC-09-05 | BookingService.quote: conflict caught, available=false with message | Tuesday 14:00, 60 min, slot booked | returns available=false 25.00 | returns available=false 25.00 | Pass |
| SC-09-06 | createRule/apply: rule saved with normalised values | ' Promo ', PROMOTION, -10.005 % | returns Promo -10.01 active=true All pitches | returns Promo -10.01 active=true All pitches | Pass |
| SC-09-07 | updateRule + deleteRule statements | rule 7 -> 'Promo' -10 %, inactive; then delete | returns Promo active=false deleted | returns Promo active=false deleted | Pass |
| SC-09-08 | listRules: mapping statement | 2 stored rules | returns 2 item(s) | returns 2 item(s) | Pass |

_Result: 8 of 8 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr09CalculatePriceWhiteBoxTest._

**Table 9-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-09-01 | ruleApplies: !active -> TRUE | inactive weekend rule, Saturday | returns false | returns false | Pass |
| BC-09-02 | ruleApplies: rule pitch != booking pitch -> TRUE | rule for pitch 2, booking pitch 1 | returns false | returns false | Pass |
| BC-09-03 | ruleApplies: rule pitch == booking pitch -> FALSE (continue) | rule for pitch 1, Saturday | returns true | returns true | Pass |
| BC-09-04 | ruleApplies: days non-empty and day not contained -> TRUE | weekend rule, Tuesday | returns false | returns false | Pass |
| BC-09-05 | ruleApplies: date before validFrom -> TRUE | validFrom 2026-11-15, Saturday 11-14 | returns false | returns false | Pass |
| BC-09-06 | ruleApplies: date after validTo -> TRUE | validTo 2026-11-13, Saturday 11-14 | returns false | returns false | Pass |
| BC-09-07 | ruleApplies: validFrom/validTo set and date inside (both FALSE) | validity 11-14..11-14 | returns true | returns true | Pass |
| BC-09-08 | ruleApplies: time before window start | peak 18-22, 17:30 | returns false | returns false | Pass |
| BC-09-09 | ruleApplies: time == window end (exclusive) | peak 18-22, 22:00 | returns false | returns false | Pass |
| BC-09-10 | ruleApplies: time == window start (inclusive) | peak 18-22, 18:00 | returns true | returns true | Pass |
| BC-09-11 | ruleApplies: start set but end null -> window ignored | start 18:00, end null, 09:00 | returns true | returns true | Pass |
| BC-09-12 | calculate: factor < 0 -> clamped to 0 | rule -150 % | returns 0.00 [Free] | returns 0.00 [Free] | Pass |
| BC-09-13 | calculate: last segment shorter than 30 min (min(30, remaining)) | 45 min at 25.00/h | returns 18.75 [] | returns 18.75 [] | Pass |
| BC-09-14 | calculate: rule applies to some segments only | Tuesday 17:30, 60 min, peak from 18:00 | returns 26.88 [Peak] | returns 26.88 [Peak] | Pass |
| BC-09-15 | validateRule: req == null -> TRUE | null | returns errors [request] | returns errors [request] | Pass |
| BC-09-16 | validateRule: name too short, type null, percent null | name 'ab', type null, percent null | returns errors [name, percentChange, type] | returns errors [name, percentChange, type] | Pass |
| BC-09-17 | validateRule: percent < -90 -> TRUE | -91 | returns errors [percentChange] | returns errors [percentChange] | Pass |
| BC-09-18 | validateRule: percent > 200 -> TRUE | 201 | returns errors [percentChange] | returns errors [percentChange] | Pass |
| BC-09-19 | validateRule: percent == -90 / 200 -> both range checks FALSE | -90 and 200 | returns no errors\|no errors | returns no errors\|no errors | Pass |
| BC-09-20 | validateRule: (start == null) != (end == null) -> TRUE | start 18:00, end null | returns errors [startTime] | returns errors [startTime] | Pass |
| BC-09-21 | validateRule: end not after start -> TRUE | 18:00-18:00 | returns errors [endTime] | returns errors [endTime] | Pass |
| BC-09-22 | validateRule: validTo before validFrom -> TRUE | from 2026-12-01 to 2026-11-30 | returns errors [validTo] | returns errors [validTo] | Pass |
| BC-09-23 | validateRule: PEAK_HOUR && start == null -> TRUE | PEAK_HOUR, no times | returns errors [startTime] | returns errors [startTime] | Pass |
| BC-09-24 | validateRule: WEEKEND && days empty -> TRUE | WEEKEND, days {} | returns errors [days] | returns errors [days] | Pass |
| BC-09-25 | validateRule: every optional field valid (all decisions FALSE) | PEAK_HOUR 18-22, Fri+Sat, 2026-11-01..2026-12-31, +15 % | returns no errors | returns no errors | Pass |
| BC-09-26 | apply: pitchId != null and pitch missing -> NOT_FOUND | pitchId 42 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-09-27 | apply: errors not empty -> VALIDATION_FAILED | percent 500 | throws 400 VALIDATION_FAILED [percentChange] | throws 400 VALIDATION_FAILED [percentChange] | Pass |
| BC-09-28 | updateRule / deleteRule: rule not found | rule 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-09-29 | hourlyRateAt: 60-minute price starting at the slot | Friday 19:00 with weekend+peak | returns 33.75 | returns 33.75 | Pass |

_Result: 29 of 29 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr09CalculatePriceWhiteBoxTest._

## FR-10 Prevent Overlapping Reservations

**Table 10-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-10-01 | checkConflicts: both queries empty, method completes | 18:00-19:00, nothing stored | returns no conflict | returns no conflict | Pass |
| SC-10-02 | checkConflicts: clash statement throws SLOT_UNAVAILABLE | 18:00-19:00 vs confirmed 18:00-19:00 | throws 409 SLOT_UNAVAILABLE | throws 409 SLOT_UNAVAILABLE | Pass |
| SC-10-03 | checkConflicts: block statement throws SLOT_BLOCKED | 18:00-19:00 inside maintenance 17:00-19:00 | throws 409 SLOT_BLOCKED | throws 409 SLOT_BLOCKED | Pass |
| SC-10-04 | create: pitch row locked, overlap detected, nothing saved | customer 4 books 18:30-19:30 over 18:00-19:00 | throws 409 SLOT_UNAVAILABLE | throws 409 SLOT_UNAVAILABLE | Pass |

_Result: 4 of 4 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr10PreventOverlapWhiteBoxTest._

**Table 10-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-10-01 | checkConflicts: excludeBookingId equals overlapping id -> no clash (reschedule in place) | exclude 11, overlapping booking 11 | returns no conflict | returns no conflict | Pass |
| BC-10-02 | checkConflicts: excludeBookingId differs -> clash | exclude 12, overlapping booking 11 | throws 409 SLOT_UNAVAILABLE | throws 409 SLOT_UNAVAILABLE | Pass |
| BC-10-03 | overlaps: aEnd.isAfter(bStart) -> FALSE (back-to-back) | [17:00,18:00) vs [18:00,19:00) | returns false | returns false | Pass |
| BC-10-04 | overlaps: aStart.isBefore(bEnd) -> FALSE | [19:00,20:00) vs [18:00,19:00) | returns false | returns false | Pass |
| BC-10-05 | overlaps: both conditions TRUE (partial overlap) | [18:30,19:30) vs [18:00,19:00) | returns true | returns true | Pass |
| BC-10-06 | overlaps: interval inside another | [18:00,18:30) vs [17:00,20:00) | returns true | returns true | Pass |
| BC-10-07 | checkConflicts: query restricted to PENDING/CONFIRMED/COMPLETED | 18:00-19:00 | returns [PENDING, CONFIRMED, COMPLETED] | returns [PENDING, CONFIRMED, COMPLETED] | Pass |
| BC-10-08 | validateBooking: rules pass and no conflicts -> completes | Falcon 18:00, 60 min | returns valid | returns valid | Pass |

_Result: 8 of 8 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr10PreventOverlapWhiteBoxTest._

## FR-11 View Booking History

**Table 11-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-11-01 | myBookings: loop adds every booking for scope ALL | scope ALL, 5 bookings | returns 1,2,3,4,5 | returns 1,2,3,4,5 | Pass |
| SC-11-02 | myBookings: UPCOMING filter and sort statements | scope UPCOMING | returns 2,1 | returns 2,1 | Pass |
| SC-11-03 | myBooking: findOwned + mapping statements | ' fp-261110-t0001 ' (own booking) | returns FP-261110-T0001 CONFIRMED cancellable=true | returns FP-261110-T0001 CONFIRMED cancellable=true | Pass |

_Result: 3 of 3 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr11BookingHistoryWhiteBoxTest._

**Table 11-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-11-01 | myBookings: scope == null -> ALL | scope null | returns 5 item(s) | returns 5 item(s) | Pass |
| BC-11-02 | myBookings: classify == PAST filter, no sorting | scope PAST | returns 3 | returns 3 | Pass |
| BC-11-03 | myBookings: classify == CANCELLED filter | scope CANCELLED | returns 4,5 | returns 4,5 | Pass |
| BC-11-04 | classify: status == CANCELLED -> TRUE | CANCELLED, future | returns CANCELLED | returns CANCELLED | Pass |
| BC-11-05 | classify: status == REJECTED -> TRUE | REJECTED, future | returns CANCELLED | returns CANCELLED | Pass |
| BC-11-06 | classify: status == COMPLETED -> TRUE | COMPLETED, future end | returns PAST | returns PAST | Pass |
| BC-11-07 | classify: end.isAfter(now) -> FALSE (end == now) | CONFIRMED ending exactly now | returns PAST | returns PAST | Pass |
| BC-11-08 | classify: end.isAfter(now) -> TRUE | PENDING ending now + 1 min | returns UPCOMING | returns UPCOMING | Pass |
| BC-11-09 | findOwned: owner != customer -> NOT_FOUND (existence not revealed) | reference owned by customer 5 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-11-10 | findOwned: reference == null -> searched as '' -> NOT_FOUND | reference null | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |

_Result: 10 of 10 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr11BookingHistoryWhiteBoxTest._

## FR-12 Cancel a Booking

**Table 12-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-12-01 | cancelByCustomer: success statements (status, reason, notification, audit) | confirmed booking in 48 h, reason null | returns CANCELLED Cancelled by customer notified=true | returns CANCELLED Cancelled by customer notified=true | Pass |
| SC-12-02 | cancelByCustomer: status not open statement | COMPLETED booking | throws 409 INVALID_STATUS_TRANSITION | throws 409 INVALID_STATUS_TRANSITION | Pass |
| SC-12-03 | cancelByCustomer: deadline statement | start in 23 h (deadline 24 h) | throws 422 CANCELLATION_DEADLINE_PASSED | throws 422 CANCELLATION_DEADLINE_PASSED | Pass |
| SC-12-04 | validateReason: reason > 500 statement | reason 501 chars | throws 400 VALIDATION_FAILED [reason] | throws 400 VALIDATION_FAILED [reason] | Pass |

_Result: 4 of 4 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr12CancelBookingWhiteBoxTest._

**Table 12-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-12-01 | isWithinCancellationWindow: now == start - 24 h -> TRUE | start now + 24 h | returns true | returns true | Pass |
| BC-12-02 | isWithinCancellationWindow: now after deadline -> FALSE | start now + 23 h 59 min | returns false | returns false | Pass |
| BC-12-03 | cancelByCustomer: OPEN.contains(PENDING) -> TRUE | PENDING booking | returns CANCELLED | returns CANCELLED | Pass |
| BC-12-04 | blankToNull: reason not blank -> trimmed reason stored | reason '  Team cancelled  ' | returns Team cancelled | returns Team cancelled | Pass |
| BC-12-05 | blankToNull: reason blank -> default text | reason '   ' | returns Cancelled by customer | returns Cancelled by customer | Pass |
| BC-12-06 | paidNote: payment PAID -> refund sentence appended | booking paid 50.00 | returns true | returns true | Pass |
| BC-12-07 | paidNote: payment UNPAID -> no refund sentence | booking unpaid | returns false | returns false | Pass |
| BC-12-08 | cancelByCustomer: OPEN.contains(REJECTED) -> FALSE | REJECTED booking | throws 409 INVALID_STATUS_TRANSITION | throws 409 INVALID_STATUS_TRANSITION | Pass |
| BC-12-09 | DtoMapper.booking: open status but now after deadline -> cancellable=false | CONFIRMED booking in 10 h | returns cancellable=false deadline=2026-11-08T18:00 | returns cancellable=false deadline=2026-11-08T18:00 | Pass |
| BC-12-10 | validateReason: reason length == 500 -> allowed | reason 500 chars | returns CANCELLED | returns CANCELLED | Pass |

_Result: 10 of 10 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr12CancelBookingWhiteBoxTest._

## FR-13 Notifications

**Table 13-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-13-01 | notify: every field set and saved | user 4, BOOKING_CREATED, ref FP-261110-T0001 | returns user=4 BOOKING_CREATED read=false ref=FP-261110-T0001 at=2026-11-09T08:00 | returns user=4 BOOKING_CREATED read=false ref=FP-261110-T0001 at=2026-11-09T08:00 | Pass |
| SC-13-02 | list + unreadCount statements | user 4 with 2 notifications (1 unread) | returns list=2 unread=1 first=Booking request received | returns list=2 unread=1 first=Booking request received | Pass |
| SC-13-03 | markRead: found -> read flag set | notification 1 of user 4 | returns read=true | returns read=true | Pass |
| SC-13-04 | markRead: orElseThrow NOT_FOUND statement | notification 9 of another user | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| SC-13-05 | markAllRead: loop sets read on each unread notification | 2 unread | returns 2 both=true | returns 2 both=true | Pass |
| SC-13-06 | announce: validation passes, one notification per active customer, audit | title 'Pitch closed', message 'Closed on Friday' | returns 2 saved=2 | returns 2 saved=2 | Pass |

_Result: 6 of 6 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr13NotificationsWhiteBoxTest._

**Table 13-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-13-01 | announce: title == null -> '' -> length < 3 | title null, valid message | throws 400 VALIDATION_FAILED [title] | throws 400 VALIDATION_FAILED [title] | Pass |
| BC-13-02 | announce: title length < 3 -> TRUE | title 'ab' | throws 400 VALIDATION_FAILED [title] | throws 400 VALIDATION_FAILED [title] | Pass |
| BC-13-03 | announce: title length > 150 -> TRUE | title 151 chars | throws 400 VALIDATION_FAILED [title] | throws 400 VALIDATION_FAILED [title] | Pass |
| BC-13-04 | announce: message == null -> '' -> length < 5 | message null | throws 400 VALIDATION_FAILED [message] | throws 400 VALIDATION_FAILED [message] | Pass |
| BC-13-05 | announce: message length > 1000 -> TRUE | message 1001 chars | throws 400 VALIDATION_FAILED [message] | throws 400 VALIDATION_FAILED [message] | Pass |
| BC-13-06 | announce: both checks TRUE, errors non-empty -> nothing sent | title 'ab', message 'abcd' | throws 400 VALIDATION_FAILED [message, title] | throws 400 VALIDATION_FAILED [message, title] | Pass |
| BC-13-07 | announce: title 3 and message 5 -> both checks FALSE | title 'abc', message 'abcde' | returns 2 | returns 2 | Pass |
| BC-13-08 | announce: title 150 and message 1000 -> both checks FALSE | title 150, message 1000 chars | returns 2 | returns 2 | Pass |
| BC-13-09 | announce: zero recipients -> loop body not executed | no active customers | returns 0 | returns 0 | Pass |
| BC-13-10 | markAllRead: empty unread list | no unread notifications | returns 0 | returns 0 | Pass |

_Result: 10 of 10 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr13NotificationsWhiteBoxTest._

## FR-14 Administrator Login and Role-Based Access Control

**Table 14-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-14-01 | hasPermission: ADMIN statement returns true | ADMIN, VIEW_REPORTS | returns true | returns true | Pass |
| SC-14-02 | hasPermission: EMPLOYEE statement checks the permission set | EMPLOYEE {VIEW_BOOKINGS}, VIEW_BOOKINGS | returns true | returns true | Pass |
| SC-14-03 | require: denied statement throws FORBIDDEN | CUSTOMER, MANAGE_BOOKINGS | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |
| SC-14-04 | check: principal extracted, name parsed, permission evaluated | Authentication(EMPLOYEE {VIEW_BOOKINGS}), 'VIEW_BOOKINGS' | returns true | returns true | Pass |
| SC-14-05 | isAdmin: every condition evaluated TRUE | Authentication(ADMIN) | returns true | returns true | Pass |
| SC-14-06 | createEmployee: success statements (user saved with role and permissions) | EMPLOYEE 'Receptionist', {VIEW_BOOKINGS, VIEW_SCHEDULE} | returns dana@fpms.local EMPLOYEE Receptionist [VIEW_BOOKINGS, VIEW_SCHEDULE] | returns dana@fpms.local EMPLOYEE Receptionist [VIEW_BOOKINGS, VIEW_SCHEDULE] | Pass |
| SC-14-07 | updateEmployee: success statements (fields and permissions replaced) | employee 2 -> {MANAGE_BOOKINGS} | returns Rami Khalil EMPLOYEE [MANAGE_BOOKINGS] | returns Rami Khalil EMPLOYEE [MANAGE_BOOKINGS] | Pass |
| SC-14-08 | setStaffEnabled: statements for deactivation by another admin | employee 2, enabled=false | returns enabled=false | returns enabled=false | Pass |

_Result: 8 of 8 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr14AdminAccessWhiteBoxTest._

**Table 14-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-14-01 | hasPermission: user == null / permission == null -> TRUE | (null, VIEW_BOOKINGS), (ADMIN, null) | returns false\|false | returns false\|false | Pass |
| BC-14-02 | hasPermission: !enabled -> TRUE | disabled ADMIN | returns false | returns false | Pass |
| BC-14-03 | hasPermission: EMPLOYEE with permissions == null | EMPLOYEE, permissions null | returns false | returns false | Pass |
| BC-14-04 | hasPermission: EMPLOYEE without the permission | EMPLOYEE {VIEW_BOOKINGS}, VIEW_REPORTS | returns false | returns false | Pass |
| BC-14-05 | hasPermission: role neither ADMIN nor EMPLOYEE -> final return false | CUSTOMER | returns false | returns false | Pass |
| BC-14-06 | check: authentication null / principal not AppUserPrincipal | null, 'anonymousUser' | returns false\|false | returns false\|false | Pass |
| BC-14-07 | check: Permission.valueOf throws -> false | ADMIN, 'DELETE_EVERYTHING' | returns false | returns false | Pass |
| BC-14-08 | isAdmin: null auth / disabled admin / employee | null, disabled ADMIN, EMPLOYEE | returns false\|false\|false | returns false\|false\|false | Pass |
| BC-14-09 | User.effectivePermissions: ADMIN all / EMPLOYEE empty / CUSTOMER none | ADMIN, EMPLOYEE {}, CUSTOMER | returns 7\|0\|0 | returns 7\|0\|0 | Pass |
| BC-14-10 | AppUserPrincipal: authorities include PERM_*, isStaff per role | EMPLOYEE {VIEW_BOOKINGS}, CUSTOMER | returns [ROLE_EMPLOYEE, PERM_VIEW_BOOKINGS] staff=true\|false | returns [ROLE_EMPLOYEE, PERM_VIEW_BOOKINGS] staff=true\|false | Pass |
| BC-14-11 | createEmployee: req == null -> TRUE | null | throws 400 MALFORMED_REQUEST | throws 400 MALFORMED_REQUEST | Pass |
| BC-14-12 | createEmployee: role CUSTOMER and job title > 80 -> errors | role CUSTOMER, title 81 chars | throws 400 VALIDATION_FAILED [jobTitle, role] | throws 400 VALIDATION_FAILED [jobTitle, role] | Pass |
| BC-14-13 | createEmployee: existsByEmail -> TRUE | existing e-mail | throws 409 EMAIL_IN_USE | throws 409 EMAIL_IN_USE | Pass |
| BC-14-14 | permissionsFor: ADMIN -> empty set; null requested -> empty set | (ADMIN, {VIEW_REPORTS}), (EMPLOYEE, null) | returns []\|[] | returns []\|[] | Pass |
| BC-14-15 | updateEmployee: own account and role != ADMIN -> error | admin 1 changes own role to EMPLOYEE | throws 400 VALIDATION_FAILED [role] | throws 400 VALIDATION_FAILED [role] | Pass |
| BC-14-16 | updateEmployee: req == null -> TRUE | employee 2, null body | throws 400 MALFORMED_REQUEST | throws 400 MALFORMED_REQUEST | Pass |
| BC-14-17 | findStaff: role == CUSTOMER filtered -> NOT_FOUND | id 4 (customer) | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-14-18 | setStaffEnabled: own account && !enabled -> TRUE | admin 1 deactivates self | throws 422 CANNOT_DEACTIVATE_SELF | throws 422 CANNOT_DEACTIVATE_SELF | Pass |
| BC-14-19 | setStaffEnabled: own account but enabled=true -> allowed | admin 1 enabled=true | returns enabled=true | returns enabled=true | Pass |
| BC-14-20 | customers: require(VIEW_CUSTOMERS) fails for employee without it | EMPLOYEE {VIEW_BOOKINGS} | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |

_Result: 20 of 20 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr14AdminAccessWhiteBoxTest._

## FR-15 Manage Pitches

**Table 15-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-15-01 | validate: all checks pass, empty error map | Cedar Court, 5-a-side, 12, 35.00, 08:00-22:00 | returns no errors | returns no errors | Pass |
| SC-15-02 | validate: req == null statement | null | returns errors [request] | returns errors [request] | Pass |
| SC-15-03 | create: success statements (apply, save, audit, details) | valid form | returns 10 Cedar Court 35.00 active=true [PARKING] | returns 10 Cedar Court 35.00 active=true [PARKING] | Pass |
| SC-15-04 | update: success statements | pitch 1 -> 'Falcon Arena II', 30.00 | returns Falcon Arena II 30.00 | returns Falcon Arena II 30.00 | Pass |
| SC-15-05 | setActive: deactivate statements | pitch 1, active=false | returns active=false | returns active=false | Pass |
| SC-15-06 | delete: no bookings -> local images removed and pitch deleted | pitch 1 with 1 uploaded image | returns deleted | returns deleted | Pass |
| SC-15-07 | addImage: stored, appended, saved | PNG upload, caption ' Goal end ' | returns /uploads/pitch-new.png Goal end | returns /uploads/pitch-new.png Goal end | Pass |
| SC-15-08 | deleteImage: removed from pitch and storage | pitch 1, image 5 | returns images=0 | returns images=0 | Pass |
| SC-15-09 | ImageStorageService.store: all statements for a valid PNG | image/png, PNG signature | returns /uploads/pitch-<uuid>.png exists=true | returns /uploads/pitch-<uuid>.png exists=true | Pass |

_Result: 9 of 9 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr15ManagePitchesWhiteBoxTest._

**Table 15-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-15-01 | checkLength: value null / too short / too long | name null, description 'short', location 201 chars | returns errors [description, location, name] | returns errors [description, location, name] | Pass |
| BC-15-02 | validate: size null, surface null, capacity null | size/surface/capacity null | returns errors [capacity, size, surface] | returns errors [capacity, size, surface] | Pass |
| BC-15-03 | validate: capacity < size minimum -> TRUE | 7-a-side, capacity 13 (min 14) | returns errors [capacity] | returns errors [capacity] | Pass |
| BC-15-04 | validate: capacity > 30 -> TRUE | capacity 31 | returns errors [capacity] | returns errors [capacity] | Pass |
| BC-15-05 | validate: capacity set but size null -> range check skipped | size null, capacity 99 | returns errors [size] | returns errors [size] | Pass |
| BC-15-06 | validate: hourlyPrice == null -> TRUE | price null | returns errors [hourlyPrice] | returns errors [hourlyPrice] | Pass |
| BC-15-07 | validate: price < 10.00 -> TRUE | 9.99 | returns errors [hourlyPrice] | returns errors [hourlyPrice] | Pass |
| BC-15-08 | validate: price > 1000.00 -> TRUE | 1000.01 | returns errors [hourlyPrice] | returns errors [hourlyPrice] | Pass |
| BC-15-09 | validate: more than 2 decimals -> TRUE | 35.125 | returns errors [hourlyPrice] | returns errors [hourlyPrice] | Pass |
| BC-15-10 | validate: openTime/closeTime null -> TRUE | open null | returns errors [openTime] | returns errors [openTime] | Pass |
| BC-15-11 | validate: time not on the hour/half hour -> TRUE | open 08:15 | returns errors [openTime] | returns errors [openTime] | Pass |
| BC-15-12 | validate: close not after open -> TRUE | 22:00-08:00 | returns errors [closeTime] | returns errors [closeTime] | Pass |
| BC-15-13 | validate: open < 60 minutes -> TRUE | 08:00-08:30 | returns errors [closeTime] | returns errors [closeTime] | Pass |
| BC-15-14 | create: existsByNameIgnoreCase -> TRUE | name of an existing pitch | throws 400 VALIDATION_FAILED [name] | throws 400 VALIDATION_FAILED [name] | Pass |
| BC-15-15 | update: existsByNameIgnoreCaseAndIdNot -> TRUE | pitch 1 renamed to another pitch's name | throws 400 VALIDATION_FAILED [name] | throws 400 VALIDATION_FAILED [name] | Pass |
| BC-15-16 | update: pitch not found | pitch 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-15-17 | apply: facilities == null -> empty; active != null -> applied | facilities null, active false | returns active=false facilities=[] | returns active=false facilities=[] | Pass |
| BC-15-18 | delete: upcoming bookings exist -> TRUE | pitch 1 with an upcoming booking | throws 409 PITCH_HAS_UPCOMING_BOOKINGS | throws 409 PITCH_HAS_UPCOMING_BOOKINGS | Pass |
| BC-15-19 | delete: booking history exists -> TRUE | pitch 1 with past bookings only | throws 409 PITCH_HAS_HISTORY | throws 409 PITCH_HAS_HISTORY | Pass |
| BC-15-20 | addImage: images >= 8 -> TRUE | pitch with 8 images | throws 422 TOO_MANY_IMAGES | throws 422 TOO_MANY_IMAGES | Pass |
| BC-15-21 | addImage: caption > 150 -> TRUE | caption 151 chars | throws 400 VALIDATION_FAILED [caption] | throws 400 VALIDATION_FAILED [caption] | Pass |
| BC-15-22 | addImage: caption blank -> null | caption '  ' | returns caption=null | returns caption=null | Pass |
| BC-15-23 | deleteImage: image id not on pitch -> NOT_FOUND | pitch 1, image 77 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-15-24 | store: file null / empty -> FILE_REQUIRED | null and 0-byte file | returns FILE_REQUIRED\|FILE_REQUIRED | returns FILE_REQUIRED\|FILE_REQUIRED | Pass |
| BC-15-25 | store: size > 5 MB -> FILE_TOO_LARGE | 5 MB + 1 byte | throws 400 FILE_TOO_LARGE | throws 400 FILE_TOO_LARGE | Pass |
| BC-15-26 | store: content type not allowed / null -> UNSUPPORTED_FILE_TYPE | image/gif and null type | returns UNSUPPORTED_FILE_TYPE\|UNSUPPORTED_FILE_TYPE | returns UNSUPPORTED_FILE_TYPE\|UNSUPPORTED_FILE_TYPE | Pass |
| BC-15-27 | store: signature does not match declared type | image/png with JPEG bytes | throws 400 UNSUPPORTED_FILE_TYPE | throws 400 UNSUPPORTED_FILE_TYPE | Pass |
| BC-15-28 | store / matchesSignature: .jpg and .webp branches TRUE | image/jpeg JPEG bytes, image/webp RIFF/WEBP | returns .jpg\|.webp | returns .jpg\|.webp | Pass |
| BC-15-29 | matchesSignature: header < 4 bytes / short webp / unknown extension -> false | 2-byte header, 8-byte RIFF, '.gif' | returns false\|false\|false | returns false\|false\|false | Pass |
| BC-15-30 | deleteIfLocal: null / external URL / path traversal ignored; local file deleted | null, '/images/a.svg', '/uploads/../secret.txt', '/uploads/pitch-old.png' | returns exists=false | returns exists=false | Pass |
| BC-15-31 | ImageStorageService constructor: uploads config absent -> ./data/uploads | uploads = null | returns true | returns true | Pass |

_Result: 31 of 31 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr15ManagePitchesWhiteBoxTest._

## FR-16 Manage Booking Requests

**Table 16-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-16-01 | confirm: permission, transition, notification, audit | PENDING booking 1 | returns CONFIRMED BOOKING_CONFIRMED | returns CONFIRMED BOOKING_CONFIRMED | Pass |
| SC-16-02 | reject: reason validated and stored, customer notified | reason ' League fixture ' | returns REJECTED League fixture BOOKING_REJECTED | returns REJECTED League fixture BOOKING_REJECTED | Pass |
| SC-16-03 | cancelByStaff: transition and notification statements | CONFIRMED booking, reason 'Storm' | returns CANCELLED Storm BOOKING_CANCELLED | returns CANCELLED Storm BOOKING_CANCELLED | Pass |
| SC-16-04 | complete: started confirmed booking completed and customer thanked | CONFIRMED booking that started 1 h ago | returns COMPLETED BOOKING_COMPLETED | returns COMPLETED BOOKING_COMPLETED | Pass |
| SC-16-05 | reschedule: validation, re-pricing and notification statements | move to 19:00 for 90 min | returns 2026-11-10T19:00 90 43.13 BOOKING_CHANGED | returns 2026-11-10T19:00 90 43.13 BOOKING_CHANGED | Pass |
| SC-16-06 | permissionService.require statement rejects staff without MANAGE_BOOKINGS | EMPLOYEE {VIEW_BOOKINGS} confirms | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |
| SC-16-07 | search + get statements | page 0 size 20, then get booking 1 | returns items=1 page=0 size=20 total=1 get=FP-261110-T0001 | returns items=1 page=0 size=20 total=1 get=FP-261110-T0001 | Pass |

_Result: 7 of 7 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr16ManageBookingsWhiteBoxTest._

**Table 16-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-16-01 | canTransitionTo from PENDING: CONFIRMED/REJECTED/CANCELLED true, COMPLETED false | PENDING -> CONFIRMED, REJECTED, CANCELLED, COMPLETED | returns true,true,true,false | returns true,true,true,false | Pass |
| BC-16-02 | canTransitionTo from CONFIRMED: CANCELLED/COMPLETED true, REJECTED false | CONFIRMED -> CANCELLED, COMPLETED, REJECTED | returns true,true,false | returns true,true,false | Pass |
| BC-16-03 | canTransitionTo default branch: CANCELLED/COMPLETED/REJECTED are final | CANCELLED -> CONFIRMED, COMPLETED -> CANCELLED, REJECTED -> CONFIRMED | returns false,false,false | returns false,false,false | Pass |
| BC-16-04 | transition: !canTransitionTo -> INVALID_STATUS_TRANSITION | confirm a CANCELLED booking | throws 409 INVALID_STATUS_TRANSITION | throws 409 INVALID_STATUS_TRANSITION | Pass |
| BC-16-05 | validateReason(required): blank -> TRUE | reason '  ' | throws 400 VALIDATION_FAILED [reason] | throws 400 VALIDATION_FAILED [reason] | Pass |
| BC-16-06 | validateReason: length > 500 -> TRUE | reason 501 chars | throws 400 VALIDATION_FAILED [reason] | throws 400 VALIDATION_FAILED [reason] | Pass |
| BC-16-07 | complete: CONFIRMED && start after now -> TRUE | CONFIRMED booking tomorrow | throws 422 BOOKING_NOT_STARTED | throws 422 BOOKING_NOT_STARTED | Pass |
| BC-16-08 | complete: status != CONFIRMED -> guard FALSE, transition rejects PENDING | PENDING booking | throws 409 INVALID_STATUS_TRANSITION | throws 409 INVALID_STATUS_TRANSITION | Pass |
| BC-16-09 | complete: start.isAfter(now) -> FALSE when start == now | CONFIRMED booking starting now | returns COMPLETED | returns COMPLETED | Pass |
| BC-16-10 | reschedule: status not open -> INVALID_STATUS_TRANSITION | COMPLETED booking | throws 409 INVALID_STATUS_TRANSITION | throws 409 INVALID_STATUS_TRANSITION | Pass |
| BC-16-11 | reschedule: req == null -> every input missing except pitch | req = null | throws 400 VALIDATION_FAILED [date, durationMinutes, startTime] | throws 400 VALIDATION_FAILED [date, durationMinutes, startTime] | Pass |
| BC-16-12 | reschedule: payment not PAID/REFUNDED -> amount re-priced | UNPAID 50.00, new duration 90 min | returns payment=37.50 | returns payment=37.50 | Pass |
| BC-16-13 | reschedule: payment PAID -> amount unchanged | PAID 25.00, new duration 120 min | returns payment=25.00 total=50.00 | returns payment=25.00 total=50.00 | Pass |
| BC-16-14 | reschedule: payment REFUNDED -> amount unchanged | REFUNDED 25.00 | returns payment=25.00 | returns payment=25.00 | Pass |
| BC-16-15 | reschedule: overlap only with itself is excluded | move 14:00 -> 14:30 (overlaps own slot) | returns 2026-11-10T14:30 | returns 2026-11-10T14:30 | Pass |
| BC-16-16 | search: size < 1 -> 1, size > 100 -> 100, page < 0 -> 0 | (page -1, size 0), (page 2, size 500) | returns 0/1\|2/100 | returns 0/1\|2/100 | Pass |
| BC-16-17 | find: booking id not found | booking 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-16-18 | cancelByStaff: paidNote for PAID booking | CONFIRMED + PAID, reason 'Storm' | returns true | returns true | Pass |

_Result: 18 of 18 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr16ManageBookingsWhiteBoxTest._

## FR-17 Working Hours and Schedules

**Table 17-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-17-01 | validateWorkingHours: loop completes without errors | Mon 08:00-23:00, Fri closed (08:00-23:00) | returns no errors | returns no errors | Pass |
| SC-17-02 | updateWorkingHours: existing row updated and saved, list returned | Monday -> 09:00-21:00 | returns MONDAY 09:00-21:00 open=true | returns MONDAY 09:00-21:00 open=true | Pass |
| SC-17-03 | updateWorkingHours: validation error statement | Monday 22:00-08:00 | throws 400 VALIDATION_FAILED [MONDAY] | throws 400 VALIDATION_FAILED [MONDAY] | Pass |
| SC-17-04 | events: bookings and blocks collected, sorted by start | Monday, all pitches | returns BLOCK:All pitches, BOOKING:Falcon Arena, BLOCK:Royal Stadium, BOOKING:Royal Stadium | returns BLOCK:All pitches, BOOKING:Falcon Arena, BLOCK:Royal Stadium, BOOKING:Royal Stadium | Pass |
| SC-17-05 | events: from/to null statement | from null | throws 400 VALIDATION_FAILED [from] | throws 400 VALIDATION_FAILED [from] | Pass |
| SC-17-06 | workingHours: mapping and sorting statements | rows Sunday, Monday | returns MONDAY,SUNDAY | returns MONDAY,SUNDAY | Pass |

_Result: 6 of 6 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr17WorkingHoursWhiteBoxTest._

**Table 17-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-17-01 | validateWorkingHours: request null / empty -> TRUE | null and [] | returns errors [days]\|errors [days] | returns errors [days]\|errors [days] | Pass |
| BC-17-02 | validateWorkingHours: day == null -> TRUE ('continue') | day null | returns errors [day] | returns errors [day] | Pass |
| BC-17-03 | validateWorkingHours: seen.add(day) -> FALSE | Monday twice | returns errors [MONDAY] | returns errors [MONDAY] | Pass |
| BC-17-04 | validateWorkingHours: open/close null -> TRUE | Tuesday close null | returns errors [TUESDAY] | returns errors [TUESDAY] | Pass |
| BC-17-05 | validateWorkingHours: !isAligned -> TRUE | Wednesday 08:10-23:00 | returns errors [WEDNESDAY] | returns errors [WEDNESDAY] | Pass |
| BC-17-06 | validateWorkingHours: close.isAfter(open) -> FALSE | Thursday 10:00-10:00 | returns errors [THURSDAY] | returns errors [THURSDAY] | Pass |
| BC-17-07 | validateWorkingHours: open < 60 min -> TRUE | Friday 10:00-10:30 | returns errors [FRIDAY] | returns errors [FRIDAY] | Pass |
| BC-17-08 | validateWorkingHours: open == 60 min -> FALSE | Saturday 10:00-11:00 | returns no errors | returns no errors | Pass |
| BC-17-09 | isAligned: seconds != 0 / nanos != 0 / minute 30 / minute 15 | 10:00:30, 10:00:00.5, 10:30, 10:15 | returns false,false,true,false | returns false,false,true,false | Pass |
| BC-17-10 | updateWorkingHours: row missing -> orElseGet creates a new WorkingHours | Sunday closed 10:00-20:00 | returns SUNDAY open=false | returns SUNDAY open=false | Pass |
| BC-17-11 | updateWorkingHours: employee lacking MANAGE_SCHEDULE | EMPLOYEE {VIEW_SCHEDULE} | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |
| BC-17-12 | events: to before from -> TRUE | from 11-09, to 11-08 | throws 400 VALIDATION_FAILED [to] | throws 400 VALIDATION_FAILED [to] | Pass |
| BC-17-13 | events: range > 62 days -> TRUE | from 11-09, to + 63 days | throws 400 VALIDATION_FAILED [to] | throws 400 VALIDATION_FAILED [to] | Pass |
| BC-17-14 | events: range == 62 days -> FALSE | from 11-09, to + 62 days | returns 0 item(s) | returns 0 item(s) | Pass |
| BC-17-15 | events: pitchId filter keeps matching bookings/blocks and facility-wide blocks | pitchId 1 (Falcon) | returns BLOCK:All pitches, BOOKING:Falcon Arena | returns BLOCK:All pitches, BOOKING:Falcon Arena | Pass |
| BC-17-16 | events: block with pitch null -> pitchId null, title = reason, status = type | facility-wide block | returns null Turf repair MAINTENANCE | returns null Turf repair MAINTENANCE | Pass |

_Result: 16 of 16 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr17WorkingHoursWhiteBoxTest._

## FR-18 Maintenance and Blocked Time

**Table 18-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-18-01 | createBlock: block saved, audit written, no cancellations | Eagle Park maintenance 09:00-13:00, 'Turf grooming' | returns Eagle Park MAINTENANCE Turf grooming cancelled=0 | returns Eagle Park MAINTENANCE Turf grooming cancelled=0 | Pass |
| SC-18-02 | createBlock: conflicts && !cancelConflicting statement | booking 10:00-11:00 inside block | throws 409 BLOCK_CONFLICTS_WITH_BOOKINGS | throws 409 BLOCK_CONFLICTS_WITH_BOOKINGS | Pass |
| SC-18-03 | createBlock: cancellation loop statements (status, reason, notification) | same clash, cancelConflicting = true | returns [FP-261110-T0021] CANCELLED Cancelled due to maintenance: Turf grooming notified=true | returns [FP-261110-T0021] CANCELLED Cancelled due to maintenance: Turf grooming notified=true | Pass |
| SC-18-04 | createBlock: validation error statement | reason 'ab' | throws 400 VALIDATION_FAILED [reason] | throws 400 VALIDATION_FAILED [reason] | Pass |
| SC-18-05 | deleteBlock: found, deleted and audited | block 5 | returns deleted | returns deleted | Pass |
| SC-18-06 | blocks: mapping statements incl. facility-wide name | 2 blocks (Eagle Park, facility-wide) | returns Eagle Park\|All pitches | returns Eagle Park\|All pitches | Pass |

_Result: 6 of 6 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr18BlockedTimeWhiteBoxTest._

**Table 18-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-18-01 | validateBlock: req == null -> TRUE | null | returns errors [request] | returns errors [request] | Pass |
| BC-18-02 | validateBlock: type null; reason null -> '' (length 0) | type null, reason null | returns errors [reason, type] | returns errors [reason, type] | Pass |
| BC-18-03 | validateBlock: reason > 300 -> TRUE | reason 301 chars | returns errors [reason] | returns errors [reason] | Pass |
| BC-18-04 | validateBlock: reason 3 and 300 chars -> FALSE | 'abc' and 300 chars | returns no errors\|no errors | returns no errors\|no errors | Pass |
| BC-18-05 | validateBlock: start or end null -> TRUE (early return) | end null | returns errors [start] | returns errors [start] | Pass |
| BC-18-06 | validateBlock: end not after start -> TRUE | 13:00-09:00 | returns errors [end] | returns errors [end] | Pass |
| BC-18-07 | validateBlock: end not after now -> TRUE | yesterday 09:00 - today 08:00 (now) | returns errors [end] | returns errors [end] | Pass |
| BC-18-08 | validateBlock: duration > 31 days -> TRUE | 31 days + 30 min | returns errors [end] | returns errors [end] | Pass |
| BC-18-09 | validateBlock: duration == 31 days -> FALSE | 31 days | returns no errors | returns no errors | Pass |
| BC-18-10 | validateBlock: HOLIDAY && pitchId != null -> TRUE | HOLIDAY for pitch 3 | returns errors [pitchId] | returns errors [pitchId] | Pass |
| BC-18-11 | createBlock: pitchId == null -> every pitch checked, block pitch null | HOLIDAY whole facility | returns All pitches HOLIDAY checked=2 | returns All pitches HOLIDAY checked=2 | Pass |
| BC-18-12 | createBlock: pitch not found -> NOT_FOUND | pitch 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-18-13 | createBlock: employee without MANAGE_SCHEDULE | EMPLOYEE {VIEW_SCHEDULE} | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |
| BC-18-14 | deleteBlock: block not found | block 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-18-15 | blocks: from/to null -> today-7 .. from+60 | from null, to null | returns 2026-11-02T00:00 2027-01-02T00:00 | returns 2026-11-02T00:00 2027-01-02T00:00 | Pass |

_Result: 15 of 15 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr18BlockedTimeWhiteBoxTest._

## FR-19 Payments

**Table 19-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-19-01 | confirm: PAID, method, paidAt, confirmedBy, note, notification, audit | UNPAID cash payment, method CASH_AT_FACILITY, note ' Paid at desk ' | returns PAID CASH_AT_FACILITY 2026-11-09T08:00 User 1 Paid at desk | returns PAID CASH_AT_FACILITY 2026-11-09T08:00 User 1 Paid at desk | Pass |
| SC-19-02 | submitManualPayment: PENDING_VERIFICATION + MANUAL_TRANSFER + note | own booking, note ' TRX-12345 ' | returns PENDING_VERIFICATION MANUAL_TRANSFER TRX-12345 | returns PENDING_VERIFICATION MANUAL_TRANSFER TRX-12345 | Pass |
| SC-19-03 | refund: REFUNDED status, note and notification | PAID payment of a cancelled booking | returns REFUNDED Weather refund | returns REFUNDED Weather refund | Pass |
| SC-19-04 | list: repository query mapped to DTOs | status UNPAID | returns 1 item(s) | returns 1 item(s) | Pass |

_Result: 4 of 4 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr19PaymentsWhiteBoxTest._

**Table 19-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-19-01 | confirm: status == PAID -> TRUE | PAID payment | throws 409 ALREADY_PAID | throws 409 ALREADY_PAID | Pass |
| BC-19-02 | confirm: status == REFUNDED -> TRUE | REFUNDED payment | throws 409 PAYMENT_REFUNDED | throws 409 PAYMENT_REFUNDED | Pass |
| BC-19-03 | confirm: booking CANCELLED -> TRUE | cancelled booking | throws 422 BOOKING_NOT_PAYABLE | throws 422 BOOKING_NOT_PAYABLE | Pass |
| BC-19-04 | confirm: booking REJECTED -> TRUE | rejected booking | throws 422 BOOKING_NOT_PAYABLE | throws 422 BOOKING_NOT_PAYABLE | Pass |
| BC-19-05 | confirm: method == null keeps method; note blank keeps note | PENDING_VERIFICATION transfer, method null, note '  ' | returns PAID MANUAL_TRANSFER TRX-555 | returns PAID MANUAL_TRANSFER TRX-555 | Pass |
| BC-19-06 | validateNote: note > 300 -> TRUE | note 301 chars | throws 400 VALIDATION_FAILED [note] | throws 400 VALIDATION_FAILED [note] | Pass |
| BC-19-07 | find: payment not found | payment 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-19-08 | confirm: staff user not found | actor id 2 not in repository | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-19-09 | confirm: require(CONFIRM_PAYMENTS) fails for a customer | CUSTOMER principal | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |
| BC-19-10 | submitManualPayment: note == null -> TRUE | note null | throws 400 VALIDATION_FAILED [note] | throws 400 VALIDATION_FAILED [note] | Pass |
| BC-19-11 | submitManualPayment: trimmed note < 4 -> TRUE | note ' abc ' | throws 400 VALIDATION_FAILED [note] | throws 400 VALIDATION_FAILED [note] | Pass |
| BC-19-12 | submitManualPayment: owner filter -> empty -> NOT_FOUND | booking of customer 5 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-19-13 | submitManualPayment: reference == null -> '' -> NOT_FOUND | reference null | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-19-14 | submitManualPayment: payment == null -> TRUE | booking without payment record | throws 409 PAYMENT_NOT_UNPAID | throws 409 PAYMENT_NOT_UNPAID | Pass |
| BC-19-15 | submitManualPayment: status != UNPAID -> TRUE | PENDING_VERIFICATION payment | throws 409 PAYMENT_NOT_UNPAID | throws 409 PAYMENT_NOT_UNPAID | Pass |
| BC-19-16 | submitManualPayment: booking not open -> TRUE | COMPLETED booking | throws 422 BOOKING_NOT_PAYABLE | throws 422 BOOKING_NOT_PAYABLE | Pass |
| BC-19-17 | submitManualPayment: reference trimmed and upper-cased | ' fp-261110-t0001 ' | returns PENDING_VERIFICATION | returns PENDING_VERIFICATION | Pass |
| BC-19-18 | refund: status != PAID -> TRUE | UNPAID payment | throws 409 PAYMENT_NOT_PAID | throws 409 PAYMENT_NOT_PAID | Pass |
| BC-19-19 | refund: booking neither CANCELLED nor REJECTED -> TRUE | PAID, booking CONFIRMED | throws 422 BOOKING_STILL_ACTIVE | throws 422 BOOKING_STILL_ACTIVE | Pass |
| BC-19-20 | refund: REJECTED booking allowed; note blank -> default text | PAID, booking REJECTED, note null | returns REFUNDED Refunded at facility | returns REFUNDED Refunded at facility | Pass |

_Result: 20 of 20 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr19PaymentsWhiteBoxTest._

## FR-20 Reports

**Table 20-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-20-01 | build: every aggregation statement (totals, revenue, hours, customers) | 4 bookings: completed+paid, cancelled, rejected, confirmed+unpaid | returns total=4 effective=2 completed=1 cancelled=1 rejected=1 rate=25.0 revenue=50.00 hours=2.0 new=3 active=2 | returns total=4 effective=2 completed=1 cancelled=1 rejected=1 rate=25.0 revenue=50.00 hours=2.0 new=3 active=2 | Pass |
| SC-20-02 | build: trend, top pitches, utilisation and customer tables | same 4 bookings, 105 h available per pitch | returns trend=7 top=Falcon Arena(2) util=Falcon Arena 1.9% customers=Ahmad Nasser,Lina Mansour | returns trend=7 top=Falcon Arena(2) util=Falcon Arena 1.9% customers=Ahmad Nasser,Lina Mansour | Pass |
| SC-20-03 | generate: data loaded, available hours from operating windows, build called | 2026-11-02..2026-11-08, granularity null | returns DAILY JOD available=105.0 new=1 | returns DAILY JOD available=105.0 new=1 | Pass |
| SC-20-04 | exportCsv: header and one row per booking | 2 bookings (one with payment, one without) | returns lines=3 row1=FP-261110-T0001,Falcon Arena,Ahmad Nasser,user4@example.com,2026-11-02T18:00,2026-11-02T19:00,60,COMPLETED,50.00,PAID | returns lines=3 row1=FP-261110-T0001,Falcon Arena,Ahmad Nasser,user4@example.com,2026-11-02T18:00,2026-11-02T19:00,60,COMPLETED,50.00,PAID | Pass |
| SC-20-05 | validateRange: missing date statement | from null | throws 400 VALIDATION_FAILED [from] | throws 400 VALIDATION_FAILED [from] | Pass |

_Result: 5 of 5 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr20ReportsWhiteBoxTest._

**Table 20-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-20-01 | validateRange: to before from -> TRUE | 11-08..11-02 | throws 400 VALIDATION_FAILED [to] | throws 400 VALIDATION_FAILED [to] | Pass |
| BC-20-02 | validateRange: 366 days -> FALSE, 367 days -> TRUE | 2026-01-01..2027-01-01 / ..2027-01-02 | returns valid\|throws 400 VALIDATION_FAILED [to] | returns valid\|throws 400 VALIDATION_FAILED [to] | Pass |
| BC-20-03 | periodKey: DAILY / WEEKLY / MONTHLY switch branches | Thursday 2026-11-05 | returns 2026-11-05\|Week of 2026-11-02\|2026-11 | returns 2026-11-05\|Week of 2026-11-02\|2026-11 | Pass |
| BC-20-04 | paidAmount: payment null / not PAID / PAID | no payment, UNPAID, PAID 50.00 | returns 0\|0\|50.00 | returns 0\|0\|50.00 | Pass |
| BC-20-05 | utilizationPercent: available <= 0 -> 0; booked > available -> capped 100 | (5, 0), (12, 10), (3, 12) | returns 0.0\|100.0\|25.0 | returns 0.0\|100.0\|25.0 | Pass |
| BC-20-06 | percent: total == 0 -> 0.0; otherwise rounded to 1 dp | (0, 0), (1, 3) | returns 0.0\|33.3 | returns 0.0\|33.3 | Pass |
| BC-20-07 | csv: null / formula prefix / comma / quote / newline / plain | null, '=SUM(A1)', 'Smith, J', 'say "hi"', 'a\nb', 'Plain' | returns \|'=SUM(A1)\|"Smith, J"\|"say ""hi"""\|"a\nb"\|Plain | returns \|'=SUM(A1)\|"Smith, J"\|"say ""hi"""\|"a\nb"\|Plain | Pass |
| BC-20-08 | build: no bookings -> zero totals, rate 0.0, utilisation 0.0 | no bookings | returns total=0 rate=0.0 util=0.0 customers=0 | returns total=0 rate=0.0 util=0.0 customers=0 | Pass |
| BC-20-09 | build: period key not pre-filled and pitch not in list -> computeIfAbsent creates them | PENDING booking on 2026-10-30 at a pitch missing from the list | returns trend=8 pitches=3 first=2026-10-30 | returns trend=8 pitches=3 first=2026-10-30 | Pass |
| BC-20-10 | build: last booking updated only when a later start is seen | bookings 11-07 then 11-05 | returns 2026-11-07T09:00 | returns 2026-11-07T09:00 | Pass |
| BC-20-11 | build: more than 10 customers -> list trimmed to 10 | 11 customers, one booking each | returns 10 item(s) | returns 10 item(s) | Pass |
| BC-20-12 | build: MONTHLY granularity groups the week into one period | 4 bookings, MONTHLY | returns 2026-11 total=4 confirmed=1 completed=1 cancelled=1 rejected=1 revenue=50.00 | returns 2026-11 total=4 confirmed=1 completed=1 cancelled=1 rejected=1 revenue=50.00 | Pass |

_Result: 12 of 12 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr20ReportsWhiteBoxTest._
