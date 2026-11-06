# Black-Box Test Cases (EP and 2-BVA)

_Generated from target/test-evidence/evidence.jsonl of the last run (2026-11-06 18:57). Do not edit by hand._

## FR-01 User Registration

**Table 1-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-01-01 | Valid class: every field valid, email not registered | name=Sami Odeh, email=sami@example.com, phone=0791234567, password=Passw0rd | HTTP 201 - token issued, role=CUSTOMER | HTTP 201 - account created, token issued, role CUSTOMER | Pass |
| EP-01-02 | Invalid class: email already registered | email=ahmad@example.com (existing account) | HTTP 409 - EMAIL_IN_USE: An account with this email already exists | HTTP 409 - EMAIL_IN_USE | Pass |
| EP-01-03 | Invalid class: malformed email address | email=sami.example.com | HTTP 400 - VALIDATION_FAILED: Email address format is invalid | HTTP 400 - VALIDATION_FAILED (email format) | Pass |
| EP-01-04 | Invalid class: password has no digit | password=Password | HTTP 400 - VALIDATION_FAILED: Password must contain at least one letter and one digit | HTTP 400 - VALIDATION_FAILED (letter and digit required) | Pass |
| EP-01-05 | Invalid class: confirmation differs from password | password=Passw0rd, confirmPassword=Passw0rd! | HTTP 400 - VALIDATION_FAILED: Password confirmation does not match | HTTP 400 - VALIDATION_FAILED (confirmation) | Pass |
| EP-01-06 | Invalid class: name contains digits | name=Sami 99 | HTTP 400 - VALIDATION_FAILED: Full name may only contain letters, spaces, apostrophes, dots and hyphens | HTTP 400 - VALIDATION_FAILED (name characters) | Pass |
| EP-01-07 | Invalid class: phone contains letters | phone=07ABC12345 | HTTP 400 - VALIDATION_FAILED: Phone number may only contain digits and an optional leading + | HTTP 400 - VALIDATION_FAILED (phone characters) | Pass |
| EP-01-08 | Invalid class: all required fields empty | name='', email='', phone='', password='' | HTTP 400 - VALIDATION_FAILED: Full name is required [fields: fullName, password, email, phone] | HTTP 400 - VALIDATION_FAILED (all fields) | Pass |

_Result: 8 of 8 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr01RegistrationBlackBoxTest._

**Table 1-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-01-01 | Name length = 1 (min - 1) | name=S | HTTP 400 - VALIDATION_FAILED: Full name must be between 2 and 100 characters | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-01-02 | Name length = 2 (min) | name=Sa | HTTP 201 - token issued, role=CUSTOMER | HTTP 201 - account created | Pass |
| BVA-01-03 | Name length = 100 (max) | name='A'+99x'a' (100 chars) | HTTP 201 - token issued, role=CUSTOMER | HTTP 201 - account created | Pass |
| BVA-01-04 | Name length = 101 (max + 1) | name='A'+100x'a' (101 chars) | HTTP 400 - VALIDATION_FAILED: Full name must be between 2 and 100 characters | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-01-05 | Password length = 7 (min - 1) | password=Pass123 | HTTP 400 - VALIDATION_FAILED: Password must be between 8 and 64 characters | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-01-06 | Password length = 8 (min) | password=Pass1234 | HTTP 201 - token issued, role=CUSTOMER | HTTP 201 - account created | Pass |
| BVA-01-07 | Password length = 64 (max) | password='P1'+62x'a' (64 chars) | HTTP 201 - token issued, role=CUSTOMER | HTTP 201 - account created | Pass |
| BVA-01-08 | Password length = 65 (max + 1) | password='P1'+63x'a' (65 chars) | HTTP 400 - VALIDATION_FAILED: Password must be between 8 and 64 characters | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-01-09 | Phone digits = 6 (min - 1) | phone=123456 | HTTP 400 - VALIDATION_FAILED: Phone number must contain between 7 and 15 digits | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-01-10 | Phone digits = 7 (min) | phone=1234567 | HTTP 201 - token issued, role=CUSTOMER | HTTP 201 - account created | Pass |
| BVA-01-11 | Phone digits = 15 (max) | phone=+962791234567890 | HTTP 201 - token issued, role=CUSTOMER | HTTP 201 - account created | Pass |
| BVA-01-12 | Phone digits = 16 (max + 1) | phone=+9627912345678901 | HTTP 400 - VALIDATION_FAILED: Phone number must contain between 7 and 15 digits | HTTP 400 - VALIDATION_FAILED | Pass |

_Result: 12 of 12 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr01RegistrationBlackBoxTest._

## FR-02 Login and Logout

**Table 2-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-02-01 | Valid class: registered customer, correct password | email=ahmad@example.com, password=Customer@123 | HTTP 200 - token issued, role=CUSTOMER | HTTP 200 - token issued, role CUSTOMER | Pass |
| EP-02-02 | Valid class: administrator, correct password | email=admin@fpms.local, password=Admin@123 | HTTP 200 - token issued, role=ADMIN | HTTP 200 - token issued, role ADMIN | Pass |
| EP-02-03 | Invalid class: correct email, wrong password | email=ahmad@example.com, password=Wrong123 | HTTP 401 - UNAUTHORIZED: Invalid email or password | HTTP 401 - UNAUTHORIZED (generic message) | Pass |
| EP-02-04 | Invalid class: email not registered | email=nobody@example.com, password=Passw0rd | HTTP 401 - UNAUTHORIZED: Invalid email or password | HTTP 401 - UNAUTHORIZED (same generic message) | Pass |
| EP-02-05 | Invalid class: blank email and password | email='', password='' | HTTP 400 - CREDENTIALS_REQUIRED: Email and password are required | HTTP 400 - CREDENTIALS_REQUIRED | Pass |
| EP-02-06 | Invalid class: account deactivated by admin | email=lina@example.com (deactivated), password=Player@123 | HTTP 403 - FORBIDDEN: This account has been deactivated. Please contact the facility. | HTTP 403 - FORBIDDEN (account deactivated) | Pass |
| EP-02-07 | Valid class: logout with a valid token, then reuse the token | POST /api/auth/logout, then GET /api/auth/me with the same token | HTTP 401 - UNAUTHORIZED: Authentication is required. Please log in. | HTTP 204 on logout; old token rejected with HTTP 401 | Pass |
| EP-02-08 | Valid class: email typed in upper case | email=AHMAD@EXAMPLE.COM, password=Customer@123 | HTTP 200 - token issued, role=CUSTOMER | HTTP 200 - token issued | Pass |

_Result: 8 of 8 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr02LoginLogoutBlackBoxTest._

**Table 2-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-02-01 | Failed attempts = 4 (lock threshold - 1) | 4 wrong passwords, then correct password | HTTP 200 - token issued, role=CUSTOMER | HTTP 200 - login succeeds (not locked) | Pass |
| BVA-02-02 | Failed attempts = 5 (lock threshold) | 5 wrong passwords, then correct password | HTTP 423 - ACCOUNT_LOCKED: Too many failed attempts. The account is locked until 08:15. | HTTP 423 - ACCOUNT_LOCKED for 15 minutes | Pass |
| BVA-02-03 | Password length = 1 (shortest non-empty) | email=ahmad@example.com, password=C | HTTP 401 - UNAUTHORIZED: Invalid email or password | HTTP 401 - UNAUTHORIZED | Pass |
| BVA-02-04 | Password length = 0 (empty) | email=ahmad@example.com, password='' | HTTP 400 - CREDENTIALS_REQUIRED: Email and password are required | HTTP 400 - CREDENTIALS_REQUIRED | Pass |

_Result: 4 of 4 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr02LoginLogoutBlackBoxTest._

## FR-03 Manage Customer Profile

**Table 3-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-03-01 | Valid class: authenticated customer views profile | GET /api/profile with customer token | HTTP 200 | HTTP 200 - profile with account and statistics | Pass |
| EP-03-02 | Invalid class: no authentication token | GET /api/profile without token | HTTP 401 - UNAUTHORIZED: Authentication is required. Please log in. | HTTP 401 - UNAUTHORIZED | Pass |
| EP-03-03 | Valid class: all profile fields valid | phone=0791110001, city=Irbid, dateOfBirth=1995-05-10, position=Goalkeeper | HTTP 200 | HTTP 200 - profile updated | Pass |
| EP-03-04 | Invalid class: phone not numeric | phone=abc | HTTP 400 - VALIDATION_FAILED: Phone number may only contain digits and an optional leading + | HTTP 400 - VALIDATION_FAILED (phone) | Pass |
| EP-03-05 | Valid class: correct current password, valid new password | current=Customer@123, new=NewPass123, confirm=NewPass123 | HTTP 200 - message=Password changed successfully | HTTP 200 - password changed; login with new password succeeds | Pass |
| EP-03-06 | Invalid class: current password incorrect | current=Wrong123, new=NewPass123 | HTTP 400 - VALIDATION_FAILED: Current password is incorrect | HTTP 400 - VALIDATION_FAILED (currentPassword) | Pass |
| EP-03-07 | Invalid class: new password equals current password | current=Customer@123, new=Customer@123 | HTTP 400 - VALIDATION_FAILED: New password must be different from the current password | HTTP 400 - VALIDATION_FAILED (newPassword) | Pass |
| EP-03-08 | Invalid class: date of birth in the future | dateOfBirth=2027-01-01 | HTTP 400 - VALIDATION_FAILED: Age must be between 10 and 100 years | HTTP 400 - VALIDATION_FAILED (dateOfBirth) | Pass |

_Result: 8 of 8 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr03ProfileBlackBoxTest._

**Table 3-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-03-01 | Age = 9 years 364 days (min - 1 day), today 2026-11-09 | dateOfBirth=2016-11-10 | HTTP 400 - VALIDATION_FAILED: Age must be between 10 and 100 years | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-03-02 | Age = exactly 10 years (min) | dateOfBirth=2016-11-09 | HTTP 200 | HTTP 200 - profile updated | Pass |
| BVA-03-03 | Age = 100 years (max) | dateOfBirth=1926-11-08 | HTTP 200 | HTTP 200 - profile updated | Pass |
| BVA-03-04 | Age = 101 years (max + 1) | dateOfBirth=1925-11-09 | HTTP 400 - VALIDATION_FAILED: Age must be between 10 and 100 years | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-03-05 | City length = 60 (max) | city=60 x 'a' | HTTP 200 | HTTP 200 - profile updated | Pass |
| BVA-03-06 | City length = 61 (max + 1) | city=61 x 'a' | HTTP 400 - VALIDATION_FAILED: City must not exceed 60 characters | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-03-07 | Preferred position length = 30 (max) | position=30 x 'b' | HTTP 200 | HTTP 200 - profile updated | Pass |
| BVA-03-08 | Preferred position length = 31 (max + 1) | position=31 x 'b' | HTTP 400 - VALIDATION_FAILED: Preferred position must not exceed 30 characters | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-03-09 | New password length = 7 (min - 1) | new=Abcdef1 | HTTP 400 - VALIDATION_FAILED: Password must be between 8 and 64 characters | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-03-10 | New password length = 8 (min) | new=Abcdef12 | HTTP 200 - message=Password changed successfully | HTTP 200 - password changed | Pass |

_Result: 10 of 10 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr03ProfileBlackBoxTest._

## FR-04 Browse Available Pitches

**Table 4-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-04-01 | Valid class: anonymous visitor, no filters | GET /api/pitches | HTTP 200 - 5 item(s) | HTTP 200 - 5 active pitches | Pass |
| EP-04-02 | Valid class: inactive pitch exists (Training Ground B) | GET /api/pitches | HTTP 200 - 5 item(s) | HTTP 200 - Training Ground B not listed | Pass |
| EP-04-03 | Valid class: browse for a specific open date | date=2026-11-10 | HTTP 200 - 5 item(s) | HTTP 200 - each pitch shows its number of free slots | Pass |
| EP-04-04 | Invalid class: malformed date | date=2026-13-01 | HTTP 400 - MALFORMED_REQUEST: The request is malformed or contains values in an invalid format | HTTP 400 - MALFORMED_REQUEST | Pass |
| EP-04-05 | Valid class: a pitch is deactivated by the admin | Deactivate Olive Grove Pitch, then GET /api/pitches | HTTP 200 - 4 item(s) | HTTP 200 - 4 pitches | Pass |
| EP-04-06 | Valid class: facility closed on the chosen day, only available pitches requested | Tuesday closed; date=2026-11-10, onlyAvailable=true | HTTP 200 - 0 item(s) | HTTP 200 - 0 pitches | Pass |

_Result: 6 of 6 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr04BrowsePitchesBlackBoxTest._

**Table 4-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-04-01 | Date = today (first bookable day) | date=2026-11-09, onlyAvailable=true | HTTP 200 - 5 item(s) | HTTP 200 - 5 pitches with free slots | Pass |
| BVA-04-02 | Date = yesterday (today - 1) | date=2026-11-08, onlyAvailable=true | HTTP 200 - 0 item(s) | HTTP 200 - 0 pitches (all slots in the past) | Pass |
| BVA-04-03 | Date = today + 30 days (max advance) | date=2026-12-09, onlyAvailable=true | HTTP 200 - 5 item(s) | HTTP 200 - 5 pitches | Pass |
| BVA-04-04 | Date = today + 31 days (max advance + 1) | date=2026-12-10, onlyAvailable=true | HTTP 200 - 0 item(s) | HTTP 200 - 0 pitches (beyond booking horizon) | Pass |

_Result: 4 of 4 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr04BrowsePitchesBlackBoxTest._

## FR-05 Search and Filter Pitches

**Table 5-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-05-01 | Valid class: text matches a pitch name | q=falcon | HTTP 200 - 1 item(s) | HTTP 200 - 1 pitch(es) | Pass |
| EP-05-02 | Valid class: text matches nothing | q=zzz | HTTP 200 - 0 item(s) | HTTP 200 - 0 pitch(es) | Pass |
| EP-05-03 | Valid class: filter by size 5-a-side | size=FIVE_A_SIDE | HTTP 200 - 2 item(s) | HTTP 200 - 2 pitch(es) | Pass |
| EP-05-04 | Valid class: filter by surface natural grass | surface=NATURAL_GRASS | HTTP 200 - 1 item(s) | HTTP 200 - 1 pitch(es) | Pass |
| EP-05-05 | Invalid class: minimum price greater than maximum price | minPrice=50&maxPrice=20 | HTTP 400 - VALIDATION_FAILED: Minimum price cannot exceed maximum price | HTTP 400 - VALIDATION_FAILED (minPrice) | Pass |
| EP-05-06 | Invalid class: negative minimum price | minPrice=-1 | HTTP 400 - VALIDATION_FAILED: Minimum price cannot be negative | HTTP 400 - VALIDATION_FAILED (minPrice) | Pass |
| EP-05-07 | Invalid class: start time given without a date | startTime=18:00 | HTTP 400 - VALIDATION_FAILED: Choose a date when filtering by time | HTTP 400 - VALIDATION_FAILED (date) | Pass |
| EP-05-08 | Invalid class: unknown size value | size=HUGE | HTTP 400 - MALFORMED_REQUEST: The request is malformed or contains values in an invalid format | HTTP 400 - MALFORMED_REQUEST | Pass |
| EP-05-09 | Valid class: only pitches free at a date/time (Eagle Park under maintenance) | date=2026-11-12&startTime=10:00&duration=60&onlyAvailable=true | HTTP 200 - 4 item(s) | HTTP 200 - 4 pitch(es) | Pass |
| EP-05-10 | Valid class: combined size + surface + price filters | size=SEVEN_A_SIDE&surface=ARTIFICIAL_TURF&maxPrice=40 | HTTP 200 - 1 item(s) | HTTP 200 - 1 pitch(es) | Pass |

_Result: 10 of 10 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr05SearchFilterBlackBoxTest._

**Table 5-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-05-01 | Max price = 24.99 (cheapest pitch price - 0.01) | maxPrice=24.99 | HTTP 200 - 0 item(s) | HTTP 200 - 0 pitch(es) | Pass |
| BVA-05-02 | Max price = 25.00 (equal to cheapest pitch price) | maxPrice=25.00 | HTTP 200 - 1 item(s) | HTTP 200 - 1 pitch(es) | Pass |
| BVA-05-03 | Min price = 120.00 (equal to most expensive pitch) | minPrice=120.00 | HTTP 200 - 1 item(s) | HTTP 200 - 1 pitch(es) | Pass |
| BVA-05-04 | Min price = 120.01 (most expensive + 0.01) | minPrice=120.01 | HTTP 200 - 0 item(s) | HTTP 200 - 0 pitch(es) | Pass |
| BVA-05-05 | Duration = 0 (min - 1) | date=2026-11-10&startTime=10:00&duration=0 | HTTP 400 - VALIDATION_FAILED: Duration must be between 1 and 480 minutes | HTTP 400 - VALIDATION_FAILED (duration) | Pass |
| BVA-05-06 | Duration = 1 (min) | date=2026-11-10&startTime=10:00&duration=1 | HTTP 200 - 5 item(s) | HTTP 200 - list returned | Pass |
| BVA-05-07 | Duration = 480 (max) | date=2026-11-10&startTime=10:00&duration=480 | HTTP 200 - 5 item(s) | HTTP 200 - list returned | Pass |
| BVA-05-08 | Duration = 481 (max + 1) | date=2026-11-10&startTime=10:00&duration=481 | HTTP 400 - VALIDATION_FAILED: Duration must be between 1 and 480 minutes | HTTP 400 - VALIDATION_FAILED (duration) | Pass |

_Result: 8 of 8 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr05SearchFilterBlackBoxTest._

## FR-06 View Pitch Details

**Table 6-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-06-01 | Valid class: existing active pitch | GET /api/pitches/{Falcon Arena} | HTTP 200 - name=Falcon Arena, active=true, hourlyPrice=25.0 | HTTP 200 - name, 2 images, 4 facilities, 7-day schedule, 3 pricing rules, 24h cancellation policy | Pass |
| EP-06-02 | Invalid class: pitch id does not exist | GET /api/pitches/999 | HTTP 404 - NOT_FOUND: Pitch not found | HTTP 404 - NOT_FOUND | Pass |
| EP-06-03 | Invalid class: inactive pitch requested publicly | GET /api/pitches/{Training Ground B} | HTTP 404 - NOT_FOUND: Pitch not found | HTTP 404 - NOT_FOUND | Pass |
| EP-06-04 | Valid class: inactive pitch requested by administrator | GET /api/admin/pitches/{Training Ground B} as admin | HTTP 200 - name=Training Ground B, active=false, hourlyPrice=35.0 | HTTP 200 - details with active=false | Pass |
| EP-06-05 | Invalid class: non-numeric id | GET /api/pitches/abc | HTTP 400 - MALFORMED_REQUEST: The request is malformed or contains values in an invalid format | HTTP 400 - MALFORMED_REQUEST | Pass |
| EP-06-06 | Valid class: weekly schedule combines pitch and facility hours | GET /api/pitches/{Eagle Park} (pitch 09-22, facility Friday 10-23) | HTTP 200 - name=Eagle Park, active=true, hourlyPrice=45.0 | HTTP 200 - Friday shown as 10:00-22:00 | Pass |

_Result: 6 of 6 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr06PitchDetailsBlackBoxTest._

**Table 6-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-06-01 | Pitch id = 1 (lowest existing id) | GET /api/pitches/1 | HTTP 200 - name=Falcon Arena, active=true, hourlyPrice=25.0 | HTTP 200 - Falcon Arena | Pass |
| BVA-06-02 | Pitch id = 0 (lowest id - 1) | GET /api/pitches/0 | HTTP 404 - NOT_FOUND: Pitch not found | HTTP 404 - NOT_FOUND | Pass |
| BVA-06-03 | Pitch id = 6 (highest existing id, inactive pitch) via admin | GET /api/admin/pitches/6 | HTTP 200 - name=Training Ground B, active=false, hourlyPrice=35.0 | HTTP 200 - Training Ground B | Pass |
| BVA-06-04 | Pitch id = 7 (highest id + 1) via admin | GET /api/admin/pitches/7 | HTTP 404 - NOT_FOUND: Pitch not found | HTTP 404 - NOT_FOUND | Pass |

_Result: 4 of 4 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr06PitchDetailsBlackBoxTest._

## FR-07 View Available Time Slots

**Table 7-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-07-01 | Valid class: open future day without bookings | Falcon Arena, date=2026-11-10 | HTTP 200 | HTTP 200 - 30 slots (08:00-23:00), all AVAILABLE | Pass |
| EP-07-02 | Valid class: day with an existing 90-minute booking | Booking 18:00-19:30 exists; Falcon Arena, date=2026-11-10 | HTTP 200 | HTTP 200 - 3 slots BOOKED, 27 AVAILABLE | Pass |
| EP-07-03 | Valid class: day with a maintenance period | Eagle Park, date=2026-11-12 (maintenance 09:00-13:00) | HTTP 200 | HTTP 200 - 8 slots BLOCKED | Pass |
| EP-07-04 | Valid class: facility closed that weekday | Sunday closed; Falcon Arena, date=2026-11-15 | HTTP 200 - message=The facility is closed on this day | HTTP 200 - open=false, no slots | Pass |
| EP-07-05 | Invalid class: date parameter missing | GET /api/pitches/{id}/availability | HTTP 400 - MALFORMED_REQUEST: The request is malformed or contains values in an invalid format | HTTP 400 - MALFORMED_REQUEST | Pass |
| EP-07-06 | Invalid class: inactive pitch | Training Ground B, date=2026-11-10 | HTTP 404 - NOT_FOUND: Pitch not found | HTTP 404 - NOT_FOUND | Pass |

_Result: 6 of 6 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr07ViewSlotsBlackBoxTest._

**Table 7-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-07-01 | Slot start = now (08:00) vs now + 30 min lead time (08:30) | Falcon Arena, date=2026-11-09, now=08:00 | HTTP 200 | HTTP 200 - 08:00 PAST, 08:30 AVAILABLE | Pass |
| BVA-07-02 | Date = yesterday (today - 1) | Falcon Arena, date=2026-11-08 | HTTP 200 - message=No available slots on this day | HTTP 200 - every slot PAST | Pass |
| BVA-07-03 | Date = today + 30 days (max advance) | Falcon Arena, date=2026-12-09 | HTTP 200 | HTTP 200 - slots AVAILABLE | Pass |
| BVA-07-04 | Date = today + 31 days (max advance + 1) | Falcon Arena, date=2026-12-10 | HTTP 200 - message=No available slots on this day | HTTP 200 - every slot PAST (beyond the booking horizon) | Pass |
| BVA-07-05 | First slot = opening time, last slot ends at closing time | Falcon Arena (08:00-23:00), date=2026-11-10 | HTTP 200 | HTTP 200 - first slot 08:00, last slot 22:30-23:00 | Pass |

_Result: 5 of 5 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr07ViewSlotsBlackBoxTest._

## FR-08 Create a Reservation

**Table 8-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-08-01 | Valid class: customer books a free slot | Falcon Arena, 2026-11-10 18:00, 60 min | HTTP 201 - reference=FP-261110-JS3MB, status=PENDING, totalPrice=28.75 | HTTP 201 - status PENDING, reference FP-261110-XXXXX | Pass |
| EP-08-02 | Invalid class: not logged in | No token; Falcon Arena, 2026-11-10 18:00, 60 min | HTTP 401 - UNAUTHORIZED: Authentication is required. Please log in. | HTTP 401 - UNAUTHORIZED | Pass |
| EP-08-03 | Invalid class: staff (non-customer) account | Admin token; Falcon Arena, 2026-11-10 18:00 | HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN | Pass |
| EP-08-04 | Invalid class: required field missing | startTime omitted | HTTP 400 - VALIDATION_FAILED: Start time is required | HTTP 400 - VALIDATION_FAILED (startTime) | Pass |
| EP-08-05 | Invalid class: pitch is inactive | Training Ground B, 2026-11-10 10:00, 60 min | HTTP 422 - PITCH_INACTIVE: This pitch is currently not accepting bookings | HTTP 422 - PITCH_INACTIVE | Pass |
| EP-08-06 | Invalid class: pitch does not exist | pitchId=999 | HTTP 404 - NOT_FOUND: Pitch not found | HTTP 404 - NOT_FOUND | Pass |
| EP-08-07 | Invalid class: start time not on a 30-minute boundary | startTime=10:15 | HTTP 400 - INVALID_START_TIME: Start time must align to 30-minute slots | HTTP 400 - INVALID_START_TIME | Pass |
| EP-08-08 | Invalid class: before the pitch opens | Eagle Park (opens 09:00), startTime=08:00 | HTTP 422 - OUTSIDE_OPERATING_HOURS: The booking must be within operating hours (09:00 - 22:00) | HTTP 422 - OUTSIDE_OPERATING_HOURS | Pass |
| EP-08-09 | Valid class: auto-confirm policy enabled | booking.auto-confirm=true; valid request | HTTP 201 - reference=FP-261110-QT3CN, status=CONFIRMED, totalPrice=28.75 | HTTP 201 - status CONFIRMED | Pass |
| EP-08-10 | Invalid class: notes longer than 500 characters | notes=501 chars | HTTP 400 - VALIDATION_FAILED: Notes must not exceed 500 characters | HTTP 400 - VALIDATION_FAILED (notes) | Pass |
| EP-08-11 | Invalid class: duration not a multiple of 30 | duration=75 | HTTP 400 - INVALID_DURATION: Duration must be in steps of 30 minutes | HTTP 400 - INVALID_DURATION | Pass |

_Result: 11 of 11 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr08CreateReservationBlackBoxTest._

**Table 8-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-08-01 | Duration = 30 (min 60 - one step) | duration=30 | HTTP 400 - INVALID_DURATION: Duration must be between 60 and 180 minutes | HTTP 400 - INVALID_DURATION | Pass |
| BVA-08-02 | Duration = 60 (min) | duration=60 | HTTP 201 - reference=FP-261110-Y566E, status=PENDING, totalPrice=20.0 | HTTP 201 - booking created | Pass |
| BVA-08-03 | Duration = 180 (max) | duration=180 | HTTP 201 - reference=FP-261110-FTNCK, status=PENDING, totalPrice=65.0 | HTTP 201 - booking created | Pass |
| BVA-08-04 | Duration = 210 (max + one step) | duration=210 | HTTP 400 - INVALID_DURATION: Duration must be between 60 and 180 minutes | HTTP 400 - INVALID_DURATION | Pass |
| BVA-08-05 | Start = now (lead time 0 < 30 min) | date=2026-11-09, startTime=08:00 (now 08:00) | HTTP 422 - BOOKING_IN_PAST: Bookings must start at least 30 minutes from now | HTTP 422 - BOOKING_IN_PAST | Pass |
| BVA-08-06 | Start = now + 30 min (minimum lead time) | date=2026-11-09, startTime=08:30 | HTTP 201 - reference=FP-261109-DKWPS, status=PENDING, totalPrice=20.0 | HTTP 201 - booking created | Pass |
| BVA-08-07 | Date = today + 30 days (max advance) | date=2026-12-09 | HTTP 201 - reference=FP-261209-VRM7P, status=PENDING, totalPrice=20.0 | HTTP 201 - booking created | Pass |
| BVA-08-08 | Date = today + 31 days (max advance + 1) | date=2026-12-10 | HTTP 422 - BEYOND_HORIZON: Bookings can be made at most 30 days in advance | HTTP 422 - BEYOND_HORIZON | Pass |
| BVA-08-09 | End time = closing time 23:00 | startTime=22:00, duration=60 | HTTP 201 - reference=FP-261110-JML4V, status=PENDING, totalPrice=25.0 | HTTP 201 - booking created | Pass |
| BVA-08-10 | End time = closing time + 30 min | startTime=22:30, duration=60 | HTTP 422 - OUTSIDE_OPERATING_HOURS: The booking must be within operating hours (08:00 - 23:00) | HTTP 422 - OUTSIDE_OPERATING_HOURS | Pass |

_Result: 10 of 10 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr08CreateReservationBlackBoxTest._

## FR-09 Calculate Booking Price

**Table 9-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-09-01 | Valid class: weekday afternoon, no rule applies (standard rate 25.00/h) | Falcon Arena, 2026-11-10 14:00, 60 min | HTTP 200 - totalPrice=25.0, available=true, message=This slot is available | HTTP 200 - totalPrice=25.00 | Pass |
| EP-09-02 | Valid class: weekend rate (+20%) | Falcon Arena, 2026-11-14 14:00, 60 min | HTTP 200 - totalPrice=30.0, available=true, message=This slot is available | HTTP 200 - totalPrice=30.00 | Pass |
| EP-09-03 | Valid class: peak hours (+15%) | Falcon Arena, 2026-11-10 19:00, 60 min | HTTP 200 - totalPrice=28.75, available=true, message=This slot is available | HTTP 200 - totalPrice=28.75 | Pass |
| EP-09-04 | Valid class: weekend and peak combined (+35%) | Falcon Arena, 2026-11-13 19:00, 60 min | HTTP 200 - totalPrice=33.75, available=true, message=This slot is available | HTTP 200 - totalPrice=33.75 | Pass |
| EP-09-05 | Valid class: promotional discount (-20%) | Falcon Arena, 2026-11-10 09:00, 60 min | HTTP 200 - totalPrice=20.0, available=true, message=This slot is available | HTTP 200 - totalPrice=20.00 | Pass |
| EP-09-06 | Valid class: different pitch price (Royal Stadium 120.00/h), 2 hours | Royal Stadium, 2026-11-10 14:00, 120 min | HTTP 200 - totalPrice=240.0, available=true, message=This slot is available | HTTP 200 - totalPrice=240.00 | Pass |
| EP-09-07 | Invalid class: duration not allowed | Falcon Arena, 2026-11-10 14:00, 45 min | HTTP 400 - INVALID_DURATION: Duration must be between 60 and 180 minutes | HTTP 400 - INVALID_DURATION | Pass |
| EP-09-08 | Valid class: created booking stores the calculated price | Book Falcon Arena, 2026-11-13 19:00, 60 min | HTTP 201 - reference=FP-261113-N9UZM, status=PENDING, totalPrice=33.75 | HTTP 201 - totalPrice=33.75 (same as quote) | Pass |
| EP-09-09 | Valid class: pitch-specific rule added by admin (+10%) | Falcon Arena, 2026-11-10 14:00, 60 min | HTTP 200 - totalPrice=27.5, available=true, message=This slot is available | HTTP 200 - totalPrice=27.50 | Pass |

_Result: 9 of 9 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr09CalculatePriceBlackBoxTest._

**Table 9-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-09-01 | Ends exactly when peak starts (17:00-18:00) | Falcon Arena, 2026-11-10 17:00, 60 min | HTTP 200 - totalPrice=25.0, available=true, message=This slot is available | HTTP 200 - totalPrice=25.00 | Pass |
| BVA-09-02 | Last 30 min inside peak (17:30-18:30) | Falcon Arena, 2026-11-10 17:30, 60 min | HTTP 200 - totalPrice=26.88, available=true, message=This slot is available | HTTP 200 - totalPrice=26.88 | Pass |
| BVA-09-03 | First 30 min inside peak (21:30-22:30) | Falcon Arena, 2026-11-10 21:30, 60 min | HTTP 200 - totalPrice=26.88, available=true, message=This slot is available | HTTP 200 - totalPrice=26.88 | Pass |
| BVA-09-04 | Starts exactly when peak ends (22:00-23:00) | Falcon Arena, 2026-11-10 22:00, 60 min | HTTP 200 - totalPrice=25.0, available=true, message=This slot is available | HTTP 200 - totalPrice=25.00 | Pass |
| BVA-09-05 | Promotion covers first 30 min only (11:30-12:30) | Falcon Arena, 2026-11-10 11:30, 60 min | HTTP 200 - totalPrice=22.5, available=true, message=This slot is available | HTTP 200 - totalPrice=22.50 | Pass |
| BVA-09-06 | Starts exactly when promotion ends (12:00-13:00) | Falcon Arena, 2026-11-10 12:00, 60 min | HTTP 200 - totalPrice=25.0, available=true, message=This slot is available | HTTP 200 - totalPrice=25.00 | Pass |
| BVA-09-07 | Thursday = last promotion weekday | Falcon Arena, 2026-11-12 10:00, 60 min | HTTP 200 - totalPrice=20.0, available=true, message=This slot is available | HTTP 200 - totalPrice=20.00 | Pass |
| BVA-09-08 | Friday = first weekend day (weekend rate, no promotion) | Falcon Arena, 2026-11-13 10:00, 60 min | HTTP 200 - totalPrice=30.0, available=true, message=This slot is available | HTTP 200 - totalPrice=30.00 | Pass |
| BVA-09-09 | Duration = 180 (max), no rules | Falcon Arena, 2026-11-10 13:00, 180 min | HTTP 200 - totalPrice=75.0, available=true, message=This slot is available | HTTP 200 - totalPrice=75.00 | Pass |
| BVA-09-10 | Duration = 60 (min), no rules | Falcon Arena, 2026-11-10 13:00, 60 min | HTTP 200 - totalPrice=25.0, available=true, message=This slot is available | HTTP 200 - totalPrice=25.00 | Pass |

_Result: 10 of 10 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr09CalculatePriceBlackBoxTest._

## FR-10 Prevent Overlapping Reservations

**Table 10-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-10-01 | Invalid class: identical slot already booked | Existing 18:00-19:00; new Falcon Arena 18:00, 60 min | HTTP 409 - SLOT_UNAVAILABLE: The selected time overlaps an existing reservation. Please choose another slot. | HTTP 409 - SLOT_UNAVAILABLE | Pass |
| EP-10-02 | Invalid class: new booking starts inside an existing one | Existing 18:00-19:00; new 18:30, 90 min | HTTP 409 - SLOT_UNAVAILABLE: The selected time overlaps an existing reservation. Please choose another slot. | HTTP 409 - SLOT_UNAVAILABLE | Pass |
| EP-10-03 | Invalid class: new booking fully encloses an existing one | Existing 18:00-19:00; new 17:30, 120 min | HTTP 409 - SLOT_UNAVAILABLE: The selected time overlaps an existing reservation. Please choose another slot. | HTTP 409 - SLOT_UNAVAILABLE | Pass |
| EP-10-04 | Valid class: same time on a different pitch | Existing Falcon 18:00-19:00; new Night Owl Dome 18:00, 60 min | HTTP 201 - reference=FP-261110-WAL49, status=PENDING, totalPrice=34.5 | HTTP 201 - booking created | Pass |
| EP-10-05 | Valid class: overlapping booking was cancelled | Cancelled booking 18:00-19:00; new 18:00, 60 min | HTTP 201 - reference=FP-261110-MAXSX, status=PENDING, totalPrice=28.75 | HTTP 201 - booking created | Pass |
| EP-10-06 | Invalid class: overlaps a maintenance period | Eagle Park maintenance 2026-11-12 09:00-13:00; new 10:00, 60 min | HTTP 409 - SLOT_BLOCKED: The pitch is unavailable during the selected time (maintenance: Turf grooming and line re-marking) | HTTP 409 - SLOT_BLOCKED | Pass |
| EP-10-07 | Valid class: overlapping booking was rejected | Rejected booking 18:00-19:00; new 18:00, 60 min | HTTP 201 - reference=FP-261110-SZSBM, status=PENDING, totalPrice=28.75 | HTTP 201 - booking created | Pass |
| EP-10-08 | Invalid class: 8 customers request the same slot simultaneously | 8 parallel POST /api/bookings, Royal Stadium 2026-11-10 20:00, 60 min | HTTP 201 - 1 created, 7 conflicts | Exactly 1 booking created (HTTP 201), 7 rejected (HTTP 409); 1 row stored | Pass |
| EP-10-09 | Invalid class: price quote requested for an occupied slot | GET quote Falcon Arena 2026-11-10 18:00, 60 min (taken) | HTTP 200 - totalPrice=28.75, available=false, message=The selected time overlaps an existing reservation. Please choose another slot. | HTTP 200 - available=false with conflict message | Pass |

_Result: 9 of 9 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr10PreventOverlapBlackBoxTest._

**Table 10-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-10-01 | New end = existing start (touching, no overlap) | Existing 18:00-19:00; new 17:00-18:00 | HTTP 201 - reference=FP-261110-CXZQJ, status=PENDING, totalPrice=25.0 | HTTP 201 - booking created | Pass |
| BVA-10-02 | New end = existing start + 30 min (overlap 30 min) | Existing 18:00-19:00; new 17:30-18:30 | HTTP 409 - SLOT_UNAVAILABLE: The selected time overlaps an existing reservation. Please choose another slot. | HTTP 409 - SLOT_UNAVAILABLE | Pass |
| BVA-10-03 | New start = existing end (touching, no overlap) | Existing 18:00-19:00; new 19:00-20:00 | HTTP 201 - reference=FP-261110-SWDQE, status=PENDING, totalPrice=28.75 | HTTP 201 - booking created | Pass |
| BVA-10-04 | New start = existing end - 30 min (overlap 30 min) | Existing 18:00-19:00; new 18:30-19:30 | HTTP 409 - SLOT_UNAVAILABLE: The selected time overlaps an existing reservation. Please choose another slot. | HTTP 409 - SLOT_UNAVAILABLE | Pass |
| BVA-10-05 | New start = maintenance end (13:00) | Eagle Park maintenance 09:00-13:00; new 13:00-14:00 | HTTP 201 - reference=FP-261112-V6S7U, status=PENDING, totalPrice=45.0 | HTTP 201 - booking created | Pass |
| BVA-10-06 | New start = maintenance end - 30 min | Eagle Park maintenance 09:00-13:00; new 12:30-13:30 | HTTP 409 - SLOT_BLOCKED: The pitch is unavailable during the selected time (maintenance: Turf grooming and line re-marking) | HTTP 409 - SLOT_BLOCKED | Pass |

_Result: 6 of 6 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr10PreventOverlapBlackBoxTest._

## FR-11 View Booking History

**Table 11-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-11-01 | Valid class: all bookings | scope=ALL (3 bookings exist) | HTTP 200 - 3 item(s) | HTTP 200 - 3 booking(s) | Pass |
| EP-11-02 | Valid class: upcoming bookings | scope=UPCOMING | HTTP 200 - 1 item(s) | HTTP 200 - 1 booking(s) | Pass |
| EP-11-03 | Valid class: previous bookings | scope=PAST | HTTP 200 - 1 item(s) | HTTP 200 - 1 booking(s) | Pass |
| EP-11-04 | Valid class: cancelled bookings | scope=CANCELLED | HTTP 200 - 1 item(s) | HTTP 200 - 1 booking(s) | Pass |
| EP-11-05 | Invalid class: another customer's booking reference | Lina requests Ahmad's reference | HTTP 404 - NOT_FOUND: Booking not found | HTTP 404 - NOT_FOUND (existence not revealed) | Pass |
| EP-11-06 | Invalid class: unknown scope value | scope=FUTURE | HTTP 400 - MALFORMED_REQUEST: The request is malformed or contains values in an invalid format | HTTP 400 - MALFORMED_REQUEST | Pass |
| EP-11-07 | Invalid class: not logged in | GET /api/bookings/my without token | HTTP 401 - UNAUTHORIZED: Authentication is required. Please log in. | HTTP 401 - UNAUTHORIZED | Pass |
| EP-11-08 | Valid class: own booking by reference (lower case) | GET /api/bookings/fp-261111-y6exz | HTTP 200 - reference=FP-261111-Y6EXZ, status=PENDING, totalPrice=28.75 | HTTP 200 - booking details with payment | Pass |

_Result: 8 of 8 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr11BookingHistoryBlackBoxTest._

**Table 11-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-11-01 | Confirmed booking ends exactly now (07:00-08:00, now 08:00) | scope=PAST | HTTP 200 - 1 item(s) | HTTP 200 - 1 booking(s) | Pass |
| BVA-11-02 | Confirmed booking ends 30 min after now (07:30-08:30) | scope=UPCOMING | HTTP 200 - 1 item(s) | HTTP 200 - 1 booking(s) | Pass |
| BVA-11-03 | Customer with zero bookings (minimum) | Lina, scope=ALL | HTTP 200 - 0 item(s) | HTTP 200 - 0 booking(s) | Pass |
| BVA-11-04 | Customer with exactly one booking (minimum + 1) | Ahmad, scope=ALL | HTTP 200 - 1 item(s) | HTTP 200 - 1 booking(s) | Pass |

_Result: 4 of 4 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr11BookingHistoryBlackBoxTest._

## FR-12 Cancel a Booking

**Table 12-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-12-01 | Valid class: own pending booking, before the deadline | Booking 2026-11-12 18:00 (PENDING) | HTTP 200 - reference=FP-261112-DSP8A, status=CANCELLED, totalPrice=28.75 | HTTP 200 - status CANCELLED | Pass |
| EP-12-02 | Valid class: own confirmed booking, before the deadline, no reason | Booking 2026-11-12 18:00 (CONFIRMED) | HTTP 200 - reference=FP-261112-XHRXC, status=CANCELLED, totalPrice=28.75 | HTTP 200 - status CANCELLED | Pass |
| EP-12-03 | Invalid class: booking already cancelled | Cancel the same booking twice | HTTP 409 - INVALID_STATUS_TRANSITION: Only pending or confirmed bookings can be cancelled (current status: CANCELLED) | HTTP 409 - INVALID_STATUS_TRANSITION | Pass |
| EP-12-04 | Invalid class: booking belongs to another customer | Lina cancels Ahmad's booking | HTTP 404 - NOT_FOUND: Booking not found | HTTP 404 - NOT_FOUND | Pass |
| EP-12-05 | Invalid class: less than 24 hours before start | Booking today 18:00 (10 h ahead) | HTTP 422 - CANCELLATION_DEADLINE_PASSED: Bookings can only be cancelled at least 24 hours before the start time. Please contact the facility. | HTTP 422 - CANCELLATION_DEADLINE_PASSED | Pass |
| EP-12-06 | Invalid class: booking already completed | Completed booking from 2026-11-02 | HTTP 409 - INVALID_STATUS_TRANSITION: Only pending or confirmed bookings can be cancelled (current status: COMPLETED) | HTTP 409 - INVALID_STATUS_TRANSITION | Pass |
| EP-12-07 | Valid class: cancelled slot can be booked again | Lina books 2026-11-12 18:00 after cancellation | HTTP 201 - reference=FP-261112-G4N4A, status=PENDING, totalPrice=28.75 | HTTP 201 - booking created | Pass |
| EP-12-08 | Invalid class: unknown booking reference | reference=FP-000000-XXXXX | HTTP 404 - NOT_FOUND: Booking not found | HTTP 404 - NOT_FOUND | Pass |

_Result: 8 of 8 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr12CancelBookingBlackBoxTest._

**Table 12-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-12-01 | Time before start = 24 h (exactly the deadline) | Booking 2026-11-10 08:00 | HTTP 200 - reference=FP-261110-XP5VK, status=CANCELLED, totalPrice=20.0 | HTTP 200 - cancelled | Pass |
| BVA-12-02 | Time before start = 23 h 30 min (deadline - 30 min) | Booking 2026-11-10 07:30 | HTTP 422 - CANCELLATION_DEADLINE_PASSED: Bookings can only be cancelled at least 24 hours before the start time. Please contact the facility. | HTTP 422 - CANCELLATION_DEADLINE_PASSED | Pass |
| BVA-12-03 | Time before start = 24 h 30 min (deadline + 30 min) | Booking 2026-11-10 08:30 | HTTP 200 - reference=FP-261110-GERYF, status=CANCELLED, totalPrice=20.0 | HTTP 200 - cancelled | Pass |
| BVA-12-04 | Reason length = 500 (max) | reason=500 chars | HTTP 200 - reference=FP-261112-VYV43, status=CANCELLED, totalPrice=28.75 | HTTP 200 - cancelled | Pass |
| BVA-12-05 | Reason length = 501 (max + 1) | reason=501 chars | HTTP 400 - VALIDATION_FAILED: Reason must not exceed 500 characters | HTTP 400 - VALIDATION_FAILED (reason) | Pass |

_Result: 5 of 5 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr12CancelBookingBlackBoxTest._

## FR-13 Notifications

**Table 13-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-13-01 | Valid class: customer lists notifications | GET /api/notifications (2 seeded: welcome + announcement) | HTTP 200 - 2 item(s) | HTTP 200 - 2 notifications | Pass |
| EP-13-02 | Valid class: booking created | Create booking, then list notifications | HTTP 200 - 3 item(s) | HTTP 200 - list contains BOOKING_CREATED | Pass |
| EP-13-03 | Valid class: booking confirmed by staff | Admin confirms booking, customer lists notifications | HTTP 200 - 4 item(s) | HTTP 200 - list contains BOOKING_CONFIRMED | Pass |
| EP-13-04 | Valid class: mark own notification as read | POST /api/notifications/{own id}/read | HTTP 200 - message=Enjoy 20% off all bookings from 08:00 to 12:00, Sunday to Thursday. | HTTP 200 - read=true | Pass |
| EP-13-05 | Invalid class: notification belongs to another user | Lina marks Ahmad's notification | HTTP 404 - NOT_FOUND: Notification not found | HTTP 404 - NOT_FOUND | Pass |
| EP-13-06 | Valid class: mark all as read | 2 unread (announcement + booking), POST read-all | HTTP 200 - updated=2 | HTTP 200 - updated=2, unread count becomes 0 | Pass |
| EP-13-07 | Valid class: admin sends an announcement | title=Pitch upgrade, message=37 chars | HTTP 200 - recipients=8 | HTTP 200 - recipients=8 (all active customers) | Pass |
| EP-13-08 | Invalid class: employee without admin role | staff@fpms.local sends announcement | HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN | Pass |
| EP-13-09 | Invalid class: not logged in | GET /api/notifications without token | HTTP 401 - UNAUTHORIZED: Authentication is required. Please log in. | HTTP 401 - UNAUTHORIZED | Pass |

_Result: 9 of 9 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr13NotificationsBlackBoxTest._

**Table 13-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-13-01 | Announcement title length = 2 (min - 1) | title=Hi | HTTP 400 - VALIDATION_FAILED: Title must be between 3 and 150 characters | HTTP 400 - VALIDATION_FAILED (title) | Pass |
| BVA-13-02 | Announcement title length = 3 (min) | title=Hey | HTTP 200 - recipients=8 | HTTP 200 - sent | Pass |
| BVA-13-03 | Announcement title length = 150 (max) | title=150 chars | HTTP 200 - recipients=8 | HTTP 200 - sent | Pass |
| BVA-13-04 | Announcement title length = 151 (max + 1) | title=151 chars | HTTP 400 - VALIDATION_FAILED: Title must be between 3 and 150 characters | HTTP 400 - VALIDATION_FAILED (title) | Pass |
| BVA-13-05 | Announcement message length = 4 (min - 1) | message=abcd | HTTP 400 - VALIDATION_FAILED: Message must be between 5 and 1000 characters | HTTP 400 - VALIDATION_FAILED (message) | Pass |
| BVA-13-06 | Announcement message length = 5 (min) | message=abcde | HTTP 200 - recipients=8 | HTTP 200 - sent | Pass |
| BVA-13-07 | Announcement message length = 1000 (max) | message=1000 chars | HTTP 200 - recipients=8 | HTTP 200 - sent | Pass |
| BVA-13-08 | Announcement message length = 1001 (max + 1) | message=1001 chars | HTTP 400 - VALIDATION_FAILED: Message must be between 5 and 1000 characters | HTTP 400 - VALIDATION_FAILED (message) | Pass |

_Result: 8 of 8 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr13NotificationsBlackBoxTest._

## FR-14 Administrator Login and Role-Based Access Control

**Table 14-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-14-01 | Valid class: administrator opens the dashboard | GET /api/admin/dashboard as admin | HTTP 200 | HTTP 200 - dashboard statistics | Pass |
| EP-14-02 | Invalid class: customer requests an admin endpoint | GET /api/admin/dashboard as customer | HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN | Pass |
| EP-14-03 | Invalid class: no token | GET /api/admin/dashboard without token | HTTP 401 - UNAUTHORIZED: Authentication is required. Please log in. | HTTP 401 - UNAUTHORIZED | Pass |
| EP-14-04 | Valid class: employee with VIEW_BOOKINGS | GET /api/admin/dashboard as staff@fpms.local | HTTP 200 | HTTP 200 - dashboard statistics | Pass |
| EP-14-05 | Invalid class: employee lacks VIEW_REPORTS | GET /api/admin/reports as staff@fpms.local | HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN | Pass |
| EP-14-06 | Invalid class: employee lacks MANAGE_BOOKINGS | reception@fpms.local confirms a booking | HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN | Pass |
| EP-14-07 | Invalid class: employee calls an admin-only endpoint | POST /api/admin/pitches as staff | HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN | Pass |
| EP-14-08 | Invalid class: token signature tampered | admin token with modified signature | HTTP 401 - UNAUTHORIZED: Authentication is required. Please log in. | HTTP 401 - UNAUTHORIZED | Pass |
| EP-14-09 | Invalid class: employee deactivated while holding a valid token | staff token used after deactivation | HTTP 401 - UNAUTHORIZED: Authentication is required. Please log in. | HTTP 401 - UNAUTHORIZED | Pass |
| EP-14-10 | Valid class: admin creates an employee with permissions | POST /api/admin/employees role=EMPLOYEE, permissions=[VIEW_BOOKINGS] | HTTP 201 - email=clerk@fpms.local, role=EMPLOYEE | HTTP 201 - employee created | Pass |
| EP-14-11 | Invalid class: admin deactivates own account | PATCH /api/admin/employees/{own id}/status | HTTP 422 - CANNOT_DEACTIVATE_SELF: You cannot deactivate your own account | HTTP 422 - CANNOT_DEACTIVATE_SELF | Pass |

_Result: 11 of 11 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr14AdminAccessBlackBoxTest._

**Table 14-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-14-01 | Employee permissions = 0 | GET /api/admin/bookings | HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN | Pass |
| BVA-14-02 | Employee permissions = 1 (exactly the required one) | GET /api/admin/bookings | HTTP 200 - totalItems=0 | HTTP 200 - bookings page | Pass |
| BVA-14-03 | Employee permissions = 6 of 7 (all except VIEW_REPORTS) | GET /api/admin/reports | HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN | Pass |
| BVA-14-04 | Employee permissions = 7 of 7 | GET /api/admin/reports | HTTP 200 | HTTP 200 - report | Pass |
| BVA-14-05 | Admin failed logins = 5 (lock threshold) | 5 wrong passwords then Admin@123 | HTTP 423 - ACCOUNT_LOCKED: Too many failed attempts. The account is locked until 08:15. | HTTP 423 - ACCOUNT_LOCKED | Pass |

_Result: 5 of 5 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr14AdminAccessBlackBoxTest._

## FR-15 Manage Pitches

**Table 15-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-15-01 | Valid class: all pitch fields valid | name=Practice Cage, 5-a-side, capacity 12, 30.00/h, 09:00-21:00 | HTTP 201 - name=Practice Cage, active=true, hourlyPrice=30.0 | HTTP 201 - pitch created | Pass |
| EP-15-02 | Invalid class: name already used | name=falcon arena (case-insensitive duplicate) | HTTP 400 - VALIDATION_FAILED: A pitch with this name already exists | HTTP 400 - VALIDATION_FAILED (name) | Pass |
| EP-15-03 | Invalid class: size missing | size=null | HTTP 400 - VALIDATION_FAILED: Pitch size is required | HTTP 400 - VALIDATION_FAILED (size) | Pass |
| EP-15-04 | Valid class: update hourly price | Falcon Arena hourlyPrice 25.00 -> 27.50 | HTTP 200 - name=Falcon Arena, active=true, hourlyPrice=27.5 | HTTP 200 - hourlyPrice=27.50 | Pass |
| EP-15-05 | Valid class: deactivate a pitch | PATCH status enabled=false (Royal Stadium) | HTTP 200 - name=Royal Stadium, active=false, hourlyPrice=120.0 | HTTP 200 - active=false; booking it is refused | Pass |
| EP-15-06 | Valid class: delete a pitch without bookings | DELETE new pitch | HTTP 204 | HTTP 204 - deleted | Pass |
| EP-15-07 | Invalid class: pitch has upcoming bookings | DELETE Falcon Arena (booking 2026-11-12) | HTTP 409 - PITCH_HAS_UPCOMING_BOOKINGS: This pitch has upcoming reservations. Cancel or complete them before deleting. | HTTP 409 - PITCH_HAS_UPCOMING_BOOKINGS | Pass |
| EP-15-08 | Invalid class: pitch has booking history only | DELETE Olive Grove Pitch (completed booking) | HTTP 409 - PITCH_HAS_HISTORY: This pitch has booking history that must be kept for reports. Deactivate it instead. | HTTP 409 - PITCH_HAS_HISTORY | Pass |
| EP-15-09 | Valid class: upload PNG image | file=pitch.png (PNG signature) | HTTP 201 | HTTP 201 - image stored under /uploads/ | Pass |
| EP-15-10 | Invalid class: upload a non-image file | file=notes.txt (text/plain) | HTTP 400 - UNSUPPORTED_FILE_TYPE: Only JPEG, PNG and WEBP images are allowed | HTTP 400 - UNSUPPORTED_FILE_TYPE | Pass |
| EP-15-11 | Invalid class: text content declared as image/png | file=fake.png with text bytes | HTTP 400 - UNSUPPORTED_FILE_TYPE: The file content is not a valid image | HTTP 400 - UNSUPPORTED_FILE_TYPE | Pass |
| EP-15-12 | Invalid class: closing time before opening time | open=20:00, close=09:00 | HTTP 400 - VALIDATION_FAILED: Closing time must be after opening time | HTTP 400 - VALIDATION_FAILED (closeTime) | Pass |

_Result: 12 of 12 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr15ManagePitchesBlackBoxTest._

**Table 15-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-15-01 | Hourly price = 9.99 (min - 0.01) | hourlyPrice=9.99 | HTTP 400 - VALIDATION_FAILED: Hourly price must be between 10.00 and 1000.00 | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-15-02 | Hourly price = 10.00 (min) | hourlyPrice=10.00 | HTTP 201 - name=Price Min, active=true, hourlyPrice=10.0 | HTTP 201 - created | Pass |
| BVA-15-03 | Hourly price = 1000.00 (max) | hourlyPrice=1000.00 | HTTP 201 - name=Price Max, active=true, hourlyPrice=1000.0 | HTTP 201 - created | Pass |
| BVA-15-04 | Hourly price = 1000.01 (max + 0.01) | hourlyPrice=1000.01 | HTTP 400 - VALIDATION_FAILED: Hourly price must be between 10.00 and 1000.00 | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-15-05 | Capacity = 9 for 5-a-side (min 10 - 1) | capacity=9 | HTTP 400 - VALIDATION_FAILED: Capacity for a 5-a-side pitch must be between 10 and 30 players | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-15-06 | Capacity = 10 for 5-a-side (min) | capacity=10 | HTTP 201 - name=Cap Min, active=true, hourlyPrice=30.0 | HTTP 201 - created | Pass |
| BVA-15-07 | Capacity = 30 (max) | capacity=30 | HTTP 201 - name=Cap Max, active=true, hourlyPrice=30.0 | HTTP 201 - created | Pass |
| BVA-15-08 | Capacity = 31 (max + 1) | capacity=31 | HTTP 400 - VALIDATION_FAILED: Capacity for a 5-a-side pitch must be between 10 and 30 players | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-15-09 | Name length = 2 (min - 1) | name=AB | HTTP 400 - VALIDATION_FAILED: Name must be between 3 and 100 characters | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-15-10 | Name length = 3 (min) | name=ABC | HTTP 201 - name=ABC, active=true, hourlyPrice=30.0 | HTTP 201 - created | Pass |
| BVA-15-11 | Opening period = 30 min (min 60 - 30) | open=09:00, close=09:30 | HTTP 400 - VALIDATION_FAILED: The pitch must be open for at least 60 minutes | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-15-12 | Opening period = 60 min (min) | open=09:00, close=10:00 | HTTP 201 - name=One Hour, active=true, hourlyPrice=30.0 | HTTP 201 - created | Pass |

_Result: 12 of 12 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr15ManagePitchesBlackBoxTest._

## FR-16 Manage Booking Requests

**Table 16-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-16-01 | Valid class: confirm a pending booking | POST confirm (PENDING) | HTTP 200 - reference=FP-261112-UKZXX, status=CONFIRMED, totalPrice=28.75 | HTTP 200 - status CONFIRMED | Pass |
| EP-16-02 | Valid class: reject a pending booking with a reason | POST reject reason=Pitch reserved... | HTTP 200 - reference=FP-261112-5ZYE8, status=REJECTED, totalPrice=28.75 | HTTP 200 - status REJECTED | Pass |
| EP-16-03 | Invalid class: reject without a reason | POST reject (no body) | HTTP 400 - VALIDATION_FAILED: A reason is required | HTTP 400 - VALIDATION_FAILED (reason) | Pass |
| EP-16-04 | Invalid class: confirm a cancelled booking | POST confirm (CANCELLED) | HTTP 409 - INVALID_STATUS_TRANSITION: Cannot change booking status from CANCELLED to CONFIRMED | HTTP 409 - INVALID_STATUS_TRANSITION | Pass |
| EP-16-05 | Valid class: staff cancels a confirmed booking with a reason | POST cancel reason=Floodlight failure | HTTP 200 - reference=FP-261112-P2HFG, status=CANCELLED, totalPrice=28.75 | HTTP 200 - status CANCELLED | Pass |
| EP-16-06 | Invalid class: complete a booking that has not started | POST complete (starts 2026-11-12) | HTTP 422 - BOOKING_NOT_STARTED: A booking can only be completed after its start time | HTTP 422 - BOOKING_NOT_STARTED | Pass |
| EP-16-07 | Valid class: complete a confirmed booking that took place | POST complete (2026-11-08 18:00) | HTTP 200 - reference=FP-T00016, status=COMPLETED, totalPrice=50.0 | HTTP 200 - status COMPLETED | Pass |
| EP-16-08 | Valid class: search by booking reference | q=FP-261112-X5T7V | HTTP 200 - totalItems=1 | HTTP 200 - totalItems=1 | Pass |
| EP-16-09 | Valid class: filter by status | status=PENDING (2 pending bookings) | HTTP 200 - totalItems=2 | HTTP 200 - totalItems=2 | Pass |
| EP-16-10 | Valid class: reschedule to a free slot | new time 2026-11-12 14:00, 90 min | HTTP 200 - reference=FP-261112-63EZR, status=PENDING, totalPrice=37.5 | HTTP 200 - new time, totalPrice=37.50 | Pass |
| EP-16-11 | Invalid class: reschedule into an occupied slot | move to 2026-11-12 20:00 (taken) | HTTP 409 - SLOT_UNAVAILABLE: The selected time overlaps an existing reservation. Please choose another slot. | HTTP 409 - SLOT_UNAVAILABLE | Pass |
| EP-16-12 | Invalid class: booking id does not exist | POST /api/admin/bookings/9999/confirm | HTTP 404 - NOT_FOUND: Booking not found | HTTP 404 - NOT_FOUND | Pass |

_Result: 12 of 12 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr16ManageBookingRequestsBlackBoxTest._

**Table 16-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-16-01 | Page size = 0 (min 1 - 1) | size=0 | HTTP 200 - totalItems=0 | HTTP 200 - size clamped to 1 | Pass |
| BVA-16-02 | Page size = 100 (max) | size=100 | HTTP 200 - totalItems=0 | HTTP 200 - size 100 | Pass |
| BVA-16-03 | Page size = 101 (max + 1) | size=101 | HTTP 200 - totalItems=0 | HTTP 200 - size clamped to 100 | Pass |
| BVA-16-04 | Complete when start time = now (08:00) | booking 2026-11-09 08:00 | HTTP 200 - reference=FP-T00014, status=COMPLETED, totalPrice=50.0 | HTTP 200 - COMPLETED | Pass |
| BVA-16-05 | Complete when start time = now + 30 min | booking 2026-11-09 08:30 | HTTP 422 - BOOKING_NOT_STARTED: A booking can only be completed after its start time | HTTP 422 - BOOKING_NOT_STARTED | Pass |
| BVA-16-06 | Reject reason length = 500 (max) | reason=500 chars | HTTP 200 - reference=FP-261112-TVCCX, status=REJECTED, totalPrice=28.75 | HTTP 200 - REJECTED | Pass |
| BVA-16-07 | Reject reason length = 501 (max + 1) | reason=501 chars | HTTP 400 - VALIDATION_FAILED: Reason must not exceed 500 characters | HTTP 400 - VALIDATION_FAILED | Pass |

_Result: 7 of 7 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr16ManageBookingRequestsBlackBoxTest._

## FR-17 Working Hours and Schedules

**Table 17-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-17-01 | Valid class: view working hours | GET /api/admin/working-hours | HTTP 200 - 7 item(s) | HTTP 200 - 7 days | Pass |
| EP-17-02 | Valid class: close the facility on Sundays | SUNDAY open=false | HTTP 200 - 7 item(s) | HTTP 200 - Sunday closed; availability for 2026-11-15 shows open=false | Pass |
| EP-17-03 | Invalid class: closing time before opening time | MONDAY 20:00-08:00 | HTTP 400 - VALIDATION_FAILED: Closing time must be after opening time | HTTP 400 - VALIDATION_FAILED (MONDAY) | Pass |
| EP-17-04 | Invalid class: time not on the hour or half hour | MONDAY 08:15-22:00 | HTTP 400 - VALIDATION_FAILED: Times must be on the hour or half hour | HTTP 400 - VALIDATION_FAILED (MONDAY) | Pass |
| EP-17-05 | Invalid class: same day listed twice | MONDAY twice | HTTP 400 - VALIDATION_FAILED: Day listed more than once | HTTP 400 - VALIDATION_FAILED (MONDAY) | Pass |
| EP-17-06 | Valid class: weekly calendar | from=2026-11-09, to=2026-11-15 | HTTP 200 - 2 item(s) | HTTP 200 - 1 booking event and 1 maintenance event | Pass |
| EP-17-07 | Invalid class: end date before start date | from=2026-11-15, to=2026-11-09 | HTTP 400 - VALIDATION_FAILED: The end date must not be before the start date | HTTP 400 - VALIDATION_FAILED (to) | Pass |
| EP-17-08 | Invalid class: employee without MANAGE_SCHEDULE | reception@fpms.local updates hours | HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN | Pass |
| EP-17-09 | Valid class: bookings follow the updated hours | TUESDAY 12:00-20:00; book 2026-11-10 10:00 | HTTP 422 - OUTSIDE_OPERATING_HOURS: The booking must be within operating hours (12:00 - 20:00) | HTTP 422 - OUTSIDE_OPERATING_HOURS | Pass |
| EP-17-10 | Valid class: monthly calendar filtered by pitch | from=2026-11-01, to=2026-11-30, pitch=Eagle Park | HTTP 200 - 1 item(s) | HTTP 200 - 1 event (maintenance) | Pass |

_Result: 10 of 10 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr17WorkingHoursBlackBoxTest._

**Table 17-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-17-01 | Open period = 30 min (min 60 - 30) | MONDAY 08:00-08:30 | HTTP 400 - VALIDATION_FAILED: Open days must be open for at least 60 minutes | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-17-02 | Open period = 60 min (min) | MONDAY 08:00-09:00 | HTTP 200 - 7 item(s) | HTTP 200 - saved | Pass |
| BVA-17-03 | Schedule range = 62 days (max) | from=2026-11-01, to=2027-01-02 | HTTP 200 - 1 item(s) | HTTP 200 - events | Pass |
| BVA-17-04 | Schedule range = 63 days (max + 1) | from=2026-11-01, to=2027-01-03 | HTTP 400 - VALIDATION_FAILED: The range cannot exceed 62 days | HTTP 400 - VALIDATION_FAILED (to) | Pass |
| BVA-17-05 | Widest day 00:00-23:30 (max aligned closing time) | MONDAY 00:00-23:30 | HTTP 200 - 7 item(s) | HTTP 200 - saved | Pass |
| BVA-17-06 | Schedule range = 0 days (from = to, daily view) | from=2026-11-12, to=2026-11-12 | HTTP 200 - 1 item(s) | HTTP 200 - events | Pass |

_Result: 6 of 6 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr17WorkingHoursBlackBoxTest._

## FR-18 Maintenance and Blocked Time

**Table 18-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-18-01 | Valid class: maintenance on a free period | Falcon Arena 2026-11-11 09:00-12:00 | HTTP 201 | HTTP 201 - block created, no bookings cancelled | Pass |
| EP-18-02 | Invalid class: period overlaps an active booking (no cancel flag) | Falcon 2026-11-11 09:00-12:00, booking 10:00-11:00 | HTTP 409 - BLOCK_CONFLICTS_WITH_BOOKINGS: 1 active booking(s) overlap this period: FP-261111-T5Z2K. Choose another period or confirm cancelling them. | HTTP 409 - BLOCK_CONFLICTS_WITH_BOOKINGS | Pass |
| EP-18-03 | Valid class: overlapping booking cancelled on request | same period with cancelConflicting=true | HTTP 201 | HTTP 201 - booking cancelled and customer notified | Pass |
| EP-18-04 | Valid class: facility-wide holiday | HOLIDAY 2026-11-18 (all pitches) | HTTP 201 | HTTP 201 - holiday created; booking any pitch that day returns HTTP 409 SLOT_BLOCKED | Pass |
| EP-18-05 | Invalid class: holiday restricted to one pitch | HOLIDAY with pitchId | HTTP 400 - VALIDATION_FAILED: Holidays apply to the whole facility; leave the pitch empty | HTTP 400 - VALIDATION_FAILED (pitchId) | Pass |
| EP-18-06 | Invalid class: end before start | start 2026-11-11 12:00, end 09:00 | HTTP 400 - VALIDATION_FAILED: End must be after start | HTTP 400 - VALIDATION_FAILED (end) | Pass |
| EP-18-07 | Valid class: remove a maintenance period | DELETE seeded Eagle Park maintenance (pitch 3) | HTTP 204 | HTTP 204 - removed; the slot can be booked (HTTP 201) | Pass |
| EP-18-08 | Invalid class: period entirely in the past | 2026-11-01 09:00-12:00 | HTTP 400 - VALIDATION_FAILED: The blocked period must end in the future | HTTP 400 - VALIDATION_FAILED (end) | Pass |
| EP-18-09 | Invalid class: reason missing | reason=null | HTTP 400 - VALIDATION_FAILED: Reason must be between 3 and 300 characters | HTTP 400 - VALIDATION_FAILED (reason) | Pass |
| EP-18-10 | Invalid class: employee without MANAGE_SCHEDULE | reception@fpms.local creates a block | HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN | Pass |

_Result: 10 of 10 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr18BlockedTimeBlackBoxTest._

**Table 18-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-18-01 | Block length = 31 days (max) | 2026-11-20 00:00 to 2026-12-21 00:00 | HTTP 201 | HTTP 201 - created | Pass |
| BVA-18-02 | Block length = 31 days + 30 min (max + 30 min) | 2026-11-20 00:00 to 2026-12-21 00:30 | HTTP 400 - VALIDATION_FAILED: A single block cannot exceed 31 days | HTTP 400 - VALIDATION_FAILED (end) | Pass |
| BVA-18-03 | Reason length = 2 (min - 1) | reason=ab | HTTP 400 - VALIDATION_FAILED: Reason must be between 3 and 300 characters | HTTP 400 - VALIDATION_FAILED (reason) | Pass |
| BVA-18-04 | Reason length = 3 (min) | reason=abc | HTTP 201 | HTTP 201 - created | Pass |
| BVA-18-05 | Reason length = 300 (max) | reason=300 chars | HTTP 201 | HTTP 201 - created | Pass |
| BVA-18-06 | Reason length = 301 (max + 1) | reason=301 chars | HTTP 400 - VALIDATION_FAILED: Reason must be between 3 and 300 characters | HTTP 400 - VALIDATION_FAILED (reason) | Pass |
| BVA-18-07 | Block end = now (2026-11-09 08:00) | 2026-11-09 07:00-08:00 | HTTP 400 - VALIDATION_FAILED: The blocked period must end in the future | HTTP 400 - VALIDATION_FAILED (end) | Pass |
| BVA-18-08 | Block end = now + 30 min | 2026-11-09 07:00-08:30 | HTTP 201 | HTTP 201 - created | Pass |

_Result: 8 of 8 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr18BlockedTimeBlackBoxTest._

## FR-19 Payments

**Table 19-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-19-01 | Valid class: new booking | Create booking | HTTP 201 - reference=FP-261112-ZXMGM, status=PENDING, totalPrice=28.75 | HTTP 201 - payment UNPAID, method CASH_AT_FACILITY | Pass |
| EP-19-02 | Valid class: staff with CONFIRM_PAYMENTS confirms cash | staff@fpms.local confirms | HTTP 200 - status=PAID | HTTP 200 - status PAID, confirmedBy Rami Khalil | Pass |
| EP-19-03 | Invalid class: payment already confirmed | confirm the same payment twice | HTTP 409 - ALREADY_PAID: This payment has already been confirmed | HTTP 409 - ALREADY_PAID | Pass |
| EP-19-04 | Valid class: customer reports a bank transfer | note=TRX-778812 | HTTP 200 - status=PENDING_VERIFICATION | HTTP 200 - status PENDING_VERIFICATION, method MANUAL_TRANSFER | Pass |
| EP-19-05 | Invalid class: customer tries to mark a payment as paid | customer calls admin confirm | HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN | Pass |
| EP-19-06 | Invalid class: booking cancelled | confirm payment of a cancelled booking | HTTP 422 - BOOKING_NOT_PAYABLE: Payments cannot be confirmed for cancelled or rejected bookings | HTTP 422 - BOOKING_NOT_PAYABLE | Pass |
| EP-19-07 | Valid class: refund a paid payment of a cancelled booking | paid, then cancelled by staff, refund | HTTP 200 - status=REFUNDED | HTTP 200 - status REFUNDED | Pass |
| EP-19-08 | Invalid class: refund while booking still active | paid, booking PENDING | HTTP 422 - BOOKING_STILL_ACTIVE: Refunds are only recorded for cancelled or rejected bookings | HTTP 422 - BOOKING_STILL_ACTIVE | Pass |
| EP-19-09 | Invalid class: refund an unpaid payment | UNPAID payment | HTTP 409 - PAYMENT_NOT_PAID: Only paid payments can be refunded | HTTP 409 - PAYMENT_NOT_PAID | Pass |
| EP-19-10 | Valid class: list payments awaiting verification | status=PENDING_VERIFICATION | HTTP 200 - 1 item(s) | HTTP 200 - 1 payment | Pass |
| EP-19-11 | Invalid class: transfer already reported | report the same booking twice | HTTP 409 - PAYMENT_NOT_UNPAID: Only unpaid bookings can be reported as paid | HTTP 409 - PAYMENT_NOT_UNPAID | Pass |

_Result: 11 of 11 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr19PaymentsBlackBoxTest._

**Table 19-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-19-01 | Transfer note length = 3 (min 4 - 1) | note=TRX | HTTP 400 - VALIDATION_FAILED: Please provide the transfer reference (at least 4 characters) | HTTP 400 - VALIDATION_FAILED (note) | Pass |
| BVA-19-02 | Transfer note length = 4 (min) | note=TRX1 | HTTP 200 - status=PENDING_VERIFICATION | HTTP 200 - PENDING_VERIFICATION | Pass |
| BVA-19-03 | Transfer note length = 300 (max) | note=300 chars | HTTP 200 - status=PENDING_VERIFICATION | HTTP 200 - PENDING_VERIFICATION | Pass |
| BVA-19-04 | Transfer note length = 301 (max + 1) | note=301 chars | HTTP 400 - VALIDATION_FAILED: Note must not exceed 300 characters | HTTP 400 - VALIDATION_FAILED (note) | Pass |

_Result: 4 of 4 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr19PaymentsBlackBoxTest._

## FR-20 Reports

**Table 20-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-20-01 | Valid class: daily report for a week with data | from=2026-11-01, to=2026-11-07, DAILY | HTTP 200 | HTTP 200 - 4 bookings, 1 cancelled, revenue 100.00, 7 daily rows | Pass |
| EP-20-02 | Valid class: weekly grouping | from=2026-11-01, to=2026-11-14, WEEKLY | HTTP 200 | HTTP 200 - 3 weekly rows starting 'Week of' | Pass |
| EP-20-03 | Valid class: monthly grouping | from=2026-10-01, to=2026-11-30, MONTHLY | HTTP 200 | HTTP 200 - 2 rows (2026-10, 2026-11) | Pass |
| EP-20-04 | Invalid class: end date before start date | from=2026-11-07, to=2026-11-01 | HTTP 400 - VALIDATION_FAILED: The end date must not be before the start date | HTTP 400 - VALIDATION_FAILED (to) | Pass |
| EP-20-05 | Invalid class: required dates missing | no from/to | HTTP 400 - MALFORMED_REQUEST: The request is malformed or contains values in an invalid format | HTTP 400 - MALFORMED_REQUEST | Pass |
| EP-20-06 | Invalid class: employee without VIEW_REPORTS | staff@fpms.local | HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN | Pass |
| EP-20-07 | Valid class: CSV export | GET /api/admin/reports/export.csv for 2026-11-01..07 | HTTP 200 - text/csv;charset=UTF-8, 5 lines (header + 4 bookings) | HTTP 200 - text/csv with header + 4 rows | Pass |
| EP-20-08 | Valid class: most booked pitch and utilisation | from=2026-11-01, to=2026-11-07 | HTTP 200 | HTTP 200 - utilisation for 6 pitches; top pitch has the most occupying bookings | Pass |

_Result: 8 of 8 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr20ReportsBlackBoxTest._

**Table 20-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-20-01 | Range = 366 days (max) | from=2026-01-01, to=2027-01-01 | HTTP 200 | HTTP 200 - report | Pass |
| BVA-20-02 | Range = 367 days (max + 1) | from=2026-01-01, to=2027-01-02 | HTTP 400 - VALIDATION_FAILED: The report range cannot exceed 366 days | HTTP 400 - VALIDATION_FAILED (to) | Pass |
| BVA-20-03 | Range = 1 day (min, from = to) | from=2026-11-02, to=2026-11-02 | HTTP 200 | HTTP 200 - 1 booking, 1 daily row | Pass |
| BVA-20-04 | Range with 0 bookings (minimum data) | from=2026-10-01, to=2026-10-01 | HTTP 200 | HTTP 200 - totals 0, cancellation rate 0.0 | Pass |

_Result: 4 of 4 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr20ReportsBlackBoxTest._
