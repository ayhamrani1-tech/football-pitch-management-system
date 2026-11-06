# Test Execution Results

_Generated from the last automated run (2026-11-06 18:57); source: target (fresh test run). Do not edit by hand - rerun scripts\generate-pdf.bat._

## Results by test suite

**JUnit results reported by Maven Surefire**

| Suite | Classes | Tests | Passed | Failed | Skipped | Time (s) |
|---|---|---|---|---|---|---|
| BDD acceptance (Cucumber) | 1 | 118 | 118 | 0 | 0 | 47.3 |
| Black-box API (EP, 2-BVA) | 20 | 316 | 316 | 0 | 0 | 92.0 |
| White-box unit (statement, branch) | 20 | 436 | 436 | 0 | 0 | 23.1 |
| End-to-end journeys (HTTP) | 1 | 2 | 2 | 0 | 0 | 7.5 |
| Supporting tests | 3 | 28 | 28 | 0 | 0 | 17.5 |
| Total | 45 | 900 | 900 | 0 | 0 | 187.4 |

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

**Defects found by testing, review and browser checks**

| ID | Defect | Found by | Cause and fix | Status |
|---|---|---|---|---|
| DEF-01 | Pitch search with a requested time slot returned HTTP 500 | Black-box test EP-05-09 (search with date, start time, duration and onlyAvailable=true) | PitchService.isRequestedSlotFree called the transactional BookingService.quote; a business exception thrown inside that call marked the surrounding read transaction as rollback-only, so committing the search failed even though the exception had been handled. Fix: BookingService.quote is declared with noRollbackFor = ApiException.class, so an expected business rejection no longer poisons the caller's transaction. Regression tests: EP-05-09 and EP-10-09 (quote for an occupied slot). | Fixed and verified |
| DEF-02 | Dashboard did not show bookings per status | Requirement review of the administration dashboard | The dashboard returned totals, today's and upcoming bookings but no counts for pending, confirmed, completed, cancelled and rejected bookings, and no count of payments awaiting verification. Fix: DashboardDto and DashboardService return the per-status counts and the PENDING_VERIFICATION payment count from the database; the admin page shows them. Regression test: DemoDataSeederIntegrationTest compares every figure with the database rows. | Fixed and verified |
| DEF-03 | Home page showed hard-coded opening hours | Manual browser check of the home page | index.html contained the fixed text '08:00-23:00, open 7 days a week', which did not match the configured working hours (for example a later opening on Friday). Fix: GET /api/public/info returns the working hours and the home page computes the displayed range and number of open days from them. Regression test: BookingEngineEdgeCaseTest checks that a closed day appears in the public information. | Fixed and verified |
| DEF-04 | Horizontal overflow at tablet and laptop widths | Manual browser check (home page 16 px wider than the viewport at about 780 px; admin schedule, hours and audit-log tables clipped or scrolling at 1280 px) | A two-column grid nested inside another two-column grid could not shrink its feature cards below the width of their longest word; the admin week grid used 140 px minimum columns and the admin pages placed wide tables side by side. Fix: The nested grid collapses to one column below 1000 px and feature text may wrap; week-grid columns may shrink to 110 px; side-by-side admin panels stack below 1500 px. | Fixed and verified |

## Additional verification on PostgreSQL

**Manual verification against the production database**

| Check | Procedure | Observed result |
|---|---|---|
| Concurrent double-booking attempt on PostgreSQL 18.6 | 8 simultaneous POST /api/bookings requests for the same pitch and slot against the running application backed by PostgreSQL. | 1 request returned HTTP 201 and 7 returned HTTP 409; exactly one booking row was stored. |
| End-to-end customer and administrator flows in the browser | Registration, login, browsing, slot selection, booking, cancellation, staff confirmation, payment confirmation, blocked time and reports exercised through the HTML/JavaScript frontend on http://localhost:8080. | All flows completed successfully against PostgreSQL. |
| Persistence across an application restart (PostgreSQL 18.6) | A booking was created through the customer portal, the application was stopped and started again, and the booking was looked up again through the portal and the API. | Booking FP-261125-7XPF9 was still present after the restart with the same pitch, time, status (PENDING), price (40.00 JOD), payment status (UNPAID) and notes; it was then cancelled and remains stored as CANCELLED. |
| Dashboard figures against the live database | The administration dashboard of the running application was compared with the per-status totals returned by the booking search API and with the payment list of the payments API. | All figures matched: 323 bookings = 30 pending + 62 confirmed + 184 completed + 38 cancelled + 9 rejected (same totals from the booking search per status); 6 payments awaiting verification; paid revenue 15,200.13 JOD equal to the sum of the PAID amounts among the 323 payment records. |

## End-to-end and supporting tests

**Tests outside the per-requirement tables**

| Test class | Tests | Failed | Purpose |
|---|---|---|---|
| UserJourneyEndToEndTest | 2 | 0 | Complete customer journey (register, login, browse, filter, details, availability, quote, book, history, notifications, cancel, logout) and administrator journey (dashboard, create and edit pitch, confirm and reject, cash payment, maintenance block and schedule, report revenue, CSV export, role-based access) over real HTTP against the running application. |
| BookingEngineEdgeCaseTest | 13 | 0 | Booking engine edge cases: same start and end, same start with shorter or longer duration, inside, partial overlap at start and end, enclosing, adjacent before and after, cancellation restoring availability, staff rescheduling into an occupied slot, concurrent overlapping requests, and a day the facility is closed (including the public opening hours). |
| DemoDataSeederIntegrationTest | 4 | 0 | Seeds a month of demonstration bookings and verifies unique references, valid durations, consistent payments, no overlapping active bookings, no bookings during maintenance, that every dashboard figure (status counts, payments awaiting verification, paid revenue) equals the database rows, and that reports, customer details and CSV export work on realistic data. |
| SettingsServiceTest | 11 | 0 | Booking policy settings: reading the policy with defaults, read-only and unknown keys, numeric ranges at both boundaries, duration alignment and ordering, boolean and text values, auditing. |

## All test classes

**Surefire results per class**

| Class | Category | Tests | Failed | Errors | Skipped | Time (s) |
|---|---|---|---|---|---|---|
| CucumberSuite | bdd | 118 | 0 | 0 | 0 | 47.28 |
| Fr01RegistrationBlackBoxTest | black-box | 20 | 0 | 0 | 0 | 46.60 |
| Fr02LoginLogoutBlackBoxTest | black-box | 12 | 0 | 0 | 0 | 3.23 |
| Fr03ProfileBlackBoxTest | black-box | 18 | 0 | 0 | 0 | 4.13 |
| Fr04BrowsePitchesBlackBoxTest | black-box | 10 | 0 | 0 | 0 | 3.27 |
| Fr05SearchFilterBlackBoxTest | black-box | 18 | 0 | 0 | 0 | 2.94 |
| Fr06PitchDetailsBlackBoxTest | black-box | 10 | 0 | 0 | 0 | 1.40 |
| Fr07ViewSlotsBlackBoxTest | black-box | 11 | 0 | 0 | 0 | 1.57 |
| Fr08CreateReservationBlackBoxTest | black-box | 21 | 0 | 0 | 0 | 1.95 |
| Fr09CalculatePriceBlackBoxTest | black-box | 19 | 0 | 0 | 0 | 1.45 |
| Fr10PreventOverlapBlackBoxTest | black-box | 15 | 0 | 0 | 0 | 2.52 |
| Fr11BookingHistoryBlackBoxTest | black-box | 12 | 0 | 0 | 0 | 1.37 |
| Fr12CancelBookingBlackBoxTest | black-box | 13 | 0 | 0 | 0 | 3.45 |
| Fr13NotificationsBlackBoxTest | black-box | 17 | 0 | 0 | 0 | 2.08 |
| Fr14AdminAccessBlackBoxTest | black-box | 16 | 0 | 0 | 0 | 1.52 |
| Fr15ManagePitchesBlackBoxTest | black-box | 24 | 0 | 0 | 0 | 2.54 |
| Fr16ManageBookingRequestsBlackBoxTest | black-box | 19 | 0 | 0 | 0 | 2.98 |
| Fr17WorkingHoursBlackBoxTest | black-box | 16 | 0 | 0 | 0 | 1.77 |
| Fr18BlockedTimeBlackBoxTest | black-box | 18 | 0 | 0 | 0 | 1.61 |
| Fr19PaymentsBlackBoxTest | black-box | 15 | 0 | 0 | 0 | 2.47 |
| Fr20ReportsBlackBoxTest | black-box | 12 | 0 | 0 | 0 | 3.13 |
| UserJourneyEndToEndTest | e2e | 2 | 0 | 0 | 0 | 7.52 |
| BookingEngineEdgeCaseTest | supporting | 13 | 0 | 0 | 0 | 2.67 |
| DemoDataSeederIntegrationTest | supporting | 4 | 0 | 0 | 0 | 14.58 |
| SettingsServiceTest | supporting | 11 | 0 | 0 | 0 | 0.27 |
| Fr01RegistrationWhiteBoxTest | white-box | 30 | 0 | 0 | 0 | 11.79 |
| Fr02LoginLogoutWhiteBoxTest | white-box | 27 | 0 | 0 | 0 | 0.41 |
| Fr03ProfileWhiteBoxTest | white-box | 23 | 0 | 0 | 0 | 0.83 |
| Fr04BrowseWhiteBoxTest | white-box | 11 | 0 | 0 | 0 | 3.29 |
| Fr05SearchFilterWhiteBoxTest | white-box | 23 | 0 | 0 | 0 | 0.61 |
| Fr06PitchDetailsWhiteBoxTest | white-box | 10 | 0 | 0 | 0 | 1.14 |
| Fr07ViewSlotsWhiteBoxTest | white-box | 15 | 0 | 0 | 0 | 0.94 |
| Fr08CreateReservationWhiteBoxTest | white-box | 28 | 0 | 0 | 0 | 0.94 |
| Fr09CalculatePriceWhiteBoxTest | white-box | 37 | 0 | 0 | 0 | 0.31 |
| Fr10PreventOverlapWhiteBoxTest | white-box | 12 | 0 | 0 | 0 | 0.09 |
| Fr11BookingHistoryWhiteBoxTest | white-box | 13 | 0 | 0 | 0 | 0.16 |
| Fr12CancelBookingWhiteBoxTest | white-box | 14 | 0 | 0 | 0 | 0.20 |
| Fr13NotificationsWhiteBoxTest | white-box | 16 | 0 | 0 | 0 | 0.15 |
| Fr14AdminAccessWhiteBoxTest | white-box | 28 | 0 | 0 | 0 | 0.34 |
| Fr15ManagePitchesWhiteBoxTest | white-box | 40 | 0 | 0 | 0 | 0.66 |
| Fr16ManageBookingsWhiteBoxTest | white-box | 25 | 0 | 0 | 0 | 0.33 |
| Fr17WorkingHoursWhiteBoxTest | white-box | 22 | 0 | 0 | 0 | 0.28 |
| Fr18BlockedTimeWhiteBoxTest | white-box | 21 | 0 | 0 | 0 | 0.15 |
| Fr19PaymentsWhiteBoxTest | white-box | 24 | 0 | 0 | 0 | 0.18 |
| Fr20ReportsWhiteBoxTest | white-box | 17 | 0 | 0 | 0 | 0.29 |
