# Test Execution Results

_Generated from the last automated run (2026-11-06 18:33); source: target (fresh test run). Do not edit by hand - rerun scripts\generate-pdf.bat._

## Results by test suite

**JUnit results reported by Maven Surefire**

| Suite | Classes | Tests | Passed | Failed | Skipped | Time (s) |
|---|---|---|---|---|---|---|
| BDD acceptance (Cucumber) | 1 | 118 | 118 | 0 | 0 | 29.0 |
| Black-box API (EP, 2-BVA) | 20 | 316 | 316 | 0 | 0 | 81.3 |
| White-box unit (statement, branch) | 20 | 436 | 436 | 0 | 0 | 15.1 |
| Supporting tests | 2 | 15 | 15 | 0 | 0 | 12.2 |
| Total | 43 | 885 | 885 | 0 | 0 | 137.5 |

## Results by requirement

**Passed / designed test cases per requirement**

| ID | Requirement | BDD | EP | 2-BVA | Statement | Branch | Result |
|---|---|---|---|---|---|---|---|
| FR-01 | User Registration | 6/6 | 8/8 | 12/12 | 6/6 | 24/24 | Pass |
| FR-02 | Login and Logout | 5/5 | 8/8 | 4/4 | 8/8 | 19/19 | Pass |
| FR-03 | Manage Customer Profile | 6/6 | 8/8 | 10/10 | 6/6 | 17/17 | Pass |
| FR-04 | Browse Available Pitches | 5/5 | 6/6 | 4/4 | 4/4 | 7/7 | Pass |
| FR-05 | Search and Filter Pitches | 6/6 | 10/10 | 8/8 | 9/9 | 14/14 | Pass |
| FR-06 | View Pitch Details | 4/4 | 6/6 | 4/4 | 4/4 | 6/6 | Pass |
| FR-07 | View Available Time Slots | 5/5 | 6/6 | 5/5 | 5/5 | 10/10 | Pass |
| FR-08 | Create a Reservation | 8/8 | 11/11 | 10/10 | 6/6 | 22/22 | Pass |
| FR-09 | Calculate Booking Price | 4/4 | 9/9 | 10/10 | 8/8 | 29/29 | Pass |
| FR-10 | Prevent Overlapping Reservations | 6/6 | 9/9 | 6/6 | 4/4 | 8/8 | Pass |
| FR-11 | View Booking History | 4/4 | 8/8 | 4/4 | 3/3 | 10/10 | Pass |
| FR-12 | Cancel a Booking | 6/6 | 8/8 | 5/5 | 4/4 | 10/10 | Pass |
| FR-13 | Notifications | 5/5 | 9/9 | 8/8 | 6/6 | 10/10 | Pass |
| FR-14 | Administrator Login and Role-Based Access Control | 6/6 | 11/11 | 5/5 | 8/8 | 20/20 | Pass |
| FR-15 | Manage Pitches | 6/6 | 12/12 | 12/12 | 9/9 | 31/31 | Pass |
| FR-16 | Manage Booking Requests | 6/6 | 12/12 | 7/7 | 7/7 | 18/18 | Pass |
| FR-17 | Working Hours and Schedules | 6/6 | 10/10 | 6/6 | 6/6 | 16/16 | Pass |
| FR-18 | Maintenance and Blocked Time | 6/6 | 10/10 | 8/8 | 6/6 | 15/15 | Pass |
| FR-19 | Payments | 6/6 | 11/11 | 4/4 | 4/4 | 20/20 | Pass |
| FR-20 | Reports | 5/5 | 8/8 | 4/4 | 5/5 | 12/12 | Pass |

In total 316 black-box cases (180 EP, 136 2-BVA) and 436 white-box cases (118 statement, 318 branch) were designed; 752 passed, 0 failed and 0 were not run.

## Defects found and fixed

**Defects detected by the automated tests**

| ID | Defect | Found by | Cause and fix | Status |
|---|---|---|---|---|
| DEF-01 | Pitch search with a requested time slot returned HTTP 500 | Black-box test EP-05-09 (search with date, start time, duration and onlyAvailable=true) | PitchService.isRequestedSlotFree called the transactional BookingService.quote; a business exception thrown inside that call marked the surrounding read transaction as rollback-only, so committing the search failed even though the exception had been handled. Fix: BookingService.quote is declared with noRollbackFor = ApiException.class, so an expected business rejection no longer poisons the caller's transaction. Regression tests: EP-05-09 and EP-10-09 (quote for an occupied slot). | Fixed and verified |

## Additional verification on PostgreSQL

**Manual verification against the production database**

| Check | Procedure | Observed result |
|---|---|---|
| Concurrent double-booking attempt on PostgreSQL 18.6 | 8 simultaneous POST /api/bookings requests for the same pitch and slot against the running application backed by PostgreSQL. | 1 request returned HTTP 201 and 7 returned HTTP 409; exactly one booking row was stored. |
| End-to-end customer and administrator flows in the browser | Registration, login, browsing, slot selection, booking, cancellation, staff confirmation, payment confirmation, blocked time and reports exercised through the HTML/JavaScript frontend on http://localhost:8080. | All flows completed successfully against PostgreSQL. |

## Supporting tests

**Tests outside the per-requirement tables**

| Test class | Tests | Failed | Purpose |
|---|---|---|---|
| DemoDataSeederIntegrationTest | 4 | 0 | Seeds a month of demonstration bookings and verifies unique references, valid durations, consistent payments, no overlapping active bookings, no bookings during maintenance, and that reports, dashboard, customer details and CSV export work on realistic data. |
| SettingsServiceTest | 11 | 0 | Booking policy settings: reading the policy with defaults, read-only and unknown keys, numeric ranges at both boundaries, duration alignment and ordering, boolean and text values, auditing. |

## All test classes

**Surefire results per class**

| Class | Category | Tests | Failed | Errors | Skipped | Time (s) |
|---|---|---|---|---|---|---|
| CucumberSuite | bdd | 118 | 0 | 0 | 0 | 28.98 |
| Fr01RegistrationBlackBoxTest | black-box | 20 | 0 | 0 | 0 | 39.85 |
| Fr02LoginLogoutBlackBoxTest | black-box | 12 | 0 | 0 | 0 | 2.49 |
| Fr03ProfileBlackBoxTest | black-box | 18 | 0 | 0 | 0 | 2.60 |
| Fr04BrowsePitchesBlackBoxTest | black-box | 10 | 0 | 0 | 0 | 4.96 |
| Fr05SearchFilterBlackBoxTest | black-box | 18 | 0 | 0 | 0 | 2.42 |
| Fr06PitchDetailsBlackBoxTest | black-box | 10 | 0 | 0 | 0 | 1.04 |
| Fr07ViewSlotsBlackBoxTest | black-box | 11 | 0 | 0 | 0 | 1.29 |
| Fr08CreateReservationBlackBoxTest | black-box | 21 | 0 | 0 | 0 | 2.98 |
| Fr09CalculatePriceBlackBoxTest | black-box | 19 | 0 | 0 | 0 | 2.39 |
| Fr10PreventOverlapBlackBoxTest | black-box | 15 | 0 | 0 | 0 | 3.16 |
| Fr11BookingHistoryBlackBoxTest | black-box | 12 | 0 | 0 | 0 | 1.85 |
| Fr12CancelBookingBlackBoxTest | black-box | 13 | 0 | 0 | 0 | 1.98 |
| Fr13NotificationsBlackBoxTest | black-box | 17 | 0 | 0 | 0 | 1.30 |
| Fr14AdminAccessBlackBoxTest | black-box | 16 | 0 | 0 | 0 | 1.67 |
| Fr15ManagePitchesBlackBoxTest | black-box | 24 | 0 | 0 | 0 | 2.05 |
| Fr16ManageBookingRequestsBlackBoxTest | black-box | 19 | 0 | 0 | 0 | 1.99 |
| Fr17WorkingHoursBlackBoxTest | black-box | 16 | 0 | 0 | 0 | 1.16 |
| Fr18BlockedTimeBlackBoxTest | black-box | 18 | 0 | 0 | 0 | 1.43 |
| Fr19PaymentsBlackBoxTest | black-box | 15 | 0 | 0 | 0 | 2.03 |
| Fr20ReportsBlackBoxTest | black-box | 12 | 0 | 0 | 0 | 2.69 |
| DemoDataSeederIntegrationTest | supporting | 4 | 0 | 0 | 0 | 11.92 |
| SettingsServiceTest | supporting | 11 | 0 | 0 | 0 | 0.25 |
| Fr01RegistrationWhiteBoxTest | white-box | 30 | 0 | 0 | 0 | 4.37 |
| Fr02LoginLogoutWhiteBoxTest | white-box | 27 | 0 | 0 | 0 | 1.05 |
| Fr03ProfileWhiteBoxTest | white-box | 23 | 0 | 0 | 0 | 1.28 |
| Fr04BrowseWhiteBoxTest | white-box | 11 | 0 | 0 | 0 | 2.53 |
| Fr05SearchFilterWhiteBoxTest | white-box | 23 | 0 | 0 | 0 | 1.00 |
| Fr06PitchDetailsWhiteBoxTest | white-box | 10 | 0 | 0 | 0 | 0.25 |
| Fr07ViewSlotsWhiteBoxTest | white-box | 15 | 0 | 0 | 0 | 0.63 |
| Fr08CreateReservationWhiteBoxTest | white-box | 28 | 0 | 0 | 0 | 0.39 |
| Fr09CalculatePriceWhiteBoxTest | white-box | 37 | 0 | 0 | 0 | 0.35 |
| Fr10PreventOverlapWhiteBoxTest | white-box | 12 | 0 | 0 | 0 | 0.11 |
| Fr11BookingHistoryWhiteBoxTest | white-box | 13 | 0 | 0 | 0 | 0.14 |
| Fr12CancelBookingWhiteBoxTest | white-box | 14 | 0 | 0 | 0 | 0.11 |
| Fr13NotificationsWhiteBoxTest | white-box | 16 | 0 | 0 | 0 | 0.39 |
| Fr14AdminAccessWhiteBoxTest | white-box | 28 | 0 | 0 | 0 | 0.22 |
| Fr15ManagePitchesWhiteBoxTest | white-box | 40 | 0 | 0 | 0 | 0.78 |
| Fr16ManageBookingsWhiteBoxTest | white-box | 25 | 0 | 0 | 0 | 0.60 |
| Fr17WorkingHoursWhiteBoxTest | white-box | 22 | 0 | 0 | 0 | 0.26 |
| Fr18BlockedTimeWhiteBoxTest | white-box | 21 | 0 | 0 | 0 | 0.19 |
| Fr19PaymentsWhiteBoxTest | white-box | 24 | 0 | 0 | 0 | 0.15 |
| Fr20ReportsWhiteBoxTest | white-box | 17 | 0 | 0 | 0 | 0.24 |
